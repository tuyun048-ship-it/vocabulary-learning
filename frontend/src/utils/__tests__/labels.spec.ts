import { describe, expect, it } from 'vitest'
import {
  TARGET_ABILITY_OPTIONS,
  algorithmStatusLabel,
  algorithmStatusTag,
  difficultyLabel,
  difficultyTag,
  frequencyLabel,
  frequencyTag,
  questionTypeLabel,
  questionTypeTag,
  reviewPlanStatusTag,
  reviewPlanTypeLabel,
  reviewTaskStatusLabel,
  reviewTaskStatusTag,
  sessionStatusLabel,
  sessionStatusTag,
  sessionTypeLabel,
  sessionWordStatusLabel,
  sessionWordStatusTag,
  targetAbilityLabel,
} from '../labels'

describe('label utilities', () => {
  it('maps session and word status labels and tags', () => {
    expect(sessionTypeLabel('FIRST_LEARNING')).toBe('首次学习')
    expect(sessionTypeLabel('REVIEW')).toBe('复习')
    expect(sessionStatusLabel('ACTIVE')).toBe('进行中')
    expect(sessionStatusTag('COMPLETED')).toBe('primary')
    expect(sessionStatusTag('UNKNOWN')).toBe('info')
    expect(sessionWordStatusLabel('PENDING')).toBe('待学习')
    expect(sessionWordStatusTag('COMPLETED')).toBe('success')
  })

  it('maps question and ability labels', () => {
    expect(questionTypeLabel('MULTIPLE_CHOICE')).toBe('中译英选择')
    expect(questionTypeLabel('FILL_BLANK')).toBe('中译英填空')
    expect(questionTypeLabel('WORD_MATCHING_LISTENING')).toBe('听力配对')
    expect(questionTypeLabel('DIALOGUE_COMPLETION')).toBe('情景对话')
    expect(questionTypeLabel('SENTENCE_INPUT')).toBe('中译英句子')
    expect(questionTypeLabel('SPELLING')).toBe('单词拼写（历史）')
    expect(questionTypeTag('SPELLING')).toBe('success')
    expect(targetAbilityLabel('WORD_RECALL')).toBe('词义回忆')
    expect(TARGET_ABILITY_OPTIONS).toHaveLength(7)
  })

  it('maps difficulty and frequency labels and tags', () => {
    expect(difficultyLabel(1)).toBe('基础')
    expect(difficultyLabel(2)).toBe('进阶')
    expect(difficultyLabel(9)).toBe('难度 9')
    expect(difficultyTag(2)).toBe('warning')
    expect(frequencyLabel('HIGH')).toBe('高频')
    expect(frequencyTag('HIGH')).toBe('danger')
  })

  it('maps algorithm and review labels and tags', () => {
    expect(algorithmStatusLabel('ACTIVE')).toBe('当前算法')
    expect(algorithmStatusTag('DEPRECATED')).toBe('danger')
    expect(reviewPlanTypeLabel('FIRST_LEARNING')).toBe('首次学习计划')
    expect(reviewPlanStatusTag('ACTIVE')).toBe('success')
    expect(reviewTaskStatusLabel('PENDING')).toBe('待复习')
    expect(reviewTaskStatusTag('COMPLETED')).toBe('success')
  })
})
