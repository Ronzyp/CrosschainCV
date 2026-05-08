<template>
  <div class="page-stack">
    <div class="panel-card analytics-hero-card analytics-hero-card--paths">
      <div class="panel-header">
        <div>
          <div class="panel-eyebrow">路径分析</div>
          <h3>{{ pageTitle }}</h3>
          <p class="analytics-hero-desc">
            按发送端与接收端构建跨链路径矩阵，展示链、域名、应用之间的真实消息流量、成功率与处理时延。
          </p>
        </div>
        <div class="analytics-hero-badge">
          <span>真实数据库</span>
          <strong>{{ heatmap.dataOrigin || '实时统计' }}</strong>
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
          <span>有效路径数</span>
          <strong>{{ activePathCount }}</strong>
        </div>
        <div class="analytics-overview-item">
          <span>路径总量</span>
          <strong>{{ heatmap.totalMessages || 0 }}</strong>
        </div>
        <div class="analytics-overview-item">
          <span>综合成功率</span>
          <strong>{{ weightedSuccessRate }}</strong>
        </div>
        <div class="analytics-overview-item">
          <span>平均处理时延</span>
          <strong>{{ weightedLatency }}</strong>
        </div>
        <div class="analytics-overview-item">
          <span>最高频路径</span>
          <strong class="analytics-overview-path">
            <ExpandableValue
              :value="peakPathFullLabel"
              :mono="level === 'app'"
              :max-length="level === 'app' ? 24 : 40"
              :popover-width="640"
            />
          </strong>
        </div>
      </div>
    </div>

    <div class="analytics-main-grid">
      <HeatmapChart :data="heatmap" @cell-click="handleCellClick" />
      <AnalyticsDetailPanel :selected-cell="selectedCell" :level="level" />
    </div>

    <div class="analytics-chart-grid">
      <PathRankingChart :data="heatmap" />
      <SankeyChart :data="heatmap.sankey" :selected-cell="selectedCell" :level="level" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { getHeatmap } from '@/api/analytics'
import AnalyticsDetailPanel from '@/components/AnalyticsDetailPanel.vue'
import ExpandableValue from '@/components/ExpandableValue.vue'
import HeatmapChart from '@/components/HeatmapChart.vue'
import PathRankingChart from '@/components/PathRankingChart.vue'
import SankeyChart from '@/components/SankeyChart.vue'
import { isMockMode } from '@/config/dataMode'
import { REFRESH_INTERVAL_MS } from '@/config/refresh'
import { mockHeatmap } from '@/mock/relayer'
import type { HeatmapCell, HeatmapResponse } from '@/types/api'
import { formatDuration, normalizeHexDisplay } from '@/utils/display'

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

const activePathCount = computed(() => heatmap.value.matrix?.length || 0)

const weightedSuccessRate = computed(() => {
  const total = heatmap.value.matrix.reduce((sum, item) => sum + (item.count || 0), 0)
  if (!total) return '-'
  const weighted = heatmap.value.matrix.reduce((sum, item) => sum + (item.count || 0) * (item.successRate || 0), 0)
  return `${((weighted / total) * 100).toFixed(1)}%`
})

const weightedLatency = computed(() => {
  const total = heatmap.value.matrix.reduce((sum, item) => sum + (item.count || 0), 0)
  if (!total) return '-'
  const weighted = heatmap.value.matrix.reduce((sum, item) => sum + (item.count || 0) * (item.avgLatencyMs || 0), 0)
  return formatDuration(weighted / total)
})

const peakPathFullLabel = computed(() => {
  const peak = [...heatmap.value.matrix].sort((left, right) => (right.count || 0) - (left.count || 0))[0]
  if (!peak) return '-'
  return `${normalizeHexDisplay(peak.source)} → ${normalizeHexDisplay(peak.target)}`
})

function buildDefaultRange(): [string, string] {
  const end = new Date()
  const start = new Date(end.getTime() - 30 * 24 * 60 * 60 * 1000)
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

function pickDefaultCell(data: HeatmapResponse) {
  return [...(data.matrix || [])].sort((left, right) => {
    if ((right.count || 0) !== (left.count || 0)) return (right.count || 0) - (left.count || 0)
    return (right.successRate || 0) - (left.successRate || 0)
  })[0] || null
}

async function loadHeatmap() {
  if (loading.value) return
  if (isMockMode) {
    heatmap.value = { ...mockHeatmap, level: level.value }
    selectedCell.value = pickDefaultCell(heatmap.value)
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
    selectedCell.value = pickDefaultCell(heatmap.value)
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
