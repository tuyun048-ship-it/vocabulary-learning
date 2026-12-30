export type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'

const SESSION_TYPE_LABELS: Record<string, string> = {
  FIRST_LEARNING: '首次学习',
  REVIEW: '复习',
}

const SESSION_STATUS_LABELS: Record<string, string> = {
  ACTIVE: '进行中',
  PAUSED: '已暂停',
  EXITED: '已退出',
  COMPLETED: '已完成',
}

const SESSION_WORD_STATUS_LABELS: Record<string, string> = {
  PENDING: '待学习',
  IN_PROGRESS: '学习中',
  COMPLETED: '已完成',
}

const QUESTION_TYPE_LABELS: Record<string, string> = {
  MULTIPLE_CHOICE: '中译英选择',
  WORD_MATCHING: '中英配对',
  WORD_MATCHING_LISTENING: '听力配对',
  MEANING_CHOICE: '词义选择',
  FILL_BLANK: '中译英填空',
  CONTEXT_FILL: '选词填空',
  GRAMMAR: '语法填空',
  DIALOGUE_COMPLETION: '情景对话',
  SENTENCE_TRANSLATION: '句子翻译',
  WORD_BLOCK_ORDERING: '词块排序',
  LISTENING: '听力拼句',
  SENTENCE_INPUT: '中译英句子',
  SPELLING: '单词拼写（历史）',
}

const TARGET_ABILITY_LABELS: Record<string, string> = {
  MEANING_RECOGNITION: '词义识别',
  WORD_RECALL: '词义回忆',
  SPELLING: '拼写',
  LISTENING: '听力',
  CONTEXT_USAGE: '语境运用',
  SENTENCE_TRANSLATION: '句子翻译',
  GRAMMAR: '语法',
}

const FREQUENCY_LABELS: Record<string, string> = {
  HIGH: '高频',
  MEDIUM: '中频',
  LOW: '低频',
}

const DIFFICULTY_LABELS: Record<number, string> = {
  1: '基础',
  2: '进阶',
  3: '挑战',
}

const ALGORITHM_STATUS_LABELS: Record<string, string> = {
  ACTIVE: '当前算法',
  INACTIVE: '未启用',
  DEPRECATED: '已废弃',
}

const REVIEW_PLAN_TYPE_LABELS: Record<string, string> = {
  FIRST_LEARNING: '首次学习计划',
  REVIEW: '复习计划',
}

const REVIEW_PLAN_STATUS_LABELS: Record<string, string> = {
  ACTIVE: '当前计划',
  SUPERSEDED: '已替换',
  CANCELLED: '已取消',
}

const REVIEW_TASK_STATUS_LABELS: Record<string, string> = {
  PENDING: '待复习',
  COMPLETED: '已完成',
}

const QUESTION_TYPE_TAG: Record<string, TagType> = {
  MULTIPLE_CHOICE: 'primary',
  WORD_MATCHING: 'warning',
  WORD_MATCHING_LISTENING: 'warning',
  MEANING_CHOICE: 'primary',
  FILL_BLANK: 'success',
  CONTEXT_FILL: 'primary',
  GRAMMAR: 'danger',
  DIALOGUE_COMPLETION: 'primary',
  SENTENCE_TRANSLATION: 'primary',
  WORD_BLOCK_ORDERING: 'success',
  LISTENING: 'info',
  SENTENCE_INPUT: 'success',
  SPELLING: 'success',
}

export const TARGET_ABILITY_OPTIONS = Object.entries(TARGET_ABILITY_LABELS).map(
  ([value, label]) => ({ value, label }),
)

export function sessionTypeLabel(value: string | null | undefined) {
  return SESSION_TYPE_LABELS[value ?? ''] ?? value ?? '-'
}

export function sessionStatusLabel(value: string | null | undefined) {
  return SESSION_STATUS_LABELS[value ?? ''] ?? value ?? '-'
}

export function sessionStatusTag(value: string | null | undefined): TagType {
  switch (value) {
    case 'ACTIVE':
      return 'success'
    case 'PAUSED':
      return 'warning'
    case 'EXITED':
      return 'info'
    case 'COMPLETED':
      return 'primary'
    default:
      return 'info'
  }
}

export function sessionWordStatusLabel(value: string | null | undefined) {
  return SESSION_WORD_STATUS_LABELS[value ?? ''] ?? value ?? '-'
}

export function sessionWordStatusTag(value: string | null | undefined): TagType {
  switch (value) {
    case 'COMPLETED':
      return 'success'
    case 'IN_PROGRESS':
      return 'primary'
    case 'PENDING':
      return 'info'
    default:
      return 'info'
  }
}

export function questionTypeLabel(value: string | null | undefined) {
  return QUESTION_TYPE_LABELS[value ?? ''] ?? value ?? '-'
}

export function questionTypeTag(value: string | null | undefined): TagType {
  return QUESTION_TYPE_TAG[value ?? ''] ?? 'info'
}

export function targetAbilityLabel(value: string | null | undefined) {
  return TARGET_ABILITY_LABELS[value ?? ''] ?? value ?? '-'
}

export function frequencyLabel(value: string | null | undefined) {
  return FREQUENCY_LABELS[value ?? ''] ?? value ?? '-'
}

export function frequencyTag(value: string | null | undefined): TagType {
  switch (value) {
    case 'HIGH':
      return 'danger'
    case 'MEDIUM':
      return 'warning'
    case 'LOW':
      return 'info'
    default:
      return 'info'
  }
}

export function difficultyLabel(value: number | null | undefined) {
  return DIFFICULTY_LABELS[value ?? -1] ?? (value == null ? '-' : `难度 ${value}`)
}

export function difficultyTag(value: number | null | undefined): TagType {
  switch (value) {
    case 1:
      return 'success'
    case 2:
      return 'warning'
    case 3:
      return 'danger'
    default:
      return 'info'
  }
}

export function algorithmStatusLabel(value: string | null | undefined) {
  return ALGORITHM_STATUS_LABELS[value ?? ''] ?? value ?? '-'
}

export function algorithmStatusTag(value: string | null | undefined): TagType {
  switch (value) {
    case 'ACTIVE':
      return 'success'
    case 'INACTIVE':
      return 'info'
    case 'DEPRECATED':
      return 'danger'
    default:
      return 'info'
  }
}

export function reviewPlanTypeLabel(value: string | null | undefined) {
  return REVIEW_PLAN_TYPE_LABELS[value ?? ''] ?? value ?? '-'
}

export function reviewPlanStatusLabel(value: string | null | undefined) {
  return REVIEW_PLAN_STATUS_LABELS[value ?? ''] ?? value ?? '-'
}

export function reviewPlanStatusTag(value: string | null | undefined): TagType {
  switch (value) {
    case 'ACTIVE':
      return 'success'
    case 'SUPERSEDED':
      return 'info'
    case 'CANCELLED':
      return 'danger'
    default:
      return 'info'
  }
}

export function reviewTaskStatusLabel(value: string | null | undefined) {
  return REVIEW_TASK_STATUS_LABELS[value ?? ''] ?? value ?? '-'
}

export function reviewTaskStatusTag(value: string | null | undefined): TagType {
  switch (value) {
    case 'PENDING':
      return 'warning'
    case 'COMPLETED':
      return 'success'
    default:
      return 'info'
  }
}
