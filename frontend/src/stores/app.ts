import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getCurrentSession } from '@/api/learning'
import { getCurrentReviewPlan } from '@/api/reviews'
import { getCurrentAlgorithm } from '@/api/algorithms'
import { getErrorMessage, isApiError } from '@/api/http'
import type {
  AlgorithmVersion,
  LocalUser,
  ReviewPlan,
  SessionDetail,
} from '@/types/api'

export const useAppStore = defineStore('app', () => {
  const localUser = ref<LocalUser>({
    id: '11111111-1111-4111-8111-111111111111',
    username: 'local',
  })
  const currentSession = ref<SessionDetail | null>(null)
  const currentReviewPlan = ref<ReviewPlan | null>(null)
  const currentAlgorithm = ref<AlgorithmVersion | null>(null)
  const loadingSession = ref(false)
  const loadingReviewPlan = ref(false)
  const loadingAlgorithm = ref(false)
  const errorMessage = ref('')

  async function loadCurrentSession() {
    loadingSession.value = true
    try {
      currentSession.value = await getCurrentSession()
    } catch (error) {
      if (isApiError(error, 'LEARN_SESSION_NOT_FOUND')) {
        currentSession.value = null
      } else {
        currentSession.value = null
        errorMessage.value = getErrorMessage(error)
      }
    } finally {
      loadingSession.value = false
    }
  }

  async function loadCurrentReviewPlan() {
    loadingReviewPlan.value = true
    try {
      currentReviewPlan.value = await getCurrentReviewPlan()
    } catch (error) {
      if (isApiError(error, 'REVIEW_PLAN_NOT_FOUND')) {
        currentReviewPlan.value = null
      } else {
        currentReviewPlan.value = null
        errorMessage.value = getErrorMessage(error)
      }
    } finally {
      loadingReviewPlan.value = false
    }
  }

  async function loadCurrentAlgorithm() {
    loadingAlgorithm.value = true
    try {
      currentAlgorithm.value = await getCurrentAlgorithm()
    } catch (error) {
      if (isApiError(error, 'ALGORITHM_NOT_FOUND')) {
        currentAlgorithm.value = null
      } else {
        currentAlgorithm.value = null
        errorMessage.value = getErrorMessage(error)
      }
    } finally {
      loadingAlgorithm.value = false
    }
  }

  async function refreshDashboard() {
    errorMessage.value = ''
    await Promise.all([
      loadCurrentSession(),
      loadCurrentReviewPlan(),
      loadCurrentAlgorithm(),
    ])
  }

  function clearError() {
    errorMessage.value = ''
  }

  return {
    localUser,
    currentSession,
    currentReviewPlan,
    currentAlgorithm,
    loadingSession,
    loadingReviewPlan,
    loadingAlgorithm,
    errorMessage,
    loadCurrentSession,
    loadCurrentReviewPlan,
    loadCurrentAlgorithm,
    refreshDashboard,
    clearError,
  }
})
