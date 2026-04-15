<template>
  <div class="page-stack">
    <div class="panel-card analytics-hero-card">
      <div class="panel-header">
        <div>
          <div class="panel-eyebrow">统计维度</div>
          <h3>{{ pageTitle }}</h3>
        </div>
      </div>
    </div>

    <div class="panel-card analytics-filter-card">
      <div class="analytics-toolbar">
        <el-segmented v-model="level" :options="segmentOptions" @change="loadHeatmap" />
        <el-date-picker
          v-model="dateRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          format="YYYY-MM-DD HH:mm:ss"
          value-format="YYYY-MM-DD HH:mm:ss"
          @change="loadHeatmap"
        />
        <el-switch
          v-model="excludeSelfLoop"
          active-text="排除自环"
          inactive-text="包含自环"
          @change="loadHeatmap"
        />
        <el-button text type="primary" @click="resetFilters">重置筛选</el-button>
      </div>

      <div class="analytics-overview-strip">
        <div class="analytics-overview-item">
          <span>当前维度</span>
          <strong>{{ levelLabel }}</strong>
        </div>
        <div class="analytics-overview-item">
          <span>数据来源</span>
          <strong>{{ heatmap.dataOrigin || '真实数据库' }}</strong>
        </div>
        <div class="analytics-overview-item">
          <span>路径总量</span>
          <strong>{{ heatmap.totalMessages || 0 }}</strong>
        </div>
        <div class="analytics-overview-item">
          <span>最近更新时间</span>
          <strong>{{ heatmap.latestTime || '-' }}</strong>
        </div>
      </div>
    </div>

    <div class="analytics-main-grid">
      <HeatmapChart :data="heatmap" @cell-click="handleCellClick" />
      <AnalyticsDetailPanel :selected-cell="selectedCell" />
    </div>

    <SankeyChart :data="heatmap.sankey" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { getHeatmap } from '@/api/analytics'
import AnalyticsDetailPanel from '@/components/AnalyticsDetailPanel.vue'
import HeatmapChart from '@/components/HeatmapChart.vue'
import SankeyChart from '@/components/SankeyChart.vue'
import { isMockMode } from '@/config/dataMode'
import { REFRESH_INTERVAL_MS } from '@/config/refresh'
import { mockHeatmap } from '@/mock/relayer'
import type { HeatmapCell, HeatmapResponse } from '@/types/api'

const level = ref<'chain' | 'domain' | 'app'>('domain')
const excludeSelfLoop = ref(true)
const dateRange = ref<[string, string] | null>(buildDefaultRange())
const selectedCell = ref<HeatmapCell | null>(null)

const segmentOptions = [
  { label: '链级', value: 'chain' },
  { label: '域名级', value: 'domain' },
  { label: '应用级', value: 'app' },
]

const createEmptyHeatmap = (currentLevel: 'chain' | 'domain' | 'app'): HeatmapResponse => ({
  level: currentLevel,
  xAxis: [],
  yAxis: [],
  matrix: [],
  sankey: {
    nodes: [],
    links: [],
  },
})

const heatmap = ref<HeatmapResponse>(isMockMode ? mockHeatmap : createEmptyHeatmap(level.value))
const loading = ref(false)
let timer: ReturnType<typeof setInterval> | null = null

const levelLabel = computed(() => {
  const map: Record<string, string> = {
    chain: '链级',
    domain: '域名级',
    app: '应用级',
  }
  return map[level.value]
})

function buildDefaultRange(): [string, string] {
  const end = new Date()
  const start = new Date(end.getTime() - 7 * 24 * 60 * 60 * 1000)
  return [formatDate(start), formatDate(end)]
}

function formatDate(date: Date) {
  const y = date.getFullYear()
  const m = `${date.getMonth() + 1}`.padStart(2, '0')
  const d = `${date.getDate()}`.padStart(2, '0')
  const hh = `${date.getHours()}`.padStart(2, '0')
  const mm = `${date.getMinutes()}`.padStart(2, '0')
  const ss = `${date.getSeconds()}`.padStart(2, '0')
  return `${y}-${m}-${d} ${hh}:${mm}:${ss}`
}

function handleCellClick(cell: HeatmapCell) {
  selectedCell.value = cell
}

async function loadHeatmap() {
  if (loading.value) return
  if (isMockMode) {
    heatmap.value = { ...mockHeatmap, level: level.value }
    selectedCell.value = heatmap.value.matrix[0] || null
    return
  }
  loading.value = true
  try {
    const res = await getHeatmap({
      level: level.value,
      from: dateRange.value?.[0],
      to: dateRange.value?.[1],
      excludeSelfLoop: excludeSelfLoop.value,
    })
    heatmap.value = res.data
    selectedCell.value = heatmap.value.matrix[0] || null
  } catch (error) {
    console.warn('Analytics API unavailable.', error)
    heatmap.value = createEmptyHeatmap(level.value)
    selectedCell.value = null
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadHeatmap()
  if (isMockMode) return
  timer = setInterval(() => { void loadHeatmap() }, REFRESH_INTERVAL_MS.analytics)
})

onUnmounted(() => {
  if (timer !== null) clearInterval(timer)
})

function resetFilters() {
  level.value = 'domain'
  excludeSelfLoop.value = true
  dateRange.value = buildDefaultRange()
  void loadHeatmap()
}

const pageTitle = computed(() => {
  const map: Record<string, string> = {
    chain: '链级跨链路径分析',
    domain: '域名级跨链路径分析',
    app: '应用级跨链路径分析',
  }
  return map[level.value]
})
</script>
