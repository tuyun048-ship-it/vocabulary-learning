<script setup lang="ts">
import { computed } from 'vue'
import {
  isChoiceQuestion,
  isGrammarQuestion,
  isMatchingQuestion,
  isOrderedBlocksQuestion,
  isTextQuestion,
} from '@/utils/question'
import type { Question, QuestionAnswer } from '@/types/api'

const props = defineProps<{
  question: Question
}>()

const answer = defineModel<QuestionAnswer>({ required: true })
const content = computed(() => props.question.questionContent)

const choiceOptions = computed(() => content.value.options ?? [])
const pairs = computed(() => content.value.pairs ?? [])
const dialogue = computed(() => content.value.dialogue ?? [])
const blanks = computed(() => content.value.blanks ?? [])
const blocks = computed(() => content.value.blocks ?? [])
const matchingRightOptions = computed(() =>
  Array.from(new Set(pairs.value.map((pair) => pair.right))),
)
const orderedBlocks = computed(() => answer.value.orderedBlocks ?? [])

const selectedOption = computed({
  get: () => answer.value.selectedOption ?? '',
  set: (value: string) => {
    answer.value = { ...answer.value, selectedOption: value }
  },
})

const textAnswer = computed({
  get: () => answer.value.answer ?? '',
  set: (value: string) => {
    answer.value = { ...answer.value, answer: value }
  },
})

function matchValue(left: string) {
  return answer.value.matches?.[left] ?? ''
}

function setMatch(left: string, right: string) {
  answer.value = {
    ...answer.value,
    matches: {
      ...(answer.value.matches ?? {}),
      [left]: right,
    },
  }
}

function grammarValue(index: number) {
  return answer.value.answers?.[index] ?? ''
}

function setGrammar(index: number, value: string) {
  const answers = [...(answer.value.answers ?? [])]
  answers[index] = value
  answer.value = { ...answer.value, answers }
}

function isBlockUsed(block: string) {
  return orderedBlocks.value.includes(block)
}

function addBlock(block: string) {
  if (isBlockUsed(block)) return
  answer.value = {
    ...answer.value,
    orderedBlocks: [...orderedBlocks.value, block],
  }
}

function removeBlock(index: number) {
  answer.value = {
    ...answer.value,
    orderedBlocks: orderedBlocks.value.filter((_, current) => current !== index),
  }
}
</script>

<template>
  <div class="question-input">
    <template v-if="isChoiceQuestion(question)">
      <div v-if="question.questionType === 'DIALOGUE_COMPLETION' && dialogue.length" class="dialogue">
        <div v-for="(line, index) in dialogue" :key="index" class="dialogue-line">
          <span class="dialogue-role">{{ line.role }}</span>
          <span>{{ line.text }}</span>
        </div>
      </div>
      <div
        v-if="
          (question.questionType === 'SENTENCE_TRANSLATION' ||
            question.questionType === 'CONTEXT_FILL') &&
          (content.sentenceEn || content.sentence)
        "
        class="source-sentence"
      >
        {{ content.sentenceEn || content.sentence }}
      </div>

      <el-radio-group v-model="selectedOption" class="option-group">
        <el-radio
          v-for="option in choiceOptions"
          :key="option"
          :value="option"
          border
          class="option-radio"
        >
          {{ option }}
        </el-radio>
      </el-radio-group>
    </template>

    <template v-else-if="isMatchingQuestion(question)">
      <div v-if="question.questionType === 'WORD_MATCHING_LISTENING'" class="text-mode-note">
        文字模式：不播放音频，直接显示英文词。
      </div>
      <div class="match-list">
        <div v-for="pair in pairs" :key="pair.left" class="match-row">
          <span class="match-left">{{ pair.left }}</span>
          <el-select
            :model-value="matchValue(pair.left)"
            placeholder="选择英文"
            class="match-select"
            @update:model-value="setMatch(pair.left, $event)"
          >
            <el-option
              v-for="right in matchingRightOptions"
              :key="right"
              :label="right"
              :value="right"
            />
          </el-select>
        </div>
      </div>
    </template>

    <template v-else-if="isGrammarQuestion(question)">
      <div class="grammar-list">
        <div v-for="(blank, index) in blanks" :key="index" class="grammar-row">
          <div class="grammar-sentence">{{ blank.sentence }}</div>
          <el-select
            :model-value="grammarValue(index)"
            placeholder="选择答案"
            class="grammar-select"
            @update:model-value="setGrammar(index, $event)"
          >
            <el-option
              v-for="option in blank.options"
              :key="option"
              :label="option"
              :value="option"
            />
          </el-select>
        </div>
      </div>
    </template>

    <template v-else-if="isOrderedBlocksQuestion(question)">
      <div v-if="question.questionType === 'LISTENING' && content.audioText" class="text-mode-note">
        听力文本（文字模式）：{{ content.audioText }}
      </div>
      <div v-else-if="content.sentenceEn" class="source-sentence">
        {{ content.sentenceEn }}
      </div>

      <div class="block-bank">
        <el-button
          v-for="block in blocks"
          :key="block"
          size="small"
          :disabled="isBlockUsed(block)"
          @click="addBlock(block)"
        >
          {{ block }}
        </el-button>
      </div>
      <div class="block-answer">
        <el-tag
          v-for="(block, index) in orderedBlocks"
          :key="`${block}-${index}`"
          closable
          size="large"
          @close="removeBlock(index)"
        >
          {{ block }}
        </el-tag>
        <span v-if="orderedBlocks.length === 0" class="text-muted">
          点击上方词块，按正确顺序组成句子。
        </span>
      </div>
    </template>

    <template v-else-if="isTextQuestion(question)">
      <div v-if="content.sentenceEn" class="source-sentence">
        {{ content.sentenceEn }}
      </div>
      <div v-if="content.sentenceZh" class="source-translation">
        {{ content.sentenceZh }}
      </div>
      <div
        v-if="question.questionType === 'FILL_BLANK' && (content.firstLetter || content.letterCount)"
        class="fill-hint"
      >
        <el-tag v-if="content.firstLetter" type="info" effect="plain">
          首字母：{{ content.firstLetter }}
        </el-tag>
        <el-tag v-if="content.letterCount" type="info" effect="plain">
          字母数：{{ content.letterCount }}
        </el-tag>
      </div>
      <el-input
        v-if="question.questionType === 'FILL_BLANK' || question.questionType === 'SPELLING'"
        v-model="textAnswer"
        size="large"
        clearable
        placeholder="请输入英文"
      />
      <el-input
        v-else
        v-model="textAnswer"
        type="textarea"
        :rows="3"
        resize="none"
        placeholder="请输入英文句子"
      />
    </template>

    <el-alert
      v-else
      type="warning"
      :closable="false"
      show-icon
      title="当前题型暂不支持答题表单"
    />
  </div>
</template>

<style scoped>
.question-input {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.dialogue {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px 14px;
  border-radius: 6px;
  background: #f5f7fa;
}

.dialogue-line {
  display: flex;
  gap: 10px;
  color: #303133;
  font-size: 14px;
  line-height: 1.7;
}

.dialogue-role {
  flex-shrink: 0;
  color: #409eff;
  font-weight: 600;
}

.source-sentence {
  color: #303133;
  font-size: 17px;
  font-weight: 500;
  line-height: 1.7;
}

.source-translation {
  color: #606266;
  font-size: 14px;
  line-height: 1.7;
}

.text-mode-note {
  padding: 10px 12px;
  border-radius: 6px;
  background: #ecf5ff;
  color: #409eff;
  font-size: 13px;
  line-height: 1.6;
}

.option-group {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 10px;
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

.match-list,
.grammar-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.match-row {
  display: grid;
  grid-template-columns: minmax(90px, 1fr) minmax(150px, 1.2fr);
  align-items: center;
  gap: 14px;
  padding: 10px 12px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafafa;
}

.match-left {
  color: #303133;
  font-size: 15px;
  font-weight: 500;
}

.match-select {
  width: 100%;
}

.grammar-row {
  padding: 12px 14px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafafa;
}

.grammar-sentence {
  color: #303133;
  font-size: 15px;
  line-height: 1.7;
}

.grammar-select {
  width: 100%;
  margin-top: 8px;
}

.block-bank {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.block-answer {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  min-height: 44px;
  padding: 10px 12px;
  border: 1px dashed #c0c4cc;
  border-radius: 6px;
  background: #fafafa;
}

.fill-hint {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
</style>
