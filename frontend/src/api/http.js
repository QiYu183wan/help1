import axios from 'axios'
import { ElMessage } from 'element-plus'
import {
  getAccessToken,
  getRefreshToken,
  saveTokens,
  clearSession
} from '../utils/token'

const baseURL = import.meta.env.VITE_API_BASE || '/api'

const request = axios.create({
  baseURL,
  timeout: 15000
})

let refreshingPromise = null

function redirectToLogin() {
  const current = window.location.pathname + window.location.search
  if (!current.startsWith('/login')) {
    window.location.assign(`/login?redirect=${encodeURIComponent(current)}`)
  }
}

async function refreshAccessToken() {
  if (!refreshingPromise) {
    const refreshToken = getRefreshToken()
    if (!refreshToken) {
      return Promise.reject(new Error('没有可用的刷新令牌'))
    }
    refreshingPromise = axios
      .post(`${baseURL}/auth/refresh`, { refreshToken })
      .then((response) => {
        const body = response.data
        if (!body || body.code !== 0 || !body.data) {
          throw new Error(body?.message || '刷新登录状态失败')
        }
        saveTokens(body.data.accessToken, body.data.refreshToken)
        return body.data.accessToken
      })
      .finally(() => {
        refreshingPromise = null
      })
  }
  return refreshingPromise
}

request.interceptors.request.use((config) => {
  const token = getAccessToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code === 'number' && body.code !== 0) {
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body ? body.data : null
  },
  async (error) => {
    const response = error.response
    const original = error.config
    if (response && response.status === 401 && !original._retry && !original.url.includes('/auth/')) {
      original._retry = true
      try {
        const token = await refreshAccessToken()
        original.headers.Authorization = `Bearer ${token}`
        return request(original)
      } catch (refreshError) {
        clearSession()
        ElMessage.error('登录状态已过期，请重新登录')
        redirectToLogin()
        return Promise.reject(refreshError)
      }
    }
    const message = response?.data?.message || error.message || '网络请求失败'
    if (!response || response.status !== 401) {
      ElMessage.error(message)
    }
    return Promise.reject(new Error(message))
  }
)

export default request
