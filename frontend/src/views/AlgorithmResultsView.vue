<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import { getAlgorithmResults, getAlgorithmVersions } from '@/api/algorithms'
import { getErrorMessage } from '@/api/http'
import {
  formatConfidence,
  formatDateTime,
  formatHalfLife,
  formatRetention,
  prettyJson,
} from '@/utils/format'
import {
  TARGET_ABILITY_OPTIONS,
  targetAbilityLabel,
} from '@/utils/labels'
import type { AlgorithmResult, AlgorithmVersion } from '@/types/api'

const route = useRoute()
const router = useRouter()
const versions = ref<AlgorithmVersion[]>([])
const results = ref<AlgorithmResult[]>([])
const total = ref(0)
const loading = ref(true)
const errorMessage = ref('')

const query = reactive({
  algorithmVersionId: '',
  abilityType: '',
  userWordId: '',
  page: 0,
  size: 20,
})

async function loadVersions() {
  try {
    const list = await getAlgorithmVersions()
    versions.value = list
    if (!query.algorithmVersionId) {
      const fromRoute =
        typeof route.query.algorithmVersionId === 'string'
          ? route.query.algorithmVersionId
          : ''
      query.algorithmVersionId =
        fromRoute || list.find((item) => item.current)?.id || ''
    }
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

async function loadResults() {
  loading.value = true
  errorMessage.value = ''
  try {
    const page = await getAlgorithmResults({
      algorithmVersionId: query.algorithmVersionId,
      abilityType: query.abilityType,
      userWordId: query.userWordId,
      page: query.page,
      size: query.size,
    })
    results.value = page.content
    total.value = page.totalElements
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 0
  void loadResults()
}

function reset() {
  query.abilityType = ''
  query.userWordId = ''
  query.page = 0
  const current = versions.value.find((item) => item.current)
  query.algorithmVersionId = current?.id ?? ''
  void loadResults()
}

function handlePageChange(page: number) {
  query.page = page - 1
  void loadResults()
}

function handleSizeChange(size: number) {
  query.size = size
  query.page = 0
  void loadResults()
}

function goAlgorithms() {
  void router.push('/algorithms')
}

onMounted(async () => {
  await loadVersions()
  await loadResults()
})
</script>

<template>
  <div class="page-stack">
    <PageHeading
      title="算法结果"
      description="查询不同算法版本、不同能力维度的记忆状态结果，查看当前指针和计算详情。"
      back-to="/algorithms"
      back-label="返回算法"
    >
      <template #actions>
        <el-button :loading="loading" @click="loadResults">
          <el-icon><Refresh /></el-icon>
          刷新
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
        <el-button size="small" @click="loadResults">重试</el-button>
      </template>
    </el-alert>

    <el-card shadow="never" class="section-card">
      <div class="filter-row">
        <el-select
          v-model="query.algorithmVersionId"
          clearable
          placeholder="全部算法版本"
          class="filter-wide"
        >
          <el-option label="全部算法版本" value="" />
          <el-option
            v-for="version in versions"
            :key="version.id"
            :label="`${version.algorithmName} · v${version.version}${version.current ? '（当前）' : ''}`"
            :value="version.id"
          />
        </el-select>

        <el-select
          v-model="query.abilityType"
          clearable
          placeholder="全部能力"
          class="filter-select"
        >
          <el-option label="全部能力" value="" />
          <el-option
            v-for="item in TARGET_ABILITY_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-input
          v-model="query.userWordId"
          clearable
          placeholder="用户单词 ID（可选）"
          class="filter-wide"
          @keyup.enter="search"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <el-button type="primary" @click="search">
          <el-icon><Search /></el-icon>
          查询
        </el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="section-card">
      <template #header>
        <div class="result-header">
          <div>
            <h2 class="section-title">算法结果列表</h2>
            <p class="section-subtitle">
              共 {{ total }} 条；current 表示当前记忆状态指针，algorithmActive 表示版本是否当前启用
            </p>
          </div>
        </div>
      </template>

      <el-skeleton v-if="loading && results.length === 0" :rows="8" animated />

      <template v-else>
        <el-table v-if="results.length" :data="results" row-key="id">
          <el-table-column type="expand">
            <template #default="{ row }">
              <div class="expand-panel">
                <div class="expand-title">resultData</div>
                <pre class="pretty-json">{{ prettyJson(row.resultData) }}</pre>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="单词" min-width="140">
            <template #default="{ row }">
              <span class="word-name">{{ row.wordSpelling || '—' }}</span>
            </template>
          </el-table-column>

          <el-table-column label="能力" min-width="120">
            <template #default="{ row }">
              <el-tag type="info" effect="plain" round>
                {{ targetAbilityLabel(row.abilityType) }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column label="算法版本" min-width="150">
            <template #default="{ row }">
              <span class="algorithm-name">
                {{ row.algorithmName || '-' }} · v{{ row.version || '-' }}
              </span>
            </template>
          </el-table-column>

          <el-table-column label="保持率" width="100">
            <template #default="{ row }">
              <span class="mono">{{ formatRetention(row.predictedRetention) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="半衰期" width="110">
            <template #default="{ row }">
              <span class="mono">{{ formatHalfLife(row.halfLife) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="置信度" width="100">
            <template #default="{ row }">
              <span class="mono">{{ formatConfidence(row.confidence) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="当前记忆状态" width="140">
            <template #default="{ row }">
              <el-tag
                :type="row.current ? 'success' : 'info'"
                effect="plain"
                round
              >
                {{ row.current ? '当前结果' : '历史结果' }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column label="算法启用" width="110">
            <template #default="{ row }">
              <el-tag
                :type="row.algorithmActive ? 'success' : 'info'"
                effect="plain"
                round
              >
                {{ row.algorithmActive ? '已启用' : '未启用' }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column label="计算时间" min-width="170">
            <template #default="{ row }">
              <span class="mono">{{ formatDateTime(row.calculatedAt) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="最近测试" min-width="170">
            <template #default="{ row }">
              <span class="mono">{{ formatDateTime(row.lastTestedAt) }}</span>
            </template>
          </el-table-column>
        </el-table>

        <el-empty v-else description="还没有算法结果" :image-size="80">
          <el-button type="primary" @click="goAlgorithms">
            去算法页面重算
          </el-button>
        </el-empty>
      </template>

      <div class="pagination-row">
        <el-pagination
          :current-page="query.page + 1"
          :page-size="query.size"
          :page-sizes="[20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.filter-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.filter-wide {
  width: min(260px, 100%);
}

.filter-select {
  width: 150px;
}

.result-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.word-name {
  color: #303133;
  font-size: 15px;
  font-weight: 600;
}

.algorithm-name {
  color: #606266;
  font-weight: 500;
}

.expand-panel {
  padding: 4px 12px 12px;
}

.expand-title {
  margin-bottom: 6px;
  color: #909399;
  font-size: 12px;
  font-weight: 600;
}

.pagination-row {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

@media (max-width: 720px) {
  .filter-wide,
  .filter-select {
    flex: 1;
    min-width: 140px;
  }

  .pagination-row {
    justify-content: flex-start;
    overflow-x: auto;
  }
}
</style>
