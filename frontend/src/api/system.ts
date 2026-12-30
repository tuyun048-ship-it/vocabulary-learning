import type { HealthResponse } from '@/types/api'

export async function getHealth(): Promise<HealthResponse> {
  const response = await fetch('/actuator/health')
  if (!response.ok) {
    throw new Error(`健康检查失败：${response.status}`)
  }
  return (await response.json()) as HealthResponse
}
