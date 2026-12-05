<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { initials } from '../utils/format'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()
const drawerVisible = ref(false)

const navItems = computed(() => {
  const items = [
    { label: '首页', to: '/' },
    { label: '需求广场', to: '/requests' }
  ]
  if (auth.isLoggedIn) {
    items.push(
      { label: '匹配建议', to: '/match' },
      { label: '我的需求', to: '/my/requests' },
      { label: '我的邀约', to: '/my/invitations' },
      { label: '互助记录', to: '/records' }
    )
  }
  if (auth.isAdmin) {
    items.push({ label: '管理后台', to: '/admin' })
  }
  return items
})

const activePath = computed(() => route.path)

function go(path) {
  drawerVisible.value = false
  router.push(path)
}

function handleCommand(command) {
  if (command === 'logout') {
    auth.logout()
    router.push('/')
    return
  }
  router.push(command)
}

onMounted(() => {
  if (auth.isLoggedIn && !auth.user) {
    auth.refreshProfile().catch(() => {})
  }
})
</script>

<template>
  <header class="app-header">
    <div class="header-inner">
      <router-link to="/" class="brand">
        <span class="brand-mark">邻</span>
        <span class="brand-text">
          <strong>邻时</strong>
          <small>社区技能互助</small>
        </span>
      </router-link>

      <nav class="desktop-nav">
        <router-link
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          class="nav-link"
          :class="{ active: activePath === item.to }"
        >
          {{ item.label }}
        </router-link>
      </nav>

      <div class="header-actions">
        <template v-if="auth.isLoggedIn">
          <el-dropdown trigger="click" @command="handleCommand">
            <button class="user-button" type="button">
              <el-avatar :size="30" :src="auth.user?.avatarUrl || ''">
                {{ initials(auth.nickname) }}
              </el-avatar>
              <span class="user-name">{{ auth.nickname }}</span>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="/profile">个人主页</el-dropdown-item>
                <el-dropdown-item command="/my/reports">我的举报</el-dropdown-item>
                <el-dropdown-item v-if="auth.isAdmin" command="/admin">管理后台</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <template v-else>
          <el-button text @click="go('/login')">登录</el-button>
          <el-button type="primary" @click="go('/register')">注册</el-button>
        </template>

        <el-button class="mobile-menu-btn" text @click="drawerVisible = true">菜单</el-button>
      </div>
    </div>

    <el-drawer v-model="drawerVisible" title="邻时导航" direction="rtl" size="78%">
      <div class="drawer-nav">
        <button
          v-for="item in navItems"
          :key="item.to"
          type="button"
          class="drawer-link"
          :class="{ active: activePath === item.to }"
          @click="go(item.to)"
        >
          {{ item.label }}
        </button>
        <template v-if="auth.isLoggedIn">
          <button type="button" class="drawer-link" @click="go('/profile')">个人主页</button>
          <button type="button" class="drawer-link" @click="go('/my/reports')">我的举报</button>
          <button type="button" class="drawer-link" @click="handleCommand('logout')">退出登录</button>
        </template>
        <template v-else>
          <button type="button" class="drawer-link" @click="go('/login')">登录</button>
          <button type="button" class="drawer-link" @click="go('/register')">注册</button>
        </template>
      </div>
    </el-drawer>
  </header>
</template>

<style scoped>
.app-header {
  position: sticky;
  top: 0;
  z-index: 20;
  backdrop-filter: blur(12px);
  background: rgba(246, 244, 238, 0.9);
  border-bottom: 1px solid var(--line);
}

.header-inner {
  width: min(1180px, calc(100% - 32px));
  margin: 0 auto;
  height: 66px;
  display: flex;
  align-items: center;
  gap: 24px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--text);
  flex-shrink: 0;
}

.brand-mark {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, var(--brand), #4d8d7c);
  color: #fff;
  font-weight: 700;
  font-size: 20px;
  box-shadow: 0 6px 16px rgba(47, 111, 94, 0.28);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.brand-text strong {
  font-size: 18px;
  letter-spacing: 2px;
}

.brand-text small {
  font-size: 11px;
  color: var(--muted);
}

.desktop-nav {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
  overflow: hidden;
}

.nav-link {
  padding: 8px 11px;
  border-radius: 9px;
  color: var(--muted);
  font-size: 14px;
  white-space: nowrap;
}

.nav-link:hover {
  background: rgba(47, 111, 94, 0.08);
  color: var(--brand);
}

.nav-link.active {
  background: var(--brand-soft);
  color: var(--brand);
  font-weight: 600;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
}

.user-button {
  display: flex;
  align-items: center;
  gap: 8px;
  border: 1px solid var(--line);
  background: #fff;
  border-radius: 999px;
  padding: 4px 12px 4px 5px;
  cursor: pointer;
  color: var(--text);
}

.user-name {
  font-size: 13px;
  max-width: 92px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mobile-menu-btn {
  display: none;
}

.drawer-nav {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.drawer-link {
  text-align: left;
  border: none;
  background: transparent;
  padding: 12px 14px;
  border-radius: 10px;
  font-size: 15px;
  color: var(--text);
  cursor: pointer;
}

.drawer-link.active,
.drawer-link:hover {
  background: var(--brand-soft);
  color: var(--brand);
}

@media (max-width: 1080px) {
  .desktop-nav {
    gap: 0;
  }
  .nav-link {
    padding: 8px 8px;
    font-size: 13px;
  }
}

@media (max-width: 960px) {
  .desktop-nav {
    display: none;
  }
  .mobile-menu-btn {
    display: inline-flex;
  }
  .header-inner {
    gap: 12px;
  }
  .user-name {
    display: none;
  }
}
</style>
