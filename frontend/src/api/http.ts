import axios, { type AxiosRequestConfig } from 'axios'
import type { ApiEnvelope } from '@/types/api'

export class ApiError extends Error {
  readonly code: string
  readonly status?: number
  readonly traceId?: string

  constructor(code: string, message: string, status?: number, traceId?: string) {
    super(message)
    this.name = 'ApiError'
    this.code = code
    this.status = status
    this.traceId = traceId
  }
}

export function isApiError(error: unknown, code?: string): error is ApiError {
  if (!(error instanceof ApiError)) {
    return false
  }
  return code === undefined || error.code === code
}

export function getErrorMessage(error: unknown): string {
  if (error instanceof Error && error.message) {
    return error.message
  }
  return '请求失败，请稍后重试'
}

const http = axios.create({
  baseURL: '/api/v1',
  timeout: 20000,
  headers: {
    'Content-Type': 'application/json',
  },
})

export async function request<T>(config: AxiosRequestConfig): Promise<T> {
  try {
    const response = await http.request<ApiEnvelope<T>>(config)
    const envelope = response.data
    if (!envelope || envelope.code !== '00000') {
      throw new ApiError(
        envelope?.code ?? 'COMMON_INTERNAL_ERROR',
        envelope?.message ?? '请求失败',
        response.status,
        envelope?.traceId,
      )
    }
    return envelope.data
  } catch (error) {
    if (error instanceof ApiError) {
      throw error
    }
    if (axios.isAxiosError(error)) {
      const payload = error.response?.data as Partial<ApiEnvelope<unknown>> | undefined
      if (payload?.code && payload?.message) {
        throw new ApiError(
          payload.code,
          payload.message,
          error.response?.status,
          payload.traceId,
        )
      }
      throw new ApiError(
        'NETWORK_ERROR',
        error.message || '网络请求失败，请确认后端服务已启动',
        error.response?.status,
      )
    }
    throw error
  }
}

export { http }
