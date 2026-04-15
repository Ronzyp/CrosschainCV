<template>
  <div class="page-stack">
    <section class="panel-card ecosystem-card ecosystem-card--hero">
      <div class="panel-header">
        <div>
          <div class="panel-eyebrow">链生态接入视图</div>
          <h3>跨链接入能力</h3>
        </div>
        <div class="ecosystem-header-meta">
          <span>国际开放链 {{ internationalConnectedCount }}/{{ INTERNATIONAL_CHAIN_CATALOG.length }}</span>
          <span>国内联盟链 {{ consortiumConnectedCount }}/{{ CONSORTIUM_CHAIN_CATALOG.length }}</span>
        </div>
      </div>

      <div class="ecosystem-groups">
        <div
          v-for="group in chainCapabilityGroups"
          :key="group.key"
          class="ecosystem-group"
        >
          <div class="ecosystem-group-header">
            <div>
              <div class="ecosystem-group-title">{{ group.title }}</div>
            </div>
            <span class="ecosystem-group-count">已接入 {{ group.connectedCount }} / {{ group.items.length }}</span>
          </div>

          <div class="ecosystem-strip">
            <div
              v-for="item in group.items"
              :key="item.label"
              class="chain-capability-item"
              :class="{ active: item.active }"
            >
              <span class="chain-capability-dot" />
              <span class="chain-capability-name">{{ item.label }}</span>
              <span class="chain-capability-state">{{ item.active ? '已接入' : '未接入' }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="overview-grid">
      <RelayerTopologyGraph :data="topology" />

      <div class="panel-card status-board">
        <div class="panel-header">
          <div>
            <div class="panel-eyebrow">运行概览</div>
            <h3>真实组件接入状态</h3>
          </div>
          <span style="font-size:12px;color:#6B7280">{{ lastRefreshed }}</span>
        </div>

        <div class="status-overview">
          <div class="status-overview-item">
            <span class="status-overview-label">区块链</span>
            <strong>{{ totalPhysicalChainCount }}</strong>
          </div>
          <div class="status-overview-item">
            <span class="status-overview-label">逻辑域名</span>
            <strong>{{ summary.domainCount }}</strong>
          </div>
          <div class="status-overview-item">
            <span class="status-overview-label">PTC 委员会节点</span>
            <strong>{{ committeeNodeCount }}</strong>
          </div>
          <div class="status-overview-item">
            <span class="status-overview-label">消息成功率</span>
            <strong>{{ successRateText }}</strong>
          </div>
        </div>

        <el-collapse v-model="openGroups" class="component-collapse">
          <el-collapse-item
            v-for="group in summary.componentGroups"
            :key="group.key"
            :name="group.key"
          >
            <template #title>
              <div class="collapse-title">
                <div>
                  <div class="collapse-label">{{ group.label }}</div>
                  <div class="collapse-summary">{{ buildGroupSummary(group) }}</div>
                </div>
              </div>
            </template>

            <div
              v-for="inst in group.instances"
              :key="inst.id"
              class="instance-row"
            >
              <div class="instance-info">
                <span class="instance-name">{{ inst.name }}</span>
                <span v-if="inst.detail" class="instance-detail">{{ inst.detail }}</span>
              </div>
              <span class="instance-status">{{ translateStatus(inst.status) }}</span>
            </div>
          </el-collapse-item>
        </el-collapse>
      </div>
    </section>

    <section class="kpi-grid kpi-grid--primary">
      <KpiCard tone="chain" title="接入区块链总数" :value="totalPhysicalChainCount" hint="按真实区块链实例统计" />
      <KpiCard tone="chain" title="接入国际开放区块链数" :value="internationalConnectedCount" hint="按已点亮开放链产品统计" />
      <KpiCard tone="chain" title="接入国内联盟链数" :value="consortiumConnectedCount" hint="按已点亮联盟链产品统计" />
      <KpiCard tone="domain" title="接入逻辑域名数" :value="summary.domainCount" hint="按真实域名证书统计" />
    </section>

    <section class="kpi-grid kpi-grid--secondary">
      <KpiCard tone="message" title="跨链消息总量" :value="summary.messageTotal" :updated="updatedKeys.messageTotal" />
      <KpiCard tone="success" title="成功消息数" :value="summary.successCount" />
      <KpiCard tone="warning" title="处理中消息数" :value="summary.processingCount" />
      <KpiCard tone="danger" title="失败消息数" :value="summary.failedCount" />
      <KpiCard tone="message" title="活跃统一消息数" :value="summary.activeUcpCount" />
      <KpiCard tone="performance" title="当前处理 TPS" :value="summary.currentTps" :updated="updatedKeys.currentTps" />
      <KpiCard tone="performance" title="平均处理时延" :value="averageLatencyText" />
    </section>

    <LiveFeedTable :records="liveFeed.records" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { getLiveFeed, getOverviewSummary, getOverviewTopology } from '@/api/overview'
import KpiCard from '@/components/KpiCard.vue'
import LiveFeedTable from '@/components/LiveFeedTable.vue'
import RelayerTopologyGraph from '@/components/RelayerTopologyGraph.vue'
import { isMockMode } from '@/config/dataMode'
import { REFRESH_INTERVAL_MS } from '@/config/refresh'
import { mockLiveFeed, mockOverviewSummary, mockTopology } from '@/mock/relayer'
import type { ComponentGroup, LiveFeedResponse, OverviewSummary, TopologyData } from '@/types/api'
import { formatDuration, translateStatus } from '@/utils/display'

const INTERNATIONAL_CHAIN_CATALOG = ['以太坊', 'EOSIO', 'Polygon', 'Dioxide'] as const
const CONSORTIUM_CHAIN_CATALOG = ['长安链', '蚂蚁链', '飞梭链', '趣链', '星火链', '溪塔链'] as const

const emptySummary: OverviewSummary = {
  publicChainCount: 0,
  consortiumChainCount: 0,
  pluginCount: 0,
  domainCount: 0,
  messageTotal: 0,
  successCount: 0,
  processingCount: 0,
  failedCount: 0,
  currentTps: 0,
  avgLatencyMs: 0,
  activeUcpCount: 0,
  componentStatus: { relayer: 'UNKNOWN', pluginServer: 'UNKNOWN', localChain: 'UNKNOWN', ptc: 'UNKNOWN' },
  componentGroups: [],
}

const emptyTopology: TopologyData = {
  nodes: [],
  edges: [],
  meta: { channelReady: false, btaReady: false, tpbtaReady: false },
}

const emptyLiveFeed: LiveFeedResponse = { total: 0, records: [] }

const summary = ref<OverviewSummary>(isMockMode ? mockOverviewSummary : emptySummary)
const topology = ref<TopologyData>(isMockMode ? mockTopology : emptyTopology)
const liveFeed = ref<LiveFeedResponse>(isMockMode ? mockLiveFeed : emptyLiveFeed)
const lastRefreshed = ref('')
const updatedKeys = ref<Record<string, boolean>>({})
const openGroups = ref<string[]>([])

const topologyNodes = computed(() => topology.value.nodes || [])
const committeeNodeCount = computed(() => topologyNodes.value.filter((node) => node.type === 'ptc').length)
const totalPhysicalChainCount = computed(() => summary.value.publicChainCount + summary.value.consortiumChainCount)
const averageLatencyText = computed(() => formatDuration(summary.value.avgLatencyMs, '0 秒'))
const successRateText = computed(() => {
  const total = Number(summary.value.messageTotal || 0)
  const success = Number(summary.value.successCount || 0)
  if (!total) return '0%'
  return `${((success / total) * 100).toFixed(1)}%`
})

function normalizeKeyword(value: unknown) {
  return String(value || '').trim().toLowerCase()
}

function detectChainProduct(node: TopologyData['nodes'][number]) {
  const payload = (node.payload || {}) as Record<string, unknown>
  const keywords = [
    node.label,
    payload.blockchainProduct,
    payload.product,
    payload.blockchainType,
    payload.chainType,
    payload.blockchainId,
  ]
    .map(normalizeKeyword)
    .filter(Boolean)
    .join(' ')

  if (keywords.includes('ethereum') || keywords.includes('ethereum2') || keywords.includes(' eth') || keywords.startsWith('eth')) {
    return '以太坊'
  }
  if (keywords.includes('eosio') || keywords.includes('eos')) {
    return 'EOSIO'
  }
  if (keywords.includes('polygon') || keywords.includes('matic')) {
    return 'Polygon'
  }
  if (keywords.includes('dioxide')) {
    return 'Dioxide'
  }
  if (keywords.includes('chainmaker') || keywords.includes('长安')) {
    return '长安链'
  }
  if (keywords.includes('antchain') || keywords.includes('蚂蚁')) {
    return '蚂蚁链'
  }
  if (keywords.includes('fisco') || keywords.includes('bcos') || keywords.includes('飞梭')) {
    return '飞梭链'
  }
  if (keywords.includes('hyperchain') || keywords.includes('趣链')) {
    return '趣链'
  }
  if (keywords.includes('spark') || keywords.includes('星火')) {
    return '星火链'
  }
  if (keywords.includes('cita') || keywords.includes('溪塔')) {
    return '溪塔链'
  }
  const explicit = String(payload.blockchainProduct || payload.product || '').trim()
  return explicit ? explicit : null
}

function humanizeProductName(name: string) {
  const normalized = String(name || '').trim()
  if (!normalized) return null
  if (normalized === 'ethereum2' || normalized === 'ethereum') return '以太坊'
  if (normalized === 'fisco-bcos') return '飞梭链'
  if (normalized === 'chainmaker') return '长安链'
  if (normalized === 'antchain') return '蚂蚁链'
  if (normalized === 'hyperchain') return '趣链'
  if (normalized === 'cita') return '溪塔链'
  if (normalized === 'xuperchain') return '百度超级链'
  return normalized
}

const activeChainProducts = computed(() => {
  const products = new Set<string>()
  topologyNodes.value
    .filter((node) => node.type === 'chain')
    .forEach((node) => {
      const product = detectChainProduct(node)
      const displayName = product ? (humanizeProductName(product) || product) : null
      if (displayName) products.add(displayName)
    })
  return products
})
const knownChainProducts = new Set<string>([...INTERNATIONAL_CHAIN_CATALOG, ...CONSORTIUM_CHAIN_CATALOG])
const otherConnectedProducts = computed(() =>
  Array.from(activeChainProducts.value)
    .map((item) => humanizeProductName(item) || item)
    .filter((item) => !knownChainProducts.has(item))
    .sort(),
)

const internationalConnectedCount = computed(() =>
  INTERNATIONAL_CHAIN_CATALOG.filter((label) => activeChainProducts.value.has(label)).length,
)

const consortiumConnectedCount = computed(() =>
  CONSORTIUM_CHAIN_CATALOG.filter((label) => activeChainProducts.value.has(label)).length,
)

const chainCapabilityGroups = computed(() => [
  {
    key: 'international',
    title: '国际开放区块链',
    connectedCount: internationalConnectedCount.value,
    items: INTERNATIONAL_CHAIN_CATALOG.map((label) => ({
      label,
      active: activeChainProducts.value.has(label),
    })),
  },
  {
    key: 'consortium',
    title: '国内联盟链',
    connectedCount: consortiumConnectedCount.value,
    items: CONSORTIUM_CHAIN_CATALOG.map((label) => ({
      label,
      active: activeChainProducts.value.has(label),
    })),
  },
  ...(otherConnectedProducts.value.length
    ? [{
        key: 'other',
        title: '其他已识别链',
        connectedCount: otherConnectedProducts.value.length,
        items: otherConnectedProducts.value.map((label) => ({
          label,
          active: true,
        })),
      }]
    : []),
])

function markTime() {
  const now = new Date()
  lastRefreshed.value = `${now.getHours().toString().padStart(2, '0')}:${now.getMinutes().toString().padStart(2, '0')}:${now.getSeconds().toString().padStart(2, '0')} 刷新`
}

function flashKey(key: string) {
  updatedKeys.value[key] = true
  setTimeout(() => { updatedKeys.value[key] = false }, 600)
}

function buildGroupSummary(group: ComponentGroup) {
  const runningCount = group.instances.filter((inst) => ['UP', 'RUNNING', 'REGISTERED', 'BOUND'].includes(inst.status)).length
  return `${group.instances.length} 项，当前可用 ${runningCount} 项`
}

async function fetchData() {
  if (fetching.value) return
  if (isMockMode) {
    markTime()
    return
  }
  fetching.value = true
  try {
    const [summaryRes, topologyRes, liveFeedRes] = await Promise.all([
      getOverviewSummary(),
      getOverviewTopology(),
      getLiveFeed({ page: 1, size: 10 }),
    ])
    const prev = summary.value
    summary.value = summaryRes.data
    topology.value = topologyRes.data
    liveFeed.value = liveFeedRes.data

    for (const key of ['messageTotal', 'currentTps', 'activeUcpCount'] as const) {
      if ((prev as any)[key] !== (summaryRes.data as any)[key]) flashKey(key)
    }
    markTime()
  } catch (error) {
    console.warn('Overview API unavailable.', error)
  } finally {
    fetching.value = false
  }
}

let timer: ReturnType<typeof setInterval> | null = null
const fetching = ref(false)

onMounted(() => {
  void fetchData()
  timer = setInterval(() => { void fetchData() }, REFRESH_INTERVAL_MS.overview)
})

onUnmounted(() => {
  if (timer !== null) clearInterval(timer)
})
</script>
