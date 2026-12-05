<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { recordApi } from '../api'
import { RECORD_STATUSES, labelOf, typeOf } from '../utils/constants'
import { formatDateTime } from '../utils/format'
import EmptyState from '../components/EmptyState.vue'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const filters = reactive({ status: '', page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    const params = { page: filters.page, size: filters.size }
    if (filters.status) params.status = filters.status
    const data = await recordApi.list(params)
    list.value = data.list || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function myConfirmed(item) {
  if (item.myRole === 'SEEKER') return item.seekerConfirmed
  if (item.myRole === 'HELPER') return item.helperConfirmed
  return false
}

async function confirm(item) {
  await ElMessageBox.confirm('确认本次互助已经完成？双方都确认后记录才会完成。', '确认完成', {
    type: 'warning',
    confirmButtonText: '确认完成'
  })
  await recordApi.confirm(item.id)
  ElMessage.success('已确认')
  await load()
}

onMounted(load)
</script>

<template>
  <div>
    <h1 class="page-title">互助记录</h1>
    <p class="page-subtitle">互相确认完成后，才能进行双向评价。</p>

    <div class="filters">
      <el-select v-model="filters.status" placeholder="全部状态" clearable>
        <el-option v-for="item in RECORD_STATUSES" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" @click="filters.page = 1; load()">筛选</el-button>
      <el-button @click="filters.status = ''; filters.page = 1; load()">重置</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="4" animated />

    <div v-else-if="list.length" class="record-list">
      <article v-for="item in list" :key="item.id" class="panel record-card">
        <div class="record-head">
          <div>
            <router-link :to="`/records/${item.id}`" class="record-title">
              {{ item.requestTitle }}
            </router-link>
            <div class="small muted">
              我作为{{ item.myRole === 'SEEKER' ? '求助方' : '帮助方' }} ·
              创建于 {{ formatDateTime(item.createdAt) }}
            </div>
          </div>
          <el-tag :type="typeOf(RECORD_STATUSES, item.status)">
            {{ labelOf(RECORD_STATUSES, item.status) }}
          </el-tag>
        </div>

        <div class="people">
          <span>求助方：<strong>{{ item.seekerNickname }}</strong></span>
          <span>帮助方：<strong>{{ item.helperNickname }}</strong></span>
        </div>

        <div class="confirm-row">
          <span :class="{ done: item.seekerConfirmed }">求助方{{ item.seekerConfirmed ? '已确认' : '待确认' }}</span>
          <span :class="{ done: item.helperConfirmed }">帮助方{{ item.helperConfirmed ? '已确认' : '待确认' }}</span>
          <span v-if="item.finishedAt" class="small muted">完成于 {{ formatDateTime(item.finishedAt) }}</span>
        </div>

        <div class="record-actions">
          <el-button size="small" @click="router.push(`/records/${item.id}`)">查看详情</el-button>
          <el-button
            v-if="item.status !== 'COMPLETED' && !myConfirmed(item)"
            size="small"
            type="primary"
            @click="confirm(item)"
          >
            确认完成
          </el-button>
          <el-button
            v-if="item.canReview"
            size="small"
            type="success"
            plain
            @click="router.push(`/records/${item.id}`)"
          >
            去评价
          </el-button>
          <el-button v-if="item.reviewed" size="small" text disabled>已评价</el-button>
        </div>
      </article>
    </div>
    <EmptyState v-else title="还没有互助记录" description="接受一条邀约后，系统会自动生成互助记录。" />

    <div v-if="total > filters.size" class="pager">
      <el-pagination
        layout="prev, pager, next"
        :current-page="filters.page"
        :page-size="filters.size"
        :total="total"
        @current-change="(page) => { filters.page = page; load() }"
      />
    </div>
  </div>
</template>

<style scoped>
.record-list {
  display: grid;
  gap: 12px;
}

.record-card {
  display: grid;
  gap: 10px;
}

.record-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.record-title {
  font-size: 17px;
  font-weight: 650;
  color: var(--text);
}

.people {
  display: flex;
  gap: 18px;
  flex-wrap: wrap;
  color: var(--muted);
  font-size: 13px;
}

.confirm-row {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  font-size: 13px;
  color: var(--muted);
}

.confirm-row .done {
  color: var(--brand);
  font-weight: 600;
}

.record-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
</style>
