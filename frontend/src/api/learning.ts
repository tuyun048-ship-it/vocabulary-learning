import { request } from './http'
import type {
  CurrentWord,
  SessionDetail,
  SessionProgress,
} from '@/types/api'

export function startFirstSession() {
  return request<SessionDetail>({
    url: '/learning/first-session',
    method: 'POST',
  })
}

export function startReviewSession() {
  return request<SessionDetail>({
    url: '/learning/review-session',
    method: 'POST',
  })
}

export function getCurrentSession() {
  return request<SessionDetail>({
    url: '/learning/current',
    method: 'GET',
  })
}

export function getSessionDetail(sessionId: string) {
  return request<SessionDetail>({
    url: `/learning/sessions/${sessionId}`,
    method: 'GET',
  })
}

export function startRemedial(sessionId: string) {
  return request<SessionDetail>({
    url: `/learning/sessions/${sessionId}/remedial`,
    method: 'POST',
  })
}

export function getSessionProgress(sessionId: string) {
  return request<SessionProgress>({
    url: `/learning/sessions/${sessionId}/progress`,
    method: 'GET',
  })
}

export function getCurrentWord(sessionId: string) {
  return request<CurrentWord>({
    url: `/learning/sessions/${sessionId}/current-word`,
    method: 'GET',
  })
}

export function completeWord(sessionId: string, wordId: string) {
  return request<SessionProgress>({
    url: `/learning/sessions/${sessionId}/complete-word`,
    method: 'POST',
    data: { wordId },
  })
}

export function completeSession(sessionId: string, idempotencyKey: string) {
  return request<SessionDetail>({
    url: `/learning/sessions/${sessionId}/complete`,
    method: 'POST',
    data: { idempotencyKey },
  })
}

export function exitSession(sessionId: string, idempotencyKey: string) {
  return request<SessionDetail>({
    url: `/learning/sessions/${sessionId}/exit`,
    method: 'POST',
    data: { idempotencyKey },
  })
}

export function restartSession(
  sessionId: string,
  idempotencyKey: string,
  reason?: string,
) {
  return request<SessionDetail>({
    url: `/learning/sessions/${sessionId}/restart`,
    method: 'POST',
    data: { idempotencyKey, reason },
  })
}

export function pauseSession(sessionId: string) {
  return request<SessionDetail>({
    url: `/learning/sessions/${sessionId}/pause`,
    method: 'POST',
  })
}

export function resumeSession(sessionId: string) {
  return request<SessionDetail>({
    url: `/learning/sessions/${sessionId}/resume`,
    method: 'POST',
  })
}
