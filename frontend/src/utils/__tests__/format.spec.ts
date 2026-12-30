import { describe, expect, it } from 'vitest'
import {
  formatConfidence,
  formatDate,
  formatDateTime,
  formatDuration,
  formatHalfLife,
  formatPriority,
  formatProgress,
  formatRetention,
  formatScore,
  prettyJson,
} from '../format'

describe('format utilities', () => {
  it('formats empty and invalid dates safely', () => {
    expect(formatDateTime(null)).toBe('-')
    expect(formatDate(undefined)).toBe('-')
    expect(formatDateTime('not-a-date')).toBe('not-a-date')
    expect(formatDate('not-a-date')).toBe('not-a-date')
  })

  it('formats a valid ISO date', () => {
    const value = formatDateTime('2026-12-26T07:00:00Z')
    expect(value).not.toBe('-')
    expect(value).not.toBe('')
  })

  it('formats progress, retention and confidence as percentages', () => {
    expect(formatProgress(33.3)).toBe('33%')
    expect(formatRetention(0.9)).toBe('90.0%')
    expect(formatConfidence(0.4567)).toBe('45.7%')
    expect(formatProgress(null)).toBe('-')
    expect(formatRetention(undefined)).toBe('-')
  })

  it('formats half-life in hours or days', () => {
    expect(formatHalfLife(12)).toBe('12.00 小时')
    expect(formatHalfLife(48)).toBe('2.0 天')
    expect(formatHalfLife(null)).toBe('-')
  })

  it('formats priority and score with four decimals', () => {
    expect(formatPriority(0.123456)).toBe('0.1235')
    expect(formatScore(1.2)).toBe('1.2000')
    expect(formatScore(Number.NaN)).toBe('-')
  })

  it('formats durations in milliseconds, seconds or minutes', () => {
    expect(formatDuration(500)).toBe('500 毫秒')
    expect(formatDuration(1500)).toBe('1.5 秒')
    expect(formatDuration(120000)).toBe('2.0 分钟')
    expect(formatDuration(null)).toBe('-')
  })

  it('pretty prints JSON and handles null', () => {
    expect(prettyJson(null)).toBe('-')
    expect(prettyJson({ alpha: 1 })).toContain('"alpha": 1')
  })
})
