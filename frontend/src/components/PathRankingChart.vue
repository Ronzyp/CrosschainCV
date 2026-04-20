<template>
  <div class="panel-card chart-block analytics-ranking-card">
    <div class="panel-header">
      <div>
        <div class="panel-eyebrow">路径排行</div>
        <h3>高频跨链路径 Top 10</h3>
      </div>
      <div class="analytics-chart-meta">
        <span>按消息量排序</span>
        <span>点击热力图查看明细</span>
      </div>
    </div>
    <div v-if="!hasData" class="chart-empty">当前日期范围内暂无可排行的真实路径数据</div>
    <VChart v-else class="chart analytics-ranking" :option="option" autoresize />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import VChart from 'vue-echarts'
import { buildPathRankingOption } from '@/charts/options'
import type { HeatmapResponse } from '@/types/api'

const props = defineProps<{ data?: HeatmapResponse }>()

const option = computed(() => buildPathRankingOption(props.data))
const hasData = computed(() => Boolean(props.data?.matrix?.length))
</script>
