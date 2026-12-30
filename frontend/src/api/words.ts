import { request } from './http'
import type { PageResult, WordDetail, WordListItem, WordListQuery } from '@/types/api'

export function listWords(query: WordListQuery = {}) {
  return request<PageResult<WordListItem>>({
    url: '/words',
    method: 'GET',
    params: {
      keyword: query.keyword || undefined,
      frequencyLevel: query.frequencyLevel || undefined,
      difficultyLevel: query.difficultyLevel ?? undefined,
      page: query.page ?? 0,
      size: query.size ?? 10,
    },
  })
}

export function getWordDetail(wordId: string) {
  return request<WordDetail>({
    url: `/words/${wordId}`,
    method: 'GET',
  })
}
