<script setup>
defineProps({
  title: { type: String, default: '暂无数据' },
  description: { type: String, default: '换个筛选条件试试，或者稍后再来看看。' }
})
</script>

<template>
  <div class="empty-state">
    <h3>{{ title }}</h3>
    <p>{{ description }}</p>
    <slot />
  </div>
</template>
