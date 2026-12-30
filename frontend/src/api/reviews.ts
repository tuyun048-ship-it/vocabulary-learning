import { request } from './http'
import type { ReviewPlan, ReviewTask } from '@/types/api'

export function getCurrentReviewPlan() {
  return request<ReviewPlan>({
    url: '/reviews/current',
    method: 'GET',
  })
}

export function getReviewPlan(planId: string) {
  return request<ReviewPlan>({
    url: `/reviews/${planId}`,
    method: 'GET',
  })
}

export function getReviewTasks(planId: string) {
  return request<ReviewTask[]>({
    url: `/reviews/${planId}/tasks`,
    method: 'GET',
  })
}

export function completeReviewTask(taskId: string, idempotencyKey: string) {
  return request<ReviewTask>({
    url: `/reviews/tasks/${taskId}/complete`,
    method: 'POST',
    data: { idempotencyKey },
  })
}

export function rebuildReviewPlan() {
  return request<ReviewPlan>({
    url: '/reviews/rebuild',
    method: 'POST',
  })
}
