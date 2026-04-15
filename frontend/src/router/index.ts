import { createRouter, createWebHistory } from 'vue-router'
import GlobalOverviewPage from '@/pages/GlobalOverviewPage.vue'
import MessageTracePage from '@/pages/MessageTracePage.vue'
import AnalyticsHeatmapPage from '@/pages/AnalyticsHeatmapPage.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/overview' },
    { path: '/overview', component: GlobalOverviewPage },
    { path: '/trace/:messageId?', component: MessageTracePage },
    { path: '/analytics', component: AnalyticsHeatmapPage },
  ],
})

export default router
