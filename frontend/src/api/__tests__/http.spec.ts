import { describe, expect, it } from 'vitest'
import { ApiError, getErrorMessage, isApiError } from '../http'

describe('http error utilities', () => {
  it('recognizes ApiError by class and optional code', () => {
    const error = new ApiError('LEARN_SESSION_NOT_FOUND', '没有学习单元', 404, 'trace-1')
    expect(error).toBeInstanceOf(ApiError)
    expect(error.code).toBe('LEARN_SESSION_NOT_FOUND')
    expect(error.status).toBe(404)
    expect(error.traceId).toBe('trace-1')
    expect(isApiError(error)).toBe(true)
    expect(isApiError(error, 'LEARN_SESSION_NOT_FOUND')).toBe(true)
    expect(isApiError(error, 'OTHER')).toBe(false)
    expect(isApiError(new Error('other'))).toBe(false)
  })

  it('returns a safe message for unknown errors', () => {
    expect(getErrorMessage(new Error('网络错误'))).toBe('网络错误')
    expect(getErrorMessage('raw')).toBe('请求失败，请稍后重试')
    expect(getErrorMessage(null)).toBe('请求失败，请稍后重试')
  })
})
