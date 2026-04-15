<template>
  <div class="panel-card chart-block">
    <div class="panel-header">
      <div>
        <div class="panel-eyebrow">流向图</div>
        <h3>源链 -> 中继服务 -> 目标链</h3>
      </div>
    </div>
    <div v-if="!hasData" class="chart-empty">当前暂无真实流向数据</div>
    <VChart v-else class="chart sankey-chart" :option="option" autoresize />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import VChart from 'vue-echarts'
import { buildSankeyOption } from '@/charts/options'
import type { HeatmapResponse } from '@/types/api'

const props = defineProps<{ data?: HeatmapResponse['sankey'] }>()
const option = computed(() => buildSankeyOption(props.data))
const hasData = computed(() => Boolean(props.data?.links?.length))
</script>
