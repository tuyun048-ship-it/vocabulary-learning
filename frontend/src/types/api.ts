export interface ApiEnvelope<T> {
  code: string
  message: string
  data: T
  traceId: string
}

export interface PageResult<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface HealthResponse {
  status: string
  components?: Record<string, unknown>
}

export interface WordListItem {
  id: string
  spelling: string
  phoneticUk: string | null
  phoneticUs: string | null
  difficultyLevel: number | null
  frequencyLevel: string | null
  primaryMeaningZh: string | null
  primaryPartOfSpeech: string | null
}

export interface WordSense {
  id: string
  wordId: string
  meaningZh: string
  partOfSpeech: string | null
  priority: number | null
  primary: boolean
  contentVersion: number
}

export interface ExampleSentence {
  id: string
  wordId: string
  senseId: string | null
  sentenceEn: string
  sentenceZh: string | null
  difficultyLevel: number | null
  contentVersion: number
}

export interface Pronunciation {
  id: string
  wordId: string
  accent: string | null
  audioUrl: string | null
}

export interface WordImage {
  id: string
  wordId: string
  imageUrl: string
  altText: string | null
  priority: number | null
  contentVersion: number
}

export interface WordForm {
  id: string
  wordId: string
  form: string
  formType: string | null
}

export interface WordDetail {
  id: string
  spelling: string
  phoneticUk: string | null
  phoneticUs: string | null
  difficultyLevel: number | null
  frequencyLevel: string | null
  contentVersion: number
  status: string
  senses: WordSense[]
  examples: ExampleSentence[]
  pronunciations: Pronunciation[]
  images: WordImage[]
  forms: WordForm[]
}

export interface WordListQuery {
  keyword?: string
  frequencyLevel?: string
  difficultyLevel?: number | null
  page?: number
  size?: number
}

export type SessionType = 'FIRST_LEARNING' | 'REVIEW'
export type SessionStatus = 'ACTIVE' | 'PAUSED' | 'EXITED' | 'COMPLETED'
export type SessionPhase = 'BASE' | 'REMEDIAL'
export type SessionWordStatus = 'PENDING' | 'IN_PROGRESS' | 'COMPLETED'

export interface SessionRun {
  id: string
  runNumber: number
  status: string
  startedAt: string | null
  endedAt: string | null
  restartReason: string | null
}

export interface SessionWord {
  id: string
  sequenceNo: number
  status: SessionWordStatus
  startedAt: string | null
  completedAt: string | null
  word: WordListItem
}

export interface SessionDetail {
  id: string
  userId: string
  sessionType: SessionType
  status: SessionStatus
  phase: SessionPhase
  startedAt: string | null
  endedAt: string | null
  lastActiveAt: string | null
  totalWords: number
  completedWords: number
  progressPercent: number
  currentSequenceNo: number | null
  currentRun: SessionRun | null
  words: SessionWord[]
}

export interface SessionProgress {
  sessionId: string
  sessionRunId: string
  sessionType: SessionType
  status: SessionStatus
  totalWords: number
  completedWords: number
  progressPercent: number
  currentSequenceNo: number | null
}

export interface CurrentWord {
  sessionId: string
  sessionRunId: string
  sessionWordId: string
  sequenceNo: number
  status: SessionWordStatus
  word: WordDetail
}

export type QuestionType =
  | 'MULTIPLE_CHOICE'
  | 'WORD_MATCHING'
  | 'WORD_MATCHING_LISTENING'
  | 'MEANING_CHOICE'
  | 'FILL_BLANK'
  | 'CONTEXT_FILL'
  | 'GRAMMAR'
  | 'DIALOGUE_COMPLETION'
  | 'SENTENCE_TRANSLATION'
  | 'WORD_BLOCK_ORDERING'
  | 'LISTENING'
  | 'SENTENCE_INPUT'
  | 'SPELLING'

export type TargetAbility =
  | 'MEANING_RECOGNITION'
  | 'WORD_RECALL'
  | 'SPELLING'
  | 'LISTENING'
  | 'CONTEXT_USAGE'
  | 'SENTENCE_TRANSLATION'
  | 'GRAMMAR'

export interface MatchingPair {
  left: string
  right: string
}

export interface DialogueLine {
  role: string
  text: string
}

export interface GrammarBlank {
  sentence: string
  options: string[]
}

export interface QuestionContent {
  direction?: string
  prompt?: string
  meaningZh?: string
  options?: string[]
  letterCount?: number
  firstLetter?: string
  sentenceZh?: string
  sentenceEn?: string
  sentence?: string
  word?: string
  reference?: string
  audioText?: string
  mode?: string
  pairs?: MatchingPair[]
  dialogue?: DialogueLine[]
  blanks?: GrammarBlank[]
  blocks?: string[]
  [key: string]: unknown
}

export interface QuestionAnswer {
  selectedOption?: string
  answer?: string
  matches?: Record<string, string>
  answers?: string[]
  orderedBlocks?: string[]
}

export interface Question {
  id: string
  wordId: string
  senseId: string | null
  questionType: QuestionType
  targetAbility: TargetAbility
  difficultyLevel: number | null
  questionContent: QuestionContent
  contentVersion: number
  status: string
}

export interface QuestionStart {
  attemptId: string
  sessionId: string
  sessionRunId: string
  questionId: string
  status: string
  startedAt: string | null
  question: Question
}

export interface QuestionAttemptResult {
  id: string
  sessionId: string
  sessionRunId: string
  sessionWordId: string | null
  questionId: string
  wordId: string
  senseId: string | null
  questionType: QuestionType
  targetAbility: TargetAbility
  difficultyLevel: number | null
  answerContent: Record<string, unknown> | null
  correctAnswer: Record<string, unknown> | null
  isCorrect: boolean | null
  errorType: string | null
  completionRate: number | null
  activeDurationMs: number | null
  status: string
  evidenceEligible: boolean | null
  retryAvailable: boolean | null
  startedAt: string | null
  submittedAt: string | null
  createdAt: string | null
}

export type AlgorithmVersionStatus = 'ACTIVE' | 'INACTIVE' | 'DEPRECATED'

export interface AlgorithmVersion {
  id: string
  algorithmName: string
  version: string
  parameters: Record<string, unknown>
  status: AlgorithmVersionStatus
  description: string | null
  createdAt: string | null
  current: boolean
}

export interface AlgorithmResult {
  id: string
  userWordId: string
  wordId: string | null
  wordSpelling: string | null
  algorithmVersionId: string
  algorithmName: string | null
  version: string | null
  algorithmVersionStatus: AlgorithmVersionStatus | null
  algorithmActive: boolean
  abilityType: string
  predictedRetention: number | null
  halfLife: number | null
  confidence: number | null
  calculatedAt: string | null
  inputEventCursor: string | null
  resultData: Record<string, unknown> | null
  current: boolean
  lastTestedAt: string | null
}

export interface AlgorithmComparisonItem {
  userWordId: string
  wordId: string | null
  wordSpelling: string | null
  abilityType: string
  resultA: AlgorithmResult | null
  resultB: AlgorithmResult | null
  predictedRetentionDelta: number | null
  halfLifeDelta: number | null
  confidenceDelta: number | null
}

export interface AlgorithmComparison {
  versionA: AlgorithmVersion
  versionB: AlgorithmVersion
  totalItems: number
  items: AlgorithmComparisonItem[]
}

export interface Recalculation {
  algorithmVersionId: string
  algorithmName: string
  version: string
  algorithmActive: boolean
  userWordCount: number
  abilityCount: number
  resultCount: number
  calculatedAt: string
}

export interface AlgorithmResultQuery {
  algorithmVersionId?: string
  userWordId?: string
  abilityType?: string
  page?: number
  size?: number
}

export type ReviewPlanType = 'FIRST_LEARNING' | 'REVIEW'
export type ReviewPlanStatus = 'ACTIVE' | 'SUPERSEDED' | 'CANCELLED'
export type ReviewTaskStatus = 'PENDING' | 'COMPLETED'

export interface ReviewPlan {
  id: string
  userId: string
  algorithmVersionId: string
  algorithmName: string | null
  algorithmVersion: string | null
  planType: ReviewPlanType
  status: ReviewPlanStatus
  generatedAt: string | null
  createdAt: string | null
  planData: Record<string, unknown>
  taskCount: number
  pendingTaskCount: number
  completedTaskCount: number
  nextScheduledAt: string | null
}

export interface ReviewTask {
  id: string
  planId: string
  userWordId: string
  wordId: string
  wordSpelling: string | null
  abilityType: string
  scheduledAt: string | null
  priority: number
  status: ReviewTaskStatus
  createdAt: string | null
}

export interface LearningEventCommand {
  eventType: string
  sessionId?: string
  sessionRunId?: string
  wordId?: string
  eventData?: Record<string, unknown>
}

export interface LocalUser {
  id: string
  username: string
}

export interface UserSettings {
  learningWordLimit: number
  reviewWordLimit: number
  reviewTaskLimit: number
  minWordLimit: number
  maxWordLimit: number
}

export interface UpdateSettingsPayload {
  learningWordLimit: number
  reviewWordLimit: number
  reviewTaskLimit: number
}
