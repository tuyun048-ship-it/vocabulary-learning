<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter, onBeforeRouteLeave } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Reading } from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import WordHeader from '@/components/WordHeader.vue'
import { getWordDetail } from '@/api/words'
import { recordEvent } from '@/api/events'
import { getErrorMessage } from '@/api/http'
import type { Pronunciation, WordDetail } from '@/types/api'

const route = useRoute()
const router = useRouter()
const word = ref<WordDetail | null>(null)
const loading = ref(true)
const errorMessage = ref('')

async function loadWord() {
  const id = typeof route.params.id === 'string' ? route.params.id : ''
  if (!id) {
    errorMessage.value = '缺少单词 ID'
    loading.value = false
    return
  }
  loading.value = true
  errorMessage.value = ''
  try {
    word.value = await getWordDetail(id)
    void recordEvent({
      eventType: 'WORD_VIEW',
      wordId: id,
      eventData: { source: 'word_detail' },
    }).catch(() => undefined)
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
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
      if (word.value) {
        void recordEvent({
          eventType: 'AUDIO_PLAY',
          wordId: word.value.id,
          eventData: {
            source: 'word_detail',
            accent: pronunciation.accent,
            audioUrl: pronunciation.audioUrl,
          },
        }).catch(() => undefined)
      }
    })
    .catch(() => {
      ElMessage.error('音频播放失败，请检查音频资源')
    })
}

function goLearn() {
  void router.push('/learn')
}

onBeforeRouteLeave(() => {
  if (word.value) {
    void recordEvent({
      eventType: 'WORD_RETURN',
      wordId: word.value.id,
      eventData: { source: 'word_detail' },
    }).catch(() => undefined)
  }
})

onMounted(() => {
  void loadWord()
})
</script>

<template>
  <div class="page-stack">
    <PageHeading
      title="单词详情"
      description="查看单词的音标、词义、例句、词形和图片资源。"
      :back="true"
      back-label="返回"
    >
      <template #actions>
        <el-button type="primary" @click="goLearn">
          <el-icon><Reading /></el-icon>
          去学习
        </el-button>
      </template>
    </PageHeading>

    <el-skeleton v-if="loading" :rows="8" animated />

    <el-alert
      v-else-if="errorMessage"
      type="error"
      :title="errorMessage"
      :closable="false"
      show-icon
    >
      <template #default>
        <el-button size="small" @click="loadWord">重试</el-button>
      </template>
    </el-alert>

    <template v-else-if="word">
      <el-card shadow="never" class="section-card word-main-card">
        <WordHeader :word="word" @play="handlePlay" />
      </el-card>

      <el-row :gutter="18">
        <el-col :xs="24" :lg="14">
          <el-card shadow="never" class="section-card">
            <template #header>
              <div>
                <h2 class="section-title">词义</h2>
                <p class="section-subtitle">共 {{ word.senses.length }} 条词义</p>
              </div>
            </template>
            <div v-if="word.senses.length" class="sense-list">
              <div v-for="sense in word.senses" :key="sense.id" class="sense-item">
                <div class="sense-meaning">
                  <el-tag v-if="sense.primary" size="small" type="primary" effect="light">
                    主要
                  </el-tag>
                  <el-tag
                    v-if="sense.partOfSpeech"
                    size="small"
                    type="info"
                    effect="plain"
                  >
                    {{ sense.partOfSpeech }}
                  </el-tag>
                  <span>{{ sense.meaningZh }}</span>
                </div>
              </div>
            </div>
            <el-empty v-else description="暂无词义" :image-size="60" />
          </el-card>

          <el-card shadow="never" class="section-card examples-card">
            <template #header>
              <div>
                <h2 class="section-title">例句</h2>
                <p class="section-subtitle">共 {{ word.examples.length }} 条例句</p>
              </div>
            </template>
            <div v-if="word.examples.length" class="example-list">
              <div v-for="example in word.examples" :key="example.id" class="example-item">
                <div class="example-en">{{ example.sentenceEn }}</div>
                <div v-if="example.sentenceZh" class="example-zh">
                  {{ example.sentenceZh }}
                </div>
              </div>
            </div>
            <el-empty v-else description="暂无例句" :image-size="60" />
          </el-card>
        </el-col>

        <el-col :xs="24" :lg="10">
          <el-card shadow="never" class="section-card">
            <template #header>
              <div>
                <h2 class="section-title">词形变化</h2>
                <p class="section-subtitle">共 {{ word.forms.length }} 条</p>
              </div>
            </template>
            <div v-if="word.forms.length" class="form-list">
              <div v-for="form in word.forms" :key="form.id" class="form-item">
                <span class="form-value">{{ form.form }}</span>
                <el-tag v-if="form.formType" size="small" type="info" effect="plain">
                  {{ form.formType }}
                </el-tag>
              </div>
            </div>
            <el-empty v-else description="暂无词形变化" :image-size="60" />
          </el-card>

          <el-card shadow="never" class="section-card">
            <template #header>
              <div>
                <h2 class="section-title">图片</h2>
                <p class="section-subtitle">共 {{ word.images.length }} 张</p>
              </div>
            </template>
            <div v-if="word.images.length" class="image-grid">
              <el-image
                v-for="image in word.images"
                :key="image.id"
                :src="image.imageUrl"
                :alt="image.altText || word.spelling"
                fit="cover"
                class="word-image"
                :preview-src-list="word.images.map((item) => item.imageUrl)"
                preview-teleported
              />
            </div>
            <el-empty v-else description="暂无图片资源" :image-size="60" />
          </el-card>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<style scoped>
.word-main-card :deep(.el-card__body) {
  padding: 22px 24px;
}

.sense-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sense-item {
  padding: 12px 14px;
  border: 1px solid #f0f2f5;
  border-radius: 6px;
  background: #fafafa;
}

.sense-meaning {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  color: #303133;
  font-size: 15px;
  line-height: 1.6;
}

.examples-card {
  margin-top: 18px;
}

.example-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.example-item {
  padding-left: 14px;
  border-left: 3px solid #c6e2ff;
}

.example-en {
  color: #303133;
  font-size: 14px;
  line-height: 1.7;
}

.example-zh {
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
  line-height: 1.6;
}

.form-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.form-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 4px;
  background: #fafafa;
}

.form-value {
  color: #303133;
  font-weight: 500;
}

.image-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.word-image {
  width: 100%;
  height: 120px;
  border-radius: 6px;
  background: #f5f7fa;
}

@media (max-width: 720px) {
  .image-grid {
    grid-template-columns: 1fr;
  }
}
</style>
