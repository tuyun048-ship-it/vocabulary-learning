<script setup lang="ts">
import { computed, onMounted, ref, type Component } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowRight,
  Calendar,
  Collection,
  Cpu,
  Reading,
} from '@element-plus/icons-vue'
import { useAppStore } from '@/stores/app'
import { startFirstSession, startReviewSession } from '@/api/learning'
import { getErrorMessage, isApiError } from '@/api/http'
import { formatDateTime, formatProgress } from '@/utils/format'
import {
  reviewPlanTypeLabel,
  sessionStatusLabel,
  sessionStatusTag,
  sessionTypeLabel,
} from '@/utils/labels'

interface QuickLink {
  title: string
  description: string
  path: string
  icon: Component
  tone: 'blue' | 'green' | 'orange' | 'purple'
}

const router = useRouter()
const appStore = useAppStore()
const starting = ref(false)

const currentSession = computed(() => appStore.currentSession)
const currentReviewPlan = computed(() => appStore.currentReviewPlan)
const currentAlgorithm = computed(() => appStore.currentAlgorithm)
const loadingSession = computed(() => appStore.loadingSession)
const loadingReviewPlan = computed(() => appStore.loadingReviewPlan)
const errorMessage = computed(() => appStore.errorMessage)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 12) return '上午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const today = computed(() =>
  new Date().toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    weekday: 'long',
  }),
)

const nextWord = computed(() => {
  const words = currentSession.value?.words ?? []
  return words.find((word) => word.status !== 'COMPLETED') ?? words[0] ?? null
})

const quickLinks: QuickLink[] = [
  {
    title: '词库',
    description: '浏览 Demo 单词、词义与例句',
    path: '/words',
    icon: Collection,
    tone: 'blue',
  },
  {
    title: '学习',
    description: '进入当前单元，完成单词和答题',
    path: '/learn',
    icon: Reading,
    tone: 'green',
  },
  {
    title: '复习',
    description: '查看复习计划和待复习任务',
    path: '/review',
    icon: Calendar,
    tone: 'orange',
  },
  {
    title: '算法',
    description: '查看记忆算法、结果和版本对比',
    path: '/algorithms',
    icon: Cpu,
    tone: 'purple',
  },
]

onMounted(() => {
  void appStore.refreshDashboard()
})

async function startFirst() {
  if (starting.value) return
  starting.value = true
  try {
    const session = await startFirstSession()
    ElMessage.success('首次学习单元已创建')
    await router.push(`/learn/${session.id}`)
  } catch (error) {
    if (isApiError(error, 'LEARN_SESSION_ALREADY_ACTIVE')) {
      ElMessage.warning('已经有一个未完成的学习单元')
      await appStore.loadCurrentSession()
      if (appStore.currentSession) {
        await router.push(`/learn/${appStore.currentSession.id}`)
      }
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
    const session = await startReviewSession()
    ElMessage.success('复习单元已创建')
    await router.push(`/learn/${session.id}`)
  } catch (error) {
    if (isApiError(error, 'LEARN_SESSION_ALREADY_ACTIVE')) {
      ElMessage.warning('已经有一个未完成的学习单元')
      await appStore.loadCurrentSession()
      if (appStore.currentSession) {
        await router.push(`/learn/${appStore.currentSession.id}`)
      }
    } else if (isApiError(error, 'COMMON_STATE_CONFLICT')) {
      ElMessage.warning('还没有可复习的单词，先完成一次首次学习吧')
    } else {
      ElMessage.error(getErrorMessage(error))
    }
  } finally {
    starting.value = false
  }
}

function goLearn() {
  if (currentSession.value) {
    void router.push(`/learn/${currentSession.value.id}`)
    return
  }
  void router.push('/learn')
}

function goPath(path: string) {
  void router.push(path)
}
</script>

<template>
  <div class="home-page page-stack">
    <section class="hero-card">
      <div class="hero-copy">
        <div class="hero-eyebrow">VOCABULARY LEARNING · DEMO</div>
        <h1>{{ greeting }}，local</h1>
        <p class="hero-description">
          把每个单词，记得更久一点。<br />
          完成一个学习单元后，系统会自动计算记忆状态并安排下一轮复习。
        </p>
        <div class="hero-actions">
          <el-button
            v-if="currentSession"
            type="primary"
            size="large"
            :loading="starting"
            @click="goLearn"
          >
            继续学习
            <el-icon class="el-icon--right"><ArrowRight /></el-icon>
          </el-button>
          <el-button
            v-else
            type="primary"
            size="large"
            :loading="starting"
            @click="startFirst"
          >
            开始首次学习
            <el-icon class="el-icon--right"><ArrowRight /></el-icon>
          </el-button>
          <el-button size="large" @click="goPath('/words')">浏览词库</el-button>
        </div>
        <div class="hero-date">{{ today }}</div>
      </div>

      <div class="hero-panel">
        <div class="hero-panel-title">今日进度</div>
        <div class="hero-stat-row">
          <div class="hero-progress">
            <el-progress
              type="circle"
              :percentage="currentSession?.progressPercent ?? 0"
              :width="76"
              :stroke-width="7"
              color="#409eff"
            >
              <template #default>
                <span class="hero-progress-value">
                  {{ formatProgress(currentSession?.progressPercent ?? 0) }}
                </span>
              </template>
            </el-progress>
            <span class="hero-stat-label">当前单元进度</span>
          </div>
          <div class="hero-stat">
            <div class="hero-stat-value">
              {{ currentReviewPlan?.pendingTaskCount ?? 0 }}
            </div>
            <div class="hero-stat-label">待复习任务</div>
            <div class="hero-stat-hint">
              {{ currentReviewPlan ? reviewPlanTypeLabel(currentReviewPlan.planType) : '暂无复习计划' }}
            </div>
          </div>
        </div>
        <div class="hero-panel-footer">
          <span class="hero-panel-label">当前算法</span>
          <el-tag v-if="currentAlgorithm" type="success" effect="plain" round>
            {{ currentAlgorithm.algorithmName }} · v{{ currentAlgorithm.version }}
          </el-tag>
          <span v-else class="text-muted">暂无启用算法</span>
        </div>
      </div>
    </section>

    <el-alert
      v-if="errorMessage"
      type="error"
      :title="errorMessage"
      :closable="false"
      show-icon
      class="dashboard-alert"
    />

    <el-row :gutter="18">
      <el-col :xs="24" :lg="14">
        <el-card shadow="never" class="section-card dashboard-card">
          <template #header>
            <div>
              <h2 class="section-title">当前学习</h2>
              <p class="section-subtitle">首次学习或复习单元</p>
            </div>
            <el-button text type="primary" @click="goLearn">
              进入学习
              <el-icon><ArrowRight /></el-icon>
            </el-button>
          </template>

          <template v-if="loadingSession">
            <el-skeleton :rows="4" animated />
          </template>

          <template v-else-if="currentSession">
            <div class="session-overview">
              <div class="session-overview-main">
                <div class="tag-row">
                  <el-tag :type="sessionStatusTag(currentSession.status)" effect="light" round>
                    {{ sessionStatusLabel(currentSession.status) }}
                  </el-tag>
                  <el-tag type="info" effect="plain" round>
                    {{ sessionTypeLabel(currentSession.sessionType) }}
                  </el-tag>
                  <span v-if="currentSession.currentRun" class="text-muted run-note">
                    运行实例 #{{ currentSession.currentRun.runNumber }}
                  </span>
                </div>
                <div class="session-progress-row">
                  <el-progress
                    :percentage="currentSession.progressPercent"
                    :stroke-width="10"
                    :show-text="false"
                  />
                  <span class="session-progress-text">
                    {{ currentSession.completedWords }} / {{ currentSession.totalWords }}
                  </span>
                </div>
                <div v-if="nextWord" class="next-word">
                  <span class="next-word-label">当前单词</span>
                  <strong>{{ nextWord.word.spelling }}</strong>
                  <span class="text-muted">
                    {{ nextWord.word.primaryMeaningZh || '—' }}
                  </span>
                </div>
                <div class="session-meta">
                  <span>开始于 {{ formatDateTime(currentSession.startedAt) }}</span>
                  <span>最近活动 {{ formatDateTime(currentSession.lastActiveAt) }}</span>
                </div>
              </div>
              <div class="session-side-actions">
                <el-button type="primary" @click="goLearn">
                  {{ currentSession.status === 'ACTIVE' ? '继续学习' : '恢复学习' }}
                </el-button>
                <el-button text @click="goPath(`/learn/${currentSession.id}`)">
                  查看单元
                </el-button>
              </div>
            </div>
          </template>

          <template v-else>
            <el-empty description="还没有进行中的学习单元" :image-size="80">
              <div class="empty-actions">
                <el-button type="primary" :loading="starting" @click="startFirst">
                  开始首次学习
                </el-button>
                <el-button :loading="starting" @click="startReview">开始复习</el-button>
              </div>
            </el-empty>
          </template>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="10">
        <el-card shadow="never" class="section-card dashboard-card">
          <template #header>
            <div>
              <h2 class="section-title">当前复习计划</h2>
              <p class="section-subtitle">根据记忆状态生成</p>
            </div>
            <el-button text type="primary" @click="goPath('/review')">
              查看任务
              <el-icon><ArrowRight /></el-icon>
            </el-button>
          </template>

          <template v-if="loadingReviewPlan">
            <el-skeleton :rows="4" animated />
          </template>

          <template v-else-if="currentReviewPlan">
            <div class="review-plan-overview">
              <div class="tag-row">
                <el-tag type="success" effect="light" round>当前计划</el-tag>
                <el-tag type="info" effect="plain" round>
                  {{ reviewPlanTypeLabel(currentReviewPlan.planType) }}
                </el-tag>
              </div>
              <div class="review-stats">
                <div class="review-stat">
                  <div class="review-stat-value">{{ currentReviewPlan.pendingTaskCount }}</div>
                  <div class="review-stat-label">待复习</div>
                </div>
                <div class="review-stat">
                  <div class="review-stat-value">{{ currentReviewPlan.completedTaskCount }}</div>
                  <div class="review-stat-label">已完成</div>
                </div>
                <div class="review-stat">
                  <div class="review-stat-value">{{ currentReviewPlan.taskCount }}</div>
                  <div class="review-stat-label">任务总数</div>
                </div>
              </div>
              <div class="review-next">
                <span class="text-muted">最近计划时间</span>
                <strong>{{ formatDateTime(currentReviewPlan.nextScheduledAt) }}</strong>
              </div>
              <div class="review-algorithm">
                <span class="text-muted">算法版本</span>
                <span>
                  {{ currentReviewPlan.algorithmName || '-' }} · v{{ currentReviewPlan.algorithmVersion || '-' }}
                </span>
              </div>
            </div>
          </template>

          <template v-else>
            <el-empty description="完成学习后会自动生成复习计划" :image-size="72" />
          </template>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col v-for="link in quickLinks" :key="link.path" :xs="12" :sm="12" :md="6">
        <button class="quick-link" type="button" @click="goPath(link.path)">
          <span class="quick-link-icon" :class="`quick-link-icon--${link.tone}`">
            <el-icon :size="20"><component :is="link.icon" /></el-icon>
          </span>
          <span class="quick-link-text">
            <span class="quick-link-title">{{ link.title }}</span>
            <span class="quick-link-desc">{{ link.description }}</span>
          </span>
          <el-icon class="quick-link-arrow"><ArrowRight /></el-icon>
        </button>
      </el-col>
    </el-row>

    <el-card shadow="never" class="section-card">
      <template #header>
        <div>
          <h2 class="section-title">学习闭环</h2>
          <p class="section-subtitle">从学习单元到下一次复习</p>
        </div>
      </template>
      <div class="loop-steps">
        <div class="loop-step">
          <span class="loop-index">01</span>
          <div>
            <div class="loop-title">学习单词</div>
            <div class="loop-desc">查看词义、例句并完成答题</div>
          </div>
        </div>
        <el-icon class="loop-arrow"><ArrowRight /></el-icon>
        <div class="loop-step">
          <span class="loop-index">02</span>
          <div>
            <div class="loop-title">计算记忆状态</div>
            <div class="loop-desc">单元完成后自动更新半衰期和保持率</div>
          </div>
        </div>
        <el-icon class="loop-arrow"><ArrowRight /></el-icon>
        <div class="loop-step">
          <span class="loop-index">03</span>
          <div>
            <div class="loop-title">安排复习</div>
            <div class="loop-desc">按优先级生成下一轮复习任务</div>
          </div>
        </div>
        <el-icon class="loop-arrow"><ArrowRight /></el-icon>
        <div class="loop-step">
          <span class="loop-index">04</span>
          <div>
            <div class="loop-title">再次检测</div>
            <div class="loop-desc">复习后更新记忆状态，形成闭环</div>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.home-page {
  gap: 18px;
}

.hero-card {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(280px, 0.8fr);
  gap: 28px;
  padding: 28px 30px;
  overflow: hidden;
  border: 1px solid #d9ecff;
  border-radius: 8px;
  background:
    radial-gradient(circle at 90% 10%, rgb(64 158 255 / 12%), transparent 32%),
    linear-gradient(135deg, #ecf5ff 0%, #ffffff 62%, #f4f9ff 100%);
}

.hero-eyebrow {
  color: #409eff;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.12em;
}

.hero-copy h1 {
  margin: 12px 0 0;
  color: #303133;
  font-size: 30px;
  font-weight: 600;
  line-height: 1.3;
}

.hero-description {
  margin: 14px 0 0;
  color: #606266;
  font-size: 14px;
  line-height: 1.9;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 22px;
}

.hero-date {
  margin-top: 18px;
  color: #909399;
  font-size: 12px;
}

.hero-panel {
  align-self: center;
  padding: 18px 20px;
  border: 1px solid rgb(64 158 255 / 16%);
  border-radius: 8px;
  background: rgb(255 255 255 / 72%);
  backdrop-filter: blur(8px);
}

.hero-panel-title {
  color: #606266;
  font-size: 12px;
  font-weight: 600;
}

.hero-stat-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 16px;
}

.hero-progress {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}

.hero-progress-value {
  color: #409eff;
  font-size: 15px;
  font-weight: 700;
}

.hero-stat {
  flex: 1;
  padding-left: 16px;
  border-left: 1px solid #ebeef5;
}

.hero-stat-value {
  color: #303133;
  font-size: 30px;
  font-weight: 600;
  line-height: 1.1;
}

.hero-stat-label {
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
}

.hero-stat-hint {
  margin-top: 6px;
  color: #606266;
  font-size: 11px;
}

.hero-panel-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid #ebeef5;
}

.hero-panel-label {
  color: #909399;
  font-size: 12px;
}

.dashboard-alert {
  border-radius: 6px;
}

.dashboard-card {
  height: 100%;
}

.session-overview {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
}

.session-overview-main {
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
  margin-top: 16px;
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

.next-word {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 8px;
  margin-top: 16px;
  padding: 12px 14px;
  border-radius: 6px;
  background: #f5f7fa;
}

.next-word-label {
  color: #909399;
  font-size: 12px;
}

.next-word strong {
  color: #303133;
  font-size: 16px;
}

.session-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 18px;
  margin-top: 14px;
  color: #909399;
  font-size: 12px;
}

.session-side-actions {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 8px;
  flex-shrink: 0;
}

.empty-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
}

.review-plan-overview {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.review-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.review-stat {
  padding: 12px 10px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafafa;
  text-align: center;
}

.review-stat-value {
  color: #303133;
  font-size: 20px;
  font-weight: 600;
  line-height: 1.2;
}

.review-stat-label {
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
}

.review-next,
.review-algorithm {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  color: #606266;
  font-size: 12px;
}

.review-next strong {
  color: #303133;
  font-weight: 500;
}

.quick-link {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 16px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #ffffff;
  color: inherit;
  text-align: left;
  cursor: pointer;
  transition:
    border-color 0.16s ease,
    box-shadow 0.16s ease,
    transform 0.16s ease;
}

.quick-link:hover {
  border-color: #c6e2ff;
  box-shadow: 0 4px 14px rgb(64 158 255 / 10%);
  transform: translateY(-1px);
}

.quick-link-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  border-radius: 8px;
}

.quick-link-icon--blue {
  background: #ecf5ff;
  color: #409eff;
}

.quick-link-icon--green {
  background: #f0f9eb;
  color: #67c23a;
}

.quick-link-icon--orange {
  background: #fdf6ec;
  color: #e6a23c;
}

.quick-link-icon--purple {
  background: #f4f1ff;
  color: #7c5cff;
}

.quick-link-text {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
}

.quick-link-title {
  color: #303133;
  font-size: 14px;
  font-weight: 600;
}

.quick-link-desc {
  margin-top: 3px;
  overflow: hidden;
  color: #909399;
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.quick-link-arrow {
  flex-shrink: 0;
  color: #c0c4cc;
}

.loop-steps {
  display: flex;
  align-items: center;
  gap: 12px;
}

.loop-step {
  display: flex;
  flex: 1;
  align-items: flex-start;
  gap: 10px;
  min-width: 0;
}

.loop-index {
  color: #c6e2ff;
  font-size: 20px;
  font-weight: 700;
  line-height: 1.2;
}

.loop-title {
  color: #303133;
  font-size: 13px;
  font-weight: 600;
}

.loop-desc {
  margin-top: 4px;
  color: #909399;
  font-size: 11px;
  line-height: 1.5;
}

.loop-arrow {
  flex-shrink: 0;
  color: #c0c4cc;
}

@media (max-width: 1000px) {
  .hero-card {
    grid-template-columns: 1fr;
  }

  .loop-steps {
    flex-wrap: wrap;
  }

  .loop-arrow {
    display: none;
  }

  .loop-step {
    flex-basis: calc(50% - 12px);
  }
}

@media (max-width: 720px) {
  .hero-card {
    padding: 22px 18px;
  }

  .hero-copy h1 {
    font-size: 25px;
  }

  .session-overview {
    flex-direction: column;
  }

  .session-side-actions {
    flex-direction: row;
  }

  .loop-step {
    flex-basis: 100%;
  }
}
</style>
