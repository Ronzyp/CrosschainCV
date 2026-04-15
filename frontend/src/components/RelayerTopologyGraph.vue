<template>
  <div class="panel-card graph-panel">
    <div class="panel-header">
      <div>
        <div class="panel-eyebrow">网络拓扑</div>
        <h3>多链拓扑</h3>
      </div>
      <div class="topology-caption">
        以真实区块链为基础展示域名、委员会与中继流向
      </div>
    </div>
    <VChart class="chart" :style="{ height: `${chartHeight}px` }" :option="option" autoresize />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import VChart from 'vue-echarts'
import { buildTopologyOption, estimateTopologyHeight } from '@/charts/options'
import type { TopologyData } from '@/types/api'

const props = defineProps<{ data?: TopologyData }>()

const option = computed(() => buildTopologyOption(props.data))
const chartHeight = computed(() => estimateTopologyHeight(props.data))
</script>
