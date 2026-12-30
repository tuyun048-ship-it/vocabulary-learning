import { describe, expect, it } from 'vitest'
import type { Question } from '@/types/api'
import {
  buildAnswerPayload,
  formatAnswerValue,
  isQuestionAnswerComplete,
} from '@/utils/question'

function question(partial: Partial<Question>): Question {
  return {
    id: 'q',
    wordId: 'w',
    senseId: null,
    questionType: 'MULTIPLE_CHOICE',
    targetAbility: 'WORD_RECALL',
    difficultyLevel: 1,
    questionContent: {},
    contentVersion: 1,
    status: 'ACTIVE',
    ...partial,
  }
}

describe('question answer helpers', () => {
  it('checks choice, fill and matching completeness', () => {
    const choice = question({ questionType: 'MEANING_CHOICE' })
    expect(isQuestionAnswerComplete(choice, {})).toBe(false)
    expect(isQuestionAnswerComplete(choice, { selectedOption: 'apple' })).toBe(true)

    const fill = question({ questionType: 'FILL_BLANK' })
    expect(isQuestionAnswerComplete(fill, { answer: '  ' })).toBe(false)
    expect(isQuestionAnswerComplete(fill, { answer: 'apple' })).toBe(true)

    const matching = question({
      questionType: 'WORD_MATCHING',
      questionContent: { pairs: [{ left: '苹果', right: 'apple' }] },
    })
    expect(isQuestionAnswerComplete(matching, {})).toBe(false)
    expect(isQuestionAnswerComplete(matching, { matches: { 苹果: 'apple' } })).toBe(true)
  })

  it('checks grammar blanks and ordered blocks completeness', () => {
    const grammar = question({
      questionType: 'GRAMMAR',
      questionContent: {
        blanks: [
          { sentence: 'He ____ home.', options: ['came', 'come'] },
          { sentence: 'She ____ here.', options: ['comes', 'come'] },
        ],
      },
    })
    expect(isQuestionAnswerComplete(grammar, { answers: ['came'] })).toBe(false)
    expect(isQuestionAnswerComplete(grammar, { answers: ['came', 'comes'] })).toBe(true)

    const ordered = question({
      questionType: 'LISTENING',
      questionContent: { blocks: ['Please', 'speak', 'slowly.'] },
    })
    expect(isQuestionAnswerComplete(ordered, {})).toBe(false)
    expect(
      isQuestionAnswerComplete(ordered, { orderedBlocks: ['Please', 'speak', 'slowly.'] }),
    ).toBe(true)
  })

  it('builds payloads for all answer families', () => {
    expect(buildAnswerPayload({ selectedOption: 'apple' })).toEqual({
      selectedOption: 'apple',
    })
    expect(buildAnswerPayload({ answer: ' apple ' })).toEqual({ answer: 'apple' })
    expect(buildAnswerPayload({ matches: { 苹果: 'apple' } })).toEqual({
      matches: { 苹果: 'apple' },
    })
    expect(buildAnswerPayload({ answers: ['came', 'comes'] })).toEqual({
      answers: ['came', 'comes'],
    })
    expect(buildAnswerPayload({ orderedBlocks: ['Please', 'speak'] })).toEqual({
      orderedBlocks: ['Please', 'speak'],
    })
  })

  it('formats result values for display', () => {
    expect(formatAnswerValue({ selectedOption: 'apple' })).toBe('apple')
    expect(formatAnswerValue({ matches: { 苹果: 'apple', 书: 'book' } })).toContain('苹果')
    expect(formatAnswerValue({ answers: ['came', 'comes'] })).toBe('came / comes')
    expect(formatAnswerValue({ orderedBlocks: ['Please', 'speak'] })).toBe('Please speak')
    expect(formatAnswerValue(null)).toBe('-')
  })
})
