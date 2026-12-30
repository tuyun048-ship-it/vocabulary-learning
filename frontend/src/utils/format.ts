export function formatDateTime(value: string | null | undefined) {
  if (!value) {
    return '-'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return value
  }
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

export function formatDate(value: string | null | undefined) {
  if (!value) {
    return '-'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return value
  }
  return date.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  })
}

export function formatProgress(value: number | null | undefined) {
  if (value == null || Number.isNaN(value)) {
    return '-'
  }
  return `${value.toFixed(0)}%`
}

export function formatRetention(value: number | null | undefined) {
  if (value == null || Number.isNaN(value)) {
    return '-'
  }
  return `${(value * 100).toFixed(1)}%`
}

export function formatConfidence(value: number | null | undefined) {
  if (value == null || Number.isNaN(value)) {
    return '-'
  }
  return `${(value * 100).toFixed(1)}%`
}

export function formatHalfLife(value: number | null | undefined) {
  if (value == null || Number.isNaN(value)) {
    return '-'
  }
  if (value >= 24) {
    return `${(value / 24).toFixed(1)} 天`
  }
  return `${value.toFixed(2)} 小时`
}

export function formatPriority(value: number | null | undefined) {
  if (value == null || Number.isNaN(value)) {
    return '-'
  }
  return value.toFixed(4)
}

export function formatDuration(value: number | null | undefined) {
  if (value == null || Number.isNaN(value)) {
    return '-'
  }
  if (value < 1000) {
    return `${value} 毫秒`
  }
  if (value < 60000) {
    return `${(value / 1000).toFixed(1)} 秒`
  }
  return `${(value / 60000).toFixed(1)} 分钟`
}

export function formatScore(value: number | null | undefined) {
  if (value == null || Number.isNaN(value)) {
    return '-'
  }
  return value.toFixed(4)
}

export function prettyJson(value: unknown) {
  if (value == null) {
    return '-'
  }
  try {
    return JSON.stringify(value, null, 2)
  } catch {
    return String(value)
  }
}
