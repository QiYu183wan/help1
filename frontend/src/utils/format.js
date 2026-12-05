export function formatDateTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

export function formatDate(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 10)
}

export function formatTime(value) {
  if (!value) return '-'
  return String(value).slice(0, 5)
}

export function initials(name) {
  if (!name) return '邻'
  return String(name).slice(0, 1)
}

export function statusIs(value, ...expected) {
  return expected.includes(value)
}

export function percent(value, total) {
  if (!total) return 0
  return Math.round((value / total) * 100)
}
