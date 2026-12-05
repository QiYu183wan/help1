<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { invitationApi } from '../api'
import {
  INVITATION_STATUSES,
  REQUEST_TYPES,
  labelOf,
  typeOf
} from '../utils/constants'
import { formatDateTime, initials } from '../utils/format'
import EmptyState from '../components/EmptyState.vue'

const router = useRouter()
const tab = ref('received')
const loading = ref(false)
const list = ref([])
const total = ref(0)
const filters = reactive({ status: '', page: 1, size: 8 })
const rejectVisible = ref(false)
const rejectForm = reactive({ id: null, reason: '' })
const submitting = ref(false)

async function load() {
  loading.value = true
  try {
    const params = { page: filters.page, size: filters.size }
    if (filters.status) params.status = filters.status
    const data = tab.value === 'received'
      ? await invitationApi.received(params)
      : await invitationApi.sent(params)
    list.value = data.list || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function changeTab(name) {
  tab.value = name
  filters.page = 1
  load()
}

async function accept(item) {
  await ElMessageBox.confirm('接受邀约后，需求将进入进行中，其他待处理邀约会被自动拒绝。', '接受邀约', {
    type: 'warning',
    confirmButtonText: '接受'
  })
  const record = await invitationApi.accept(item.id)
  ElMessage.success('已接受邀约')
  router.push(`/records/${record.id}`)
}

function openReject(item) {
  rejectForm.id = item.id
  rejectForm.reason = ''
  rejectVisible.value = true
}

async function submitReject() {
  submitting.value = true
  try {
    await invitationApi.reject(rejectForm.id, { reason: rejectForm.reason.trim() || '时间暂时不合适' })
    ElMessage.success('已拒绝邀约')
    rejectVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

async function withdraw(item) {
  await ElMessageBox.confirm('确定撤回这条邀约吗？', '撤回邀约', { type: 'warning' })
  await invitationApi.withdraw(item.id)
  ElMessage.success('已撤回')
  await load()
}

onMounted(load)
</script>

<template>
  <div>
    <h1 class="page-title">我的邀约</h1>
    <p class="page-subtitle">查看收到的邀约和发出的邀约，及时接受、拒绝或撤回。</p>

    <el-tabs :model-value="tab" @tab-change="changeTab">
      <el-tab-pane label="收到的邀约" name="received" />
      <el-tab-pane label="我发出的邀约" name="sent" />
    </el-tabs>

    <div class="filters">
      <el-select v-model="filters.status" placeholder="全部状态" clearable>
        <el-option v-for="item in INVITATION_STATUSES" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" @click="filters.page = 1; load()">筛选</el-button>
      <el-button @click="filters.status = ''; filters.page = 1; load()">重置</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="4" animated />

    <div v-else-if="list.length" class="invitation-list">
      <article v-for="item in list" :key="item.id" class="panel invitation-card">
        <div class="invitation-head">
          <div>
            <router-link :to="`/requests/${item.requestId}`" class="invitation-title">
              {{ item.requestTitle }}
            </router-link>
            <div class="small muted">
              {{ labelOf(REQUEST_TYPES, item.requestType) }} · 邀约 #{{ item.id }}
            </div>
          </div>
          <el-tag :type="typeOf(INVITATION_STATUSES, item.status)">
            {{ labelOf(INVITATION_STATUSES, item.status) }}
          </el-tag>
        </div>

        <div class="person-row">
          <el-avatar :size="30">{{ initials(tab === 'received' ? item.inviterNickname : item.inviteeNickname) }}</el-avatar>
          <span>
            {{ tab === 'received' ? '来自' : '发给' }}
            <strong>{{ tab === 'received' ? item.inviterNickname : item.inviteeNickname }}</strong>
          </span>
          <span class="small muted">{{ formatDateTime(item.createdAt) }}</span>
        </div>

        <p class="message">{{ item.message || '（没有留言）' }}</p>

        <div v-if="item.proposedTime" class="small muted">
          建议时间：{{ formatDateTime(item.proposedTime) }}
        </div>
        <div v-if="item.rejectReason" class="small muted">
          拒绝原因：{{ item.rejectReason }}
        </div>

        <div class="invitation-actions">
          <template v-if="tab === 'received' && item.status === 'PENDING'">
            <el-button type="primary" @click="accept(item)">接受</el-button>
            <el-button type="danger" plain @click="openReject(item)">拒绝</el-button>
          </template>
          <template v-if="tab === 'sent' && item.status === 'PENDING'">
            <el-button type="danger" plain @click="withdraw(item)">撤回</el-button>
          </template>
          <el-button
            v-if="['ACCEPTED', 'COMPLETED'].includes(item.status)"
            text
            @click="router.push('/records')"
          >
            查看互助记录
          </el-button>
          <el-button text @click="router.push(`/requests/${item.requestId}`)">查看需求</el-button>
        </div>
      </article>
    </div>
    <EmptyState v-else title="暂无邀约" description="去需求广场看看，向合适的邻居发起邀约。" />

    <div v-if="total > filters.size" class="pager">
      <el-pagination
        layout="prev, pager, next"
        :current-page="filters.page"
        :page-size="filters.size"
        :total="total"
        @current-change="(page) => { filters.page = page; load() }"
      />
    </div>

    <el-dialog v-model="rejectVisible" title="拒绝邀约" width="min(480px, 92vw)">
      <el-form label-position="top">
        <el-form-item label="拒绝原因（选填）">
          <el-input v-model="rejectForm.reason" type="textarea" :rows="3" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" @click="submitReject">确认拒绝</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.invitation-list {
  display: grid;
  gap: 12px;
}

.invitation-card {
  display: grid;
  gap: 10px;
}

.invitation-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.invitation-title {
  font-size: 17px;
  font-weight: 650;
  color: var(--text);
}

.person-row {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--muted);
  font-size: 13px;
}

.message {
  margin: 0;
  line-height: 1.7;
  color: #3c4a45;
}

.invitation-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
</style>
