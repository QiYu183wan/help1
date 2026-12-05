export const REQUEST_TYPES = [
  { value: 'SEEK_HELP', label: '我需要帮助' },
  { value: 'OFFER_HELP', label: '我可以提供帮助' }
]

export const REQUEST_STATUSES = [
  { value: 'PENDING_MATCH', label: '待匹配', type: 'info' },
  { value: 'INVITING', label: '邀约中', type: 'warning' },
  { value: 'IN_PROGRESS', label: '进行中', type: 'primary' },
  { value: 'COMPLETED', label: '已完成', type: 'success' },
  { value: 'CANCELLED', label: '已取消', type: 'info' },
  { value: 'HIDDEN', label: '已隐藏', type: 'danger' }
]

export const SERVICE_MODES = [
  { value: 'ONLINE', label: '线上' },
  { value: 'OFFLINE', label: '线下' },
  { value: 'BOTH', label: '线上或线下' }
]

export const INVITATION_STATUSES = [
  { value: 'PENDING', label: '待处理', type: 'warning' },
  { value: 'ACCEPTED', label: '已接受', type: 'success' },
  { value: 'REJECTED', label: '已拒绝', type: 'danger' },
  { value: 'WITHDRAWN', label: '已撤回', type: 'info' },
  { value: 'COMPLETED', label: '已完成', type: 'success' }
]

export const RECORD_STATUSES = [
  { value: 'IN_PROGRESS', label: '进行中', type: 'primary' },
  { value: 'PENDING_CONFIRM', label: '待双方确认', type: 'warning' },
  { value: 'COMPLETED', label: '已完成', type: 'success' }
]

export const SKILL_LEVELS = [
  { value: 'BEGINNER', label: '入门' },
  { value: 'INTERMEDIATE', label: '熟练' },
  { value: 'EXPERT', label: '擅长' }
]

export const REPORT_STATUSES = [
  { value: 'PENDING', label: '待处理', type: 'warning' },
  { value: 'PROCESSED', label: '已处理', type: 'success' },
  { value: 'REJECTED', label: '已驳回', type: 'info' }
]

export const ANNOUNCEMENT_STATUSES = [
  { value: 'DRAFT', label: '草稿', type: 'info' },
  { value: 'PUBLISHED', label: '已发布', type: 'success' },
  { value: 'OFFLINE', label: '已下线', type: 'danger' }
]

export const WEEKDAYS = [
  { value: 1, label: '周一' },
  { value: 2, label: '周二' },
  { value: 3, label: '周三' },
  { value: 4, label: '周四' },
  { value: 5, label: '周五' },
  { value: 6, label: '周六' },
  { value: 7, label: '周日' }
]

export function labelOf(options, value) {
  const hit = options.find((item) => item.value === value)
  return hit ? hit.label : value || '-'
}

export function typeOf(options, value) {
  const hit = options.find((item) => item.value === value)
  return hit ? hit.type : 'info'
}

export function weekdayLabel(value) {
  const hit = WEEKDAYS.find((item) => item.value === Number(value))
  return hit ? hit.label : '-'
}
