<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '../api'
import {
  ANNOUNCEMENT_STATUSES,
  REQUEST_STATUSES,
  REQUEST_TYPES,
  REPORT_STATUSES,
  labelOf,
  typeOf
} from '../utils/constants'
import { formatDateTime, percent } from '../utils/format'
import EmptyState from '../components/EmptyState.vue'

const router = useRouter()
const activeTab = ref('stats')
const loading = ref(false)

const stats = ref(null)
const users = reactive({ list: [], total: 0, keyword: '', status: '', page: 1, size: 10 })
const requests = reactive({ list: [], total: 0, keyword: '', status: '', page: 1, size: 10 })
const reports = reactive({ list: [], total: 0, status: '', page: 1, size: 10 })
const categories = ref([])
const announcements = ref([])

const userStatusSaving = ref(false)
const requestSaving = ref(false)
const reportSaving = ref(false)
const categorySaving = ref(false)
const announcementSaving = ref(false)

const reportDialog = ref(false)
const reportForm = reactive({
  id: null,
  targetType: '',
  status: 'PROCESSED',
  handleResult: '',
  hideTarget: false,
  disableTarget: false
})

const categoryDialog = ref(false)
const categoryForm = reactive({
  id: null,
  code: '',
  name: '',
  description: '',
  status: 'ENABLED',
  sortOrder: 0
})

const announcementDialog = ref(false)
const announcementForm = reactive({
  id: null,
  title: '',
  content: '',
  status: 'DRAFT'
})

const statusBars = computed(() => {
  if (!stats.value) return []
  const counts = stats.value.requestStatusCounts || {}
  const max = Math.max(1, ...Object.values(counts))
  return REQUEST_STATUSES.map((item) => ({
    label: item.label,
    value: counts[item.value] || 0,
    max
  }))
})

const typeBars = computed(() => {
  if (!stats.value) return []
  const counts = stats.value.requestTypeCounts || {}
  const max = Math.max(1, ...Object.values(counts))
  return REQUEST_TYPES.map((item) => ({
    label: item.label,
    value: counts[item.value] || 0,
    max
  }))
})

async function loadStats() {
  loading.value = true
  try {
    stats.value = await adminApi.stats()
  } finally {
    loading.value = false
  }
}

async function loadUsers() {
  loading.value = true
  try {
    const params = { page: users.page, size: users.size }
    if (users.keyword.trim()) params.keyword = users.keyword.trim()
    if (users.status) params.status = users.status
    const data = await adminApi.users(params)
    users.list = data.list || []
    users.total = data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadRequests() {
  loading.value = true
  try {
    const params = { page: requests.page, size: requests.size }
    if (requests.keyword.trim()) params.keyword = requests.keyword.trim()
    if (requests.status) params.status = requests.status
    const data = await adminApi.requests(params)
    requests.list = data.list || []
    requests.total = data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadReports() {
  loading.value = true
  try {
    const params = { page: reports.page, size: reports.size }
    if (reports.status) params.status = reports.status
    const data = await adminApi.reports(params)
    reports.list = data.list || []
    reports.total = data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  loading.value = true
  try {
    categories.value = await adminApi.categories()
  } finally {
    loading.value = false
  }
}

async function loadAnnouncements() {
  loading.value = true
  try {
    announcements.value = await adminApi.announcements()
  } finally {
    loading.value = false
  }
}

function changeTab(name) {
  activeTab.value = name
  if (name === 'stats') loadStats()
  if (name === 'users') loadUsers()
  if (name === 'requests') loadRequests()
  if (name === 'reports') loadReports()
  if (name === 'categories') loadCategories()
  if (name === 'announcements') loadAnnouncements()
}

async function toggleUser(row) {
  const target = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  const action = target === 'DISABLED' ? '禁用' : '恢复'
  await ElMessageBox.confirm(`确定${action}用户「${row.nickname}」吗？`, '账号管理', { type: 'warning' })
  userStatusSaving.value = true
  try {
    await adminApi.updateUserStatus(row.id, target)
    ElMessage.success(`已${action}`)
    await loadUsers()
  } finally {
    userStatusSaving.value = false
  }
}

async function hideRequest(row) {
  await ElMessageBox.confirm(`确定隐藏需求「${row.title}」吗？`, '隐藏需求', { type: 'warning' })
  requestSaving.value = true
  try {
    await adminApi.hideRequest(row.id)
    ElMessage.success('已隐藏')
    await loadRequests()
  } finally {
    requestSaving.value = false
  }
}

async function restoreRequest(row) {
  requestSaving.value = true
  try {
    await adminApi.restoreRequest(row.id)
    ElMessage.success('已恢复')
    await loadRequests()
  } finally {
    requestSaving.value = false
  }
}

function openReport(row) {
  reportForm.id = row.id
  reportForm.targetType = row.targetType
  reportForm.status = 'PROCESSED'
  reportForm.handleResult = ''
  reportForm.hideTarget = false
  reportForm.disableTarget = false
  reportDialog.value = true
}

async function submitReport() {
  if (!reportForm.handleResult.trim()) {
    ElMessage.warning('请填写处理说明')
    return
  }
  reportSaving.value = true
  try {
    await adminApi.handleReport(reportForm.id, {
      status: reportForm.status,
      handleResult: reportForm.handleResult.trim(),
      hideTarget: reportForm.hideTarget,
      disableTarget: reportForm.disableTarget
    })
    ElMessage.success('举报已处理')
    reportDialog.value = false
    await loadReports()
    await loadStats()
  } finally {
    reportSaving.value = false
  }
}

function openCategory(row) {
  categoryForm.id = row?.id || null
  categoryForm.code = row?.code || ''
  categoryForm.name = row?.name || ''
  categoryForm.description = row?.description || ''
  categoryForm.status = row?.status || 'ENABLED'
  categoryForm.sortOrder = row?.sortOrder ?? 0
  categoryDialog.value = true
}

async function saveCategory() {
  if (!categoryForm.code.trim() || !categoryForm.name.trim()) {
    ElMessage.warning('编码和名称不能为空')
    return
  }
  categorySaving.value = true
  try {
    const payload = {
      code: categoryForm.code.trim().toUpperCase(),
      name: categoryForm.name.trim(),
      description: categoryForm.description.trim(),
      status: categoryForm.status,
      sortOrder: categoryForm.sortOrder
    }
    if (categoryForm.id) {
      await adminApi.updateCategory(categoryForm.id, payload)
    } else {
      await adminApi.createCategory(payload)
    }
    ElMessage.success('技能分类已保存')
    categoryDialog.value = false
    await loadCategories()
  } finally {
    categorySaving.value = false
  }
}

function openAnnouncement(row) {
  announcementForm.id = row?.id || null
  announcementForm.title = row?.title || ''
  announcementForm.content = row?.content || ''
  announcementForm.status = row?.status || 'DRAFT'
  announcementDialog.value = true
}

async function saveAnnouncement() {
  if (!announcementForm.title.trim() || !announcementForm.content.trim()) {
    ElMessage.warning('标题和内容不能为空')
    return
  }
  announcementSaving.value = true
  try {
    const payload = {
      title: announcementForm.title.trim(),
      content: announcementForm.content.trim(),
      status: announcementForm.status
    }
    if (announcementForm.id) {
      await adminApi.updateAnnouncement(announcementForm.id, payload)
    } else {
      await adminApi.createAnnouncement(payload)
    }
    ElMessage.success('公告已保存')
    announcementDialog.value = false
    await loadAnnouncements()
  } finally {
    announcementSaving.value = false
  }
}

async function changeAnnouncementStatus(row) {
  const status = row.status === 'PUBLISHED' ? 'OFFLINE' : 'PUBLISHED'
  await adminApi.updateAnnouncementStatus(row.id, status)
  ElMessage.success(status === 'PUBLISHED' ? '已发布' : '已下线')
  await loadAnnouncements()
}

onMounted(loadStats)
</script>

<template>
  <div>
    <h1 class="page-title">管理员控制台</h1>
    <p class="page-subtitle">用户、需求、举报、技能分类、公告和平台统计。所有操作都会再次经过后端管理员权限校验。</p>

    <el-tabs v-model="activeTab" @tab-change="changeTab">
      <el-tab-pane label="数据统计" name="stats">
        <el-skeleton v-if="loading" :rows="6" animated />
        <template v-else-if="stats">
          <div class="stat-grid">
            <div class="stat-card">
              <div class="value">{{ stats.userCount }}</div>
              <div class="label">注册用户</div>
            </div>
            <div class="stat-card">
              <div class="value">{{ stats.activeUserCount }}</div>
              <div class="label">正常账号</div>
            </div>
            <div class="stat-card">
              <div class="value">{{ stats.requestCount }}</div>
              <div class="label">需求总数</div>
            </div>
            <div class="stat-card">
              <div class="value">{{ stats.completedRequestCount }}</div>
              <div class="label">已完成需求</div>
            </div>
            <div class="stat-card">
              <div class="value">{{ stats.recordCount }}</div>
              <div class="label">互助记录</div>
            </div>
            <div class="stat-card">
              <div class="value">{{ stats.reviewCount }}</div>
              <div class="label">评价数</div>
            </div>
            <div class="stat-card">
              <div class="value">{{ stats.pendingReportCount }}</div>
              <div class="label">待处理举报</div>
            </div>
            <div class="stat-card">
              <div class="value">{{ stats.averageRating }}</div>
              <div class="label">平均评分</div>
            </div>
          </div>

          <div class="chart-grid">
            <div class="panel">
              <h2 class="chart-title">需求状态分布</h2>
              <div class="bar-list">
                <div v-for="bar in statusBars" :key="bar.label" class="bar-item">
                  <span>{{ bar.label }}</span>
                  <div class="bar-track">
                    <div class="bar-fill" :style="{ width: percent(bar.value, bar.max) + '%' }" />
                  </div>
                  <span>{{ bar.value }}</span>
                </div>
              </div>
            </div>
            <div class="panel">
              <h2 class="chart-title">需求类型分布</h2>
              <div class="bar-list">
                <div v-for="bar in typeBars" :key="bar.label" class="bar-item">
                  <span>{{ bar.label }}</span>
                  <div class="bar-track">
                    <div class="bar-fill" :style="{ width: percent(bar.value, bar.max) + '%' }" />
                  </div>
                  <span>{{ bar.value }}</span>
                </div>
              </div>
            </div>
          </div>
          <p class="small muted">统计接口使用 Redis 缓存 1 分钟，写操作后会自然过期。</p>
        </template>
      </el-tab-pane>

      <el-tab-pane label="用户管理" name="users">
        <div class="filters">
          <el-input v-model="users.keyword" placeholder="用户名/昵称/邮箱/手机" clearable @keyup.enter="users.page = 1; loadUsers()" />
          <el-select v-model="users.status" placeholder="全部状态" clearable>
            <el-option label="正常" value="ACTIVE" />
            <el-option label="已禁用" value="DISABLED" />
          </el-select>
          <el-button type="primary" @click="users.page = 1; loadUsers()">查询</el-button>
        </div>
        <div class="panel">
          <el-table v-loading="loading" :data="users.list" style="width: 100%">
            <el-table-column prop="id" label="ID" width="60" />
            <el-table-column label="用户" min-width="180">
              <template #default="{ row }">
                <strong>{{ row.nickname }}</strong>
                <div class="small muted">@{{ row.username }}</div>
              </template>
            </el-table-column>
            <el-table-column prop="email" label="邮箱" min-width="170" />
            <el-table-column prop="regionName" label="社区" width="120" />
            <el-table-column label="角色" width="120">
              <template #default="{ row }">
                <el-tag v-for="role in row.roles" :key="role" size="small" style="margin-right: 4px">
                  {{ role }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'danger'" size="small">
                  {{ row.status === 'ACTIVE' ? '正常' : '已禁用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="130" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="!row.roles?.includes('ADMIN')"
                  size="small"
                  text
                  :type="row.status === 'ACTIVE' ? 'danger' : 'success'"
                  :loading="userStatusSaving"
                  @click="toggleUser(row)"
                >
                  {{ row.status === 'ACTIVE' ? '禁用' : '恢复' }}
                </el-button>
                <span v-else class="small muted">管理员</span>
              </template>
            </el-table-column>
          </el-table>
          <div v-if="users.total > users.size" class="pager">
            <el-pagination
              layout="prev, pager, next"
              :current-page="users.page"
              :page-size="users.size"
              :total="users.total"
              @current-change="(page) => { users.page = page; loadUsers() }"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="需求管理" name="requests">
        <div class="filters">
          <el-input v-model="requests.keyword" placeholder="搜索标题/描述" clearable @keyup.enter="requests.page = 1; loadRequests()" />
          <el-select v-model="requests.status" placeholder="全部状态" clearable>
            <el-option v-for="item in REQUEST_STATUSES" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-button type="primary" @click="requests.page = 1; loadRequests()">查询</el-button>
        </div>
        <div class="panel">
          <el-table v-loading="loading" :data="requests.list" style="width: 100%">
            <el-table-column label="需求" min-width="230">
              <template #default="{ row }">
                <router-link :to="`/requests/${row.id}`" class="table-link">{{ row.title }}</router-link>
                <div class="small muted">{{ row.categoryName }} · {{ row.regionName }}</div>
              </template>
            </el-table-column>
            <el-table-column label="类型" width="110">
              <template #default="{ row }">{{ labelOf(REQUEST_TYPES, row.requestType) }}</template>
            </el-table-column>
            <el-table-column prop="ownerNickname" label="发布者" width="110" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="typeOf(REQUEST_STATUSES, row.status)" size="small">
                  {{ labelOf(REQUEST_STATUSES, row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="创建时间" width="150">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="130" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.status === 'HIDDEN'"
                  size="small"
                  text
                  type="success"
                  :loading="requestSaving"
                  @click="restoreRequest(row)"
                >
                  恢复
                </el-button>
                <el-button
                  v-else-if="['PENDING_MATCH', 'INVITING'].includes(row.status)"
                  size="small"
                  text
                  type="danger"
                  :loading="requestSaving"
                  @click="hideRequest(row)"
                >
                  隐藏
                </el-button>
                <span v-else class="small muted">不可隐藏</span>
              </template>
            </el-table-column>
          </el-table>
          <div v-if="requests.total > requests.size" class="pager">
            <el-pagination
              layout="prev, pager, next"
              :current-page="requests.page"
              :page-size="requests.size"
              :total="requests.total"
              @current-change="(page) => { requests.page = page; loadRequests() }"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="举报处理" name="reports">
        <div class="filters">
          <el-select v-model="reports.status" placeholder="全部状态" clearable>
            <el-option v-for="item in REPORT_STATUSES" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-button type="primary" @click="reports.page = 1; loadReports()">查询</el-button>
        </div>
        <div class="panel">
          <el-table v-loading="loading" :data="reports.list" style="width: 100%">
            <el-table-column prop="reporterNickname" label="举报人" width="110" />
            <el-table-column label="对象" min-width="190">
              <template #default="{ row }">
                <div>{{ row.targetType === 'REQUEST' ? '需求' : '用户' }}：{{ row.targetTitle || row.targetId }}</div>
                <router-link
                  v-if="row.targetType === 'REQUEST'"
                  :to="`/requests/${row.targetId}`"
                  class="small"
                >
                  查看需求
                </router-link>
                <router-link v-else :to="`/profile/${row.targetId}`" class="small">查看用户</router-link>
              </template>
            </el-table-column>
            <el-table-column prop="reason" label="原因" width="140" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="typeOf(REPORT_STATUSES, row.status)" size="small">
                  {{ labelOf(REPORT_STATUSES, row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="处理说明" min-width="180">
              <template #default="{ row }">{{ row.handleResult || '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="110" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.status === 'PENDING'" size="small" type="primary" @click="openReport(row)">
                  处理
                </el-button>
                <span v-else class="small muted">已处理</span>
              </template>
            </el-table-column>
          </el-table>
          <EmptyState v-if="!loading && !reports.list.length" title="没有举报记录" description="当前筛选条件下没有举报。" />
          <div v-if="reports.total > reports.size" class="pager">
            <el-pagination
              layout="prev, pager, next"
              :current-page="reports.page"
              :page-size="reports.size"
              :total="reports.total"
              @current-change="(page) => { reports.page = page; loadReports() }"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="技能分类" name="categories">
        <div class="tab-actions">
          <el-button type="primary" @click="openCategory(null)">新增分类</el-button>
        </div>
        <div class="panel">
          <el-table v-loading="loading" :data="categories" style="width: 100%">
            <el-table-column prop="code" label="编码" width="150" />
            <el-table-column prop="name" label="名称" width="150" />
            <el-table-column prop="description" label="描述" min-width="220" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'" size="small">
                  {{ row.status === 'ENABLED' ? '启用' : '禁用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="sortOrder" label="排序" width="80" />
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button size="small" text @click="openCategory(row)">编辑</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="公告管理" name="announcements">
        <div class="tab-actions">
          <el-button type="primary" @click="openAnnouncement(null)">新建公告</el-button>
        </div>
        <div class="panel">
          <el-table v-loading="loading" :data="announcements" style="width: 100%">
            <el-table-column prop="title" label="标题" min-width="200" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="typeOf(ANNOUNCEMENT_STATUSES, row.status)" size="small">
                  {{ labelOf(ANNOUNCEMENT_STATUSES, row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="发布时间" width="160">
              <template #default="{ row }">{{ formatDateTime(row.publishedAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="190" fixed="right">
              <template #default="{ row }">
                <el-button size="small" text @click="openAnnouncement(row)">编辑</el-button>
                <el-button
                  size="small"
                  text
                  :type="row.status === 'PUBLISHED' ? 'danger' : 'success'"
                  @click="changeAnnouncementStatus(row)"
                >
                  {{ row.status === 'PUBLISHED' ? '下线' : '发布' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="reportDialog" title="处理举报" width="min(520px, 92vw)">
      <el-form label-position="top">
        <el-form-item label="处理结果">
          <el-radio-group v-model="reportForm.status">
            <el-radio value="PROCESSED">确认处理</el-radio>
            <el-radio value="REJECTED">驳回举报</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="处理说明">
          <el-input v-model="reportForm.handleResult" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item v-if="reportForm.status === 'PROCESSED'">
          <el-checkbox v-if="reportForm.targetType === 'REQUEST'" v-model="reportForm.hideTarget">
            同时隐藏被举报需求
          </el-checkbox>
          <el-checkbox v-if="reportForm.targetType === 'USER'" v-model="reportForm.disableTarget">
            同时禁用被举报用户
          </el-checkbox>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportDialog = false">取消</el-button>
        <el-button type="primary" :loading="reportSaving" @click="submitReport">提交处理</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="categoryDialog" :title="categoryForm.id ? '编辑技能分类' : '新增技能分类'" width="min(520px, 92vw)">
      <el-form label-position="top">
        <el-form-item label="分类编码">
          <el-input v-model="categoryForm.code" :disabled="Boolean(categoryForm.id)" placeholder="例如：LANGUAGE" />
        </el-form-item>
        <el-form-item label="分类名称">
          <el-input v-model="categoryForm.name" maxlength="32" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="categoryForm.description" type="textarea" :rows="2" maxlength="255" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="categoryForm.status" style="width: 100%">
            <el-option label="启用" value="ENABLED" />
            <el-option label="禁用" value="DISABLED" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序值">
          <el-input-number v-model="categoryForm.sortOrder" :min="0" :max="999" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryDialog = false">取消</el-button>
        <el-button type="primary" :loading="categorySaving" @click="saveCategory">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="announcementDialog" :title="announcementForm.id ? '编辑公告' : '新建公告'" width="min(560px, 92vw)">
      <el-form label-position="top">
        <el-form-item label="标题">
          <el-input v-model="announcementForm.title" maxlength="100" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="announcementForm.content" type="textarea" :rows="6" maxlength="5000" show-word-limit />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="announcementForm.status" style="width: 100%">
            <el-option v-for="item in ANNOUNCEMENT_STATUSES" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="announcementDialog = false">取消</el-button>
        <el-button type="primary" :loading="announcementSaving" @click="saveAnnouncement">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  margin-top: 16px;
}

.chart-grid .panel {
  margin-top: 0;
}

.chart-title {
  font-size: 16px;
  margin: 0 0 14px;
}

.tab-actions {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}

.table-link {
  font-weight: 600;
  color: var(--text);
}

.table-link:hover {
  color: var(--brand);
}

@media (max-width: 900px) {
  .chart-grid {
    grid-template-columns: 1fr;
  }
}
</style>
