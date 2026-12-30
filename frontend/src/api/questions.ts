import { request } from './http'
import type {
  PageResult,
  Question,
  QuestionAttemptResult,
  QuestionStart,
} from '@/types/api'

export function getNextQuestion(sessionId?: string) {
  return request<Question>({
    url: '/questions/next',
    method: 'GET',
    params: { sessionId: sessionId || undefined },
  })
}

export function startQuestion(
  questionId: string,
  body: { sessionId: string; sessionRunId: string; retry?: boolean },
) {
  return request<QuestionStart>({
    url: `/questions/${questionId}/start`,
    method: 'POST',
    data: body,
  })
}

export function submitAnswer(
  questionId: string,
  body: {
    sessionId: string
    sessionRunId: string
    answer: Record<string, unknown>
    activeDurationMs?: number
    idempotencyKey: string
  },
) {
  return request<QuestionAttemptResult>({
    url: `/questions/${questionId}/submit`,
    method: 'POST',
    data: body,
  })
}

export function getAttemptResult(attemptId: string) {
  return request<QuestionAttemptResult>({
    url: `/attempts/${attemptId}`,
    method: 'GET',
  })
}

export function getAttemptHistory(params: {
  sessionId?: string
  wordId?: string
  questionId?: string
  status?: string
  page?: number
  size?: number
}) {
  return request<PageResult<QuestionAttemptResult>>({
    url: '/attempts',
    method: 'GET',
    params,
  })
}
