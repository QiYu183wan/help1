<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { regionApi, requestApi, skillApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { REQUEST_TYPES, SERVICE_MODES, WEEKDAYS, labelOf } from '../utils/constants'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const formRef = ref()
const loading = ref(false)
const initLoading = ref(true)
const categories = ref([])
const regions = ref([])
const isEdit = ref(Boolean(route.params.id))

const form = reactive({
  title: '',
  description: '',
  requestType: 'SEEK_HELP',
  categoryId: null,
  tags: [],
  durationMinutes: 30,
  serviceMode: 'BOTH',
  regionId: null,
  availableTimeDesc: '',
  availableWeekday: null,
  timeRange: null
})

const rules = {
  title: [
    { required: true, message: '请输入标题', trigger: 'blur' },
    { min: 5, max: 100, message: '标题长度为5-100个字符', trigger: 'blur' }
  ],
  description: [
    { required: true, message: '请输入需求描述', trigger: 'blur' },
    { min: 10, max: 2000, message: '描述长度为10-2000个字符', trigger: 'blur' }
  ],
  requestType: [{ required: true, message: '请选择需求类型', trigger: 'change' }],
  categoryId: [{ required: true, message: '请选择技能分类', trigger: 'change' }],
  durationMinutes: [{ required: true, message: '请填写预计时长', trigger: 'change' }],
  serviceMode: [{ required: true, message: '请选择服务方式', trigger: 'change' }],
  regionId: [{ required: true, message: '请选择社区/区域', trigger: 'change' }]
}

function buildPayload() {
  return {
    title: form.title.trim(),
    description: form.description.trim(),
    requestType: form.requestType,
    categoryId: form.categoryId,
    tags: form.tags.map((tag) => tag.trim()).filter(Boolean).slice(0, 5),
    durationMinutes: form.durationMinutes,
    serviceMode: form.serviceMode,
    regionId: form.regionId,
    availableTimeDesc: form.availableTimeDesc.trim() || null,
    availableWeekday: form.availableWeekday || null,
    availableStartTime: form.availableWeekday && form.timeRange ? form.timeRange[0] : null,
    availableEndTime: form.availableWeekday && form.timeRange ? form.timeRange[1] : null
  }
}

async function submit() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    if (form.availableWeekday && (!form.timeRange || form.timeRange.length !== 2)) {
      ElMessage.warning('选择星期后，请填写可用时间段')
      return
    }
    if (form.timeRange && form.timeRange[0] >= form.timeRange[1]) {
      ElMessage.warning('开始时间必须早于结束时间')
      return
    }
    loading.value = true
    try {
      const payload = buildPayload()
      const data = isEdit.value
        ? await requestApi.update(route.params.id, payload)
        : await requestApi.create(payload)
      ElMessage.success(isEdit.value ? '需求已更新' : '需求已发布')
      router.push(`/requests/${data.id}`)
    } finally {
      loading.value = false
    }
  })
}

async function loadEdit() {
  const detail = await requestApi.detail(route.params.id)
  if (detail.ownerId !== auth.userId) {
    ElMessage.error('只能编辑自己发布的需求')
    router.replace(`/requests/${route.params.id}`)
    return
  }
  if (detail.status !== 'PENDING_MATCH') {
    ElMessage.warning('只有待匹配状态的需求可以编辑')
    router.replace(`/requests/${route.params.id}`)
    return
  }
  form.title = detail.title
  form.description = detail.description
  form.requestType = detail.requestType
  form.categoryId = detail.categoryId
  form.tags = detail.tags || []
  form.durationMinutes = detail.durationMinutes
  form.serviceMode = detail.serviceMode
  form.regionId = detail.regionId
  form.availableTimeDesc = detail.availableTimeDesc || ''
  form.availableWeekday = detail.availableWeekday || null
  form.timeRange =
    detail.availableStartTime && detail.availableEndTime
      ? [detail.availableStartTime, detail.availableEndTime]
      : null
}

onMounted(async () => {
  try {
    const [categoryData, regionData] = await Promise.all([skillApi.categories(), regionApi.list()])
    categories.value = categoryData || []
    regions.value = regionData || []
    if (isEdit.value) await loadEdit()
  } finally {
    initLoading.value = false
  }
})
</script>

<template>
  <div>
    <h1 class="page-title">{{ isEdit ? '编辑需求' : '发布需求' }}</h1>
    <p class="page-subtitle">
      把需求写得具体一点：需要什么帮助、预计多久、线上还是线下、什么时候方便。
    </p>

    <el-skeleton v-if="initLoading" :rows="8" animated />

    <div v-else class="panel">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="需求类型" prop="requestType">
          <el-radio-group v-model="form.requestType">
            <el-radio-button v-for="item in REQUEST_TYPES" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="例如：周六上午英语口语陪练 30 分钟" />
        </el-form-item>

        <el-form-item label="详细描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="6"
            maxlength="2000"
            show-word-limit
            placeholder="说明背景、希望对方怎么帮助、需要准备什么。"
          />
        </el-form-item>

        <div class="form-grid">
          <el-form-item label="技能分类" prop="categoryId">
            <el-select v-model="form.categoryId" placeholder="选择技能分类" filterable style="width: 100%">
              <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>

          <el-form-item label="预计时长">
            <el-input-number v-model="form.durationMinutes" :min="15" :max="60" :step="5" style="width: 100%" />
          </el-form-item>

          <el-form-item label="服务方式" prop="serviceMode">
            <el-select v-model="form.serviceMode" style="width: 100%">
              <el-option v-for="item in SERVICE_MODES" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>

          <el-form-item label="社区/区域" prop="regionId">
            <el-select v-model="form.regionId" placeholder="选择社区" filterable style="width: 100%">
              <el-option v-for="item in regions" :key="item.id" :label="`${item.name}（${item.city}）`" :value="item.id" />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item label="技能标签（最多5个）">
          <el-select
            v-model="form.tags"
            multiple
            filterable
            allow-create
            default-first-option
            :multiple-limit="5"
            placeholder="输入后按回车添加，例如：英语口语、简历修改"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="可用时间说明">
          <el-input v-model="form.availableTimeDesc" maxlength="255" placeholder="例如：工作日晚饭后、周末上午" />
        </el-form-item>

        <div class="form-grid">
          <el-form-item label="星期（结构化匹配用）">
            <el-select
              v-model="form.availableWeekday"
              clearable
              placeholder="选择星期"
              style="width: 100%"
              @change="(value) => { if (!value) form.timeRange = null }"
            >
              <el-option v-for="item in WEEKDAYS" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>

          <el-form-item label="可用时间段">
            <el-time-picker
              v-model="form.timeRange"
              is-range
              format="HH:mm"
              value-format="HH:mm"
              start-placeholder="开始"
              end-placeholder="结束"
              :disabled="!form.availableWeekday"
              style="width: 100%"
            />
          </el-form-item>
        </div>

        <el-alert
          type="info"
          :closable="false"
          title="发布后需求进入「待匹配」；收到邀约后变为「邀约中」；接受后进入「进行中」，双方确认后完成。"
        />

        <div class="form-actions">
          <el-button type="primary" :loading="loading" @click="submit">
            {{ isEdit ? '保存修改' : '发布需求' }}
          </el-button>
          <el-button @click="router.back()">返回</el-button>
        </div>
      </el-form>
    </div>
  </div>
</template>

<style scoped>
.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

@media (max-width: 700px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
