import { describe, expect, it } from 'vitest'
import { formatDate, formatDateTime, formatTime, initials, percent } from './format'
import { labelOf, typeOf, weekdayLabel, REQUEST_STATUSES, SERVICE_MODES } from './constants'

describe('format 工具函数', () => {
  it('格式化日期时间', () => {
    expect(formatDateTime('2026-12-05T13:04:09')).toBe('2026-12-05 13:04')
    expect(formatDateTime(null)).toBe('-')
  })

  it('格式化日期与时间', () => {
    expect(formatDate('2026-12-05T13:04:09')).toBe('2026-12-05')
    expect(formatTime('10:05:00')).toBe('10:05')
    expect(formatTime(null)).toBe('-')
  })

  it('计算百分比并防止除零', () => {
    expect(percent(3, 4)).toBe(75)
    expect(percent(1, 0)).toBe(0)
  })

  it('提取昵称首字', () => {
    expect(initials('林小雨')).toBe('林')
    expect(initials('')).toBe('邻')
  })
})

describe('业务字典', () => {
  it('根据枚举值取中文标签与标签类型', () => {
    expect(labelOf(SERVICE_MODES, 'ONLINE')).toBe('线上')
    expect(typeOf(REQUEST_STATUSES, 'COMPLETED')).toBe('success')
    expect(labelOf(SERVICE_MODES, 'UNKNOWN')).toBe('UNKNOWN')
  })

  it('星期映射', () => {
    expect(weekdayLabel(6)).toBe('周六')
    expect(weekdayLabel(99)).toBe('-')
  })
})
