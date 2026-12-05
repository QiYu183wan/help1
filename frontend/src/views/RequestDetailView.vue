<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi, invitationApi, reportApi, requestApi } from '../api'
import { useAuthStore } from '../stores/auth'
import {
  REQUEST_TYPES,
  REQUEST_STATUSES,
  SERVICE_MODES,
  labelOf,
  typeOf,
  weekdayLabel
} from '../utils/constants'
import { formatDateTime, formatTime, initials } from '../utils/format'
import EmptyState from '../components/EmptyState.vue'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const request = ref(null)
const loading = ref(true)
const notFound = ref(false)
const inviteVisible = ref(false)
const reportVisible = ref(false)
const submitting = ref(false)
const inviteForm = reactive({ message: '', proposedTime: null })
const reportForm = reactive({ reason: '', description: '' })

const isOwner = computed(() => auth.userId && request.value && auth.userId === request.value.ownerId)
const canInvite = computed(() =>
  auth.isLoggedIn &&
  !isOwner.value &&
  request.value &&
  ['PENDING_MATCH', 'INVITING'].includes(request.value.status)
)
const canEdit = computed(() => isOwner.value && request.value?.status === 'PENDING_MATCH')
const canCancel = computed(() =>
  isOwner.value && ['PENDING_MATCH', 'INVITING'].includes(request.value?.status)
)
const canReport = computed(() => auth.isLoggedIn && !isOwner.value)
const canAdminHide = computed(() =>
  auth.isAdmin && request.value && !['HIDDEN', 'CANCELLED', 'COMPLETED', 'IN_PROGRESS'].includes(request.value.status)
)
const activeStep = computed(() => {
  const steps = ['PENDING_MATCH', 'INVITING', 'IN_PROGRESS', 'COMPLETED']
  const index = steps.indexOf(request.value?.status)
  return index < 0 ? 0 : index
})
const availability = computed(() => {
  const item = request.value
  if (!item) return '-'
  if (item.availableWeekday && item.availableStartTime && item.availableEndTime) {
    return `${weekdayLabel(item.availableWeekday)} ${formatTime(item.availableStartTime)}-${formatTime(item.availableEndTime)}`
  }
  return item.availableTimeDesc || '未填写具体时间'
})

async function load() {
  loading.value = true
  try {
    request.value = await requestApi.detail(route.params.id)
    notFound.value = false
  } catch (e) {
    notFound.value = true
    request.value = null
  } finally {
    loading.value = false
  }
}

async function submitInvite() {
  if (!inviteForm.message.trim()) {
    ElMessage.warning('请写一句邀约留言')
    return
  }
  submitting.value = true
  try {
    await invitationApi.create(request.value.id, {
      message: inviteForm.message.trim(),
      proposedTime: inviteForm.proposedTime || null
    })
    ElMessage.success('邀约已发出，等待对方处理')
    inviteVisible.value = false
    inviteForm.message = ''
    inviteForm.proposedTime = null
    await load()
  } finally {
    submitting.value = false
  }
}

async function cancelRequest() {
  await ElMessageBox.confirm('确定取消这条需求吗？取消后不可恢复。', '取消需求', {
    confirmButtonText: '确定取消',
    cancelButtonText: '再想想',
    type: 'warning'
  })
  await requestApi.cancel(request.value.id)
  ElMessage.success('需求已取消')
  await load()
}

async function hideRequest() {
  await ElMessageBox.confirm('确定隐藏这条需求吗？', '隐藏需求', { type: 'warning' })
  await adminApi.hideRequest(request.value.id)
  ElMessage.success('已隐藏')
  await load()
}

async function restoreRequest() {
  await adminApi.restoreRequest(request.value.id)
  ElMessage.success('已恢复')
  await load()
}

async function submitReport() {
  if (!reportForm.reason.trim()) {
    ElMessage.warning('请填写举报原因')
    return
  }
  submitting.value = true
  try {
    await reportApi.create({
      targetType: 'REQUEST',
      targetId: request.value.id,
      reason: reportForm.reason.trim(),
      description: reportForm.description.trim()
    })
    ElMessage.success('举报已提交，管理员会尽快处理')
    reportVisible.value = false
    reportForm.reason = ''
    reportForm.description = ''
  } finally {
    submitting.value = false
  }
}

function goInvite() {
  if (!auth.isLoggedIn) {
    router.push(`/login?redirect=${encodeURIComponent(route.fullPath)}`)
    return
  }
  inviteVisible.value = true
}

onMounted(load)
</script>

<template>
  <el-skeleton v-if="loading" :rows="8" animated />

  <EmptyState v-else-if="notFound" title="需求不存在或不可见" description="它可能已被取消、隐藏，或链接有误。">
    <el-button type="primary" @click="router.push('/requests')">返回需求广场</el-button>
  </EmptyState>

  <div v-else-if="request">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/requests' }">需求广场</el-breadcrumb-item>
      <el-breadcrumb-item>需求详情</el-breadcrumb-item>
    </el-breadcrumb>

    <div class="two-col">
      <div class="panel">
        <div class="detail-top">
          <span class="type-pill" :class="request.requestType === 'SEEK_HELP' ? 'seek' : 'offer'">
            {{ labelOf(REQUEST_TYPES, request.requestType) }}
          </span>
          <el-tag :type="typeOf(REQUEST_STATUSES, request.status)" effect="light">
            {{ labelOf(REQUEST_STATUSES, request.status) }}
          </el-tag>
        </div>

        <h1 class="detail-title">{{ request.title }}</h1>

        <div class="meta-row">
          <span>{{ request.categoryName }}</span>
          <span>{{ request.durationMinutes }} 分钟</span>
          <span>{{ labelOf(SERVICE_MODES, request.serviceMode) }}</span>
          <span>{{ request.regionName }}</span>
          <span>{{ request.viewCount || 0 }} 次浏览</span>
        </div>

        <div v-if="request.tags?.length" class="tag-row" style="margin-top: 12px">
          <el-tag v-for="tag in request.tags" :key="tag" effect="plain">{{ tag }}</el-tag>
        </div>

        <el-alert
          v-if="['CANCELLED', 'HIDDEN'].includes(request.status)"
          :title="request.status === 'CANCELLED' ? '该需求已取消' : '该需求已被管理员隐藏'"
          type="warning"
          :closable="false"
          style="margin-top: 16px"
        />

        <div class="section-block">
          <h2>需求描述</h2>
          <p class="pre-wrap">{{ request.description }}</p>
        </div>

        <div class="section-block">
          <h2>可用时间</h2>
          <p>{{ availability }}</p>
        </div>

        <div class="section-block">
          <h2>进度</h2>
          <el-steps :active="activeStep" finish-status="success" align-center>
            <el-step title="待匹配" />
            <el-step title="邀约中" />
            <el-step title="进行中" />
            <el-step title="已完成" />
          </el-steps>
          <div class="small muted" style="margin-top: 10px">
            创建于 {{ formatDateTime(request.createdAt) }}，最近更新 {{ formatDateTime(request.updatedAt) }}
          </div>
        </div>
      </div>

      <aside class="side">
        <div class="panel owner-panel">
          <div class="owner-title">发布者</div>
          <router-link :to="`/profile/${request.ownerId}`" class="owner-card">
            <el-avatar :size="52" :src="request.ownerAvatarUrl || ''">
              {{ initials(request.ownerNickname) }}
            </el-avatar>
            <div>
              <strong>{{ request.ownerNickname }}</strong>
              <div class="small muted">{{ request.regionName }}</div>
            </div>
          </router-link>
        </div>

        <div class="panel">
          <div class="action-stack">
            <el-button v-if="canInvite" type="primary" size="large" @click="goInvite">
              发起邀约
            </el-button>
            <el-button v-else-if="!auth.isLoggedIn && !isOwner" size="large" @click="goInvite">
              登录后发起邀约
            </el-button>

            <template v-if="isOwner">
              <el-button @click="router.push(`/match?requestId=${request.id}`)">查看匹配的邻居</el-button>
              <el-button v-if="canEdit" @click="router.push(`/requests/${request.id}/edit`)">编辑需求</el-button>
              <el-button v-if="canCancel" type="danger" plain @click="cancelRequest">取消需求</el-button>
            </template>

            <template v-if="auth.isAdmin">
              <el-button v-if="canAdminHide" type="warning" plain @click="hideRequest">管理员隐藏</el-button>
              <el-button v-if="request.status === 'HIDDEN'" type="success" plain @click="restoreRequest">
                恢复需求
              </el-button>
            </template>

            <el-button v-if="canReport" text type="danger" @click="reportVisible = true">举报这条需求</el-button>
          </div>
          <div class="safety small muted">
            平台不提供在线支付。见面请选择公共场所，注意保护个人隐私。
          </div>
        </div>

        <div class="panel small muted">
          <div class="owner-title" style="color: var(--text)">匹配提示</div>
          系统会按技能分类、标签、服务方式、可用时间和社区计算推荐分数，并在匹配页展示原因。
        </div>
      </aside>
    </div>

    <el-dialog v-model="inviteVisible" title="发起邀约" width="min(520px, 92vw)">
      <el-form label-position="top">
        <el-form-item label="邀约留言">
          <el-input
            v-model="inviteForm.message"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="简单介绍自己，说明你能如何提供帮助或希望如何配合。"
          />
        </el-form-item>
        <el-form-item label="建议时间（选填）">
          <el-date-picker
            v-model="inviteForm.proposedTime"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            placeholder="选择一个建议时间"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="inviteVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitInvite">发出邀约</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reportVisible" title="举报需求" width="min(520px, 92vw)">
      <el-form label-position="top">
        <el-form-item label="举报原因">
          <el-input v-model="reportForm.reason" maxlength="64" placeholder="例如：虚假信息、不当内容、广告骚扰" />
        </el-form-item>
        <el-form-item label="补充说明">
          <el-input v-model="reportForm.description" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" @click="submitReport">提交举报</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.crumb {
  margin-bottom: 14px;
}

.detail-top {
  display: flex;
  gap: 8px;
  align-items: center;
}

.type-pill {
  font-size: 12px;
  padding: 3px 9px;
  border-radius: 999px;
  font-weight: 600;
}

.type-pill.seek {
  color: #8a5a06;
  background: #fdf0d5;
}

.type-pill.offer {
  color: var(--brand);
  background: var(--brand-soft);
}

.detail-title {
  font-size: 27px;
  margin: 12px 0 10px;
  line-height: 1.35;
}

.section-block {
  margin-top: 26px;
}

.section-block h2 {
  font-size: 16px;
  margin: 0 0 10px;
}

.section-block p {
  margin: 0;
  color: #3c4a45;
  line-height: 1.8;
}

.side {
  display: grid;
  gap: 14px;
}

.owner-title {
  font-size: 13px;
  color: var(--muted);
  margin-bottom: 10px;
}

.owner-card {
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--text);
}

.action-stack {
  display: grid;
  gap: 10px;
}

.action-stack .el-button {
  margin-left: 0;
}

.safety {
  margin-top: 14px;
  line-height: 1.6;
}
</style>
