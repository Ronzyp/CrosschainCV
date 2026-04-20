<template>
  <div class="panel-card chart-block analytics-heatmap-card">
    <div class="panel-header">
      <div>
        <div class="panel-eyebrow">路径热力图</div>
        <h3>{{ title }}</h3>
      </div>
      <div class="analytics-chart-meta">
        <span>横轴：接收端</span>
        <span>纵轴：发送端</span>
        <span>颜色越深表示消息越密集</span>
      </div>
    </div>
    <div v-if="!hasData" class="chart-empty">当前日期范围内暂无真实路径统计数据</div>
    <VChart v-else class="chart analytics-heatmap" :option="option" autoresize @click="handleClick" />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import VChart from 'vue-echarts'
import { buildHeatmapOption } from '@/charts/options'
import type { HeatmapCell, HeatmapResponse } from '@/types/api'

const props = defineProps<{ data?: HeatmapResponse }>()
const emit = defineEmits<{
  (e: 'cell-click', value: HeatmapCell): void
}>()

const option = computed(() => buildHeatmapOption(props.data))
const hasData = computed(() => Boolean(props.data?.matrix?.length))
const title = computed(() => {
  const map: Record<string, string> = {
    chain: '链级路径矩阵',
    domain: '域名级路径矩阵',
    app: '应用级路径矩阵',
  }
  return map[props.data?.level || 'domain']
})

function handleClick(params: any) {
  const raw = params?.data?.raw as HeatmapCell | undefined
  if (raw) emit('cell-click', raw)
}
</script>
