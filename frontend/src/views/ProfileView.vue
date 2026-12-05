<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { regionApi, skillApi, userApi } from '../api'
import { useAuthStore } from '../stores/auth'
import {
  REQUEST_TYPES,
  SERVICE_MODES,
  SKILL_LEVELS,
  WEEKDAYS,
  labelOf,
  weekdayLabel
} from '../utils/constants'
import { formatDate, formatDateTime, formatTime, initials } from '../utils/format'
import EmptyState from '../components/EmptyState.vue'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const loading = ref(true)
const saving = ref(false)
const activeTab = ref('profile')
const profile = ref(null)
const reviews = ref([])
const categories = ref([])
const regions = ref([])
const skillRows = ref([])
const slotRows = ref([])
const editForm = reactive({
  nickname: '',
  email: '',
  phone: '',
  bio: '',
  avatarUrl: '',
  regionId: null,
  serviceModePref: 'BOTH'
})

const isSelf = computed(() => {
  const id = route.params.id
  if (!id) return true
  return auth.isLoggedIn && Number(id) === auth.userId
})

const title = computed(() => (isSelf.value ? '我的主页' : `${profile.value?.nickname || '邻居'}的主页`))

function fillEditForm(data) {
  editForm.nickname = data.nickname || ''
  editForm.email = data.email || ''
  editForm.phone = data.phone || ''
  editForm.bio = data.bio || ''
  editForm.avatarUrl = data.avatarUrl || ''
  editForm.regionId = data.regionId || null
  editForm.serviceModePref = data.serviceModePref || 'BOTH'
}

async function load() {
  loading.value = true
  try {
    if (isSelf.value) {
      if (!auth.isLoggedIn) {
        profile.value = null
        return
      }
      const data = await userApi.myProfile()
      profile.value = data
      fillEditForm(data)
      skillRows.value = (data.skills || []).map((item) => ({
        categoryId: item.categoryId,
        tag: item.tag,
        skillLevel: item.skillLevel || 'INTERMEDIATE'
      }))
      slotRows.value = (data.availableSlots || []).map((item) => ({
        weekday: item.weekday,
        timeRange: [item.startTime, item.endTime]
      }))
      const reviewData = await userApi.reviews(auth.userId, { page: 1, size: 20 })
      reviews.value = reviewData.list || []
    } else {
      const id = Number(route.params.id)
      profile.value = await userApi.publicProfile(id)
      const reviewData = await userApi.reviews(id, { page: 1, size: 20 })
      reviews.value = reviewData.list || []
    }
  } finally {
    loading.value = false
  }
}

async function saveProfile() {
  if (!editForm.nickname.trim()) {
    ElMessage.warning('昵称不能为空')
    return
  }
  saving.value = true
  try {
    await userApi.updateProfile({
      nickname: editForm.nickname.trim(),
      email: editForm.email.trim() || null,
      phone: editForm.phone.trim() || null,
      bio: editForm.bio.trim(),
      avatarUrl: editForm.avatarUrl.trim(),
      regionId: editForm.regionId,
      serviceModePref: editForm.serviceModePref
    })
    await auth.refreshProfile()
    ElMessage.success('资料已更新')
    await load()
  } finally {
    saving.value = false
  }
}

function addSkillRow() {
  if (skillRows.value.length >= 20) {
    ElMessage.warning('最多20个技能标签')
    return
  }
  skillRows.value.push({ categoryId: null, tag: '', skillLevel: 'INTERMEDIATE' })
}

async function saveSkills() {
  const payload = skillRows.value.filter((row) => row.categoryId && row.tag.trim())
  saving.value = true
  try {
    await userApi.saveSkills(
      payload.map((row) => ({
        categoryId: row.categoryId,
        tag: row.tag.trim(),
        skillLevel: row.skillLevel
      }))
    )
    ElMessage.success('技能标签已保存')
    await load()
  } finally {
    saving.value = false
  }
}

function addSlotRow() {
  if (slotRows.value.length >= 20) {
    ElMessage.warning('最多20个时间段')
    return
  }
  slotRows.value.push({ weekday: 1, timeRange: null })
}

async function saveSlots() {
  const rows = slotRows.value.filter(
    (row) => row.weekday && row.timeRange && row.timeRange.length === 2
  )
  const invalid = rows.some((row) => row.timeRange[0] >= row.timeRange[1])
  if (invalid) {
    ElMessage.warning('开始时间必须早于结束时间')
    return
  }
  saving.value = true
  try {
    await userApi.saveSlots(
      rows.map((row) => ({
        weekday: row.weekday,
        startTime: row.timeRange[0],
        endTime: row.timeRange[1]
      }))
    )
    ElMessage.success('可用时间已保存')
    await load()
  } finally {
    saving.value = false
  }
}

function goLogin() {
  router.push(`/login?redirect=${encodeURIComponent(route.fullPath)}`)
}

watch(() => route.params.id, load)
onMounted(async () => {
  const [categoryData, regionData] = await Promise.all([skillApi.categories(), regionApi.list()])
  categories.value = categoryData || []
  regions.value = regionData || []
  await load()
})
</script>

<template>
  <el-skeleton v-if="loading" :rows="8" animated />

  <EmptyState v-else-if="!profile" title="登录后查看个人主页" description="登录后可以维护技能、可用时间和互助记录。">
    <el-button type="primary" @click="goLogin">去登录</el-button>
  </EmptyState>

  <div v-else>
    <div class="profile-head panel">
      <el-avatar :size="76" :src="profile.avatarUrl || ''">
        {{ initials(profile.nickname) }}
      </el-avatar>
      <div class="profile-main">
        <div class="profile-name-row">
          <h1>{{ profile.nickname }}</h1>
          <el-tag v-if="isSelf && profile.roles?.includes('ADMIN')" type="danger" size="small">管理员</el-tag>
        </div>
        <div class="meta-row">
          <span>{{ profile.regionName || '未填写社区' }}</span>
          <span>{{ labelOf(SERVICE_MODES, profile.serviceModePref) }}优先</span>
          <span>{{ isSelf ? profile.username : '社区邻居' }}</span>
          <span>加入于 {{ formatDate(profile.createdAt) }}</span>
        </div>
        <p v-if="profile.bio" class="bio">{{ profile.bio }}</p>
      </div>
      <div class="profile-side">
        <div class="review-summary">
          <div class="score">{{ reviews.length ? (reviews.reduce((sum, item) => sum + item.rating, 0) / reviews.length).toFixed(1) : '暂无' }}</div>
          <div class="small muted">收到的评价</div>
          <el-rate :model-value="reviews.length ? reviews.reduce((sum, item) => sum + item.rating, 0) / reviews.length : 0" disabled />
        </div>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="profile-tabs">
      <el-tab-pane label="资料" name="profile">
        <div class="panel">
          <template v-if="isSelf">
            <el-form label-position="top">
              <div class="form-grid">
                <el-form-item label="昵称">
                  <el-input v-model="editForm.nickname" maxlength="32" />
                </el-form-item>
                <el-form-item label="邮箱">
                  <el-input v-model="editForm.email" />
                </el-form-item>
                <el-form-item label="手机号（仅自己可见）">
                  <el-input v-model="editForm.phone" />
                </el-form-item>
                <el-form-item label="社区/区域">
                  <el-select v-model="editForm.regionId" clearable style="width: 100%">
                    <el-option v-for="item in regions" :key="item.id" :label="item.name" :value="item.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="服务方式偏好">
                  <el-select v-model="editForm.serviceModePref" style="width: 100%">
                    <el-option v-for="item in SERVICE_MODES" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </el-form-item>
                <el-form-item label="头像地址">
                  <el-input v-model="editForm.avatarUrl" placeholder="https://..." />
                </el-form-item>
              </div>
              <el-form-item label="个人简介">
                <el-input v-model="editForm.bio" type="textarea" :rows="4" maxlength="500" show-word-limit />
              </el-form-item>
              <el-button type="primary" :loading="saving" @click="saveProfile">保存资料</el-button>
            </el-form>
          </template>
          <template v-else>
            <h2 class="block-title">关于 {{ profile.nickname }}</h2>
            <p class="pre-wrap">{{ profile.bio || '这位邻居还没有填写简介。' }}</p>
            <h2 class="block-title">技能</h2>
            <div class="tag-row">
              <el-tag v-for="skill in profile.skills" :key="skill.id" effect="plain">
                {{ skill.categoryName }} · {{ skill.tag }}
              </el-tag>
              <span v-if="!profile.skills?.length" class="muted">暂无技能标签</span>
            </div>
          </template>
        </div>
      </el-tab-pane>

      <el-tab-pane v-if="isSelf" label="技能标签" name="skills">
        <div class="panel">
          <p class="muted small">技能标签会参与匹配评分，建议填写真实、具体的标签。</p>
          <div v-for="(row, index) in skillRows" :key="index" class="edit-row">
            <el-select v-model="row.categoryId" placeholder="分类" filterable style="width: 180px">
              <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
            <el-input v-model="row.tag" placeholder="标签，例如：英语口语" style="width: 220px" maxlength="32" />
            <el-select v-model="row.skillLevel" style="width: 130px">
              <el-option v-for="item in SKILL_LEVELS" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-button text type="danger" @click="skillRows.splice(index, 1)">删除</el-button>
          </div>
          <div class="form-actions">
            <el-button @click="addSkillRow">添加技能</el-button>
            <el-button type="primary" :loading="saving" @click="saveSkills">保存技能</el-button>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane v-if="isSelf" label="可用时间" name="slots">
        <div class="panel">
          <p class="muted small">结构化可用时间会用于匹配时间重合度计算。</p>
          <div v-for="(row, index) in slotRows" :key="index" class="edit-row">
            <el-select v-model="row.weekday" style="width: 130px">
              <el-option v-for="item in WEEKDAYS" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-time-picker
              v-model="row.timeRange"
              is-range
              format="HH:mm"
              value-format="HH:mm"
              start-placeholder="开始"
              end-placeholder="结束"
              style="width: 260px"
            />
            <el-button text type="danger" @click="slotRows.splice(index, 1)">删除</el-button>
          </div>
          <div class="form-actions">
            <el-button @click="addSlotRow">添加时间段</el-button>
            <el-button type="primary" :loading="saving" @click="saveSlots">保存时间</el-button>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="收到的评价" name="reviews">
        <div v-if="reviews.length" class="review-list">
          <article v-for="review in reviews" :key="review.id" class="panel review-item">
            <div class="review-head">
              <strong>{{ review.fromNickname }}</strong>
              <el-rate :model-value="review.rating" disabled size="small" />
              <span class="small muted">{{ formatDateTime(review.createdAt) }}</span>
            </div>
            <p>{{ review.content || '对方没有填写评价内容。' }}</p>
            <div class="small muted">互助：{{ review.requestTitle }}</div>
          </article>
        </div>
        <EmptyState v-else title="还没有收到评价" description="完成一次互助后，双方可以互相评价。" />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<style scoped>
.profile-head {
  display: flex;
  gap: 18px;
  align-items: flex-start;
}

.profile-main {
  flex: 1;
  min-width: 0;
}

.profile-name-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.profile-name-row h1 {
  margin: 0 0 6px;
  font-size: 26px;
}

.bio {
  margin: 10px 0 0;
  color: var(--muted);
  line-height: 1.7;
}

.profile-side {
  text-align: center;
  min-width: 100px;
}

.score {
  font-size: 26px;
  font-weight: 700;
  color: var(--brand);
  line-height: 1.2;
}

.profile-tabs {
  margin-top: 18px;
}

.block-title {
  font-size: 16px;
  margin: 0 0 8px;
}

.block-title:not(:first-child) {
  margin-top: 24px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.edit-row {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 10px;
  flex-wrap: wrap;
}

.review-list {
  display: grid;
  gap: 12px;
}

.review-item p {
  margin: 8px 0;
  line-height: 1.7;
  color: #3c4a45;
}

.review-head {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

@media (max-width: 760px) {
  .profile-head {
    flex-wrap: wrap;
  }
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
