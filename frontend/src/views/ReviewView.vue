<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Calendar, CircleCheck, Reading, Refresh } from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import { getCurrentSession, startReviewSession } from '@/api/learning'
import {
  completeReviewTask,
  getCurrentReviewPlan,
  getReviewTasks,
} from '@/api/reviews'
import { rebuildReviewPlan } from '@/api/reviews'
import { getErrorMessage, isApiError } from '@/api/http'
import { newIdempotencyKey } from '@/utils/id'
import { formatDateTime, formatPriority } from '@/utils/format'
import {
  reviewPlanStatusLabel,
  reviewPlanStatusTag,
  reviewPlanTypeLabel,
  reviewTaskStatusLabel,
  reviewTaskStatusTag,
  targetAbilityLabel,
} from '@/utils/labels'
import type { ReviewPlan, ReviewTask } from '@/types/api'

const router = useRouter()
const plan = ref<ReviewPlan | null>(null)
const tasks = ref<ReviewTask[]>([])
const loading = ref(true)
const errorMessage = ref('')
const startingReview = ref(false)
const rebuilding = ref(false)
const completingTaskId = ref<string | null>(null)

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    plan.value = await getCurrentReviewPlan()
    tasks.value = await getReviewTasks(plan.value.id)
  } catch (error) {
    if (isApiError(error, 'REVIEW_PLAN_NOT_FOUND')) {
      plan.value = null
      tasks.value = []
    } else {
      plan.value = null
      tasks.value = []
      errorMessage.value = getErrorMessage(error)
    }
  } finally {
    loading.value = false
  }
}

async function startReview() {
  if (startingReview.value) return
  startingReview.value = true
  try {
    const session = await startReviewSession()
    ElMessage.success('复习单元已创建')
    await router.push(`/learn/${session.id}`)
  } catch (error) {
    if (isApiError(error, 'LEARN_SESSION_ALREADY_ACTIVE')) {
      ElMessage.warning('已经有一个未完成的学习单元')
      try {
        const current = await getCurrentSession()
        await router.push(`/learn/${current.id}`)
      } catch {
        await load()
      }
    } else if (isApiError(error, 'COMMON_STATE_CONFLICT')) {
      ElMessage.warning('还没有可复习的单词，先完成一次首次学习吧')
    } else {
      ElMessage.error(getErrorMessage(error))
    }
  } finally {
    startingReview.value = false
  }
}

async function rebuild() {
  if (rebuilding.value) return
  try {
    await ElMessageBox.confirm(
      '重新生成会保留历史计划，并把当前计划替换为新的复习安排。确定重新生成吗？',
      '重新生成复习计划',
      {
        confirmButtonText: '重新生成',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
  } catch {
    return
  }
  rebuilding.value = true
  try {
    const nextPlan = await rebuildReviewPlan()
    ElMessage.success('新的复习计划已生成')
    plan.value = nextPlan
    tasks.value = await getReviewTasks(nextPlan.id)
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    rebuilding.value = false
  }
}

async function completeTask(row: unknown) {
  const task = row as ReviewTask
  if (task.status === 'COMPLETED' || completingTaskId.value) return
  completingTaskId.value = task.id
  try {
    await completeReviewTask(task.id, newIdempotencyKey('review-task'))
    ElMessage.success('复习任务已完成')
    await load()
  } catch (error) {
    if (isApiError(error, 'REVIEW_TASK_ALREADY_COMPLETED')) {
      ElMessage.info('这个复习任务已经完成了')
      await load()
    } else {
      ElMessage.error(getErrorMessage(error))
    }
  } finally {
    completingTaskId.value = null
  }
}

function openWord(wordId: string) {
  void router.push(`/words/${wordId}`)
}

function goLearn() {
  void router.push('/learn')
}

function goHome() {
  void router.push('/')
}

onMounted(() => {
  void load()
})
</script>

<template>
  <div class="page-stack">
    <PageHeading
      title="复习"
      description="根据记忆状态安排下一轮复习任务，优先处理更接近遗忘的内容。"
    >
      <template #actions>
        <el-button
          type="primary"
          :loading="startingReview"
          @click="startReview"
        >
          <el-icon><Reading /></el-icon>
          开始复习
        </el-button>
        <el-button
          v-if="plan"
          :loading="rebuilding"
          @click="rebuild"
        >
          <el-icon><Refresh /></el-icon>
          重新生成计划
        </el-button>
      </template>
    </PageHeading>

    <el-skeleton v-if="loading" :rows="9" animated />

    <template v-else-if="plan">
      <el-alert
        v-if="errorMessage"
        type="error"
        :title="errorMessage"
        :closable="false"
        show-icon
      />

      <el-card shadow="never" class="section-card plan-summary-card">
        <template #header>
          <div class="plan-header">
            <div>
              <h2 class="section-title">当前复习计划</h2>
              <p class="section-subtitle">
                {{ reviewPlanTypeLabel(plan.planType) }} ·
                {{ plan.algorithmName || '-' }} v{{ plan.algorithmVersion || '-' }}
              </p>
            </div>
            <div class="plan-tags">
              <el-tag :type="reviewPlanStatusTag(plan.status)" effect="light" round>
                {{ reviewPlanStatusLabel(plan.status) }}
              </el-tag>
              <el-tag type="info" effect="plain" round>
                {{ reviewPlanTypeLabel(plan.planType) }}
              </el-tag>
            </div>
          </div>
        </template>

        <div class="plan-stats">
          <div class="plan-stat">
            <div class="plan-stat-value">{{ plan.taskCount }}</div>
            <div class="plan-stat-label">任务总数</div>
          </div>
          <div class="plan-stat">
            <div class="plan-stat-value plan-stat-value--warning">
              {{ plan.pendingTaskCount }}
            </div>
            <div class="plan-stat-label">待复习</div>
          </div>
          <div class="plan-stat">
            <div class="plan-stat-value plan-stat-value--success">
              {{ plan.completedTaskCount }}
            </div>
            <div class="plan-stat-label">已完成</div>
          </div>
          <div class="plan-stat">
            <div class="plan-stat-value plan-stat-value--small">
              {{ formatDateTime(plan.nextScheduledAt) }}
            </div>
            <div class="plan-stat-label">最近计划时间</div>
          </div>
        </div>

        <el-descriptions :column="2" border size="small" class="plan-descriptions">
          <el-descriptions-item label="算法版本">
            {{ plan.algorithmName || '-' }} · v{{ plan.algorithmVersion || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="生成时间">
            {{ formatDateTime(plan.generatedAt) }}
          </el-descriptions-item>
          <el-descriptions-item label="任务上限">
            {{ plan.planData.taskLimit ?? '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="候选状态数">
            {{ plan.planData.candidateCount ?? '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="已选任务">
            {{ plan.planData.selectedCount ?? '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="目标保持率">
            {{ plan.planData.targetRetention ?? '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card shadow="never" class="section-card">
        <template #header>
          <div class="plan-header">
            <div>
              <h2 class="section-title">复习任务</h2>
              <p class="section-subtitle">按优先级从高到低排列</p>
            </div>
            <el-tag type="info" effect="plain" round>
              共 {{ tasks.length }} 个
            </el-tag>
          </div>
        </template>

        <el-table v-if="tasks.length" :data="tasks" row-key="id">
          <el-table-column label="单词" min-width="170">
            <template #default="{ row }">
              <div class="task-word">
                <span class="task-word-spelling">{{ row.wordSpelling || '—' }}</span>
                <el-button link type="primary" @click="openWord(row.wordId)">
                  查看
                </el-button>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="能力" min-width="130">
            <template #default="{ row }">
              <el-tag type="info" effect="plain" round>
                {{ targetAbilityLabel(row.abilityType) }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column label="计划时间" min-width="170">
            <template #default="{ row }">
              <span class="mono">{{ formatDateTime(row.scheduledAt) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="优先级" width="110">
            <template #default="{ row }">
              <span class="mono priority-text">{{ formatPriority(row.priority) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="reviewTaskStatusTag(row.status)" effect="plain" round>
                {{ reviewTaskStatusLabel(row.status) }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="110" fixed="right">
            <template #default="{ row }">
              <el-button
                v-if="row.status === 'PENDING'"
                type="primary"
                link
                :loading="completingTaskId === row.id"
                @click="completeTask(row)"
              >
                <el-icon><CircleCheck /></el-icon>
                完成
              </el-button>
              <span v-else class="text-muted">已完成</span>
            </template>
          </el-table-column>
        </el-table>

        <el-empty
          v-else
          description="当前计划还没有待复习任务"
          :image-size="80"
        >
          <el-button type="primary" @click="goLearn">
            <el-icon><Calendar /></el-icon>
            去学习
          </el-button>
        </el-empty>
      </el-card>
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

      <el-card shadow="never" class="section-card review-empty-card">
        <el-empty
          description="还没有复习计划，完成一次学习后会自动生成"
          :image-size="100"
        >
          <div class="empty-actions">
            <el-button type="primary" @click="goLearn">
              <el-icon><Reading /></el-icon>
              去学习
            </el-button>
            <el-button @click="goHome">返回首页</el-button>
          </div>
        </el-empty>
      </el-card>
    </template>
  </div>
</template>

<style scoped>
.plan-summary-card :deep(.el-card__body) {
  padding: 20px;
}

.plan-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.plan-tags {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 6px;
}

.plan-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.plan-stat {
  padding: 12px 14px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafafa;
}

.plan-stat-value {
  color: #303133;
  font-size: 24px;
  font-weight: 600;
  line-height: 1.2;
}

.plan-stat-value--warning {
  color: #e6a23c;
}

.plan-stat-value--success {
  color: #67c23a;
}

.plan-stat-value--small {
  font-size: 13px;
  font-weight: 500;
  line-height: 1.6;
}

.plan-stat-label {
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
}

.plan-descriptions {
  margin-top: 18px;
}

.task-word {
  display: flex;
  align-items: center;
  gap: 8px;
}

.task-word-spelling {
  color: #303133;
  font-size: 15px;
  font-weight: 600;
}

.priority-text {
  color: #409eff;
  font-weight: 600;
}

.review-empty-card :deep(.el-card__body) {
  padding: 40px 20px;
}

.empty-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
}

@media (max-width: 900px) {
  .plan-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .plan-stat-value--small {
    font-size: 12px;
  }
}

@media (max-width: 720px) {
  .plan-header {
    flex-direction: column;
  }

  .plan-tags {
    justify-content: flex-start;
  }

  .plan-descriptions :deep(.el-descriptions__body) {
    overflow-x: auto;
  }
}
</style>
