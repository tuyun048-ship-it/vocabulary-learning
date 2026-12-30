import type { Question, QuestionAnswer, QuestionType } from '@/types/api'

const CHOICE_TYPES: QuestionType[] = [
  'MULTIPLE_CHOICE',
  'MEANING_CHOICE',
  'CONTEXT_FILL',
  'DIALOGUE_COMPLETION',
  'SENTENCE_TRANSLATION',
]

const TEXT_TYPES: QuestionType[] = ['FILL_BLANK', 'SENTENCE_INPUT', 'SPELLING']

const MATCHING_TYPES: QuestionType[] = ['WORD_MATCHING', 'WORD_MATCHING_LISTENING']

const ORDERED_TYPES: QuestionType[] = ['LISTENING', 'WORD_BLOCK_ORDERING']

export function isChoiceQuestion(question: Question | null | undefined) {
  return question != null && CHOICE_TYPES.includes(question.questionType)
}

export function isTextQuestion(question: Question | null | undefined) {
  return question != null && TEXT_TYPES.includes(question.questionType)
}

export function isMatchingQuestion(question: Question | null | undefined) {
  return question != null && MATCHING_TYPES.includes(question.questionType)
}

export function isOrderedBlocksQuestion(question: Question | null | undefined) {
  return question != null && ORDERED_TYPES.includes(question.questionType)
}

export function isGrammarQuestion(question: Question | null | undefined) {
  return question?.questionType === 'GRAMMAR'
}

export function isQuestionAnswerComplete(
  question: Question | null | undefined,
  answer: QuestionAnswer,
) {
  if (!question) return false
  if (isChoiceQuestion(question)) {
    return Boolean(answer.selectedOption?.trim())
  }
  if (isTextQuestion(question)) {
    return Boolean(answer.answer?.trim())
  }
  if (isMatchingQuestion(question)) {
    const pairs = question.questionContent.pairs ?? []
    if (pairs.length === 0) return false
    return pairs.every((pair) => Boolean(answer.matches?.[pair.left]))
  }
  if (isGrammarQuestion(question)) {
    const blanks = question.questionContent.blanks ?? []
    if (blanks.length === 0) return false
    return blanks.every((_, index) => Boolean(answer.answers?.[index]))
  }
  if (isOrderedBlocksQuestion(question)) {
    return Boolean(answer.orderedBlocks?.length)
  }
  return false
}

export function buildAnswerPayload(answer: QuestionAnswer): Record<string, unknown> {
  if (answer.selectedOption !== undefined) {
    return { selectedOption: answer.selectedOption }
  }
  if (answer.answer !== undefined) {
    return { answer: answer.answer.trim() }
  }
  if (answer.matches !== undefined) {
    return { matches: answer.matches }
  }
  if (answer.answers !== undefined) {
    return { answers: answer.answers }
  }
  if (answer.orderedBlocks !== undefined) {
    return { orderedBlocks: answer.orderedBlocks }
  }
  return {}
}

export function formatAnswerValue(value: Record<string, unknown> | null | undefined) {
  if (!value) return '-'
  if (typeof value.selectedOption === 'string') return value.selectedOption
  if (typeof value.answer === 'string') return value.answer
  if (value.matches && typeof value.matches === 'object') {
    return Object.entries(value.matches as Record<string, unknown>)
      .map(([left, right]) => `${left} → ${String(right)}`)
      .join('；')
  }
  if (Array.isArray(value.answers)) {
    return value.answers.map(String).join(' / ')
  }
  if (Array.isArray(value.orderedBlocks)) {
    return value.orderedBlocks.map(String).join(' ')
  }
  return '-'
}

export function emptyQuestionAnswer(): QuestionAnswer {
  return {}
}
