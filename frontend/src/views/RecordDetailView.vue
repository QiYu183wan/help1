<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { recordApi } from '../api'
import { RECORD_STATUSES, labelOf, typeOf } from '../utils/constants'
import { formatDateTime, initials } from '../utils/format'
import EmptyState from '../components/EmptyState.vue'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const submitting = ref(false)
const record = ref(null)
const reviews = ref([])
const reviewForm = reactive({ rating: 5, content: '' })

const myConfirmed = computed(() => {
  if (!record.value) return false
  return record.value.myRole === 'SEEKER' ? record.value.seekerConfirmed : record.value.helperConfirmed
})

async function load() {
  loading.value = true
  try {
    record.value = await recordApi.detail(route.params.id)
    reviews.value = await recordApi.reviews(route.params.id)
  } finally {
    loading.value = false
  }
}

async function confirm() {
  await ElMessageBox.confirm('确认本次互助已经完成？', '确认完成', {
    type: 'warning',
    confirmButtonText: '确认完成'
  })
  await recordApi.confirm(record.value.id)
  ElMessage.success('已确认，等待对方确认')
  await load()
}

async function submitReview() {
  if (!reviewForm.rating) {
    ElMessage.warning('请选择评分')
    return
  }
  submitting.value = true
  try {
    await recordApi.createReview(record.value.id, {
      rating: reviewForm.rating,
      content: reviewForm.content.trim()
    })
    ElMessage.success('评价已提交')
    reviewForm.content = ''
    await load()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <el-skeleton v-if="loading" :rows="7" animated />

  <EmptyState v-else-if="!record" title="互助记录不存在" description="只有互助双方可以查看该记录。">
    <el-button type="primary" @click="router.push('/records')">返回互助记录</el-button>
  </EmptyState>

  <div v-else>
    <el-breadcrumb separator="/" style="margin-bottom: 14px">
      <el-breadcrumb-item :to="{ path: '/records' }">互助记录</el-breadcrumb-item>
      <el-breadcrumb-item>详情</el-breadcrumb-item>
    </el-breadcrumb>

    <div class="two-col">
      <div class="panel">
        <div class="record-head">
          <div>
            <h1 class="record-title">{{ record.requestTitle }}</h1>
            <div class="meta-row">
              <span>我作为{{ record.myRole === 'SEEKER' ? '求助方' : '帮助方' }}</span>
              <span>创建于 {{ formatDateTime(record.createdAt) }}</span>
            </div>
          </div>
          <el-tag :type="typeOf(RECORD_STATUSES, record.status)" size="large">
            {{ labelOf(RECORD_STATUSES, record.status) }}
          </el-tag>
        </div>

        <div class="people-grid">
          <div class="person-box">
            <el-avatar :size="44">{{ initials(record.seekerNickname) }}</el-avatar>
            <div>
              <div class="small muted">求助方</div>
              <strong>{{ record.seekerNickname }}</strong>
              <div class="small" :class="{ ok: record.seekerConfirmed }">
                {{ record.seekerConfirmed ? '已确认完成' : '待确认' }}
              </div>
            </div>
          </div>
          <div class="person-box">
            <el-avatar :size="44">{{ initials(record.helperNickname) }}</el-avatar>
            <div>
              <div class="small muted">帮助方</div>
              <strong>{{ record.helperNickname }}</strong>
              <div class="small" :class="{ ok: record.helperConfirmed }">
                {{ record.helperConfirmed ? '已确认完成' : '待确认' }}
              </div>
            </div>
          </div>
        </div>

        <el-alert
          v-if="record.status === 'COMPLETED'"
          type="success"
          :closable="false"
          :title="`互助已于 ${formatDateTime(record.finishedAt)} 完成`"
          style="margin-top: 16px"
        />
        <template v-else>
          <el-alert
            v-if="myConfirmed"
            type="info"
            :closable="false"
            title="你已确认完成，等待对方确认。"
            style="margin-top: 16px"
          />
          <el-button v-else type="primary" size="large" style="margin-top: 16px" @click="confirm">
            确认本次互助完成
          </el-button>
        </template>

        <div class="section-block">
          <h2>评价</h2>
          <div v-if="reviews.length" class="review-list">
            <div v-for="review in reviews" :key="review.id" class="review-line">
              <div class="review-head">
                <strong>{{ review.fromNickname }}</strong>
                <el-rate :model-value="review.rating" disabled size="small" />
                <span class="small muted">{{ formatDateTime(review.createdAt) }}</span>
              </div>
              <p>{{ review.content || '没有填写评价内容。' }}</p>
            </div>
          </div>
          <p v-else class="muted">双方还没有提交评价。</p>

          <div v-if="record.canReview" class="review-form">
            <h3>评价这次互助</h3>
            <el-form label-position="top">
              <el-form-item label="评分">
                <el-rate v-model="reviewForm.rating" />
              </el-form-item>
              <el-form-item label="评价内容">
                <el-input v-model="reviewForm.content" type="textarea" :rows="3" maxlength="500" show-word-limit />
              </el-form-item>
              <el-button type="primary" :loading="submitting" @click="submitReview">提交评价</el-button>
            </el-form>
          </div>
          <el-alert
            v-else-if="record.reviewed"
            type="success"
            :closable="false"
            title="你已提交评价。"
            style="margin-top: 12px"
          />
          <p v-else-if="record.status !== 'COMPLETED'" class="muted small">
            双方确认完成后即可评价。
          </p>
        </div>
      </div>

      <aside class="side">
        <div class="panel">
          <div class="small muted">相关链接</div>
          <div class="link-stack">
            <router-link :to="`/requests/${record.requestId}`">查看原需求</router-link>
            <router-link :to="`/profile/${record.seekerId}`">求助方主页</router-link>
            <router-link :to="`/profile/${record.helperId}`">帮助方主页</router-link>
          </div>
        </div>
        <div class="panel small muted">
          互助记录在邀约被接受时自动创建。确认完成、互评都由后端状态机校验，不能跳过流程。
        </div>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.record-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 14px;
}

.record-title {
  margin: 0 0 8px;
  font-size: 24px;
}

.people-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin-top: 18px;
}

.person-box {
  display: flex;
  gap: 10px;
  align-items: center;
  background: #fafaf7;
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 12px;
}

.ok {
  color: var(--brand);
  font-weight: 600;
}

.section-block {
  margin-top: 26px;
}

.section-block h2 {
  font-size: 16px;
  margin: 0 0 10px;
}

.review-list {
  display: grid;
  gap: 10px;
}

.review-line {
  border-bottom: 1px dashed var(--line);
  padding-bottom: 10px;
}

.review-line p {
  margin: 6px 0 0;
  line-height: 1.7;
}

.review-head {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.review-form {
  margin-top: 18px;
  background: var(--brand-soft);
  border-radius: 14px;
  padding: 16px;
}

.review-form h3 {
  margin: 0 0 10px;
  font-size: 15px;
}

.side {
  display: grid;
  gap: 14px;
}

.link-stack {
  display: grid;
  gap: 8px;
  margin-top: 10px;
}

@media (max-width: 760px) {
  .people-grid {
    grid-template-columns: 1fr;
  }
}
</style>
