<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import { listWords } from '@/api/words'
import { getErrorMessage } from '@/api/http'
import type { WordListItem } from '@/types/api'
import {
  difficultyLabel,
  difficultyTag,
  frequencyLabel,
  frequencyTag,
} from '@/utils/labels'

const router = useRouter()

const query = reactive({
  keyword: '',
  frequencyLevel: '',
  difficultyLevel: undefined as number | undefined,
  page: 0,
  size: 10,
})

const words = ref<WordListItem[]>([])
const total = ref(0)
const loading = ref(false)

const frequencyOptions = [
  { value: 'HIGH', label: '高频' },
  { value: 'MEDIUM', label: '中频' },
  { value: 'LOW', label: '低频' },
]

const difficultyOptions = [
  { value: 1, label: '基础' },
  { value: 2, label: '进阶' },
  { value: 3, label: '挑战' },
]

async function loadWords() {
  loading.value = true
  try {
    const page = await listWords({
      keyword: query.keyword,
      frequencyLevel: query.frequencyLevel,
      difficultyLevel: query.difficultyLevel,
      page: query.page,
      size: query.size,
    })
    words.value = page.content
    total.value = page.totalElements
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 0
  void loadWords()
}

function reset() {
  query.keyword = ''
  query.frequencyLevel = ''
  query.difficultyLevel = undefined
  query.page = 0
  void loadWords()
}

function handlePageChange(page: number) {
  query.page = page - 1
  void loadWords()
}

function handleSizeChange(size: number) {
  query.size = size
  query.page = 0
  void loadWords()
}

function openWord(row: unknown) {
  const word = row as WordListItem
  void router.push(`/words/${word.id}`)
}

onMounted(() => {
  void loadWords()
})
</script>

<template>
  <div class="page-stack">
    <PageHeading
      title="词库"
      description="浏览 Demo 单词，查看音标、词义、例句和词形变化。"
    >
      <template #actions>
        <el-button :loading="loading" @click="loadWords">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
      </template>
    </PageHeading>

    <el-card shadow="never" class="section-card filter-card">
      <div class="filter-row">
        <el-input
          v-model="query.keyword"
          class="keyword-input"
          clearable
          placeholder="搜索单词或释义"
          @keyup.enter="search"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <el-select v-model="query.frequencyLevel" clearable placeholder="词频" class="filter-select">
          <el-option
            v-for="item in frequencyOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-select v-model="query.difficultyLevel" clearable placeholder="难度" class="filter-select">
          <el-option
            v-for="item in difficultyOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-button type="primary" @click="search">
          <el-icon><Search /></el-icon>
          搜索
        </el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="section-card">
      <template #header>
        <div>
          <h2 class="section-title">单词列表</h2>
          <p class="section-subtitle">共 {{ total }} 个单词</p>
        </div>
      </template>

      <el-skeleton v-if="loading && words.length === 0" :rows="6" animated />

      <template v-else>
        <el-table
          v-if="words.length"
          :data="words"
          row-class-name="clickable-row"
          @row-click="openWord"
        >
          <el-table-column label="单词" min-width="220">
            <template #default="{ row }">
              <div class="word-cell">
                <div class="word-cell-spelling">{{ row.spelling }}</div>
                <div class="word-cell-phonetic">
                  <span v-if="row.phoneticUk">英 /{{ row.phoneticUk }}/</span>
                  <span v-if="row.phoneticUs">美 /{{ row.phoneticUs }}/</span>
                  <span v-if="!row.phoneticUk && !row.phoneticUs" class="text-muted">暂无音标</span>
                </div>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="主要释义" min-width="240">
            <template #default="{ row }">
              <div class="meaning-cell">
                <el-tag
                  v-if="row.primaryPartOfSpeech"
                  size="small"
                  type="info"
                  effect="plain"
                >
                  {{ row.primaryPartOfSpeech }}
                </el-tag>
                <span>{{ row.primaryMeaningZh || '—' }}</span>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="难度" width="100">
            <template #default="{ row }">
              <el-tag
                v-if="row.difficultyLevel"
                :type="difficultyTag(row.difficultyLevel)"
                effect="plain"
                round
              >
                {{ difficultyLabel(row.difficultyLevel) }}
              </el-tag>
              <span v-else class="text-muted">—</span>
            </template>
          </el-table-column>

          <el-table-column label="词频" width="100">
            <template #default="{ row }">
              <el-tag
                v-if="row.frequencyLevel"
                :type="frequencyTag(row.frequencyLevel)"
                effect="plain"
                round
              >
                {{ frequencyLabel(row.frequencyLevel) }}
              </el-tag>
              <span v-else class="text-muted">—</span>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="90" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click.stop="openWord(row)">
                查看
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-empty v-else description="没有找到符合条件的单词" :image-size="80" />
      </template>

      <div class="pagination-row">
        <el-pagination
          :current-page="query.page + 1"
          :page-size="query.size"
          :page-sizes="[10, 20, 50]"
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
.filter-card :deep(.el-card__body) {
  padding: 16px 20px;
}

.filter-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.keyword-input {
  width: min(300px, 100%);
}

.filter-select {
  width: 130px;
}

.word-cell-spelling {
  color: #303133;
  font-size: 15px;
  font-weight: 600;
}

.word-cell-phonetic {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 12px;
  margin-top: 4px;
  color: #909399;
  font-size: 11px;
}

.meaning-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #606266;
}

.pagination-row {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

@media (max-width: 720px) {
  .keyword-input {
    width: 100%;
  }

  .filter-select {
    flex: 1;
    min-width: 120px;
  }

  .pagination-row {
    justify-content: flex-start;
    overflow-x: auto;
  }
}
</style>
