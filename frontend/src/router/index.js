import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  { path: '/', name: 'home', component: () => import('../views/HomeView.vue') },
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { guestOnly: true }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('../views/RegisterView.vue'),
    meta: { guestOnly: true }
  },
  { path: '/requests', name: 'requests', component: () => import('../views/RequestListView.vue') },
  {
    path: '/requests/new',
    name: 'request-create',
    component: () => import('../views/RequestFormView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/requests/:id',
    name: 'request-detail',
    component: () => import('../views/RequestDetailView.vue')
  },
  {
    path: '/requests/:id/edit',
    name: 'request-edit',
    component: () => import('../views/RequestFormView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/match',
    name: 'match',
    component: () => import('../views/MatchView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/profile/:id?',
    name: 'profile',
    component: () => import('../views/ProfileView.vue')
  },
  {
    path: '/my/requests',
    name: 'my-requests',
    component: () => import('../views/MyRequestsView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/my/invitations',
    name: 'my-invitations',
    component: () => import('../views/MyInvitationsView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/records',
    name: 'records',
    component: () => import('../views/RecordsView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/records/:id',
    name: 'record-detail',
    component: () => import('../views/RecordDetailView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/my/reports',
    name: 'my-reports',
    component: () => import('../views/MyReportsView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/admin',
    name: 'admin',
    component: () => import('../views/AdminView.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('../views/NotFoundView.vue')
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin && !auth.isAdmin) {
    return { name: 'home' }
  }
  if (to.meta.guestOnly && auth.isLoggedIn) {
    return { name: 'home' }
  }
  return true
})

export default router
