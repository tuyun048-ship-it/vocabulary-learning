<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowDown,
  ArrowRight,
  CircleCheck,
  Clock,
  Reading,
  Refresh,
  RefreshLeft,
  SwitchButton,
  VideoPause,
  VideoPlay,
  View,
} from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import QuestionInput from '@/components/QuestionInput.vue'
import WordHeader from '@/components/WordHeader.vue'
import { completeSession, completeWord, exitSession, pauseSession, restartSession, resumeSession, startFirstSession, startRemedial, startReviewSession } from '@/api/learning'
import { getCurrentSession, getCurrentWord, getSessionDetail } from '@/api/learning'
import { getNextQuestion, startQuestion, submitAnswer } from '@/api/questions'
import { recordEvent } from '@/api/events'
import { getErrorMessage, isApiError } from '@/api/http'
import { newIdempotencyKey } from '@/utils/id'
import {
  buildAnswerPayload,
  emptyQuestionAnswer,
  formatAnswerValue,
  isQuestionAnswerComplete,
} from '@/utils/question'
import {
  formatDateTime,
  formatDuration,
  formatProgress,
  formatRetention,
} from '@/utils/format'
import {
  questionTypeLabel,
  questionTypeTag,
  sessionStatusLabel,
  sessionStatusTag,
  sessionTypeLabel,
  sessionWordStatusLabel,
  sessionWordStatusTag,
  targetAbilityLabel,
} from '@/utils/labels'
import type {
  CurrentWord,
  Pronunciation,
  Question,
  QuestionAnswer,
  QuestionAttemptResult,
  SessionDetail,
} from '@/types/api'

const route = useRoute()
const router = useRouter()

const session = ref<SessionDetail | null>(null)
const currentWord = ref<CurrentWord | null>(null)
const question = ref<Question | null>(null)
const result = ref<QuestionAttemptResult | null>(null)
const attemptId = ref<string | null>(null)
const startedAt = ref<number | null>(null)
const answer = ref<QuestionAnswer>(emptyQuestionAnswer())
const noQuestion = ref(false)
const allWordsComplete = ref(false)

const loading = ref(true)
const errorMessage = ref('')
const currentWordLoading = ref(false)
const questionLoading = ref(false)
const remedialStarting = ref(false)
const starting = ref(false)
const startingQuestion = ref(false)
const submitting = ref(false)
const completingWord = ref(false)
const completingSession = ref(false)
const actionLoading = ref(false)

const isActive = computed(() => session.value?.status === 'ACTIVE')
const isPausedOrExited = computed(
  () => session.value?.status === 'PAUSED' || session.value?.status === 'EXITED',
)
const isCompleted = computed(() => session.value?.status === 'COMPLETED')
const currentWordExamples = computed(
  () => currentWord.value?.word.examples.slice(0, 2) ?? [],
)
const questionPrompt = computed(
  () => question.value?.questionContent.prompt || '请完成下面的题目',
)

const canSubmit = computed(() => {
  if (!question.value || result.value || !attemptId.value) return false
  return isQuestionAnswerComplete(question.value, answer.value)
})

let autoAdvanceTimer: number | undefined

function clearAutoAdvance() {
  if (autoAdvanceTimer !== undefined) {
    window.clearTimeout(autoAdvanceTimer)
    autoAdvanceTimer = undefined
  }
}

function scheduleAutoAdvance(action: () => Promise<void>, delay: number) {
  clearAutoAdvance()
  autoAdvanceTimer = window.setTimeout(() => {
    autoAdvanceTimer = undefined
    if (!session.value) return
    void action()
  }, delay)
}

function resetQuestionState() {
  clearAutoAdvance()
  question.value = null
  result.value = null
  attemptId.value = null
  startedAt.value = null
  answer.value = emptyQuestionAnswer()
  noQuestion.value = false
}

function applySession(detail: SessionDetail) {
  session.value = detail
  currentWord.value = null
  resetQuestionState()
  allWordsComplete.value = false
  if (detail.status === 'ACTIVE' && detail.completedWords < detail.totalWords) {
    void loadCurrentWord()
    return
  }
  if (detail.status === 'ACTIVE') {
    if (detail.phase === 'BASE' && !remedialStarting.value) {
      void enterRemedial(detail.id)
      return
    }
    allWordsComplete.value = true
  }
}

async function enterRemedial(sessionId: string) {
  if (remedialStarting.value) return
  remedialStarting.value = true
  try {
    const detail = await startRemedial(sessionId)
    applySession(detail)
  } catch (error) {
    if (isApiError(error, 'LEARN_SESSION_RESTART_REQUIRED')) {
      await handleRestartRequired()
    } else if (isApiError(error, 'LEARN_SESSION_INVALID_STATE')) {
      await refreshSession()
    } else {
      errorMessage.value = getErrorMessage(error)
      allWordsComplete.value = true
    }
  } finally {
    remedialStarting.value = false
  }
}

async function loadCurrentWord() {
  if (!session.value) return
  currentWordLoading.value = true
  currentWord.value = null
  resetQuestionState()
  try {
    const word = await getCurrentWord(session.value.id)
    currentWord.value = word
    recordWordView(word)
    await loadNextQuestion()
  } catch (error) {
    if (isApiError(error, 'LEARN_SESSION_RESTART_REQUIRED')) {
      await handleRestartRequired()
    } else if (isApiError(error, 'LEARN_SESSION_INVALID_STATE')) {
      if (session.value && session.value.completedWords >= session.value.totalWords) {
        allWordsComplete.value = true
        currentWord.value = null
      } else {
        errorMessage.value = getErrorMessage(error)
      }
    } else if (isApiError(error, 'LEARN_SESSION_ALREADY_FINISHED')) {
      await refreshSession()
    } else {
      errorMessage.value = getErrorMessage(error)
    }
  } finally {
    currentWordLoading.value = false
  }
}

async function loadNextQuestion() {
  if (!session.value) return
  questionLoading.value = true
  resetQuestionState()
  try {
    question.value = await getNextQuestion(session.value.id)
    noQuestion.value = false
    await startQuestionRequest(false)
  } catch (error) {
    if (isApiError(error, 'QUESTION_NOT_AVAILABLE')) {
      question.value = null
      noQuestion.value = true
      scheduleAutoAdvance(finishCurrentWord, 800)
    } else if (isApiError(error, 'LEARN_SESSION_RESTART_REQUIRED')) {
      await handleRestartRequired()
    } else if (isApiError(error, 'LEARN_SESSION_INVALID_STATE')) {
      await refreshSession()
    } else {
      errorMessage.value = getErrorMessage(error)
    }
  } finally {
    questionLoading.value = false
  }
}

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const id = typeof route.params.sessionId === 'string' ? route.params.sessionId : null
    const detail = id ? await getSessionDetail(id) : await getCurrentSession()
    session.value = detail
    applySession(detail)
  } catch (error) {
    if (isApiError(error, 'LEARN_SESSION_NOT_FOUND')) {
      session.value = null
      currentWord.value = null
      resetQuestionState()
    } else {
      session.value = null
      currentWord.value = null
      resetQuestionState()
      errorMessage.value = getErrorMessage(error)
    }
  } finally {
    loading.value = false
  }
}

async function refreshSession() {
  if (!session.value) return
  const detail = await getSessionDetail(session.value.id)
  applySession(detail)
}

async function handleRestartRequired() {
  ElMessage.warning('学习单元因超过 5 分钟无活动已重新开始，已刷新当前进度')
  try {
    await refreshSession()
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

function recordWordView(word: CurrentWord) {
  void recordEvent({
    eventType: 'WORD_VIEW',
    sessionId: word.sessionId,
    sessionRunId: word.sessionRunId,
    wordId: word.word.id,
    eventData: { source: 'learning' },
  }).catch(() => undefined)
}

function handlePlay(pronunciation: Pronunciation) {
  if (!pronunciation.audioUrl) {
    ElMessage.info('该发音暂无音频文件')
    return
  }
  const audio = new Audio(pronunciation.audioUrl)
  void audio
    .play()
    .then(() => {
      if (!currentWord.value) return
      void recordEvent({
        eventType: 'AUDIO_PLAY',
        sessionId: currentWord.value.sessionId,
        sessionRunId: currentWord.value.sessionRunId,
        wordId: currentWord.value.word.id,
        eventData: {
          source: 'learning',
          accent: pronunciation.accent,
          audioUrl: pronunciation.audioUrl,
        },
      }).catch(() => undefined)
    })
    .catch(() => {
      ElMessage.error('音频播放失败，请检查音频资源')
    })
}

async function startFirst() {
  if (starting.value) return
  starting.value = true
  try {
    const detail = await startFirstSession()
    ElMessage.success('首次学习单元已创建')
    await router.push(`/learn/${detail.id}`)
  } catch (error) {
    if (isApiError(error, 'LEARN_SESSION_ALREADY_ACTIVE')) {
      ElMessage.warning('已经有一个未完成的学习单元')
      await load()
    } else {
      ElMessage.error(getErrorMessage(error))
    }
  } finally {
    starting.value = false
  }
}

async function startReview() {
  if (starting.value) return
  starting.value = true
  try {
    const detail = await startReviewSession()
    ElMessage.success('复习单元已创建')
    await router.push(`/learn/${detail.id}`)
  } catch (error) {
    if (isApiError(error, 'LEARN_SESSION_ALREADY_ACTIVE')) {
      ElMessage.warning('已经有一个未完成的学习单元')
      await load()
    } else if (isApiError(error, 'COMMON_STATE_CONFLICT')) {
      ElMessage.warning('还没有可复习的单词，先完成一次首次学习吧')
    } else {
      ElMessage.error(getErrorMessage(error))
    }
  } finally {
    starting.value = false
  }
}

async function startQuestionRequest(retry: boolean) {
  if (!session.value || !currentWord.value || !question.value || startingQuestion.value) {
    return
  }
  clearAutoAdvance()
  startingQuestion.value = true
  try {
    const started = await startQuestion(question.value.id, {
      sessionId: session.value.id,
      sessionRunId: currentWord.value.sessionRunId,
      retry,
    })
    attemptId.value = started.attemptId
    startedAt.value = started.startedAt
      ? new Date(started.startedAt).getTime()
      : Date.now()
    question.value = started.question
    result.value = null
    answer.value = emptyQuestionAnswer()
  } catch (error) {
    if (isApiError(error, 'QUESTION_ALREADY_SUBMITTED')) {
      await loadNextQuestion()
    } else if (isApiError(error, 'QUESTION_NOT_AVAILABLE')) {
      question.value = null
      noQuestion.value = true
      scheduleAutoAdvance(finishCurrentWord, 800)
    } else if (isApiError(error, 'LEARN_SESSION_RESTART_REQUIRED')) {
      await handleRestartRequired()
    } else if (isApiError(error, 'LEARN_SESSION_INVALID_STATE')) {
      await refreshSession()
    } else {
      ElMessage.error(getErrorMessage(error))
    }
  } finally {
    startingQuestion.value = false
  }
}

async function retryCurrentQuestion() {
  clearAutoAdvance()
  await startQuestionRequest(true)
}

async function submit() {
  if (!session.value || !currentWord.value || !question.value || !canSubmit.value || submitting.value) {
    return
  }
  const payload = buildAnswerPayload(answer.value)

  submitting.value = true
  try {
    result.value = await submitAnswer(question.value.id, {
      sessionId: session.value.id,
      sessionRunId: currentWord.value.sessionRunId,
      answer: payload,
      activeDurationMs: startedAt.value
        ? Math.max(1, Date.now() - startedAt.value)
        : undefined,
      idempotencyKey: newIdempotencyKey('answer'),
    })
    if (result.value.isCorrect === true) {
      scheduleAutoAdvance(nextQuestion, 650)
    } else if (result.value.retryAvailable === true) {
      scheduleAutoAdvance(retryCurrentQuestion, 1400)
    } else {
      scheduleAutoAdvance(nextQuestion, 1500)
    }
  } catch (error) {
    if (isApiError(error, 'LEARN_SESSION_RESTART_REQUIRED')) {
      await handleRestartRequired()
    } else if (isApiError(error, 'QUESTION_ALREADY_SUBMITTED')) {
      await loadNextQuestion()
    } else if (isApiError(error, 'LEARN_SESSION_INVALID_STATE')) {
      await refreshSession()
    } else {
      ElMessage.error(getErrorMessage(error))
    }
  } finally {
    submitting.value = false
  }
}

async function nextQuestion() {
  clearAutoAdvance()
  await loadNextQuestion()
}

async function finishCurrentWord() {
  if (!session.value || !currentWord.value || completingWord.value) return
  clearAutoAdvance()
  completingWord.value = true
  try {
    await completeWord(session.value.id, currentWord.value.word.id)
    ElMessage.success('当前单词已完成')
    await refreshSession()
  } catch (error) {
    if (isApiError(error, 'LEARN_SESSION_RESTART_REQUIRED')) {
      await handleRestartRequired()
    } else if (isApiError(error, 'LEARN_SESSION_INVALID_STATE')) {
      await refreshSession()
    } else {
      ElMessage.error(getErrorMessage(error))
    }
  } finally {
    completingWord.value = false
  }
}

async function confirmAction(
  message: string,
  title: string,
  type: 'warning' | 'success' = 'warning',
) {
  try {
    await ElMessageBox.confirm(message, title, {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type,
    })
    return true
  } catch {
    return false
  }
}

async function finishSession() {
  if (!session.value || completingSession.value) return
  const confirmed = await confirmAction(
    '完成后会计算本单元的记忆状态，并生成下一版复习计划。确定完成学习单元吗？',
    '完成学习单元',
    'success',
  )
  if (!confirmed) return
  completingSession.value = true
  try {
    const detail = await completeSession(
      session.value.id,
      newIdempotencyKey('complete'),
    )
    session.value = detail
    currentWord.value = null
    resetQuestionState()
    allWordsComplete.value = false
    ElMessage.success('学习单元已完成，复习计划已生成')
  } catch (error) {
    if (isApiError(error, 'LEARN_SESSION_RESTART_REQUIRED')) {
      await handleRestartRequired()
    } else if (isApiError(error, 'LEARN_WORD_NOT_COMPLETED')) {
      ElMessage.warning('还有单词没有完成，请先完成全部单词')
      await refreshSession()
    } else if (isApiError(error, 'LEARN_SESSION_INVALID_STATE')) {
      await refreshSession()
    } else {
      ElMessage.error(getErrorMessage(error))
    }
  } finally {
    completingSession.value = false
  }
}

async function pauseLearning() {
  if (!session.value || actionLoading.value) return
  actionLoading.value = true
  try {
    const detail = await pauseSession(session.value.id)
    applySession(detail)
    ElMessage.success('已暂停学习')
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    actionLoading.value = false
  }
}

async function resumeLearning() {
  if (!session.value || actionLoading.value) return
  actionLoading.value = true
  try {
    const detail = await resumeSession(session.value.id)
    applySession(detail)
    ElMessage.success('已恢复学习')
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    actionLoading.value = false
  }
}

async function exitLearning() {
  if (!session.value || actionLoading.value) return
  const confirmed = await confirmAction(
    '退出后当前进度会保留，5 分钟内可以继续；超过 5 分钟会按规则重新开始。确定退出学习吗？',
    '退出学习',
  )
  if (!confirmed) return
  actionLoading.value = true
  try {
    await exitSession(session.value.id, newIdempotencyKey('exit'))
    ElMessage.success('已退出学习，进度已保留')
    await router.push('/')
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    actionLoading.value = false
  }
}

async function restartLearning() {
  if (!session.value || actionLoading.value) return
  const confirmed = await confirmAction(
    '重新开始会结束当前运行实例并重置本单元进度，历史答题记录会保留。确定重新开始吗？',
    '重新开始学习',
  )
  if (!confirmed) return
  actionLoading.value = true
  try {
    const detail = await restartSession(
      session.value.id,
      newIdempotencyKey('restart'),
      '用户主动重新开始',
    )
    applySession(detail)
    ElMessage.success('学习单元已重新开始')
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    actionLoading.value = false
  }
}

function handleMoreCommand(command: string | number | object) {
  if (command === 'exit') {
    void exitLearning()
  } else if (command === 'restart') {
    void restartLearning()
  }
}

function openWordDetail(wordId: string) {
  void router.push(`/words/${wordId}`)
}

function goReview() {
  void router.push('/review')
}

function goHome() {
  void router.push('/')
}

function goWords() {
  void router.push('/words')
}

onMounted(() => {
  void load()
})

onBeforeUnmount(() => {
  clearAutoAdvance()
})

watch(
  () => route.params.sessionId,
  () => {
    void load()
  },
)
</script>

<template>
  <div class="page-stack">
    <PageHeading
      title="学习"
      description="完成单词和答题，单元完成后会自动更新记忆状态并生成复习计划。"
      back-to="/"
    >
      <template #actions>
        <el-button :loading="loading" @click="load">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
      </template>
    </PageHeading>

    <el-skeleton v-if="loading" :rows="10" animated />

    <template v-else-if="session">
      <el-alert
        v-if="errorMessage"
        type="error"
        :title="errorMessage"
        :closable="false"
        show-icon
      >
        <template #default>
          <el-button size="small" @click="load">重试</el-button>
        </template>
      </el-alert>

      <el-card shadow="never" class="section-card session-header-card">
        <div class="session-header-top">
          <div class="session-header-main">
            <div class="tag-row">
              <el-tag :type="sessionStatusTag(session.status)" effect="light" round>
                {{ sessionStatusLabel(session.status) }}
              </el-tag>
              <el-tag type="info" effect="plain" round>
                {{ sessionTypeLabel(session.sessionType) }}
              </el-tag>
              <el-tag v-if="session.phase === 'REMEDIAL'" type="warning" effect="light" round>
                错题回炉
              </el-tag>
              <span v-if="session.currentRun" class="text-muted run-note">
                运行实例 #{{ session.currentRun.runNumber }}
              </span>
            </div>

            <div class="session-progress-row">
              <el-progress
                :percentage="session.progressPercent"
                :stroke-width="10"
                :show-text="false"
              />
              <span class="session-progress-text">
                {{ formatProgress(session.progressPercent) }} ·
                {{ session.completedWords }} / {{ session.totalWords }}
              </span>
            </div>

            <div class="session-meta">
              <span>
                <el-icon><Clock /></el-icon>
                最近活动 {{ formatDateTime(session.lastActiveAt) }}
              </span>
              <span v-if="session.currentSequenceNo">
                当前序号 #{{ session.currentSequenceNo }}
              </span>
            </div>
          </div>

          <div class="session-actions">
            <el-button
              v-if="isPausedOrExited"
              type="primary"
              :loading="actionLoading"
              @click="resumeLearning"
            >
              <el-icon><VideoPlay /></el-icon>
              继续学习
            </el-button>
            <el-button
              v-else-if="isActive"
              :loading="actionLoading"
              @click="pauseLearning"
            >
              <el-icon><VideoPause /></el-icon>
              暂停
            </el-button>

            <el-dropdown
              v-if="!isCompleted"
              trigger="click"
              @command="handleMoreCommand"
            >
              <el-button :loading="actionLoading">
                更多
                <el-icon class="el-icon--right"><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="restart">
                    <el-icon><RefreshLeft /></el-icon>
                    重新开始
                  </el-dropdown-item>
                  <el-dropdown-item command="exit" divided>
                    <el-icon><SwitchButton /></el-icon>
                    退出学习
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </el-card>

      <el-alert
        v-if="isPausedOrExited"
        type="warning"
        :title="session.status === 'PAUSED' ? '学习单元已暂停' : '你已退出当前学习'"
        :closable="false"
        show-icon
      >
        <template #default>
          <div class="banner-content">
            <div>5 分钟内继续学习可以保留当前进度；超过 5 分钟会自动重新开始。</div>
            <div class="banner-action">
              <el-button type="primary" :loading="actionLoading" @click="resumeLearning">
                继续学习
              </el-button>
            </div>
          </div>
        </template>
      </el-alert>

      <el-result
        v-else-if="isCompleted"
        icon="success"
        title="学习单元已完成"
        sub-title="系统已自动更新记忆状态并生成下一版复习计划。"
      >
        <template #extra>
          <el-button type="primary" @click="goReview">查看复习计划</el-button>
          <el-button @click="goHome">返回首页</el-button>
        </template>
      </el-result>

      <el-result
        v-else-if="allWordsComplete"
        icon="success"
        title="所有单词已完成"
        sub-title="完成单元后会自动计算记忆状态并生成下一版复习计划。"
      >
        <template #extra>
          <el-button
            type="primary"
            :loading="completingSession"
            @click="finishSession"
          >
            <el-icon><CircleCheck /></el-icon>
            完成学习单元
          </el-button>
        </template>
      </el-result>

      <el-row v-else :gutter="18">
        <el-col :xs="24" :lg="16">
          <el-card v-if="currentWordLoading" shadow="never" class="section-card">
            <el-skeleton :rows="7" animated />
          </el-card>

          <template v-else-if="currentWord">
            <el-card shadow="never" class="section-card current-word-card">
              <WordHeader :word="currentWord.word" compact @play="handlePlay" />

              <div v-if="currentWordExamples.length" class="learning-examples">
                <div class="learning-examples-title">例句</div>
                <div
                  v-for="example in currentWordExamples"
                  :key="example.id"
                  class="learning-example"
                >
                  <div class="learning-example-en">{{ example.sentenceEn }}</div>
                  <div v-if="example.sentenceZh" class="learning-example-zh">
                    {{ example.sentenceZh }}
                  </div>
                </div>
              </div>

              <div class="current-word-footer">
                <el-tag
                  :type="sessionWordStatusTag(currentWord.status)"
                  effect="plain"
                  round
                >
                  {{ sessionWordStatusLabel(currentWord.status) }}
                </el-tag>
                <el-button
                  text
                  type="primary"
                  @click="openWordDetail(currentWord.word.id)"
                >
                  <el-icon><View /></el-icon>
                  查看词库详情
                </el-button>
              </div>
            </el-card>

            <el-card shadow="never" class="section-card question-card">
              <template #header>
                <div class="question-header">
                  <div>
                    <h2 class="section-title">答题</h2>
                    <p class="section-subtitle">完成题目后会自动记录答题结果</p>
                  </div>
                  <div v-if="question" class="question-tags">
                    <el-tag
                      :type="questionTypeTag(question.questionType)"
                      effect="plain"
                      round
                    >
                      {{ questionTypeLabel(question.questionType) }}
                    </el-tag>
                    <el-tag type="info" effect="plain" round>
                      {{ targetAbilityLabel(question.targetAbility) }}
                    </el-tag>
                  </div>
                </div>
              </template>

              <el-skeleton v-if="questionLoading" :rows="4" animated />

              <template v-else-if="noQuestion">
                <el-alert
                  type="success"
                  :closable="false"
                  show-icon
                  title="本词的题目已完成"
                  description="可以完成当前单词，继续下一个单词。"
                />
                <div class="question-footer">
                  <el-button
                    type="primary"
                    :loading="completingWord"
                    @click="finishCurrentWord"
                  >
                    <el-icon><CircleCheck /></el-icon>
                    完成当前单词
                  </el-button>
                </div>
              </template>

              <template v-else-if="question">
                <div class="question-prompt">{{ questionPrompt }}</div>
                <div v-if="question.questionContent.meaningZh" class="question-meaning">
                  {{ question.questionContent.meaningZh }}
                </div>

                <template v-if="!result">
                  <QuestionInput
                    v-if="attemptId"
                    :key="`${question.id}-${attemptId}`"
                    v-model="answer"
                    :question="question"
                  />
                  <div v-else class="question-start-hint">正在准备答题…</div>

                  <div class="question-footer">
                    <el-button
                      v-if="attemptId"
                      type="primary"
                      size="large"
                      :loading="submitting"
                      :disabled="!canSubmit"
                      @click="submit"
                    >
                      提交答案
                    </el-button>
                  </div>
                </template>

                <template v-else>
                  <el-alert
                    :type="result.isCorrect ? 'success' : 'error'"
                    :title="result.isCorrect ? '回答正确' : '回答错误'"
                    :closable="false"
                    show-icon
                    class="result-alert"
                  />

                  <el-descriptions
                    :column="2"
                    border
                    size="small"
                    class="result-descriptions"
                  >
                    <el-descriptions-item label="你的答案">
                      {{ formatAnswerValue(result.answerContent) }}
                    </el-descriptions-item>
                    <el-descriptions-item label="正确答案">
                      {{ formatAnswerValue(result.correctAnswer) }}
                    </el-descriptions-item>
                    <el-descriptions-item label="完成度">
                      {{ formatRetention(result.completionRate) }}
                    </el-descriptions-item>
                    <el-descriptions-item label="答题耗时">
                      {{ formatDuration(result.activeDurationMs) }}
                    </el-descriptions-item>
                  </el-descriptions>

                  <div v-if="result.evidenceEligible === false" class="retry-note">
                    本次即时重试不参与记忆算法证据。
                  </div>

                  <div class="question-footer">
                    <el-button
                      v-if="result.isCorrect === false && result.retryAvailable === true"
                      type="primary"
                      plain
                      :loading="startingQuestion"
                      @click="retryCurrentQuestion"
                    >
                      再试一次
                    </el-button>
                    <el-button
                      type="primary"
                      :loading="questionLoading"
                      @click="nextQuestion"
                    >
                      下一题
                      <el-icon class="el-icon--right"><ArrowRight /></el-icon>
                    </el-button>
                  </div>
                </template>
              </template>

              <el-empty v-else description="正在准备题目" :image-size="60" />
            </el-card>
          </template>

          <el-empty v-else description="当前没有可学习的单词" :image-size="70">
            <el-button
              type="primary"
              :loading="currentWordLoading"
              @click="refreshSession"
            >
              刷新单元
            </el-button>
          </el-empty>
        </el-col>

        <el-col :xs="24" :lg="8">
          <el-card shadow="never" class="section-card session-words-card">
            <template #header>
              <div>
                <h2 class="section-title">单元单词</h2>
                <p class="section-subtitle">
                  已完成 {{ session.completedWords }} / {{ session.totalWords }}
                </p>
              </div>
            </template>

            <div class="session-word-list">
              <button
                v-for="word in session.words"
                :key="word.id"
                type="button"
                class="session-word-item"
                :class="{
                  'session-word-item--active':
                    currentWord?.sessionWordId === word.id,
                }"
                @click="openWordDetail(word.word.id)"
              >
                <span class="session-word-index">{{ word.sequenceNo }}</span>
                <span class="session-word-main">
                  <span class="session-word-spelling">{{ word.word.spelling }}</span>
                  <span class="session-word-meaning">
                    {{ word.word.primaryMeaningZh || '—' }}
                  </span>
                </span>
                <el-tag
                  :type="sessionWordStatusTag(word.status)"
                  effect="plain"
                  size="small"
                  round
                >
                  {{ sessionWordStatusLabel(word.status) }}
                </el-tag>
              </button>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </template>

    <template v-else>
      <el-alert
        v-if="errorMessage"
        type="error"
        :title="errorMessage"
        :closable="false"
        show-icon
      >
        <template #default>
          <el-button size="small" @click="load">重试</el-button>
        </template>
      </el-alert>

      <el-card shadow="never" class="section-card session-empty-card">
        <el-empty description="当前没有进行中的学习单元" :image-size="100">
          <div class="empty-actions">
            <el-button type="primary" :loading="starting" @click="startFirst">
              <el-icon><Reading /></el-icon>
              开始首次学习
            </el-button>
            <el-button :loading="starting" @click="startReview">开始复习</el-button>
            <el-button text @click="goWords">浏览词库</el-button>
          </div>
        </el-empty>
      </el-card>
    </template>
  </div>
</template>

<style scoped>
.session-header-card :deep(.el-card__body) {
  padding: 18px 20px;
}

.session-header-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
}

.session-header-main {
  flex: 1;
  min-width: 0;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.run-note {
  font-size: 12px;
}

.session-progress-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 14px;
}

.session-progress-row .el-progress {
  flex: 1;
}

.session-progress-text {
  flex-shrink: 0;
  color: #606266;
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}

.session-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 18px;
  margin-top: 12px;
  color: #909399;
  font-size: 12px;
}

.session-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.session-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
  flex-shrink: 0;
}

.banner-content {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.banner-action {
  margin-top: 0;
}

.current-word-card {
  border: 1px solid #d9ecff;
}

.current-word-card :deep(.el-card__body) {
  padding: 20px 22px;
}

.current-word-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid #ebeef5;
}

.learning-examples {
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
}

.learning-examples-title {
  margin-bottom: 10px;
  color: #606266;
  font-size: 12px;
  font-weight: 600;
}

.learning-example {
  padding-left: 12px;
  border-left: 3px solid #c6e2ff;
}

.learning-example + .learning-example {
  margin-top: 12px;
}

.learning-example-en {
  color: #303133;
  font-size: 13px;
  line-height: 1.7;
}

.learning-example-zh {
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
  line-height: 1.5;
}

.question-card {
  margin-top: 18px;
  border-color: #ebeef5;
}

.question-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.question-tags {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 6px;
}

.question-prompt {
  color: #303133;
  font-size: 17px;
  font-weight: 500;
  line-height: 1.7;
}

.question-meaning {
  margin-top: 6px;
  color: #909399;
  font-size: 13px;
}

.question-start-hint {
  margin-top: 16px;
  padding: 12px 14px;
  border-radius: 6px;
  background: #f5f7fa;
  color: #606266;
  font-size: 13px;
  line-height: 1.6;
}

.question-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 20px;
}

.option-group {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 10px;
  margin-top: 18px;
}

.option-radio {
  width: 100%;
  height: auto;
  min-height: 44px;
  margin-right: 0;
  padding: 10px 14px;
  border-radius: 6px;
}

.option-radio :deep(.el-radio__label) {
  font-size: 15px;
}

.spelling-hint {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 32px;
  margin: 16px 0 10px;
}

.result-alert {
  margin-bottom: 16px;
}

.retry-note {
  margin-top: 12px;
  padding: 8px 12px;
  border-radius: 4px;
  background: #fdf6ec;
  color: #e6a23c;
  font-size: 12px;
}

.result-descriptions {
  margin-top: 4px;
}

.session-words-card {
  position: sticky;
  top: 16px;
}

.session-word-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.session-word-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 9px 8px;
  border: 1px solid transparent;
  border-radius: 6px;
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
  transition: background 0.16s ease;
}

.session-word-item:hover {
  background: #f5f7fa;
}

.session-word-item--active {
  border-color: #d9ecff;
  background: #ecf5ff;
}

.session-word-index {
  flex-shrink: 0;
  width: 22px;
  color: #c0c4cc;
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}

.session-word-main {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
}

.session-word-spelling {
  color: #303133;
  font-size: 13px;
  font-weight: 600;
}

.session-word-meaning {
  margin-top: 2px;
  overflow: hidden;
  color: #909399;
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-empty-card :deep(.el-card__body) {
  padding: 40px 20px;
}

.empty-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
}

@media (max-width: 1000px) {
  .session-words-card {
    position: static;
  }
}

@media (max-width: 720px) {
  .session-header-top {
    flex-direction: column;
  }

  .session-actions {
    justify-content: flex-start;
  }

  .question-header {
    flex-direction: column;
  }

  .question-tags {
    justify-content: flex-start;
  }

  .question-prompt {
    font-size: 16px;
  }
}
</style>
