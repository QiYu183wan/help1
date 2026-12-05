import request from './http'

export const authApi = {
  login: (data) => request.post('/auth/login', data),
  register: (data) => request.post('/auth/register', data),
  refresh: (refreshToken) => request.post('/auth/refresh', { refreshToken }),
  me: () => request.get('/auth/me'),
  logout: () => request.post('/auth/logout')
}

export const userApi = {
  myProfile: () => request.get('/users/me'),
  updateProfile: (data) => request.put('/users/me', data),
  publicProfile: (id) => request.get(`/users/${id}/profile`),
  mySkills: () => request.get('/users/me/skills'),
  saveSkills: (skills) => request.put('/users/me/skills', { skills }),
  mySlots: () => request.get('/users/me/available-times'),
  saveSlots: (slots) => request.put('/users/me/available-times', { slots }),
  reviews: (id, params) => request.get(`/users/${id}/reviews`, { params })
}

export const skillApi = {
  categories: () => request.get('/skills/categories')
}

export const regionApi = {
  list: () => request.get('/regions')
}

export const announcementApi = {
  list: () => request.get('/announcements')
}

export const requestApi = {
  list: (params) => request.get('/requests', { params }),
  mine: (params) => request.get('/requests/mine', { params }),
  detail: (id) => request.get(`/requests/${id}`),
  create: (data) => request.post('/requests', data),
  update: (id, data) => request.put(`/requests/${id}`, data),
  cancel: (id) => request.post(`/requests/${id}/cancel`)
}

export const matchApi = {
  candidates: (requestId) => request.get(`/match/requests/${requestId}/candidates`),
  forMe: () => request.get('/match/for-me')
}

export const invitationApi = {
  create: (requestId, data) => request.post(`/requests/${requestId}/invitations`, data),
  received: (params) => request.get('/invitations/received', { params }),
  sent: (params) => request.get('/invitations/sent', { params }),
  accept: (id) => request.post(`/invitations/${id}/accept`),
  reject: (id, data) => request.post(`/invitations/${id}/reject`, data || {}),
  withdraw: (id) => request.post(`/invitations/${id}/withdraw`)
}

export const recordApi = {
  list: (params) => request.get('/records', { params }),
  detail: (id) => request.get(`/records/${id}`),
  confirm: (id) => request.post(`/records/${id}/confirm`),
  reviews: (id) => request.get(`/records/${id}/reviews`),
  createReview: (id, data) => request.post(`/records/${id}/reviews`, data)
}

export const reportApi = {
  create: (data) => request.post('/reports', data),
  mine: (params) => request.get('/reports/mine', { params })
}

export const adminApi = {
  users: (params) => request.get('/admin/users', { params }),
  updateUserStatus: (id, status) => request.put(`/admin/users/${id}/status`, { status }),
  requests: (params) => request.get('/admin/requests', { params }),
  hideRequest: (id) => request.post(`/admin/requests/${id}/hide`),
  restoreRequest: (id) => request.post(`/admin/requests/${id}/restore`),
  reports: (params) => request.get('/admin/reports', { params }),
  handleReport: (id, data) => request.put(`/admin/reports/${id}/handle`, data),
  categories: () => request.get('/admin/categories'),
  createCategory: (data) => request.post('/admin/categories', data),
  updateCategory: (id, data) => request.put(`/admin/categories/${id}`, data),
  announcements: () => request.get('/admin/announcements'),
  createAnnouncement: (data) => request.post('/admin/announcements', data),
  updateAnnouncement: (id, data) => request.put(`/admin/announcements/${id}`, data),
  updateAnnouncementStatus: (id, status) =>
    request.put(`/admin/announcements/${id}/status`, null, { params: { status } }),
  stats: () => request.get('/admin/stats')
}
