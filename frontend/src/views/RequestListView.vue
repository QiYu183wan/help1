<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { regionApi, requestApi, skillApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { REQUEST_TYPES, SERVICE_MODES } from '../utils/constants'
import RequestCard from '../components/RequestCard.vue'
import EmptyState from '../components/EmptyState.vue'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const loading = ref(false)
const categories = ref([])
const regions = ref([])
const list = ref([])
const total = ref(0)

const filters = reactive({
  keyword: '',
  requestType: '',
  categoryId: null,
  regionId: null,
  serviceMode: '',
  sort: 'latest',
  page: 1,
  size: 12
})

async function load() {
  loading.value = true
  try {
    const params = {
      page: filters.page,
      size: filters.size,
      sort: filters.sort
    }
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
    if (filters.requestType) params.requestType = filters.requestType
    if (filters.categoryId) params.categoryId = filters.categoryId
    if (filters.regionId) params.regionId = filters.regionId
    if (filters.serviceMode) params.serviceMode = filters.serviceMode
    const data = await requestApi.list(params)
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

function reset() {
  filters.keyword = ''
  filters.requestType = ''
  filters.categoryId = null
  filters.regionId = null
  filters.serviceMode = ''
  filters.sort = 'latest'
  filters.page = 1
  load()
}

function changePage(page) {
  filters.page = page
  load()
}

onMounted(async () => {
  if (typeof route.query.sort === 'string') filters.sort = route.query.sort
  const [categoryData, regionData] = await Promise.all([skillApi.categories(), regionApi.list()])
  categories.value = categoryData || []
  regions.value = regionData || []
  await load()
})
</script>

<template>
  <div>
    <div class="list-head">
      <div>
        <h1 class="page-title">需求广场</h1>
        <p class="page-subtitle">按关键词、类型、技能、区域和服务方式筛选，找到刚好适合你的互助。</p>
      </div>
      <el-button v-if="auth.isLoggedIn" type="primary" @click="router.push('/requests/new')">
        发布需求
      </el-button>
    </div>

    <div class="filters">
      <el-input
        v-model="filters.keyword"
        placeholder="搜索标题或描述"
        clearable
        @keyup.enter="search"
      />
      <el-select v-model="filters.requestType" placeholder="需求类型" clearable>
        <el-option v-for="item in REQUEST_TYPES" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filters.categoryId" placeholder="技能分类" clearable filterable>
        <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="filters.regionId" placeholder="社区/区域" clearable filterable>
        <el-option v-for="item in regions" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="filters.serviceMode" placeholder="服务方式" clearable>
        <el-option v-for="item in SERVICE_MODES" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filters.sort" placeholder="排序">
        <el-option label="最新发布" value="latest" />
        <el-option label="浏览最多" value="hot" />
      </el-select>
      <el-button type="primary" @click="search">筛选</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div v-if="!loading" class="result-count muted small">共 {{ total }} 条需求</div>

    <el-skeleton v-if="loading" :rows="6" animated style="margin-top: 16px" />
    <div v-else-if="list.length" class="card-grid">
      <RequestCard v-for="item in list" :key="item.id" :request="item" />
    </div>
    <EmptyState v-else title="没有找到匹配的需求" description="调整筛选条件，或发布一个新的需求。" />

    <div v-if="total > filters.size" class="pager">
      <el-pagination
        layout="prev, pager, next"
        :current-page="filters.page"
        :page-size="filters.size"
        :total="total"
        @current-change="changePage"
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

.result-count {
  margin: 10px 2px 0;
}
</style>
