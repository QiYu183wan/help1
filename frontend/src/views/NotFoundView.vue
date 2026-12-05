<template>
  <div class="not-found">
    <div class="code">404</div>
    <h1>这条小路没有邻居</h1>
    <p class="muted">你访问的页面不存在，可能已经被移动或删除。</p>
    <div class="actions">
      <el-button type="primary" @click="$router.push('/')">回到首页</el-button>
      <el-button @click="$router.push('/requests')">去需求广场</el-button>
    </div>
  </div>
</template>

<style scoped>
.not-found {
  text-align: center;
  padding: 90px 20px;
}

.code {
  font-size: 88px;
  font-weight: 800;
  color: var(--brand);
  opacity: 0.22;
  line-height: 1;
}

.not-found h1 {
  margin: 6px 0 10px;
}

.actions {
  display: flex;
  gap: 10px;
  justify-content: center;
  margin-top: 20px;
}
</style>
