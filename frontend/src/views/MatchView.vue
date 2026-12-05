<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { invitationApi, matchApi, requestApi } from '../api'
import RequestCard from '../components/RequestCard.vue'
import EmptyState from '../components/EmptyState.vue'
import { SERVICE_MODES, labelOf } from '../utils/constants'
import { initials } from '../utils/format'

const route = useRoute()
const tab = ref('for-me')
const loading = ref(false)
const forMe = ref([])
const candidates = ref([])
const myRequests = ref([])
const selectedRequestId = ref(null)
const inviteVisible = ref(false)
const inviteTarget = ref(null)
const submitting = ref(false)
const inviteForm = reactive({ message: '', proposedTime: null })

async function loadForMe() {
  loading.value = true
  try {
    forMe.value = await matchApi.forMe()
  } finally {
    loading.value = false
  }
}

async function loadMyRequests() {
  const data = await requestApi.mine({ page: 1, size: 50 })
  myRequests.value = (data.list || []).filter((item) =>
    ['PENDING_MATCH', 'INVITING'].includes(item.status)
  )
  if (!selectedRequestId.value && myRequests.value.length) {
    selectedRequestId.value = myRequests.value[0].id
  }
}

async function loadCandidates() {
  if (!selectedRequestId.value) {
    candidates.value = []
    return
  }
  loading.value = true
  try {
    candidates.value = await matchApi.candidates(selectedRequestId.value)
  } finally {
    loading.value = false
  }
}

async function switchTab(name) {
  tab.value = name
  if (name === 'for-me') {
    await loadForMe()
  } else {
    if (!myRequests.value.length) await loadMyRequests()
    await loadCandidates()
  }
}

function openInvite(candidate) {
  inviteTarget.value = candidate
  inviteForm.message = ''
  inviteForm.proposedTime = null
  inviteVisible.value = true
}

async function submitInvite() {
  if (!inviteForm.message.trim()) {
    ElMessage.warning('请写一句邀约留言')
    return
  }
  submitting.value = true
  try {
    await invitationApi.create(selectedRequestId.value, {
      message: inviteForm.message.trim(),
      proposedTime: inviteForm.proposedTime || null
    })
    ElMessage.success('邀约已发出')
    inviteVisible.value = false
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  const requestId = route.query.requestId
  if (requestId) {
    tab.value = 'candidates'
    selectedRequestId.value = Number(requestId)
    await loadMyRequests()
    if (!myRequests.value.some((item) => item.id === selectedRequestId.value)) {
      selectedRequestId.value = myRequests.value[0]?.id || null
    }
    await loadCandidates()
  } else {
    await loadForMe()
  }
})
</script>

<template>
  <div>
    <h1 class="page-title">匹配建议</h1>
    <p class="page-subtitle">
      基于技能分类、技能标签、服务方式、可用时间和社区进行规则评分，结果会说明推荐原因。
    </p>

    <el-alert
      type="info"
      :closable="false"
      title="评分权重：技能分类 40 + 标签 20 + 服务方式 15 + 可用时间 15 + 社区 10，总分 100。"
      style="margin-bottom: 16px"
    />

    <el-tabs :model-value="tab" @tab-change="switchTab">
      <el-tab-pane label="为我推荐需求" name="for-me">
        <el-skeleton v-if="loading" :rows="5" animated />
        <div v-else-if="forMe.length" class="match-list">
          <div v-for="item in forMe" :key="item.request.id" class="match-item">
            <div class="score-box">
              <div class="score">{{ item.score }}</div>
              <div class="small muted">匹配分</div>
            </div>
            <div class="match-main">
              <RequestCard :request="item.request" />
              <div class="reasons">
                <el-tag v-for="reason in item.reasons" :key="reason" size="small" effect="plain">
                  {{ reason }}
                </el-tag>
              </div>
            </div>
          </div>
        </div>
        <EmptyState v-else title="暂时没有合适的需求" description="完善技能标签和可用时间，会得到更准确的推荐。" />
      </el-tab-pane>

      <el-tab-pane label="为我的需求找邻居" name="candidates">
        <div class="filters">
          <el-select v-model="selectedRequestId" placeholder="选择我的需求" style="min-width: 260px" @change="loadCandidates">
            <el-option
              v-for="item in myRequests"
              :key="item.id"
              :label="item.title"
              :value="item.id"
            />
          </el-select>
          <el-button type="primary" @click="loadCandidates">重新匹配</el-button>
        </div>

        <el-skeleton v-if="loading" :rows="5" animated />
        <div v-else-if="candidates.length" class="card-grid">
          <article v-for="candidate in candidates" :key="candidate.userId" class="candidate-card">
            <div class="candidate-head">
              <router-link :to="`/profile/${candidate.userId}`" class="candidate-user">
                <el-avatar :size="46" :src="candidate.avatarUrl || ''">
                  {{ initials(candidate.nickname) }}
                </el-avatar>
                <div>
                  <strong>{{ candidate.nickname }}</strong>
                  <div class="small muted">
                    {{ candidate.regionName || '未填写社区' }} ·
                    {{ labelOf(SERVICE_MODES, candidate.serviceModePref) }}
                  </div>
                </div>
              </router-link>
              <div class="score-pill">{{ candidate.score }} 分</div>
            </div>

            <p v-if="candidate.bio" class="candidate-bio">{{ candidate.bio }}</p>

            <div class="tag-row">
              <el-tag v-for="skill in candidate.skills" :key="skill.id" size="small" effect="plain">
                {{ skill.tag }}
              </el-tag>
            </div>

            <div class="reasons">
              <el-tag v-for="reason in candidate.reasons" :key="reason" size="small" type="success" effect="plain">
                {{ reason }}
              </el-tag>
            </div>

            <el-button type="primary" plain @click="openInvite(candidate)">向 TA 发起邀约</el-button>
          </article>
        </div>
        <EmptyState
          v-else
          title="还没有可推荐的邻居"
          description="可以检查需求是否仍在待匹配/邀约中，或等待更多邻居完善技能资料。"
        />
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="inviteVisible" title="发起邀约" width="min(520px, 92vw)">
      <div v-if="inviteTarget" class="invite-target">
        向 <strong>{{ inviteTarget.nickname }}</strong> 发出邀约
      </div>
      <el-form label-position="top">
        <el-form-item label="邀约留言">
          <el-input v-model="inviteForm.message" type="textarea" :rows="4" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="建议时间（选填）">
          <el-date-picker
            v-model="inviteForm.proposedTime"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="inviteVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitInvite">发出邀约</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.match-list {
  display: grid;
  gap: 14px;
}

.match-item {
  display: grid;
  grid-template-columns: 72px 1fr;
  gap: 12px;
  align-items: start;
}

.score-box {
  background: var(--brand-soft);
  border-radius: 14px;
  padding: 12px 6px;
  text-align: center;
}

.score {
  font-size: 24px;
  font-weight: 700;
  color: var(--brand);
  line-height: 1.1;
}

.match-main {
  display: grid;
  gap: 8px;
}

.reasons {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.candidate-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.candidate-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 10px;
}

.candidate-user {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--text);
}

.candidate-bio {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.7;
}

.score-pill {
  background: var(--brand);
  color: #fff;
  font-size: 13px;
  border-radius: 999px;
  padding: 4px 10px;
  white-space: nowrap;
}

.invite-target {
  margin-bottom: 14px;
  color: var(--muted);
}

@media (max-width: 560px) {
  .match-item {
    grid-template-columns: 1fr;
  }
  .score-box {
    display: flex;
    align-items: baseline;
    gap: 8px;
    padding: 8px 12px;
    width: fit-content;
  }
}
</style>
