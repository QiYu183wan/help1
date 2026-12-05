<script setup>
import AppHeader from './components/AppHeader.vue'
</script>

<template>
  <div class="app-shell">
    <AppHeader />
    <main class="page-main">
      <router-view />
    </main>
    <footer class="app-footer">
      <div class="footer-inner">
        <div>
          <strong>邻时</strong>
          <span class="muted">社区技能互助与微服务平台</span>
        </div>
        <div class="muted">15–60 分钟，把零碎时间变成邻里帮助 · 课程设计原型</div>
      </div>
    </footer>
  </div>
</template>
