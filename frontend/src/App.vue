<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Menu, UserFilled } from '@element-plus/icons-vue'
import AppSidebar from '@/components/AppSidebar.vue'
import { getHealth } from '@/api/system'
import type { TagType } from '@/utils/labels'

const route = useRoute()
const drawerVisible = ref(false)
const backendOnline = ref<boolean | null>(null)

const pageTitle = computed(() => {
  const title = route.meta.title
  return typeof title === 'string' ? title : '首页'
})

const healthLabel = computed(() => {
  if (backendOnline.value === null) return '服务检测中'
  return backendOnline.value ? '服务正常' : '服务未连接'
})

const healthTagType = computed<TagType>(() => {
  if (backendOnline.value === null) return 'info'
  return backendOnline.value ? 'success' : 'danger'
})

async function checkHealth() {
  try {
    const health = await getHealth()
    backendOnline.value = health.status === 'UP'
  } catch {
    backendOnline.value = false
  }
}

onMounted(() => {
  void checkHealth()
})

watch(
  () => route.fullPath,
  () => {
    drawerVisible.value = false
  },
)
</script>

<template>
  <el-container class="app-shell">
    <el-aside class="app-sidebar" width="220px">
      <AppSidebar />
    </el-aside>

    <el-container class="app-body">
      <el-header class="app-header" height="64px">
        <div class="header-left">
          <el-button
            class="mobile-menu-button"
            text
            circle
            aria-label="打开导航"
            @click="drawerVisible = true"
          >
            <el-icon :size="20"><Menu /></el-icon>
          </el-button>
          <el-breadcrumb separator="/" class="header-breadcrumb">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="route.path !== '/'">
              {{ pageTitle }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="header-right">
          <el-tag :type="healthTagType" effect="plain" round class="health-tag">
            <span class="health-dot" :class="`health-dot--${healthTagType}`" />
            {{ healthLabel }}
          </el-tag>
          <el-tag type="info" effect="plain" round class="user-tag">
            <el-icon><UserFilled /></el-icon>
            local
          </el-tag>
        </div>
      </el-header>

      <el-main class="app-main">
        <div class="app-content">
          <router-view v-slot="{ Component, route: currentRoute }">
            <transition name="page-fade" mode="out-in">
              <component :is="Component" :key="currentRoute.fullPath" />
            </transition>
          </router-view>
        </div>
      </el-main>
    </el-container>

    <el-drawer
      v-model="drawerVisible"
      direction="ltr"
      size="240px"
      :with-header="false"
      class="mobile-drawer"
    >
      <AppSidebar @navigate="drawerVisible = false" />
    </el-drawer>
  </el-container>
</template>

<style scoped>
.app-shell {
  height: 100vh;
  overflow: hidden;
}

.app-sidebar {
  z-index: 10;
  overflow: hidden;
  background: #ffffff;
  border-right: 1px solid #ebeef5;
}

.app-body {
  min-width: 0;
  height: 100vh;
}

.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 0 24px;
  background: #ffffff;
  border-bottom: 1px solid #ebeef5;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.header-breadcrumb {
  min-width: 0;
}

.header-right {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  gap: 10px;
}

.health-tag,
.user-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.health-dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}

.user-tag .el-icon {
  margin-right: 2px;
}

.mobile-menu-button {
  display: none;
}

.app-main {
  padding: 24px;
  overflow-y: auto;
  background: #f5f7fa;
}

.app-content {
  width: 100%;
  max-width: 1280px;
  margin: 0 auto;
}

.page-fade-enter-active,
.page-fade-leave-active {
  transition:
    opacity 0.16s ease,
    transform 0.16s ease;
}

.page-fade-enter-from {
  opacity: 0;
  transform: translateY(4px);
}

.page-fade-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

@media (max-width: 900px) {
  .app-sidebar {
    display: none;
  }

  .mobile-menu-button {
    display: inline-flex;
  }

  .app-header {
    padding: 0 16px;
  }

  .app-main {
    padding: 16px;
  }

  .health-tag {
    display: none;
  }
}
</style>
