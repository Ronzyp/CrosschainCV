<template>
  <div class="panel-card chart-block">
    <div class="panel-header">
      <div>
        <div class="panel-eyebrow">流向分解</div>
        <h3>跨链路径贡献流向</h3>
        <div v-if="selectedCell" class="analytics-sankey-focus">
          <span class="analytics-sankey-focus-label">当前聚焦：</span>
          <ExpandableValue
            class="analytics-sankey-focus-value"
            :value="selectedCell.source"
            :mono="level === 'app'"
            :max-length="level === 'app' ? 14 : 28"
            :popover-width="620"
          />
          <span class="analytics-sankey-focus-arrow">→</span>
          <ExpandableValue
            class="analytics-sankey-focus-value"
            :value="selectedCell.target"
            :mono="level === 'app'"
            :max-length="level === 'app' ? 14 : 28"
            :popover-width="620"
          />
        </div>
      </div>
      <div class="analytics-chart-meta">
        <span>源端</span>
        <span>中继路径</span>
        <span>目的端</span>
      </div>
    </div>
    <div v-if="!hasData" class="chart-empty">当前暂无真实流向数据</div>
    <VChart v-else class="chart sankey-chart" :option="option" autoresize />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import VChart from 'vue-echarts'
import ExpandableValue from '@/components/ExpandableValue.vue'
import { buildSankeyOption } from '@/charts/options'
import type { HeatmapCell, HeatmapResponse } from '@/types/api'

const props = defineProps<{ data?: HeatmapResponse['sankey']; selectedCell?: HeatmapCell | null; level?: 'chain' | 'domain' | 'app' }>()

const filteredData = computed(() => {
  if (!props.selectedCell || !props.data) return props.data
  const source = props.selectedCell.source
  const target = props.selectedCell.target
  const keepLinks = (props.data.links || []).filter((link) =>
    (link.source === source && link.target === 'Relayer') || (link.source === 'Relayer' && link.target === target),
  )
  const keepNodes = (props.data.nodes || []).filter((node) =>
    [source, target, 'Relayer'].includes(node.name),
  )
  return {
    nodes: keepNodes,
    links: keepLinks,
  }
})

const option = computed(() => buildSankeyOption(filteredData.value, props.level || 'domain'))
const hasData = computed(() => Boolean(filteredData.value?.links?.length))
</script>
