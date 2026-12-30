import { request } from './http'
import type { LearningEventCommand } from '@/types/api'

export function recordEvent(command: LearningEventCommand) {
  return request<unknown>({
    url: '/events',
    method: 'POST',
    data: command,
  })
}
