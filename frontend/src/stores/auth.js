import { defineStore } from 'pinia'
import { authApi } from '../api'
import {
  clearSession,
  getAccessToken,
  getRefreshToken,
  getSavedUser,
  saveTokens,
  saveUser
} from '../utils/token'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    accessToken: getAccessToken(),
    refreshToken: getRefreshToken(),
    user: getSavedUser()
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.accessToken),
    isAdmin: (state) => Boolean(state.user?.roles?.includes('ADMIN')),
    userId: (state) => state.user?.id || null,
    nickname: (state) => state.user?.nickname || state.user?.username || ''
  },
  actions: {
    persistSession(data) {
      this.accessToken = data.accessToken
      this.refreshToken = data.refreshToken
      this.user = data.user
      saveTokens(data.accessToken, data.refreshToken)
      saveUser(data.user)
    },
    async login(payload) {
      const data = await authApi.login(payload)
      this.persistSession(data)
      return data
    },
    async register(payload) {
      const data = await authApi.register(payload)
      this.persistSession(data)
      return data
    },
    async refreshProfile() {
      const summary = await authApi.me()
      this.user = summary
      saveUser(summary)
      return summary
    },
    logout() {
      authApi.logout().catch(() => {})
      clearSession()
      this.accessToken = ''
      this.refreshToken = ''
      this.user = null
    }
  }
})
