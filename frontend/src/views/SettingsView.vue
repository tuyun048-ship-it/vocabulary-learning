<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  Cpu,
  Monitor,
  Refresh,
  Setting,
  UserFilled,
} from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import { getHealth } from '@/api/system'
import { getAlgorithmVersions } from '@/api/algorithms'
import { getSettings, updateSettings } from '@/api/settings'
import { getErrorMessage } from '@/api/http'
import type { AlgorithmVersion, HealthResponse } from '@/types/api'

const LOCAL_USER_ID = '11111111-1111-4111-8111-111111111111'

const health = ref<HealthResponse | null>(null)
const healthLoading = ref(false)
const healthError = ref('')
const algorithm = ref<AlgorithmVersion | null>(null)
const algorithmLoading = ref(false)
const settings = reactive({
  learningWordLimit: 10,
  reviewWordLimit: 10,
  reviewTaskLimit: 20,
})
const settingsLimits = reactive({
  min: 10,
  max: 50,
})
const settingsLoading = ref(true)
const settingsSaving = ref(false)
const settingsError = ref('')

async function loadSettings() {
  settingsLoading.value = true
  settingsError.value = ''
  try {
    const value = await getSettings()
    settings.learningWordLimit = value.learningWordLimit
    settings.reviewWordLimit = value.reviewWordLimit
    settings.reviewTaskLimit = value.reviewTaskLimit
    settingsLimits.min = value.minWordLimit
    settingsLimits.max = value.maxWordLimit
  } catch (error) {
    settingsError.value = getErrorMessage(error)
  } finally {
    settingsLoading.value = false
  }
}

async function saveSettings() {
  if (settingsSaving.value) return
  settingsSaving.value = true
  try {
    const value = await updateSettings({
      learningWordLimit: settings.learningWordLimit,
      reviewWordLimit: settings.reviewWordLimit,
      reviewTaskLimit: settings.reviewTaskLimit,
    })
    settings.learningWordLimit = value.learningWordLimit
    settings.reviewWordLimit = value.reviewWordLimit
    settings.reviewTaskLimit = value.reviewTaskLimit
    ElMessage.success('设置已保存，下一次新建单元或复习计划生效')
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    settingsSaving.value = false
  }
}

function resetSettings() {
  settings.learningWordLimit = 10
  settings.reviewWordLimit = 10
  settings.reviewTaskLimit = 20
}

async function loadHealth() {
  healthLoading.value = true
  healthError.value = ''
  try {
    health.value = await getHealth()
  } catch (error) {
    health.value = null
    healthError.value = getErrorMessage(error)
  } finally {
    healthLoading.value = false
  }
}

async function loadAlgorithm() {
  algorithmLoading.value = true
  try {
    const versions = await getAlgorithmVersions()
    algorithm.value = versions.find((item) => item.current) ?? null
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    algorithmLoading.value = false
  }
}

onMounted(() => {
  void loadHealth()
  void loadAlgorithm()
  void loadSettings()
})
</script>

<template>
  <div class="page-stack">
    <PageHeading
      title="设置"
      description="本地 Demo 环境、当前用户、运行配置和学习/复习设置。"
    >
      <template #actions>
        <el-button :loading="healthLoading" @click="loadHealth">
          <el-icon><Refresh /></el-icon>
          检查服务
        </el-button>
      </template>
    </PageHeading>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="当前使用预置本地用户"
      description="登录和多用户尚未接入；学习/复习数量设置已接入，保存后对下一次新建单元或复习计划生效。"
    />

    <el-row :gutter="18">
      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="section-card setting-card">
          <template #header>
            <div class="setting-header">
              <div>
                <h2 class="section-title">本地用户</h2>
                <p class="section-subtitle">所有请求使用同一个 Demo 用户</p>
              </div>
              <el-icon :size="20" color="#409eff"><UserFilled /></el-icon>
            </div>
          </template>

          <div class="user-profile">
            <el-avatar :size="56" class="profile-avatar">L</el-avatar>
            <div>
              <div class="profile-name">local</div>
              <div class="profile-role">本地 Demo 用户</div>
            </div>
          </div>

          <el-descriptions :column="1" border size="small" class="setting-descriptions">
            <el-descriptions-item label="用户名">local</el-descriptions-item>
            <el-descriptions-item label="用户 ID">
              <span class="mono id-text">{{ LOCAL_USER_ID }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="认证方式">预置本地用户</el-descriptions-item>
          </el-descriptions>
        </el-card>

        <el-card shadow="never" class="section-card setting-card">
          <template #header>
            <div class="setting-header">
              <div>
                <h2 class="section-title">后端服务</h2>
                <p class="section-subtitle">通过 Actuator 健康检查</p>
              </div>
              <el-icon :size="20" color="#409eff"><Monitor /></el-icon>
            </div>
          </template>

          <div class="health-row">
            <el-tag
              :type="health?.status === 'UP' ? 'success' : healthError ? 'danger' : 'info'"
              effect="light"
              round
            >
              {{ health?.status === 'UP' ? '服务正常' : healthError ? '服务未连接' : '检测中' }}
            </el-tag>
            <span class="text-muted">http://localhost:8080</span>
          </div>
          <el-alert
            v-if="healthError"
            type="error"
            :title="healthError"
            :closable="false"
            show-icon
            class="health-error"
          />
          <div class="setting-note">
            API 前缀：<span class="mono">/api/v1</span>；健康检查：<span class="mono">/actuator/health</span>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="section-card setting-card">
          <template #header>
            <div class="setting-header">
              <div>
                <h2 class="section-title">当前算法</h2>
                <p class="section-subtitle">新完成的学习单元使用此版本计算</p>
              </div>
              <el-icon :size="20" color="#409eff"><Cpu /></el-icon>
            </div>
          </template>

          <el-skeleton v-if="algorithmLoading" :rows="2" animated />

          <template v-else-if="algorithm">
            <div class="algorithm-row">
              <div>
                <div class="algorithm-name">
                  {{ algorithm.algorithmName }}
                  <span class="algorithm-version">v{{ algorithm.version }}</span>
                </div>
                <div class="algorithm-desc">{{ algorithm.description || '暂无说明' }}</div>
              </div>
              <el-tag type="success" effect="light" round>当前启用</el-tag>
            </div>
            <div class="setting-note">
              算法版本、参数和对比可以在“算法”页面查看和管理。
            </div>
          </template>

          <el-empty v-else description="当前没有启用中的算法版本" :image-size="60" />
        </el-card>

        <el-card shadow="never" class="section-card setting-card">
          <template #header>
            <div class="setting-header">
              <div>
                <h2 class="section-title">学习与复习设置</h2>
                <p class="section-subtitle">修改后对下一次新建单元或复习计划生效</p>
              </div>
              <el-icon :size="20" color="#409eff"><Setting /></el-icon>
            </div>
          </template>

          <el-skeleton v-if="settingsLoading" :rows="4" animated />

          <template v-else>
            <el-alert
              v-if="settingsError"
              type="error"
              :title="settingsError"
              :closable="false"
              show-icon
              class="settings-error"
            >
              <template #default>
                <el-button size="small" @click="loadSettings">重试</el-button>
              </template>
            </el-alert>

            <el-form label-position="top" class="settings-form">
              <el-form-item label="每次首次学习单词数">
                <el-input-number
                  v-model="settings.learningWordLimit"
                  controls-position="right"
                  :min="settingsLimits.min"
                  :max="settingsLimits.max"
                  :step="1"
                  class="settings-number"
                />
              </el-form-item>
              <el-form-item label="每次复习单元单词数">
                <el-input-number
                  v-model="settings.reviewWordLimit"
                  controls-position="right"
                  :min="settingsLimits.min"
                  :max="settingsLimits.max"
                  :step="1"
                  class="settings-number"
                />
              </el-form-item>
              <el-form-item label="复习计划任务数">
                <el-input-number
                  v-model="settings.reviewTaskLimit"
                  controls-position="right"
                  :min="settingsLimits.min"
                  :max="settingsLimits.max"
                  :step="1"
                  class="settings-number"
                />
              </el-form-item>
              <div class="settings-actions">
                <el-button
                  type="primary"
                  :loading="settingsSaving"
                  @click="saveSettings"
                >
                  保存设置
                </el-button>
                <el-button @click="resetSettings">恢复默认值</el-button>
              </div>
            </el-form>

            <div class="setting-note">
              可设置范围 {{ settingsLimits.min }}–{{ settingsLimits.max }}；
              当前进行中的单元不受影响。目标保持率和 5 分钟规则仍由算法/服务端固定策略控制，不在此页修改。
            </div>
          </template>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.setting-card + .setting-card {
  margin-top: 18px;
}

.setting-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.user-profile {
  display: flex;
  align-items: center;
  gap: 14px;
}

.profile-avatar {
  background: #ecf5ff;
  color: #409eff;
  font-size: 22px;
  font-weight: 600;
}

.profile-name {
  color: #303133;
  font-size: 18px;
  font-weight: 600;
}

.profile-role {
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
}

.setting-descriptions {
  margin-top: 18px;
}

.id-text {
  font-size: 12px;
  word-break: break-all;
}

.health-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.health-error {
  margin-top: 12px;
}

.setting-note {
  margin-top: 14px;
  color: #909399;
  font-size: 12px;
  line-height: 1.7;
}

.algorithm-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.algorithm-name {
  color: #303133;
  font-size: 18px;
  font-weight: 600;
}

.algorithm-version {
  margin-left: 8px;
  color: #409eff;
  font-size: 13px;
  font-weight: 500;
}

.algorithm-desc {
  margin-top: 6px;
  color: #909399;
  font-size: 12px;
  line-height: 1.6;
}

.settings-error {
  margin-bottom: 14px;
}

.settings-form {
  margin-top: 2px;
}

.settings-number {
  width: 100%;
}

.settings-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 8px;
}
</style>
