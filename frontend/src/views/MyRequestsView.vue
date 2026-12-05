<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { requestApi } from '../api'
import {
  REQUEST_TYPES,
  REQUEST_STATUSES,
  labelOf,
  typeOf
} from '../utils/constants'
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
    const data = await requestApi.mine(params)
    list.value = data.list || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  filters.page = 1
  load()
}

async function cancel(item) {
  await ElMessageBox.confirm(`确定取消「${item.title}」吗？`, '取消需求', {
    type: 'warning',
    confirmButtonText: '确定取消',
    cancelButtonText: '再想想'
  })
  await requestApi.cancel(item.id)
  ElMessage.success('需求已取消')
  await load()
}

function canCancel(item) {
  return ['PENDING_MATCH', 'INVITING'].includes(item.status)
}

onMounted(load)
</script>

<template>
  <div>
    <div class="list-head">
      <div>
        <h1 class="page-title">我的需求</h1>
        <p class="page-subtitle">管理你发布的求助和提供帮助需求。</p>
      </div>
      <el-button type="primary" @click="router.push('/requests/new')">发布需求</el-button>
    </div>

    <div class="filters">
      <el-select v-model="filters.status" placeholder="全部状态" clearable>
        <el-option v-for="item in REQUEST_STATUSES" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" @click="search">筛选</el-button>
      <el-button @click="filters.status = ''; search()">重置</el-button>
    </div>

    <div class="panel">
      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="标题" min-width="240">
          <template #default="{ row }">
            <router-link :to="`/requests/${row.id}`" class="table-title">{{ row.title }}</router-link>
            <div class="small muted">{{ row.categoryName }} · {{ row.regionName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }">{{ labelOf(REQUEST_TYPES, row.requestType) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="typeOf(REQUEST_STATUSES, row.status)">
              {{ labelOf(REQUEST_STATUSES, row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="viewCount" label="浏览" width="80" />
        <el-table-column label="创建时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button size="small" text @click="router.push(`/requests/${row.id}`)">查看</el-button>
            <el-button
              v-if="row.status === 'PENDING_MATCH'"
              size="small"
              text
              @click="router.push(`/requests/${row.id}/edit`)"
            >
              编辑
            </el-button>
            <el-button
              v-if="['PENDING_MATCH', 'INVITING'].includes(row.status)"
              size="small"
              text
              @click="router.push(`/match?requestId=${row.id}`)"
            >
              找邻居
            </el-button>
            <el-button v-if="canCancel(row)" size="small" text type="danger" @click="cancel(row)">
              取消
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <EmptyState v-if="!loading && !list.length" title="还没有发布需求" description="发布一个具体的小需求，让邻居来帮忙。" />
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
.list-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}

.table-title {
  font-weight: 600;
  color: var(--text);
}

.table-title:hover {
  color: var(--brand);
}
</style>
