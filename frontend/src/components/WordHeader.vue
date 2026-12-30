<script setup lang="ts">
import { computed } from 'vue'
import { Headset } from '@element-plus/icons-vue'
import {
  difficultyLabel,
  difficultyTag,
  frequencyLabel,
  frequencyTag,
} from '@/utils/labels'
import type { Pronunciation, WordDetail } from '@/types/api'

const props = defineProps<{
  word: WordDetail
  compact?: boolean
}>()

defineEmits<{
  play: [pronunciation: Pronunciation]
}>()

const primarySense = computed(
  () => props.word.senses.find((sense) => sense.primary) ?? props.word.senses[0],
)
</script>

<template>
  <div class="word-header" :class="{ 'word-header--compact': compact }">
    <div class="word-heading-row">
      <div class="word-heading-main">
        <h2 class="word-spelling">{{ word.spelling }}</h2>
        <div class="word-meta">
          <span v-if="word.phoneticUk">英 /{{ word.phoneticUk }}/</span>
          <span v-if="word.phoneticUs">美 /{{ word.phoneticUs }}/</span>
          <span v-if="!word.phoneticUk && !word.phoneticUs" class="muted">暂无音标</span>
        </div>
      </div>
      <div class="word-tags">
        <el-tag
          v-if="word.frequencyLevel"
          :type="frequencyTag(word.frequencyLevel)"
          effect="plain"
          round
        >
          {{ frequencyLabel(word.frequencyLevel) }}
        </el-tag>
        <el-tag
          v-if="word.difficultyLevel"
          :type="difficultyTag(word.difficultyLevel)"
          effect="plain"
          round
        >
          {{ difficultyLabel(word.difficultyLevel) }}
        </el-tag>
      </div>
    </div>

    <div v-if="primarySense" class="primary-meaning">
      <el-tag v-if="primarySense.partOfSpeech" size="small" type="info" effect="plain">
        {{ primarySense.partOfSpeech }}
      </el-tag>
      <span>{{ primarySense.meaningZh }}</span>
    </div>

    <div class="pronunciation-row">
      <template v-if="word.pronunciations.length">
        <el-button
          v-for="pronunciation in word.pronunciations"
          :key="pronunciation.id"
          size="small"
          round
          @click="$emit('play', pronunciation)"
        >
          <el-icon><Headset /></el-icon>
          {{ pronunciation.accent || '播放发音' }}
        </el-button>
      </template>
      <el-tag v-else type="info" effect="plain" round>暂无发音资源</el-tag>
    </div>
  </div>
</template>

<style scoped>
.word-header {
  padding: 4px 0;
}

.word-heading-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.word-heading-main {
  min-width: 0;
}

.word-spelling {
  margin: 0;
  color: #303133;
  font-size: 34px;
  font-weight: 600;
  line-height: 1.2;
  letter-spacing: -0.01em;
  word-break: break-word;
}

.word-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 14px;
  margin-top: 8px;
  color: #606266;
  font-size: 13px;
}

.word-tags {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 6px;
}

.primary-meaning {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 14px;
  color: #303133;
  font-size: 16px;
  font-weight: 500;
  line-height: 1.6;
}

.pronunciation-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 16px;
}

.muted {
  color: #909399;
}

.word-header--compact .word-spelling {
  font-size: 28px;
}

.word-header--compact .word-heading-row {
  gap: 10px;
}

.word-header--compact .primary-meaning {
  margin-top: 10px;
  font-size: 15px;
}

.word-header--compact .pronunciation-row {
  margin-top: 12px;
}
</style>
