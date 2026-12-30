import { createRouter, createWebHistory } from 'vue-router'

const HomeView = () => import('@/views/HomeView.vue')
const WordsView = () => import('@/views/WordsView.vue')
const WordDetailView = () => import('@/views/WordDetailView.vue')
const LearningView = () => import('@/views/LearningView.vue')
const ReviewView = () => import('@/views/ReviewView.vue')
const AlgorithmsView = () => import('@/views/AlgorithmsView.vue')
const AlgorithmResultsView = () => import('@/views/AlgorithmResultsView.vue')
const SettingsView = () => import('@/views/SettingsView.vue')

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
      meta: { title: '首页' },
    },
    {
      path: '/words',
      name: 'words',
      component: WordsView,
      meta: { title: '词库' },
    },
    {
      path: '/words/:id',
      name: 'word-detail',
      component: WordDetailView,
      meta: { title: '单词详情' },
    },
    {
      path: '/learn',
      name: 'learning',
      component: LearningView,
      meta: { title: '学习' },
    },
    {
      path: '/learn/:sessionId',
      name: 'learning-session',
      component: LearningView,
      meta: { title: '学习' },
    },
    {
      path: '/review',
      name: 'review',
      component: ReviewView,
      meta: { title: '复习' },
    },
    {
      path: '/algorithms',
      name: 'algorithms',
      component: AlgorithmsView,
      meta: { title: '算法' },
    },
    {
      path: '/algorithms/results',
      name: 'algorithm-results',
      component: AlgorithmResultsView,
      meta: { title: '算法结果' },
    },
    {
      path: '/settings',
      name: 'settings',
      component: SettingsView,
      meta: { title: '设置' },
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/',
    },
  ],
})

router.afterEach((to) => {
  const title = typeof to.meta.title === 'string' ? to.meta.title : '英语单词学习'
  document.title = `${title} · 英语单词学习`
})

export default router
