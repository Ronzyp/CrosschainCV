<template>
  <div class="panel-card">
    <div class="panel-header">
      <div>
        <div class="panel-eyebrow">实时交易列表</div>
        <h3>跨链交易处理概览</h3>
      </div>
      <el-button text type="primary" @click="router.push('/analytics')">查看统计分析</el-button>
    </div>

    <el-table :data="records" stripe row-key="messageKey">
      <el-table-column type="expand" width="56">
        <template #default="{ row }">
          <div class="feed-expand">
            <div class="feed-expand-item">
              <span class="feed-expand-label">消息唯一键</span>
              <span class="feed-expand-value mono-sm">{{ row.messageKey }}</span>
            </div>
            <div class="feed-expand-item">
              <span class="feed-expand-label">消息标识</span>
              <span class="feed-expand-value mono-sm">{{ row.messageId || '-' }}</span>
            </div>
            <div class="feed-expand-item">
              <span class="feed-expand-label">UCP ID</span>
              <span class="feed-expand-value mono-sm">{{ row.ucpId || '尚未写入 ucp_pool' }}</span>
            </div>
            <div class="feed-expand-item">
              <span class="feed-expand-label">当前状态说明</span>
              <span class="feed-expand-value">{{ buildStatusText(row) }}</span>
            </div>
            <div class="feed-expand-item">
              <span class="feed-expand-label">源链交易</span>
              <span class="feed-expand-value mono-sm">{{ row.sourceTxHash || '待补录' }}</span>
            </div>
            <div class="feed-expand-item">
              <span class="feed-expand-label">目标链交易</span>
              <span class="feed-expand-value mono-sm">{{ row.targetTxHash || '尚未执行' }}</span>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="firstSeenAt" label="时间" min-width="170" />
      <el-table-column prop="sourceDomain" label="源域名" min-width="120" />
      <el-table-column prop="targetDomain" label="目标域名" min-width="120" />
      <el-table-column label="当前状态" min-width="240">
        <template #default="{ row }">
          {{ buildStatusText(row) }}
        </template>
      </el-table-column>
      <el-table-column label="累计耗时" min-width="140">
        <template #default="{ row }">
          {{ formatDuration(row.durationMs) }}
        </template>
      </el-table-column>
      <el-table-column label="详情" width="120" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" @click="router.push(`/trace/${row.ucpId || row.messageKey || row.messageId}`)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import type { LiveFeedRecord } from '@/types/api'
import { formatDuration, translateStage, translateStatus } from '@/utils/display'

defineProps<{ records: LiveFeedRecord[] }>()

const router = useRouter()

const stageOrderMap: Record<string, number> = {
  SOURCE_EMITTED: 1,
  RELAYER_CAPTURED: 2,
  UNIFIED_PROOF_BUILT: 2,
  PTC_VERIFIED: 3,
  TARGET_SUBMITTED: 4,
  TARGET_EXECUTED: 4,
  ARCHIVED: 4,
}

function buildStatusText(row: LiveFeedRecord) {
  const current = stageOrderMap[String(row.currentStage || '').toUpperCase()] || 1
  return `${translateStage(row.currentStage)} / ${translateStatus(row.status)}（${current}/4）`
}
</script>
