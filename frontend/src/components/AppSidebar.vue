<script setup lang="ts">
import { computed, type Component } from 'vue'
import { useRoute } from 'vue-router'
import {
  Calendar,
  Collection,
  Cpu,
  House,
  Reading,
  Setting,
} from '@element-plus/icons-vue'

defineEmits<{
  navigate: []
}>()

interface MenuItem {
  path: string
  label: string
  icon: Component
}

const menuItems: MenuItem[] = [
  { path: '/', label: '首页', icon: House },
  { path: '/words', label: '词库', icon: Collection },
  { path: '/learn', label: '学习', icon: Reading },
  { path: '/review', label: '复习', icon: Calendar },
  { path: '/algorithms', label: '算法', icon: Cpu },
  { path: '/settings', label: '设置', icon: Setting },
]

const route = useRoute()

const activeMenu = computed(() => {
  const path = route.path
  if (path.startsWith('/words')) return '/words'
  if (path.startsWith('/learn')) return '/learn'
  if (path.startsWith('/review')) return '/review'
  if (path.startsWith('/algorithms')) return '/algorithms'
  if (path.startsWith('/settings')) return '/settings'
  return '/'
})
</script>

<template>
  <div class="sidebar">
    <div class="brand">
      <div class="brand-mark">V</div>
      <div class="brand-text">
        <div class="brand-name">Vocab</div>
        <div class="brand-subtitle">英语单词学习</div>
      </div>
    </div>

    <el-menu
      :default-active="activeMenu"
      class="sidebar-menu"
      router
      @select="$emit('navigate')"
    >
      <el-menu-item v-for="item in menuItems" :key="item.path" :index="item.path">
        <el-icon><component :is="item.icon" /></el-icon>
        <span>{{ item.label }}</span>
      </el-menu-item>
    </el-menu>

    <div class="sidebar-footer">
      <div class="user-card">
        <el-avatar :size="34" class="user-avatar">L</el-avatar>
        <div class="user-meta">
          <div class="user-name">local</div>
          <div class="user-role">本地 Demo 用户</div>
        </div>
      </div>
      <div class="stack-note">Spring Boot · Vue 3 · Element Plus</div>
    </div>
  </div>
</template>

<style scoped>
.sidebar {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #ffffff;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 64px;
  padding: 0 22px;
  border-bottom: 1px solid #ebeef5;
}

.brand-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: linear-gradient(135deg, #409eff, #337ecc);
  box-shadow: 0 4px 10px rgb(64 158 255 / 30%);
  color: #ffffff;
  font-size: 19px;
  font-weight: 700;
  line-height: 1;
}

.brand-name {
  color: #303133;
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 0.02em;
  line-height: 1.2;
}

.brand-subtitle {
  margin-top: 2px;
  color: #909399;
  font-size: 11px;
  line-height: 1.2;
}

.sidebar-menu {
  flex: 1;
  border-right: none;
  padding-top: 12px;
}

.sidebar-menu :deep(.el-menu-item) {
  height: 48px;
  margin: 2px 12px;
  border-radius: 6px;
  color: #606266;
  font-size: 14px;
}

.sidebar-menu :deep(.el-menu-item:hover) {
  background: #f5f7fa;
}

.sidebar-menu :deep(.el-menu-item.is-active) {
  background: #ecf5ff;
  color: #409eff;
  font-weight: 600;
}

.sidebar-menu :deep(.el-menu-item.is-active .el-icon) {
  color: #409eff;
}

.sidebar-footer {
  padding: 16px 18px 18px;
  border-top: 1px solid #ebeef5;
}

.user-card {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-avatar {
  background: #ecf5ff;
  color: #409eff;
  font-weight: 600;
}

.user-name {
  color: #303133;
  font-size: 13px;
  font-weight: 600;
  line-height: 1.3;
}

.user-role {
  margin-top: 2px;
  color: #909399;
  font-size: 11px;
  line-height: 1.3;
}

.stack-note {
  margin-top: 14px;
  color: #c0c4cc;
  font-size: 10px;
  line-height: 1.4;
}
</style>
