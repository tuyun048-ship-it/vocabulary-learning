<script setup lang="ts">
import { useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'

const props = defineProps<{
  title: string
  description?: string
  back?: boolean
  backTo?: string
  backLabel?: string
}>()

const router = useRouter()

function goBack() {
  if (props.backTo) {
    void router.push(props.backTo)
    return
  }
  router.back()
}
</script>

<template>
  <div class="page-heading">
    <div class="page-heading__main">
      <el-button v-if="back || backTo !== undefined" class="back-button" text @click="goBack">
        <el-icon><ArrowLeft /></el-icon>
        {{ backLabel || '返回' }}
      </el-button>
      <h1 class="page-title">{{ title }}</h1>
      <p v-if="description" class="page-description">{{ description }}</p>
    </div>
    <div class="page-heading__actions">
      <slot name="actions" />
    </div>
  </div>
</template>

<style scoped>
.page-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
}

.page-heading__main {
  min-width: 0;
}

.back-button {
  margin: 0 0 8px -8px;
  color: #606266;
}

.page-title {
  margin: 0;
  color: #303133;
  font-size: 24px;
  font-weight: 600;
  line-height: 1.35;
}

.page-description {
  margin: 8px 0 0;
  color: #909399;
  font-size: 14px;
  line-height: 1.7;
}

.page-heading__actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 4px;
}

@media (max-width: 720px) {
  .page-heading {
    flex-direction: column;
    gap: 12px;
  }

  .page-heading__actions {
    justify-content: flex-start;
    padding-top: 0;
  }
}
</style>
