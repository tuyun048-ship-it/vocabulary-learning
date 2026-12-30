import { request } from './http'
import type {
  AlgorithmComparison,
  AlgorithmResult,
  AlgorithmResultQuery,
  AlgorithmVersion,
  PageResult,
  Recalculation,
} from '@/types/api'

export function getAlgorithmVersions() {
  return request<AlgorithmVersion[]>({
    url: '/algorithms',
    method: 'GET',
  })
}

export function getCurrentAlgorithm() {
  return request<AlgorithmVersion>({
    url: '/algorithms/current',
    method: 'GET',
  })
}

export function activateAlgorithm(versionId: string) {
  return request<AlgorithmVersion>({
    url: `/algorithms/${versionId}/activate`,
    method: 'POST',
  })
}

export function recalculate(body: {
  algorithmVersionId?: string
  userWordId?: string
}) {
  return request<Recalculation>({
    url: '/algorithms/recalculate',
    method: 'POST',
    data: body,
  })
}

export function getAlgorithmResults(query: AlgorithmResultQuery = {}) {
  return request<PageResult<AlgorithmResult>>({
    url: '/algorithms/results',
    method: 'GET',
    params: {
      algorithmVersionId: query.algorithmVersionId || undefined,
      userWordId: query.userWordId || undefined,
      abilityType: query.abilityType || undefined,
      page: query.page ?? 0,
      size: query.size ?? 20,
    },
  })
}

export function compareAlgorithms(
  versionA: string,
  versionB: string,
  abilityType?: string,
) {
  return request<AlgorithmComparison>({
    url: '/algorithms/compare',
    method: 'GET',
    params: {
      versionA,
      versionB,
      abilityType: abilityType || undefined,
    },
  })
}
