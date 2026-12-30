<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowRight,
  DataAnalysis,
  Refresh,
  Switch,
  View,
} from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import {
  activateAlgorithm,
  compareAlgorithms,
  getAlgorithmVersions,
  recalculate,
} from '@/api/algorithms'
import { getErrorMessage } from '@/api/http'
import {
  formatConfidence,
  formatDateTime,
  formatHalfLife,
  formatRetention,
  formatScore,
} from '@/utils/format'
import {
  TARGET_ABILITY_OPTIONS,
  algorithmStatusLabel,
  algorithmStatusTag,
  targetAbilityLabel,
} from '@/utils/labels'
import type {
  AlgorithmComparison,
  AlgorithmVersion,
  Recalculation,
} from '@/types/api'

const router = useRouter()
const versions = ref<AlgorithmVersion[]>([])
const current = ref<AlgorithmVersion | null>(null)
const loading = ref(true)
const errorMessage = ref('')
const switchingId = ref<string | null>(null)

const recalcVersionId = ref('')
const recalcLoading = ref(false)
const recalcResult = ref<Recalculation | null>(null)

const compareA = ref('')
const compareB = ref('')
const compareAbility = ref('')
const compareLoading = ref(false)
const comparison = ref<AlgorithmComparison | null>(null)

const currentParameters = computed(() =>
  Object.entries(current.value?.parameters ?? {}),
)

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const list = await getAlgorithmVersions()
    versions.value = list
    current.value = list.find((item) => item.current) ?? null
    if (!recalcVersionId.value) {
      recalcVersionId.value = current.value?.id ?? list[0]?.id ?? ''
    }
    if (!compareA.value) {
      compareA.value = current.value?.id ?? list[0]?.id ?? ''
    }
    if (!compareB.value) {
      const other = list.find((item) => item.id !== compareA.value)
      compareB.value = other?.id ?? compareA.value
    }
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
}

async function activate(row: unknown) {
  const version = row as AlgorithmVersion
  if (version.current || switchingId.value) return
  try {
    await ElMessageBox.confirm(
      `切换后新完成的单元会使用 ${version.algorithmName} v${version.version} 计算，旧算法结果会保留。确定切换吗？`,
      '切换算法',
      {
        confirmButtonText: '切换',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
  } catch {
    return
  }
  switchingId.value = version.id
  try {
    const activated = await activateAlgorithm(version.id)
    ElMessage.success(`已切换到 ${activated.algorithmName} v${activated.version}`)
    await load()
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    switchingId.value = null
  }
}

async function runRecalculate() {
  if (!recalcVersionId.value || recalcLoading.value) return
  const selected = versions.value.find((item) => item.id === recalcVersionId.value)
  recalcLoading.value = true
  try {
    const result = await recalculate({
      algorithmVersionId: recalcVersionId.value,
    })
    recalcResult.value = result
    ElMessage.success(
      `已生成 ${result.resultCount} 条结果（${result.userWordCount} 个单词 × ${result.abilityCount} 种能力）`,
    )
    await load()
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    recalcLoading.value = false
  }
}

async function runCompare() {
  if (!compareA.value || !compareB.value || compareLoading.value) {
    ElMessage.warning('请选择两个算法版本')
    return
  }
  compareLoading.value = true
  try {
    comparison.value = await compareAlgorithms(
      compareA.value,
      compareB.value,
      compareAbility.value || undefined,
    )
  } catch (error) {
    comparison.value = null
    ElMessage.error(getErrorMessage(error))
  } finally {
    compareLoading.value = false
  }
}

function openResults(versionId?: string) {
  void router.push({
    path: '/algorithms/results',
    query: versionId ? { algorithmVersionId: versionId } : {},
  })
}

onMounted(() => {
  void load()
})
</script>

<template>
  <div class="page-stack">
    <PageHeading
      title="算法"
      description="管理记忆算法版本、重新计算结果，并对比不同版本的记忆状态估计。"
    >
      <template #actions>
        <el-button :loading="loading" @click="load">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
        <el-button type="primary" @click="openResults(current?.id)">
          <el-icon><View /></el-icon>
          查看结果
        </el-button>
      </template>
    </PageHeading>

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

    <el-skeleton v-if="loading" :rows="10" animated />

    <template v-else>
      <el-card shadow="never" class="section-card current-algorithm-card">
        <template #header>
          <div class="card-header">
            <div>
              <h2 class="section-title">当前算法</h2>
              <p class="section-subtitle">新完成的单元会使用这个版本计算记忆状态</p>
            </div>
            <el-button text type="primary" @click="openResults(current?.id)">
              查看算法结果
              <el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>
        </template>

        <template v-if="current">
          <div class="current-algorithm-top">
            <div>
              <div class="current-name">
                {{ current.algorithmName }}
                <span class="current-version">v{{ current.version }}</span>
              </div>
              <div class="current-description">{{ current.description || '暂无说明' }}</div>
            </div>
            <el-tag :type="algorithmStatusTag(current.status)" effect="light" round>
              {{ algorithmStatusLabel(current.status) }}
            </el-tag>
          </div>

          <div class="parameter-grid">
            <div
              v-for="[key, value] in currentParameters"
              :key="key"
              class="parameter-item"
            >
              <span class="parameter-key">{{ key }}</span>
              <span class="parameter-value">{{ value }}</span>
            </div>
          </div>
        </template>

        <el-empty v-else description="当前没有启用中的算法版本" :image-size="70" />
      </el-card>

      <el-card shadow="never" class="section-card">
        <template #header>
          <div class="card-header">
            <div>
              <h2 class="section-title">算法版本</h2>
              <p class="section-subtitle">切换算法不会删除旧版本结果</p>
            </div>
            <el-tag type="info" effect="plain" round>{{ versions.length }} 个版本</el-tag>
          </div>
        </template>

        <el-table :data="versions" row-key="id">
          <el-table-column label="算法" min-width="130">
            <template #default="{ row }">
              <span class="algorithm-name">{{ row.algorithmName }}</span>
            </template>
          </el-table-column>
          <el-table-column label="版本" width="100">
            <template #default="{ row }">
              <span class="mono">{{ row.version }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="{ row }">
              <el-tag :type="algorithmStatusTag(row.status)" effect="plain" round>
                {{ algorithmStatusLabel(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="说明" min-width="260">
            <template #default="{ row }">
              <span class="text-muted">{{ row.description || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" min-width="170">
            <template #default="{ row }">
              <span class="mono">{{ formatDateTime(row.createdAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="190" fixed="right">
            <template #default="{ row }">
              <el-button
                v-if="!row.current"
                type="primary"
                link
                :loading="switchingId === row.id"
                @click="activate(row)"
              >
                <el-icon><Switch /></el-icon>
                设为当前
              </el-button>
              <span v-else class="text-muted current-label">当前</span>
              <el-button link @click="openResults(row.id)">结果</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <el-row :gutter="18">
        <el-col :xs="24" :lg="10">
          <el-card shadow="never" class="section-card">
            <template #header>
              <div>
                <h2 class="section-title">重新计算</h2>
                <p class="section-subtitle">为全部用户单词重新生成算法结果</p>
              </div>
            </template>

            <el-form label-position="top">
              <el-form-item label="算法版本">
                <el-select v-model="recalcVersionId" class="full-width">
                  <el-option
                    v-for="version in versions"
                    :key="version.id"
                    :label="`${version.algorithmName} · v${version.version}${version.current ? '（当前）' : ''}`"
                    :value="version.id"
                  />
                </el-select>
              </el-form-item>
            </el-form>

            <el-button
              type="primary"
              :loading="recalcLoading"
              @click="runRecalculate"
            >
              <el-icon><Refresh /></el-icon>
              开始重算
            </el-button>

            <div v-if="recalcResult" class="recalc-result">
              <div class="recalc-result-header">
                <el-tag type="success" effect="plain" round>计算完成</el-tag>
                <span class="text-muted">
                  {{ formatDateTime(recalcResult.calculatedAt) }}
                </span>
              </div>
              <div class="recalc-stats">
                <div>
                  <strong>{{ recalcResult.userWordCount }}</strong>
                  <span>用户单词</span>
                </div>
                <div>
                  <strong>{{ recalcResult.abilityCount }}</strong>
                  <span>能力维度</span>
                </div>
                <div>
                  <strong>{{ recalcResult.resultCount }}</strong>
                  <span>算法结果</span>
                </div>
              </div>
              <div class="recalc-note">
                重算会生成新的算法结果，不会删除旧结果；手动重算不会自动重写复习计划。
              </div>
            </div>
          </el-card>
        </el-col>

        <el-col :xs="24" :lg="14">
          <el-card shadow="never" class="section-card">
            <template #header>
              <div>
                <h2 class="section-title">算法对比</h2>
                <p class="section-subtitle">按单词和能力对比两个版本的当前结果</p>
              </div>
            </template>

            <div class="compare-form">
              <el-select v-model="compareA" placeholder="版本 A" class="compare-select">
                <el-option
                  v-for="version in versions"
                  :key="version.id"
                  :label="`${version.algorithmName} · v${version.version}`"
                  :value="version.id"
                />
              </el-select>
              <span class="compare-vs">VS</span>
              <el-select v-model="compareB" placeholder="版本 B" class="compare-select">
                <el-option
                  v-for="version in versions"
                  :key="version.id"
                  :label="`${version.algorithmName} · v${version.version}`"
                  :value="version.id"
                />
              </el-select>
              <el-select v-model="compareAbility" placeholder="能力" class="compare-select">
                <el-option label="全部能力" value="" />
                <el-option
                  v-for="item in TARGET_ABILITY_OPTIONS"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
              <el-button
                type="primary"
                :loading="compareLoading"
                @click="runCompare"
              >
                <el-icon><DataAnalysis /></el-icon>
                开始对比
              </el-button>
            </div>

            <div v-if="comparison" class="compare-result">
              <div class="compare-summary">
                <span>
                  {{ comparison.versionA.algorithmName }} v{{ comparison.versionA.version }}
                </span>
                <span class="compare-vs">VS</span>
                <span>
                  {{ comparison.versionB.algorithmName }} v{{ comparison.versionB.version }}
                </span>
                <el-tag type="info" effect="plain" round>
                  {{ comparison.totalItems }} 项
                </el-tag>
              </div>

              <el-table v-if="comparison.items.length" :data="comparison.items" size="small">
                <el-table-column label="单词" min-width="120">
                  <template #default="{ row }">
                    <span class="algorithm-name">{{ row.wordSpelling || '—' }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="能力" min-width="110">
                  <template #default="{ row }">
                    {{ targetAbilityLabel(row.abilityType) }}
                  </template>
                </el-table-column>
                <el-table-column label="半衰期 A / B" min-width="150">
                  <template #default="{ row }">
                    <span class="mono">
                      {{ formatHalfLife(row.resultA?.halfLife) }} /
                      {{ formatHalfLife(row.resultB?.halfLife) }}
                    </span>
                  </template>
                </el-table-column>
                <el-table-column label="置信度 A / B" min-width="150">
                  <template #default="{ row }">
                    <span class="mono">
                      {{ formatConfidence(row.resultA?.confidence) }} /
                      {{ formatConfidence(row.resultB?.confidence) }}
                    </span>
                  </template>
                </el-table-column>
                <el-table-column label="保持率 A / B" min-width="150">
                  <template #default="{ row }">
                    <span class="mono">
                      {{ formatRetention(row.resultA?.predictedRetention) }} /
                      {{ formatRetention(row.resultB?.predictedRetention) }}
                    </span>
                  </template>
                </el-table-column>
                <el-table-column label="半衰期差" width="100">
                  <template #default="{ row }">
                    <span class="mono">{{ formatScore(row.halfLifeDelta) }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="置信度差" width="100">
                  <template #default="{ row }">
                    <span class="mono">{{ formatScore(row.confidenceDelta) }}</span>
                  </template>
                </el-table-column>
              </el-table>
              <el-empty v-else description="两个版本还没有共同的当前记忆状态" :image-size="60" />
            </div>
          </el-card>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<style scoped>
.card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.current-algorithm-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
}

.current-name {
  color: #303133;
  font-size: 22px;
  font-weight: 600;
  line-height: 1.3;
}

.current-version {
  margin-left: 8px;
  color: #409eff;
  font-size: 14px;
  font-weight: 500;
}

.current-description {
  margin-top: 8px;
  color: #909399;
  font-size: 13px;
  line-height: 1.6;
}

.parameter-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 10px;
  margin-top: 18px;
}

.parameter-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 10px 12px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafafa;
}

.parameter-key {
  color: #909399;
  font-size: 11px;
  word-break: break-all;
}

.parameter-value {
  color: #303133;
  font-size: 14px;
  font-weight: 500;
  word-break: break-all;
}

.algorithm-name {
  color: #303133;
  font-weight: 600;
}

.current-label {
  margin-right: 8px;
}

.full-width {
  width: 100%;
}

.recalc-result {
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
}

.recalc-result-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 12px;
}

.recalc-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin-top: 14px;
}

.recalc-stats > div {
  display: flex;
  flex-direction: column;
  padding: 10px 8px;
  border-radius: 6px;
  background: #f5f7fa;
  text-align: center;
}

.recalc-stats strong {
  color: #303133;
  font-size: 20px;
  line-height: 1.2;
}

.recalc-stats span {
  margin-top: 4px;
  color: #909399;
  font-size: 11px;
}

.recalc-note {
  margin-top: 12px;
  color: #909399;
  font-size: 11px;
  line-height: 1.6;
}

.compare-form {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.compare-select {
  width: 150px;
}

.compare-vs {
  color: #c0c4cc;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
}

.compare-result {
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
}

.compare-summary {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  color: #606266;
  font-size: 12px;
}

@media (max-width: 720px) {
  .current-algorithm-top {
    flex-direction: column;
  }

  .compare-select {
    flex: 1;
    min-width: 130px;
  }
}
</style>
