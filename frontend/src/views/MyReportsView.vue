<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { reportApi } from '../api'
import { REPORT_STATUSES, labelOf, typeOf } from '../utils/constants'
import { formatDateTime } from '../utils/format'
import EmptyState from '../components/EmptyState.vue'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const filters = reactive({ page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    const data = await reportApi.mine({ page: filters.page, size: filters.size })
    list.value = data.list || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function openTarget(item) {
  if (item.targetType === 'REQUEST') {
    router.push(`/requests/${item.targetId}`)
  } else {
    router.push(`/profile/${item.targetId}`)
  }
}

onMounted(load)
</script>

<template>
  <div>
    <h1 class="page-title">我的举报</h1>
    <p class="page-subtitle">查看你提交的举报和处理进度。</p>

    <div class="panel">
      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="举报对象" min-width="220">
          <template #default="{ row }">
            <div>{{ row.targetType === 'REQUEST' ? '需求' : '用户' }}：{{ row.targetTitle || row.targetId }}</div>
            <button class="link-btn" type="button" @click="openTarget(row)">查看对象</button>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="原因" width="160" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="typeOf(REPORT_STATUSES, row.status)">
              {{ labelOf(REPORT_STATUSES, row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="处理说明" min-width="220">
          <template #default="{ row }">{{ row.handleResult || '等待管理员处理' }}</template>
        </el-table-column>
        <el-table-column label="提交时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
      </el-table>
      <EmptyState v-if="!loading && !list.length" title="还没有提交举报" description="遇到不当需求或用户时，可以在详情页提交举报。" />
    </div>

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
.link-btn {
  border: none;
  background: transparent;
  padding: 0;
  color: var(--brand);
  cursor: pointer;
  font-size: 12px;
}
</style>
