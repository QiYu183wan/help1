export const ACCESS_TOKEN_KEY = 'help_access_token'
export const REFRESH_TOKEN_KEY = 'help_refresh_token'
export const USER_KEY = 'help_user'

export function getAccessToken() {
  return localStorage.getItem(ACCESS_TOKEN_KEY) || ''
}

export function getRefreshToken() {
  return localStorage.getItem(REFRESH_TOKEN_KEY) || ''
}

export function saveTokens(accessToken, refreshToken) {
  localStorage.setItem(ACCESS_TOKEN_KEY, accessToken || '')
  localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken || '')
}

export function saveUser(user) {
  localStorage.setItem(USER_KEY, JSON.stringify(user || null))
}

export function getSavedUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch (e) {
    return null
  }
}

export function clearSession() {
  localStorage.removeItem(ACCESS_TOKEN_KEY)
  localStorage.removeItem(REFRESH_TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}
