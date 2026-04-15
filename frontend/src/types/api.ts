export interface ComponentInstance {
  id: string
  name: string
  status: string
  detail?: string
}

export interface ComponentGroup {
  key: string
  label: string
  instances: ComponentInstance[]
}

export interface OverviewSummary {
  publicChainCount: number
  consortiumChainCount: number
  pluginCount: number
  domainCount: number
  messageTotal: number
  successCount: number
  processingCount: number
  failedCount: number
  currentTps: number
  avgLatencyMs: number
  activeUcpCount: number
  componentStatus: Record<string, string>
  componentGroups: ComponentGroup[]
}

export interface TopologyNode {
  id: string
  type: string
  label: string
  status: string
  payload?: Record<string, unknown>
}

export interface TopologyEdge {
  source: string
  target: string
  status: string
  label?: string
}

export interface TopologyData {
  nodes: TopologyNode[]
  edges: TopologyEdge[]
  meta: {
    channelReady: boolean
    btaReady: boolean
    tpbtaReady: boolean
  }
  payload?: {
    flows?: TopologyFlow[]
  }
}

export interface TopologyFlow {
  id: string
  messageId: string
  ucpId: string
  sourceDomainId: string
  sourceChainId: string
  targetDomainId: string
  targetChainId: string
  currentPool: 'ucp_pool' | 'auth_msg_pool' | 'sdp_msg_pool'
  currentStage: string
  status: string
  latencyMs: number
  startedAt: string
  committeeNodeId?: string
  sourceTxHash?: string
  targetTxHash?: string | null
  proofId?: string
  authMsgId?: string
  sdpId?: string
  remark?: string
}

export interface LiveFeedRecord {
  messageKey: string
  messageId: string
  ucpId: string
  sourceDomain: string
  targetDomain: string
  currentStage: string
  status: string
  durationMs: number
  enteredTargetExecution: boolean
  sourceTxHash?: string | null
  targetTxHash?: string | null
  firstSeenAt: string
}

export interface LiveFeedResponse {
  total: number
  records: LiveFeedRecord[]
}

export interface TraceStage {
  code: string
  name?: string
  order?: number
  status: string
  durationMs?: number
  startedAt?: string
  endedAt?: string
  relayerAction?: string
  errorMessage?: string
  detail?: Record<string, unknown>
  /** 原始协议数据（RLP编码、签名等，来自 ucp_pool / auth_msg_pool / sdp_msg_pool） */
  rawData?: Record<string, unknown>
}

export interface MessageTrace {
  messageKey: string
  messageId: string
  ucpId: string
  overallStatus: string
  totalDurationMs: number
  source: Record<string, unknown>
  relayerCapture: Record<string, unknown>
  proof: Record<string, unknown>
  ptc: Record<string, unknown>
  target: Record<string, unknown>
  stages: TraceStage[]
}

export interface HeatmapCell {
  source: string
  target: string
  count: number
  successRate: number
  avgLatencyMs: number
  latestTime: string
  sourceChain?: string
  targetChain?: string
  appPairs?: string[]
  details?: HeatmapDetail[]
}

export interface HeatmapDetail {
  source?: string
  target?: string
  sourceChain?: string
  targetChain?: string
  sourceDomain?: string
  targetDomain?: string
  sourceApp?: string
  targetApp?: string
  viaDomains?: string
  count: number
  successRate: number
  avgLatencyMs: number
  latestTime?: string
  note?: string
}

export interface SankeyNode {
  name: string
}

export interface SankeyLink {
  source: string
  target: string
  value: number
}

export interface HeatmapResponse {
  level: 'chain' | 'domain' | 'app'
  dataOrigin?: string
  totalMessages?: number
  latestTime?: string
  xAxis: string[]
  yAxis: string[]
  matrix: HeatmapCell[]
  sankey: {
    nodes: SankeyNode[]
    links: SankeyLink[]
  }
}
