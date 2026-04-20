<template>
  <div class="panel-card analytics-detail-card">
    <div class="panel-header">
      <div>
        <div class="panel-eyebrow">路径详情</div>
        <div v-if="selectedCell" class="analytics-path-title">
          <div class="analytics-path-node">
            <div class="analytics-path-node-label">{{ leftLabel }}</div>
            <ExpandableValue :value="selectedCell.source" :mono="level === 'app'" :max-length="level === 'app' ? 14 : 32" />
          </div>
          <div class="analytics-path-arrow">→</div>
          <div class="analytics-path-node">
            <div class="analytics-path-node-label">{{ rightLabel }}</div>
            <ExpandableValue :value="selectedCell.target" :mono="level === 'app'" :max-length="level === 'app' ? 14 : 32" />
          </div>
        </div>
        <h3 v-else>选择路径方块查看明细</h3>
      </div>
      <el-tag v-if="selectedCell" type="primary" effect="light" round>
        {{ selectedCell.count }} 条消息
      </el-tag>
    </div>

    <div v-if="!selectedCell" class="analytics-detail-empty">
      点击左侧热力图中的任意路径方块，可查看该路径下的域名/应用贡献明细。
    </div>

    <template v-else>
      <div class="analytics-detail-summary">
        <div class="analytics-detail-stat">
          <span>消息数</span>
          <strong>{{ selectedCell.count }}</strong>
        </div>
        <div class="analytics-detail-stat">
          <span>成功率</span>
          <strong>{{ (selectedCell.successRate * 100).toFixed(1) }}%</strong>
        </div>
        <div class="analytics-detail-stat">
          <span>平均时延</span>
          <strong>{{ formatDuration(selectedCell.avgLatencyMs) }}</strong>
        </div>
        <div class="analytics-detail-stat">
          <span>最近一笔时间</span>
          <strong>{{ selectedCell.latestTime || '-' }}</strong>
        </div>
      </div>

      <div class="analytics-route-chips">
        <span v-if="selectedCell.sourceChain">源链：{{ selectedCell.sourceChain }}</span>
        <span v-if="selectedCell.targetChain">目标链：{{ selectedCell.targetChain }}</span>
        <span v-if="selectedCell.appPairs?.length">应用对：{{ selectedCell.appPairs.length }}</span>
      </div>

      <el-table :data="selectedCell.details || []" height="360" stripe class="analytics-detail-table">
        <el-table-column label="贡献路径" min-width="170">
          <template #default="{ row }">
            <div class="analytics-inline-path">
              <ExpandableValue
                :value="detailPathStart(row)"
                :mono="level === 'app'"
                :max-length="level === 'app' ? 18 : 26"
              />
              <span class="analytics-inline-path-arrow">→</span>
              <ExpandableValue
                :value="detailPathEnd(row)"
                :mono="level === 'app'"
                :max-length="level === 'app' ? 18 : 26"
              />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="消息数" prop="count" width="90" />
        <el-table-column label="应用对" min-width="190">
          <template #default="{ row }">
            <div class="analytics-inline-path">
              <ExpandableValue :value="row.sourceApp || '-'" :mono="true" :max-length="18" />
              <span class="analytics-inline-path-arrow">→</span>
              <ExpandableValue :value="row.targetApp || '-'" :mono="true" :max-length="18" />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="所在物理链" min-width="150">
          <template #default="{ row }">
            {{ `${row.sourceChain || '-'} → ${row.targetChain || '-'}` }}
          </template>
        </el-table-column>
        <el-table-column label="最近时间" prop="latestTime" min-width="160" />
      </el-table>

      <div v-if="selectedCell.details?.[0]?.note" class="analytics-detail-note">
        {{ selectedCell.details[0].note }}
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import ExpandableValue from '@/components/ExpandableValue.vue'
import type { HeatmapCell, HeatmapDetail } from '@/types/api'
import { formatDuration } from '@/utils/display'

const props = defineProps<{ selectedCell?: HeatmapCell | null; level?: 'chain' | 'domain' | 'app' }>()

const leftLabel = computed(() => {
  if (props.level === 'app') return '发送应用'
  if (props.level === 'domain') return '发送域名'
  return '发送链'
})

const rightLabel = computed(() => {
  if (props.level === 'app') return '接收应用'
  if (props.level === 'domain') return '接收域名'
  return '接收链'
})

function detailPathStart(row: HeatmapDetail) {
  if (row.viaDomains?.includes('->')) return row.viaDomains.split('->')[0]?.trim() || '-'
  if (row.viaDomains?.includes('→')) return row.viaDomains.split('→')[0]?.trim() || '-'
  return row.sourceDomain || row.sourceApp || row.source || '-'
}

function detailPathEnd(row: HeatmapDetail) {
  if (row.viaDomains?.includes('->')) return row.viaDomains.split('->')[1]?.trim() || '-'
  if (row.viaDomains?.includes('→')) return row.viaDomains.split('→')[1]?.trim() || '-'
  return row.targetDomain || row.targetApp || row.target || '-'
}
</script>
