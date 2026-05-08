import type { HeatmapResponse, MessageTrace, TopologyData, TopologyFlow, TopologyNode } from '@/types/api'
import { compactAnalyticsLabel, formatDuration, normalizeHexDisplay, translateLabel, translateNodeType, translateStage, translateStatus } from '@/utils/display'

const STATUS_COLOR: Record<string, string> = {
  SUCCESS: '#10B981',
  PROCESSING: '#3B82F6',
  FAILED: '#EF4444',
  PENDING: '#F59E0B',
  UP: '#10B981',
  REGISTERED: '#3B82F6',
  CHANNEL_PENDING: '#F59E0B',
  ACL_READY: '#3B82F6',
  BOUND: '#8B5CF6',
  RUNNING: '#10B981',
}

const TOPOLOGY_COLOR = {
  page: '#F0F2F5',
  panel: '#FFFFFF',
  text: '#0F172A',
  muted: '#667085',
  grid: 'rgba(24, 144, 255, 0.08)',
  relayer: '#1890FF',
  ptc: '#FAAD14',
  chain: '#2F54EB',
  domain: '#52C41A',
  bcdns: '#722ED1',
  staticLine: '#D0D5DD',
  staticLineStrong: '#BAC3D1',
  flow: '#40A9FF',
  flowSoft: 'rgba(24, 144, 255, 0.16)',
  ptcLine: '#FAAD14',
  ptcSoft: 'rgba(250, 173, 20, 0.18)',
}

const TOPOLOGY_LEGEND = [
  { name: '链下中继组件', icon: 'circle', color: TOPOLOGY_COLOR.relayer },
  { name: 'PTC 验证委员会', icon: 'diamond', color: TOPOLOGY_COLOR.ptc },
  { name: '区块链', icon: 'roundRect', color: TOPOLOGY_COLOR.chain },
  { name: '跨链域名', icon: 'circle', color: TOPOLOGY_COLOR.domain },
]

type PositionedNode = TopologyNode & {
  payload?: Record<string, unknown>
  __point: [number, number]
}

type TopologyLayoutResult = {
  nodes: PositionedNode[]
  width: number
  height: number
  canvasHeight: number
  legendReservedHeight: number
  chainRows: number
  maxDomainRows: number
  massiveMode: boolean
}

function translatePool(pool?: string) {
  const map: Record<string, string> = {
    acl_pending: '待写入统一消息池',
    ucp_pool: '统一跨链消息池',
    auth_msg_pool: '认证消息池',
    sdp_msg_pool: '路由消息池',
  }
  return pool ? (map[pool] || pool) : '-'
}

function normalizeAnalyticsValue(value?: string | number | null, fallback = '-') {
  if (value === null || value === undefined || value === '') return fallback
  return normalizeHexDisplay(value, fallback)
}

function normalizeAnalyticsPath(value?: string | number | null, fallback = '-') {
  if (value === null || value === undefined || value === '') return fallback
  const text = String(value).trim()
  if (!text) return fallback

  return text
    .split(/(\s*(?:→|->)\s*)/g)
    .map((part) => {
      if (!part.trim()) return part
      if (part.includes('→') || part.includes('->')) return ' → '
      return normalizeAnalyticsValue(part, part)
    })
    .join('')
    .replace(/\s+→\s+/g, ' → ')
}

function sortNodesByVisualOrder(nodes: TopologyNode[]) {
  return [...nodes].sort((left, right) => {
    const leftX = Number((left.payload || {}).x ?? 0)
    const rightX = Number((right.payload || {}).x ?? 0)
    if (leftX !== rightX) return leftX - rightX
    return left.label.localeCompare(right.label, 'zh-CN')
  })
}

function hexToRgba(hex: string, alpha: number) {
  const normalized = hex.replace('#', '')
  const bigint = Number.parseInt(normalized, 16)
  const red = (bigint >> 16) & 255
  const green = (bigint >> 8) & 255
  const blue = bigint & 255
  return `rgba(${red}, ${green}, ${blue}, ${alpha})`
}

function buildTopologyLayout(data?: TopologyData): TopologyLayoutResult {
  const allNodes = (data?.nodes || []).filter((node) => node.type !== 'bcdns')
  const chainNodes = sortNodesByVisualOrder(allNodes.filter((node) => node.type === 'chain'))
  const ptcNodes = sortNodesByVisualOrder(allNodes.filter((node) => node.type === 'ptc'))
  const relayerNodes = allNodes.filter((node) => node.type === 'relayer')
  const domainNodes = allNodes.filter((node) => node.type === 'domain')
  const domainGroups = new Map<string, TopologyNode[]>()

  for (const node of domainNodes) {
    const chainId = String((node.payload || {}).chainId || '')
    const list = domainGroups.get(chainId) || []
    list.push(node)
    domainGroups.set(chainId, list)
  }

  const orderedDomainGroups = new Map<string, TopologyNode[]>()
  for (const chain of chainNodes) {
    const domains = sortNodesByVisualOrder(domainGroups.get(chain.id) || [])
    orderedDomainGroups.set(chain.id, domains)
  }

  const chainCount = Math.max(chainNodes.length, 1)
  const massiveMode = chainNodes.length > 12 || domainNodes.length > 36
  const chainCols = massiveMode
    ? Math.min(10, Math.max(6, Math.ceil(Math.sqrt(chainCount * 1.7))))
    : chainCount <= 3
      ? chainCount
      : Math.min(4, Math.ceil(chainCount / 2))
  const chainRows = Math.max(1, Math.ceil(chainCount / chainCols))
  const domainRowCountList = chainNodes.map((chain) => {
    if (massiveMode) return 0
    const count = (orderedDomainGroups.get(chain.id) || []).length
    if (count <= 1) return 1
    const domainCols = count <= 3 ? count : Math.min(4, Math.ceil(Math.sqrt(count)))
    return Math.ceil(count / domainCols)
  })
  const maxDomainRows = Math.max(1, ...domainRowCountList)

  const width = 1200
  const legendReservedHeight = 64
  const leftPad = 96
  const rightPad = 96
  const ptcTop = 82
  const chainTopBase = massiveMode ? 218 : 250
  const domainTopBase = chainTopBase + 78
  const chainRowGap = massiveMode ? 82 : 142
  const domainRowGap = 66
  const lastDomainTop = domainTopBase + Math.max(0, chainRows - 1) * chainRowGap + Math.max(0, maxDomainRows - 1) * domainRowGap
  const relayerTop = massiveMode
    ? Math.max(548, chainTopBase + Math.max(0, chainRows - 1) * chainRowGap + 130)
    : Math.max(548, lastDomainTop + 98)
  const canvasHeight = massiveMode
    ? Math.min(700, Math.max(620, relayerTop + 82))
    : Math.min(700, Math.max(620, relayerTop + 82))
  const height = canvasHeight + legendReservedHeight
  const availableWidth = width - leftPad - rightPad
  const slotWidth = availableWidth / chainCols
  const positionedNodes: PositionedNode[] = []

  const toPoint = (x: number, top: number): [number, number] => [x, canvasHeight - top]

  const ptcStartX = width * 0.34
  const ptcEndX = width * 0.66
  ptcNodes.forEach((node, index) => {
    const ratio = ptcNodes.length <= 1 ? 0.5 : index / Math.max(ptcNodes.length - 1, 1)
    const x = ptcStartX + (ptcEndX - ptcStartX) * ratio
    positionedNodes.push({
      ...node,
      __point: toPoint(x, ptcTop),
    })
  })

  chainNodes.forEach((chain, chainIndex) => {
    const row = Math.floor(chainIndex / chainCols)
    const col = chainIndex % chainCols
    const chainX = leftPad + slotWidth * col + slotWidth / 2
    const chainTop = chainTopBase + row * chainRowGap

    positionedNodes.push({
      ...chain,
      __point: toPoint(chainX, chainTop),
    })

    const domains = massiveMode ? [] : (orderedDomainGroups.get(chain.id) || [])
    if (!domains.length) return

    const domainCols = domains.length <= 3 ? domains.length : Math.min(4, Math.ceil(Math.sqrt(domains.length)))
    const rows = Math.ceil(domains.length / domainCols)
    const innerWidth = Math.max(120, Math.min(slotWidth * 0.82, 270))

    domains.forEach((domain, domainIndex) => {
      const domainCol = domainCols <= 1 ? 0 : domainIndex % domainCols
      const domainRow = Math.floor(domainIndex / domainCols)
      const x =
        domainCols <= 1
          ? chainX
          : chainX - innerWidth / 2 + (innerWidth / Math.max(domainCols - 1, 1)) * domainCol
      const top = domainTopBase + row * chainRowGap + domainRow * domainRowGap + (domainCol % 2 === 1 ? 8 : 0)

      positionedNodes.push({
        ...domain,
        __point: toPoint(x, top + Math.max(0, rows - 2) * 5),
      })
    })
  })

  const relayerStartX = relayerNodes.length <= 1 ? width / 2 : width * 0.38
  const relayerEndX = relayerNodes.length <= 1 ? width / 2 : width * 0.62
  relayerNodes.forEach((node, index) => {
    const ratio = relayerNodes.length <= 1 ? 0.5 : index / Math.max(relayerNodes.length - 1, 1)
    positionedNodes.push({
      ...node,
      __point: toPoint(relayerStartX + (relayerEndX - relayerStartX) * ratio, relayerTop),
    })
  })

  return {
    nodes: positionedNodes,
    width,
    height,
    canvasHeight,
    legendReservedHeight,
    chainRows,
    maxDomainRows,
    massiveMode,
  }
}

export function estimateTopologyHeight(data?: TopologyData) {
  return buildTopologyLayout(data).height
}

export function buildTopologyOption(data?: TopologyData) {
  const layout = buildTopologyLayout(data)
  const nodes = layout.nodes
  const edges = data?.edges || []
  const flows = data?.payload?.flows || []
  const nodeMap = new Map(nodes.map((node) => [node.id, node]))
  const chainDomainCount = new Map<string, number>()
  const chainCount = nodes.filter((node) => node.type === 'chain').length
  const compactChainLayout = chainCount >= 6 || layout.massiveMode

  for (const edge of edges) {
    if (edge.label === '域名挂载') {
      chainDomainCount.set(edge.target, (chainDomainCount.get(edge.target) || 0) + 1)
    }
  }

  const getPoint = (id: string) => {
    return nodeMap.get(id)?.__point || [0, 0]
  }

  const buildStaticLine = (sourceId: string, targetId: string, edgeLabel: string, status: string, color?: string, dashed?: boolean) => {
    if (sourceId === 'bcdns' || targetId === 'bcdns') return null
    const sourceNode = nodeMap.get(sourceId)
    const targetNode = nodeMap.get(targetId)
    if (!sourceNode || !targetNode) return null
    const isPtcLink = sourceId === 'relayer' && targetId.startsWith('ptc:')

    return {
      coords: [getPoint(sourceId), getPoint(targetId)],
      payload: {
        kind: 'structure',
        sourceId,
        targetId,
        sourceLabel: sourceNode.label,
        targetLabel: targetNode.label,
        label: edgeLabel,
        status,
      },
      lineStyle: {
        color: isPtcLink ? TOPOLOGY_COLOR.ptcLine : (color || TOPOLOGY_COLOR.staticLine),
        width: isPtcLink ? 1.4 : 1.6,
        opacity: isPtcLink ? 0.38 : 0.58,
        type: isPtcLink || dashed ? 'dashed' : 'solid',
        curveness: isPtcLink ? 0.16 : 0.08,
        shadowBlur: isPtcLink ? 6 : 0,
        shadowColor: isPtcLink ? 'rgba(250, 173, 20, 0.12)' : 'transparent',
      },
    }
  }

  const buildFlowSegment = (
    flow: TopologyFlow,
    sourceId: string,
    targetId: string,
    segmentLabel: string,
    kind: 'message' | 'ptc',
    dashed = false,
  ) => {
    const sourceNode = nodeMap.get(sourceId)
    const targetNode = nodeMap.get(targetId)
    if (!sourceNode || !targetNode) return null

    return {
      coords: [getPoint(sourceId), getPoint(targetId)],
      payload: {
        kind,
        segmentLabel,
        flow,
        sourceLabel: sourceNode.label,
        targetLabel: targetNode.label,
      },
      lineStyle: {
        color: kind === 'ptc' ? TOPOLOGY_COLOR.ptcLine : STATUS_COLOR[flow.status] || TOPOLOGY_COLOR.flow,
        width: kind === 'ptc' ? 1.8 : flow.status === 'SUCCESS' ? 2.8 : 2.4,
        opacity: kind === 'ptc' ? 0.72 : 0.9,
        type: dashed ? 'dashed' : 'solid',
        curveness: kind === 'ptc' ? 0.2 : 0.12,
        shadowBlur: kind === 'ptc' ? 6 : 10,
        shadowColor: kind === 'ptc' ? TOPOLOGY_COLOR.ptcSoft : TOPOLOGY_COLOR.flowSoft,
      },
    }
  }

  const messageSegments = flows.flatMap((flow) => {
    const segments = []
    const baseRoute = [
      [flow.sourceDomainId, flow.sourceChainId, '域名消息上链'],
      [flow.sourceChainId, 'relayer', '中继监听捕获'],
      ['relayer', flow.targetChainId, '中继路由投递'],
      [flow.targetChainId, flow.targetDomainId, '目标域名接收'],
    ] as const

    let visibleCount = flow.currentStage === 'SOURCE_EMITTED' ? 2 : 1
    if (flow.currentStage === 'RELAYER_CAPTURED' || flow.currentStage === 'UNIFIED_PROOF_BUILT' || flow.currentStage === 'PTC_VERIFIED') {
      visibleCount = 2
    }
    if (flow.currentStage === 'TARGET_SUBMITTED') {
      visibleCount = 3
    }
    if (flow.currentStage === 'TARGET_EXECUTED' || flow.currentPool === 'sdp_msg_pool' || flow.status === 'SUCCESS') {
      visibleCount = 4
    }

    for (const [index, route] of baseRoute.entries()) {
      if (index >= visibleCount) break
      const segment = buildFlowSegment(flow, route[0], route[1], route[2], 'message')
      if (segment) segments.push(segment)
    }

    return segments
  })

  const ptcSegments = flows.flatMap((flow) => {
    const committeeIds = nodes
      .filter((node) => node.type === 'ptc')
      .map((node) => node.id)
    if (!committeeIds.length) return []
    const requiresPtc =
      flow.currentPool === 'auth_msg_pool' ||
      flow.currentPool === 'sdp_msg_pool' ||
      flow.currentStage === 'UNIFIED_PROOF_BUILT' ||
      flow.currentStage === 'PTC_VERIFIED' ||
      flow.currentStage === 'TARGET_EXECUTED'

    if (!requiresPtc) return []

    return committeeIds.flatMap((committeeId) => {
      const request = buildFlowSegment(flow, 'relayer', committeeId, '提交 PTC 认证材料', 'ptc', true)
      const response = buildFlowSegment(flow, committeeId, 'relayer', '回传委员会背书结果', 'ptc', true)
      return [request, response].filter(Boolean)
    })
  })

  const staticLines = edges
    .map((edge) =>
      buildStaticLine(
        edge.source,
        edge.target,
        edge.label || '结构连接',
        edge.status,
        edge.target.startsWith('ptc:') ? TOPOLOGY_COLOR.ptcLine : TOPOLOGY_COLOR.staticLineStrong,
        edge.target.startsWith('ptc:'),
      ),
    )
    .filter(Boolean)

  const createNodeItem = (
    node: PositionedNode,
    config: {
      symbol: string
      size: number | number[]
      color: string
      borderColor: string
      labelColor?: string
      labelPosition?: string
      labelDistance?: number
      formatter?: (node: TopologyNode) => string
    },
  ) => {
    const payload = (node.payload as Record<string, unknown> | undefined) || {}
    return {
      id: node.id,
      name: node.label,
      value: node.__point,
      status: node.status,
      type: node.type,
      payload,
      symbol: config.symbol,
      symbolSize: config.size,
      itemStyle: {
        color: config.color,
        borderColor: config.borderColor,
        borderWidth: node.status === 'RUNNING' || node.status === 'REGISTERED' ? 2.8 : 2,
        shadowBlur: node.status === 'RUNNING' || node.status === 'REGISTERED' ? 24 : 16,
        shadowColor: hexToRgba(config.color, node.status === 'RUNNING' || node.status === 'REGISTERED' ? 0.28 : 0.14),
      },
      label: {
        show: true,
        position: config.labelPosition || 'bottom',
        distance: config.labelDistance ?? 8,
        color: config.labelColor || TOPOLOGY_COLOR.text,
        fontSize: node.type === 'domain' ? 10 : (compactChainLayout && node.type === 'chain' ? 10 : 12),
        fontWeight: 700,
        lineHeight: 16,
        textBorderColor: '#FFFFFF',
        textBorderWidth: node.type === 'domain' || node.type === 'ptc' ? 4 : 0,
        formatter: config.formatter ? config.formatter(node) : node.label,
      },
    }
  }

  const getDomainLabelPosition = (node: PositionedNode, index: number) => {
    if (compactChainLayout) return node.__point[0] < layout.width / 2 ? 'left' : 'right'
    if (node.__point[0] < layout.width * 0.38) return 'left'
    if (node.__point[0] > layout.width * 0.62) return 'right'
    return index % 2 === 0 ? 'left' : 'right'
  }

  const relayerNodes = nodes
    .filter((node) => node.type === 'relayer')
    .map((node) =>
      createNodeItem(node, {
        symbol: 'roundRect',
        size: [152, 56],
        color: TOPOLOGY_COLOR.relayer,
        borderColor: '#BAE0FF',
        labelColor: '#FFFFFF',
        labelPosition: 'inside',
        formatter: () => '链下中继组件',
      }),
    )

  const ptcNodes = nodes
    .filter((node) => node.type === 'ptc')
    .map((node) =>
      createNodeItem(node, {
        symbol: 'diamond',
        size: 30,
        color: TOPOLOGY_COLOR.ptc,
        borderColor: '#FFD666',
        labelColor: TOPOLOGY_COLOR.text,
        labelPosition: 'bottom',
        formatter: () => node.label,
      }),
    )
    .map((node) => ({
      ...node,
      itemStyle: {
        ...(node.itemStyle || {}),
        color: '#FAAD14',
        borderColor: '#FFE58F',
        borderWidth: 2.5,
        shadowBlur: 22,
        shadowColor: 'rgba(250, 173, 20, 0.38)',
        opacity: 1,
      },
    }))

  const chainNodes = nodes
    .filter((node) => node.type === 'chain')
    .map((node) => {
      const payload = (node.payload as Record<string, unknown> | undefined) || {}
      const domainCount = chainDomainCount.get(node.id) || 0
      const tpbtaRegistered = Boolean(payload.tpbtaRegistered)
      return createNodeItem(node, {
        symbol: 'roundRect',
        size: compactChainLayout ? [104, 50] : [128, 56],
        color: TOPOLOGY_COLOR.chain,
        borderColor: tpbtaRegistered ? '#FFD666' : '#91A5FF',
        labelColor: '#FFFFFF',
        labelPosition: 'inside',
        formatter: () => compactChainLayout
          ? `${node.label}\n${domainCount} 域名`
          : `${node.label}\n区块链 · ${domainCount} 域名`,
      })
    })

  const domainNodes = nodes
    .filter((node) => node.type === 'domain')
    .map((node, index) =>
      createNodeItem(node, {
        symbol: 'circle',
        size: compactChainLayout ? 34 : 36,
        color: TOPOLOGY_COLOR.domain,
        borderColor: '#B7EB8F',
        labelColor: TOPOLOGY_COLOR.text,
        labelPosition: getDomainLabelPosition(node, index),
        labelDistance: 12,
        formatter: () => node.label,
      }),
    )

  const haloNodes = [
    ...relayerNodes.map((node) => ({ ...node, symbolSize: [174, 76], haloColor: hexToRgba(TOPOLOGY_COLOR.relayer, 0.12), haloBorder: hexToRgba(TOPOLOGY_COLOR.relayer, 0.26) })),
    ...ptcNodes.map((node) => ({ ...node, symbolSize: 48, haloColor: hexToRgba(TOPOLOGY_COLOR.ptc, 0.12), haloBorder: hexToRgba(TOPOLOGY_COLOR.ptc, 0.32) })),
    ...chainNodes.map((node) => ({ ...node, symbolSize: compactChainLayout ? [120, 66] : [146, 74], haloColor: hexToRgba(TOPOLOGY_COLOR.chain, 0.08), haloBorder: hexToRgba(TOPOLOGY_COLOR.chain, 0.20) })),
    ...domainNodes.map((node) => ({ ...node, symbolSize: compactChainLayout ? 42 : 46, haloColor: hexToRgba(TOPOLOGY_COLOR.domain, 0.07), haloBorder: hexToRgba(TOPOLOGY_COLOR.domain, 0.15) })),
  ].map((node) => ({
    name: `${node.name}-halo`,
    value: node.value,
    symbol: node.symbol,
    symbolSize: node.symbolSize,
    silent: true,
    itemStyle: {
      color: node.haloColor,
      borderColor: node.haloBorder,
      borderWidth: 1,
      shadowBlur: 18,
      shadowColor: node.haloColor,
    },
  }))

  return {
    backgroundColor: {
      type: 'linear' as const,
      x: 0,
      y: 0,
      x2: 1,
      y2: 1,
      colorStops: [
        { offset: 0, color: '#FFFFFF' },
        { offset: 0.56, color: '#F8FBFF' },
        { offset: 1, color: '#F4F8FF' },
      ],
    },
    animationDurationUpdate: 800,
    grid: { left: 12, right: 12, top: 10, bottom: layout.legendReservedHeight },
    xAxis: {
      type: 'value',
      min: 0,
      max: layout.width,
      show: false,
      splitLine: { show: false },
      axisLine: { show: false },
      axisTick: { show: false },
    },
    yAxis: {
      type: 'value',
      min: 0,
      max: layout.canvasHeight,
      show: false,
      splitLine: { show: false },
      axisLine: { show: false },
      axisTick: { show: false },
    },
    dataZoom: [
      {
        type: 'inside',
        xAxisIndex: 0,
        zoomOnMouseWheel: true,
        moveOnMouseWheel: false,
        moveOnMouseMove: true,
        preventDefaultMouseMove: false,
        filterMode: 'none',
      },
      {
        type: 'inside',
        yAxisIndex: 0,
        zoomOnMouseWheel: true,
        moveOnMouseWheel: false,
        moveOnMouseMove: true,
        preventDefaultMouseMove: false,
        filterMode: 'none',
      },
    ],
    legend: {
      bottom: 10,
      left: 'center',
      itemWidth: 14,
      itemHeight: 14,
      itemGap: 22,
      selectedMode: false,
      formatter: (name: string) => `{label|${name}}`,
      textStyle: {
        rich: {
          label: {
            color: '#475467',
            fontSize: 12,
            fontWeight: 700,
          },
        },
      },
      data: TOPOLOGY_LEGEND.map((item) => ({
        name: item.name,
        icon: item.icon,
        itemStyle: {
          color: item.color,
          borderColor: item.color,
        },
      })),
    },
    tooltip: {
      trigger: 'item',
      confine: true,
      backgroundColor: '#FFFFFF',
      borderColor: '#BFD7FF',
      borderWidth: 1,
      textStyle: { color: TOPOLOGY_COLOR.text, fontSize: 12 },
      extraCssText: 'box-shadow:0 18px 46px rgba(15,23,42,.14);border-radius:14px;padding:12px 14px;line-height:1.7;',
      formatter: (params: any) => {
        if (params.seriesType === 'lines') {
          const linePayload = params.data?.payload
          if (!linePayload) return ''

          if (linePayload.kind === 'structure') {
            return [
              `<div style="font-weight:700;margin-bottom:4px">${translateLabel(linePayload.label)}</div>`,
              `<div>${linePayload.sourceLabel} → ${linePayload.targetLabel}</div>`,
              `<div>状态：${translateStatus(linePayload.status)}</div>`,
            ].join('')
          }

          const flow = linePayload.flow as TopologyFlow
          return [
            `<div style="font-weight:700;margin-bottom:4px">${normalizeHexDisplay(flow.messageId, flow.messageId)}</div>`,
            `<div>UCP：${normalizeHexDisplay(flow.ucpId)}</div>`,
            `<div>路径：${linePayload.sourceLabel} → ${linePayload.targetLabel}</div>`,
            `<div>阶段：${translateStage(flow.currentStage)}</div>`,
            `<div>数据层：<b>${translatePool(flow.currentPool)}</b></div>`,
            `<div>动作：${linePayload.segmentLabel}</div>`,
            `<div>状态：${translateStatus(flow.status)}</div>`,
            `<div>源链交易：${normalizeHexDisplay(flow.sourceTxHash)}</div>`,
            `<div>目标链交易：${normalizeHexDisplay(flow.targetTxHash)}</div>`,
            `<div>累计耗时：${formatDuration(flow.latencyMs)}</div>`,
            `<div>说明：${flow.remark || '-'}</div>`,
          ].join('')
        }

        const nodePayload = params.data?.payload || {}
        const typeName = translateNodeType(params.data?.type, nodePayload.subtype as string | undefined)
        const detail =
          params.data?.type === 'chain'
            ? [
                `链标识：${nodePayload.blockchainId || '-'}`,
                `物理端点：${nodePayload.physicalEndpoint || '-'}`,
                `挂载逻辑域名：${nodePayload.domainCount || 0} 个`,
                `TPBTA：${nodePayload.tpbtaRegistered ? '已注册' : '未注册'}`,
                `逻辑链标识：${(nodePayload.logicalChains as string[] | undefined)?.join('、') || '-'}`,
              ].join('<br/>')
            : params.data?.type === 'domain'
              ? [
                  `挂载链：${nodePayload.chainId || '-'}`,
                  `逻辑链标识：${nodePayload.blockchainId || '-'}`,
                  `TPBTA：${nodePayload.tpbtaRegistered ? '已注册' : '未注册'}`,
                ].join('<br/>')
              : params.data?.type === 'ptc'
                ? [
                    `委员会：${nodePayload.committeeId || 'default'}`,
                    `节点地址：${nodePayload.endpoint || '-'}`,
                  ].join('<br/>')
                : params.data?.type === 'bcdns'
                  ? `域名服务：${nodePayload.service || '-'}`
                  : `地址：${nodePayload.host || '-'}`

        return [
          `<div style="font-weight:700;margin-bottom:4px">${translateLabel(params.data?.name || params.name)}</div>`,
          `<div>类型：${typeName}</div>`,
          `<div>状态：${translateStatus(params.data?.status)}</div>`,
          `<div>${detail}</div>`,
        ].join('')
      },
    },
    graphic: [
      {
        type: 'text',
        left: 52,
        top: 46,
        style: { text: 'PTC 验证层', fill: '#B7791F', font: '800 12px "IBM Plex Sans"', opacity: 0.82 },
        silent: true,
      },
      {
        type: 'text',
        left: 52,
        top: 174,
        style: { text: '区块链网络层', fill: '#2F54EB', font: '800 12px "IBM Plex Sans"', opacity: 0.76 },
        silent: true,
      },
      {
        type: 'text',
        left: 52,
        top: layout.canvasHeight - 94,
        style: { text: '链下中继层', fill: '#1677FF', font: '800 12px "IBM Plex Sans"', opacity: 0.76 },
        silent: true,
      },
    ],
    series: [
      {
        name: '节点状态光晕',
        type: 'scatter',
        coordinateSystem: 'cartesian2d',
        z: 0,
        silent: true,
        data: haloNodes,
      },
      {
        name: '基础结构',
        type: 'lines',
        coordinateSystem: 'cartesian2d',
        z: 1,
        silent: false,
        polyline: false,
        effect: { show: false },
        clip: false,
        data: staticLines,
      },
      {
        name: '跨链消息流',
        type: 'lines',
        coordinateSystem: 'cartesian2d',
        z: 3,
        polyline: false,
        effect: {
          show: true,
          constantSpeed: 24,
          trailLength: 0.08,
          symbol: 'arrow',
          symbolSize: 6,
          color: TOPOLOGY_COLOR.flow,
        },
        clip: false,
        data: messageSegments,
      },
      {
        name: 'PTC 委员会交互',
        type: 'lines',
        coordinateSystem: 'cartesian2d',
        z: 4,
        polyline: false,
        effect: {
          show: true,
          constantSpeed: 16,
          trailLength: 0.05,
          symbol: 'circle',
          symbolSize: 6,
          color: TOPOLOGY_COLOR.ptc,
        },
        clip: false,
        data: ptcSegments,
      },
      {
        name: '链下中继组件',
        type: 'scatter',
        coordinateSystem: 'cartesian2d',
        z: 6,
        color: TOPOLOGY_COLOR.relayer,
        data: relayerNodes,
      },
      {
        name: 'PTC 验证委员会',
        type: 'scatter',
        coordinateSystem: 'cartesian2d',
        z: 6,
        color: TOPOLOGY_COLOR.ptc,
        data: ptcNodes,
      },
      {
        name: '区块链',
        type: 'scatter',
        coordinateSystem: 'cartesian2d',
        z: 6,
        color: TOPOLOGY_COLOR.chain,
        data: chainNodes,
      },
      {
        name: '跨链域名',
        type: 'scatter',
        coordinateSystem: 'cartesian2d',
        z: 6,
        color: TOPOLOGY_COLOR.domain,
        data: domainNodes,
      },
    ],
  }
}

export function buildHeatmapOption(data?: HeatmapResponse) {
  const xMap = new Map((data?.xAxis || []).map((item, index) => [item, index]))
  const yMap = new Map((data?.yAxis || []).map((item, index) => [item, index]))
  const cellMap = new Map((data?.matrix || []).map((item) => [`${item.source}@@${item.target}`, item]))
  const counts = (data?.matrix || []).map((item) => item.count)
  const maxCount = counts.length ? Math.max(...counts) : 1
  const xCount = data?.xAxis?.length || 0
  const yCount = data?.yAxis?.length || 0
  const rotate = xCount > 8 ? 34 : xCount > 5 ? 22 : 0
  const compactMode = data?.level === 'app' ? 'app' : data?.level === 'domain' ? 'domain' : 'chain'
  const matrixData = (data?.yAxis || []).flatMap((source) =>
    (data?.xAxis || []).map((target) => {
      const raw = cellMap.get(`${source}@@${target}`)
      return {
        value: [xMap.get(target), yMap.get(source), raw?.count || 0],
        raw,
        silent: !raw,
        itemStyle: raw
          ? undefined
          : {
              color: '#F8FAFC',
              borderColor: '#FFFFFF',
              borderWidth: 3,
            },
      }
    }),
  )

  return {
    backgroundColor: '#FFFFFF',
    animationDuration: 650,
    tooltip: {
      position: 'inside',
      backgroundColor: '#ffffff',
      borderColor: '#D6E4FF',
      borderWidth: 1,
      extraCssText: 'box-shadow:0 12px 30px rgba(15,23,42,.12);border-radius:12px;padding:10px 12px;',
      textStyle: { color: '#111827', fontSize: 12 },
      formatter: (params: any) => {
        const raw = params.data?.raw
        if (!raw) {
          const [xIndex, yIndex] = params.data?.value || []
          const source = data?.yAxis?.[yIndex] || '-'
          const target = data?.xAxis?.[xIndex] || '-'
          return [
            `<div style="font-weight:700;margin-bottom:4px">${normalizeAnalyticsValue(source, source)} → ${normalizeAnalyticsValue(target, target)}</div>`,
            '<div style="color:#667085">当前筛选范围内暂无跨链消息</div>',
          ].join('')
        }
        const lines = [
          `<div style="font-weight:800;margin-bottom:6px;color:#0F172A">${normalizeAnalyticsValue(raw.source, raw.source)} → ${normalizeAnalyticsValue(raw.target, raw.target)}</div>`,
          `<div>跨链消息数：<b style="color:#0958D9">${raw.count}</b></div>`,
          `<div>成功率：<b>${(raw.successRate * 100).toFixed(1)}%</b></div>`,
          `<div>平均处理时延：<b>${formatDuration(raw.avgLatencyMs)}</b></div>`,
          `<div>最近一笔时间：${raw.latestTime || '-'}</div>`,
        ]
        if (raw.appPairs && raw.appPairs.length) {
          lines.push(`<div style="margin-top:6px;font-size:11px;color:#6B7280">应用对：${raw.appPairs.map((item: string) => normalizeAnalyticsPath(item, item)).join('、')}</div>`)
        }
        if (raw.details?.length) {
          const first = raw.details[0]
          if (first?.viaDomains) {
            lines.push(`<div style="margin-top:6px;font-size:11px;color:#6B7280">主要贡献路径：${normalizeAnalyticsPath(first.viaDomains, first.viaDomains)}</div>`)
          }
        }
        return lines.join('')
      },
    },
    grid: {
      top: 58,
      right: 24,
      bottom: rotate ? 104 : 74,
      left: yCount > 6 ? 132 : 118,
      containLabel: false,
    },
    xAxis: {
      type: 'category',
      name: '接收端',
      position: 'top',
      nameGap: 20,
      nameTextStyle: { color: '#475467', fontWeight: 800, fontSize: 12 },
      data: data?.xAxis || [],
      splitArea: { show: false },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: {
        color: '#475467',
        rotate,
        interval: 0,
        fontSize: xCount > 8 ? 10 : 11,
        fontWeight: 700,
        formatter: (value: string) => compactAnalyticsLabel(value, compactMode),
      },
    },
    yAxis: {
      type: 'category',
      name: '发送端',
      inverse: true,
      nameGap: 34,
      nameTextStyle: { color: '#475467', fontWeight: 800, fontSize: 12 },
      data: data?.yAxis || [],
      splitArea: { show: false },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: {
        color: '#475467',
        interval: 0,
        fontSize: yCount > 8 ? 10 : 11,
        fontWeight: 700,
        formatter: (value: string) => compactAnalyticsLabel(value, compactMode),
      },
    },
    visualMap: {
      show: false,
      min: 0,
      max: maxCount,
      inRange: { color: ['#F4F9FF', '#D6E9FF', '#91C3FF', '#40A9FF', '#0958D9'] },
    },
    series: [
      {
        name: '跨链路径密度',
        type: 'heatmap',
        progressive: 200,
        animationDurationUpdate: 500,
        label: {
          show: true,
          color: '#0F172A',
          fontWeight: 800,
          formatter: (params: any) => {
            const count = Number(params.value?.[2] || 0)
            return count > 0 ? String(count) : ''
          },
        },
        itemStyle: {
          borderColor: '#FFFFFF',
          borderWidth: 3,
          shadowBlur: 4,
          shadowColor: 'rgba(24,144,255,0.08)',
        },
        data: matrixData,
        emphasis: {
          itemStyle: {
            borderColor: '#0958D9',
            borderWidth: 2,
            shadowBlur: 14,
            shadowColor: 'rgba(24, 144, 255, 0.28)',
          },
        },
      },
    ],
  }
}

export function buildSankeyOption(
  data?: HeatmapResponse['sankey'],
  level: 'chain' | 'domain' | 'app' = 'domain',
) {
  const sankeyData = (data?.nodes || []).map((node) => ({
    ...node,
    rawName: translateLabel(node.name),
    name: translateLabel(node.name),
  }))
  const sankeyLinks = (data?.links || []).map((link) => ({
    ...link,
    source: translateLabel(link.source),
    target: translateLabel(link.target),
  }))

  return {
    backgroundColor: 'transparent',
    color: ['#1890FF', '#2F54EB', '#52C41A', '#13C2C2', '#722ED1', '#FAAD14'],
    tooltip: {
      trigger: 'item',
      backgroundColor: '#ffffff',
      borderColor: '#D6E4FF',
      extraCssText: 'box-shadow:0 12px 30px rgba(15,23,42,.12);border-radius:12px;padding:10px 12px;',
      textStyle: { color: '#111827', fontSize: 12 },
      formatter: (params: any) => {
        if (params.dataType === 'edge') {
          return [
            `<div style="font-weight:800;margin-bottom:6px">${normalizeAnalyticsValue(params.data.source, params.data.source)} → ${normalizeAnalyticsValue(params.data.target, params.data.target)}</div>`,
            `<div>消息量：<b style="color:#0958D9">${params.data.value}</b></div>`,
            '<div style="color:#667085;margin-top:4px">表示该路径在当前筛选范围内的贡献强度</div>',
          ].join('')
        }
        return `<div style="font-weight:800">${normalizeAnalyticsValue(params.name, params.name)}</div>`
      },
    },
    series: [
      {
        name: '跨链流向分解',
        type: 'sankey',
        left: 20,
        right: 120,
        top: 16,
        bottom: 18,
        layoutIterations: 96,
        draggable: false,
        emphasis: {
          focus: 'adjacency',
          lineStyle: { opacity: 0.78 },
        },
        data: sankeyData,
        links: sankeyLinks,
        nodeWidth: 14,
        nodeGap: 20,
        lineStyle: {
          color: 'gradient',
          curveness: 0.58,
          opacity: 0.34,
        },
        itemStyle: {
          borderColor: '#FFFFFF',
          borderWidth: 1,
          shadowBlur: 10,
          shadowColor: 'rgba(24,144,255,0.12)',
        },
        label: {
          color: '#0F172A',
          fontWeight: 700,
          fontSize: level === 'app' ? 10 : 12,
          distance: 14,
          formatter: (params: any) => compactAnalyticsLabel(params.data?.rawName || params.name, level),
        },
        levels: [
          { depth: 0, itemStyle: { color: '#2F54EB' }, lineStyle: { color: 'source', opacity: 0.38 } },
          { depth: 1, itemStyle: { color: '#1890FF' }, lineStyle: { color: 'gradient', opacity: 0.34 } },
          { depth: 2, itemStyle: { color: '#52C41A' }, lineStyle: { color: 'target', opacity: 0.32 } },
        ],
      },
    ],
  }
}

export function buildPathRankingOption(data?: HeatmapResponse) {
  const ranked = [...(data?.matrix || [])]
    .sort((left, right) => {
      if (right.count !== left.count) return right.count - left.count
      return (right.successRate || 0) - (left.successRate || 0)
    })
    .slice(0, 10)
    .reverse()

  const compactMode = data?.level === 'app' ? 'app' : data?.level === 'domain' ? 'domain' : 'chain'
  const labels = ranked.map((item) => `${compactAnalyticsLabel(item.source, compactMode)} → ${compactAnalyticsLabel(item.target, compactMode)}`)
  const counts = ranked.map((item) => item.count)
  const maxCount = counts.length ? Math.max(...counts) : 1

  return {
    backgroundColor: 'transparent',
    grid: { left: 12, right: 28, top: 20, bottom: 12, containLabel: true },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(24,144,255,0.08)' } },
      backgroundColor: '#ffffff',
      borderColor: '#D6E4FF',
      extraCssText: 'box-shadow:0 12px 30px rgba(15,23,42,.12);border-radius:12px;padding:10px 12px;',
      textStyle: { color: '#111827', fontSize: 12 },
      formatter: (params: any) => {
        const index = params?.[0]?.dataIndex
        const raw = ranked[index]
        if (!raw) return ''
        return [
          `<div style="font-weight:800;margin-bottom:6px">${normalizeAnalyticsValue(raw.source, raw.source)} → ${normalizeAnalyticsValue(raw.target, raw.target)}</div>`,
          `<div>消息数：<b style="color:#0958D9">${raw.count}</b></div>`,
          `<div>成功率：<b>${((raw.successRate || 0) * 100).toFixed(1)}%</b></div>`,
          `<div>平均处理时延：<b>${formatDuration(raw.avgLatencyMs)}</b></div>`,
          `<div>最近一笔时间：${raw.latestTime || '-'}</div>`,
        ].join('')
      },
    },
    xAxis: {
      type: 'value',
      max: Math.max(maxCount, 1),
      splitLine: { lineStyle: { color: '#EEF2F7', type: 'dashed' } },
      axisLabel: { color: '#98A2B3', fontWeight: 600 },
      axisLine: { show: false },
      axisTick: { show: false },
    },
    yAxis: {
      type: 'category',
      data: labels,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: {
        color: '#344054',
        fontWeight: 700,
        fontSize: 11,
        width: 150,
        overflow: 'truncate',
      },
    },
    series: [
      {
        name: '消息数',
        type: 'bar',
        barWidth: 14,
        data: ranked.map((item, index) => ({
          value: item.count,
          raw: item,
          itemStyle: {
            borderRadius: [0, 8, 8, 0],
            color: {
              type: 'linear',
              x: 0,
              y: 0,
              x2: 1,
              y2: 0,
              colorStops: [
                { offset: 0, color: index >= ranked.length - 3 ? '#1890FF' : '#91C3FF' },
                { offset: 1, color: index >= ranked.length - 3 ? '#2F54EB' : '#40A9FF' },
              ],
            },
          },
        })),
        label: {
          show: true,
          position: 'right',
          color: '#0958D9',
          fontWeight: 800,
        },
      },
    ],
  }
}

export function buildTraceStageSummary(trace?: MessageTrace) {
  return (trace?.stages || []).map((stage, index) => ({
    ...stage,
    name: stage.name || translateStage(stage.code),
    order: stage.order ?? index + 1,
    color: STATUS_COLOR[stage.status] || '#1570ef',
  }))
}
