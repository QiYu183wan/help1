<script setup>
import { computed } from 'vue'
import {
  REQUEST_TYPES,
  REQUEST_STATUSES,
  SERVICE_MODES,
  labelOf,
  typeOf
} from '../utils/constants'
import { formatDateTime, initials } from '../utils/format'

const props = defineProps({
  request: { type: Object, required: true }
})

const tags = computed(() => (props.request.tags || []).slice(0, 4))
const extraTagCount = computed(() => Math.max(0, (props.request.tags || []).length - tags.value.length))
</script>

<template>
  <article class="request-card">
    <div class="card-top">
      <span class="type-pill" :class="request.requestType === 'SEEK_HELP' ? 'seek' : 'offer'">
        {{ labelOf(REQUEST_TYPES, request.requestType) }}
      </span>
      <el-tag size="small" :type="typeOf(REQUEST_STATUSES, request.status)" effect="light">
        {{ labelOf(REQUEST_STATUSES, request.status) }}
      </el-tag>
    </div>

    <router-link :to="`/requests/${request.id}`" class="card-title">
      {{ request.title }}
    </router-link>

    <div class="card-meta">
      <span>{{ request.categoryName || '未分类' }}</span>
      <span>·</span>
      <span>{{ request.durationMinutes }} 分钟</span>
      <span>·</span>
      <span>{{ labelOf(SERVICE_MODES, request.serviceMode) }}</span>
      <span>·</span>
      <span>{{ request.regionName || '未填写区域' }}</span>
    </div>

    <div v-if="tags.length" class="tag-row">
      <el-tag v-for="tag in tags" :key="tag" size="small" effect="plain">{{ tag }}</el-tag>
      <el-tag v-if="extraTagCount" size="small" effect="plain" type="info">+{{ extraTagCount }}</el-tag>
    </div>

    <div class="card-footer">
      <router-link :to="`/profile/${request.ownerId}`" class="owner">
        <el-avatar :size="24" :src="request.ownerAvatarUrl || ''">
          {{ initials(request.ownerNickname) }}
        </el-avatar>
        <span>{{ request.ownerNickname || '邻居' }}</span>
      </router-link>
      <div class="footer-right">
        <span>{{ request.viewCount || 0 }} 次浏览</span>
        <span>{{ formatDateTime(request.createdAt) }}</span>
      </div>
    </div>
  </article>
</template>

<style scoped>
.request-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 210px;
  transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease;
}

.request-card:hover {
  transform: translateY(-3px);
  border-color: #c9d9d3;
  box-shadow: 0 16px 34px rgba(35, 49, 45, 0.12);
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.type-pill {
  font-size: 12px;
  padding: 3px 9px;
  border-radius: 999px;
  font-weight: 600;
}

.type-pill.seek {
  color: #8a5a06;
  background: #fdf0d5;
}

.type-pill.offer {
  color: var(--brand);
  background: var(--brand-soft);
}

.card-title {
  font-size: 17px;
  font-weight: 650;
  color: var(--text);
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-title:hover {
  color: var(--brand);
}

.card-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  color: var(--muted);
  font-size: 12.5px;
}

.card-footer {
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px dashed var(--line);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.owner {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--text);
}

.footer-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
  color: var(--muted);
  font-size: 11.5px;
}
</style>
