<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { announcementApi, requestApi } from '../api'
import { useAuthStore } from '../stores/auth'
import RequestCard from '../components/RequestCard.vue'
import EmptyState from '../components/EmptyState.vue'
import { formatDateTime } from '../utils/format'

const router = useRouter()
const auth = useAuthStore()
const hot = ref([])
const latest = ref([])
const announcements = ref([])
const loading = ref(true)

async function load() {
  loading.value = true
  const [hotResult, latestResult, announcementResult] = await Promise.allSettled([
    requestApi.list({ sort: 'hot', page: 1, size: 6 }),
    requestApi.list({ sort: 'latest', page: 1, size: 6 }),
    announcementApi.list()
  ])
  if (hotResult.status === 'fulfilled') hot.value = hotResult.value.list || []
  if (latestResult.status === 'fulfilled') latest.value = latestResult.value.list || []
  if (announcementResult.status === 'fulfilled') announcements.value = announcementResult.value || []
  loading.value = false
}

function goPublish() {
  router.push(auth.isLoggedIn ? '/requests/new' : '/login?redirect=/requests/new')
}

onMounted(load)
</script>

<template>
  <section class="hero">
    <div class="hero-copy">
      <div class="eyebrow">社区技能互助 · 15–60 分钟</div>
      <h1>把零碎的时间，<br />变成邻里之间的帮助</h1>
      <p>
        英语口语陪练、简历修改、电脑使用指导、简单家电维护、宠物照看……
        发布一个具体的小需求，找到附近刚好能帮上忙的邻居。
      </p>
      <div class="hero-actions">
        <el-button type="primary" size="large" @click="router.push('/requests')">浏览需求</el-button>
        <el-button size="large" @click="goPublish">发布需求</el-button>
      </div>
      <div class="hero-notes">
        <span>不做在线支付</span>
        <span>聚焦发布—邀约—完成—评价</span>
        <span>技能可解释匹配</span>
      </div>
    </div>
    <div class="hero-panel">
      <div class="hero-panel-title">一次完整的互助</div>
      <ol class="flow-list">
        <li><b>发布</b><span>说明需要什么、多久、线上还是线下</span></li>
        <li><b>匹配</b><span>按技能、时间、方式、社区给出推荐原因</span></li>
        <li><b>邀约</b><span>发起邀约，发布者接受或拒绝</span></li>
        <li><b>完成</b><span>双方确认后记录完成</span></li>
        <li><b>互评</b><span>用真实评价积累社区信任</span></li>
      </ol>
    </div>
  </section>

  <section v-if="announcements.length" class="section">
    <div class="section-head">
      <h2>社区公告</h2>
    </div>
    <div class="announcement-list">
      <div v-for="item in announcements" :key="item.id" class="announcement">
        <div class="announcement-title">{{ item.title }}</div>
        <div class="announcement-content">{{ item.content }}</div>
        <div class="small muted">{{ formatDateTime(item.publishedAt) }}</div>
      </div>
    </div>
  </section>

  <section class="section">
    <div class="section-head">
      <h2>热门需求</h2>
      <router-link to="/requests?sort=hot">查看全部</router-link>
    </div>
    <el-skeleton v-if="loading" :rows="4" animated />
    <div v-else-if="hot.length" class="card-grid">
      <RequestCard v-for="item in hot" :key="item.id" :request="item" />
    </div>
    <EmptyState v-else title="暂时没有热门需求" description="成为第一个发布需求的邻居吧。" />
  </section>

  <section class="section">
    <div class="section-head">
      <h2>最新需求</h2>
      <router-link to="/requests">查看全部</router-link>
    </div>
    <el-skeleton v-if="loading" :rows="4" animated />
    <div v-else-if="latest.length" class="card-grid">
      <RequestCard v-for="item in latest" :key="item.id" :request="item" />
    </div>
    <EmptyState v-else title="还没有需求" description="发布一个具体的小需求，让邻居来帮忙。" />
  </section>
</template>

<style scoped>
.hero {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(300px, 0.75fr);
  gap: 26px;
  align-items: stretch;
  padding: 26px 0 8px;
}

.hero-copy {
  padding: 18px 0;
}

.eyebrow {
  display: inline-block;
  font-size: 12px;
  letter-spacing: 1px;
  color: var(--brand);
  background: var(--brand-soft);
  padding: 5px 11px;
  border-radius: 999px;
  margin-bottom: 16px;
}

.hero h1 {
  margin: 0 0 16px;
  font-size: clamp(30px, 4.2vw, 48px);
  line-height: 1.22;
  letter-spacing: 1px;
}

.hero p {
  margin: 0 0 20px;
  color: var(--muted);
  line-height: 1.8;
  max-width: 620px;
}

.hero-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.hero-notes {
  margin-top: 18px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.hero-notes span {
  font-size: 12px;
  color: var(--muted);
  border: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.7);
  border-radius: 999px;
  padding: 4px 10px;
}

.hero-panel {
  background: linear-gradient(160deg, #2f6f5e, #245648);
  color: #fff;
  border-radius: 20px;
  padding: 24px;
  box-shadow: 0 20px 40px rgba(36, 86, 72, 0.28);
}

.hero-panel-title {
  font-size: 15px;
  opacity: 0.9;
  margin-bottom: 14px;
}

.flow-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 12px;
}

.flow-list li {
  display: grid;
  grid-template-columns: 40px 1fr;
  gap: 10px;
  align-items: start;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.16);
}

.flow-list li:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.flow-list b {
  font-size: 13px;
  background: rgba(255, 255, 255, 0.16);
  border-radius: 8px;
  text-align: center;
  padding: 4px 0;
}

.flow-list span {
  font-size: 12.5px;
  line-height: 1.6;
  opacity: 0.86;
}

.announcement-list {
  display: grid;
  gap: 12px;
}

.announcement {
  background: #fffaf0;
  border: 1px solid #f0e0c2;
  border-radius: 14px;
  padding: 14px 16px;
}

.announcement-title {
  font-weight: 600;
  margin-bottom: 5px;
}

.announcement-content {
  color: var(--muted);
  font-size: 13.5px;
  line-height: 1.7;
  margin-bottom: 6px;
  white-space: pre-wrap;
}

@media (max-width: 900px) {
  .hero {
    grid-template-columns: 1fr;
  }
}
</style>
