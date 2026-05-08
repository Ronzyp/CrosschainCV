export function translateStatus(status?: string | null) {
  const key = (status || 'UNKNOWN').toUpperCase()
  const map: Record<string, string> = {
    SUCCESS: '成功',
    PROCESSING: '处理中',
    FAILED: '失败',
    PENDING: '待完成',
    UP: '正常',
    DOWN: '离线',
    RUNNING: '运行中',
    REGISTERED: '已注册',
    BOUND: '已绑定',
    CHANNEL_PENDING: '通道待建立',
    ACL_READY: '授权已就绪',
    UNKNOWN: '未知',
  }
  return map[key] || status || '未知'
}

export function translateStage(stage?: string | null) {
  const key = (stage || '').toUpperCase()
  const map: Record<string, string> = {
    SOURCE_EMITTED: '源链发起',
    RELAYER_CAPTURED: 'Relayer 接收',
    UNIFIED_PROOF_BUILT: 'Relayer 接收',
    PTC_VERIFIED: 'PTC 验证',
    TARGET_SUBMITTED: '目标链执行',
    TARGET_EXECUTED: '目标链执行',
    ARCHIVED: '目标链执行',
  }
  return map[key] || stage || '-'
}

export function translateNodeType(type?: string | null, subtype?: string | null) {
  if (subtype === 'publicChain') return '国际开放链'
  if (subtype === 'consortiumChain') return '国内联盟链'
  const key = (type || '').toLowerCase()
  const map: Record<string, string> = {
    relayer: '链下中继组件',
    domain: '跨链域名',
    chain: '区块链',
    ptc: 'PTC 验证委员会',
    plugin: '区块链桥接插件',
    bcdns: '区块链域名组件',
  }
  return map[key] || type || '-'
}

export function translateLabel(label?: string | null) {
  const map: Record<string, string> = {
    'Local Relayer': '本地中继服务',
    'plugin-server': '插件服务',
    ACL: 'ACL 授权',
    Binding: '绑定关系',
    Delivery: '投递路径',
    Plugin: '插件连接',
    PTC: 'PTC 验证',
    'Domain Binding': '域名绑定',
    'Anchor Runtime': '锚定运行态',
    'Plugin Server': '插件服务',
    'ACL Grant': 'ACL 授权',
    'Delivery Path': '投递路径',
    Path: '路径',
    Relayer: '中继服务',
    '链路接入': '链路接入',
    '域名挂载': '域名挂载',
    '委员会校验': '委员会校验',
    '治理同步': '治理同步',
    '证书锚定': '证书锚定',
  }
  return label ? (map[label] || label) : '-'
}

export function formatDuration(ms?: number | string | null, placeholder = '-') {
  if (ms === null || ms === undefined || ms === '') return placeholder
  const value = Number(ms)
  if (!Number.isFinite(value) || value < 0) return placeholder

  if (value >= 60_000) {
    const minutes = value / 60_000
    return `${formatCompactNumber(minutes)} 分钟`
  }

  const seconds = value / 1000
  return `${formatCompactNumber(seconds)} 秒`
}

function formatCompactNumber(value: number) {
  if (value >= 100) return value.toFixed(0)
  if (value >= 10) return value.toFixed(1)
  return value.toFixed(2)
}

export function isHexLikeValue(value?: string | number | null) {
  if (value === null || value === undefined) return false
  const text = String(value).trim()
  if (!text) return false
  const normalized = text.replace(/^0x/i, '')
  return normalized.length >= 8 && /^[0-9a-fA-F]+$/.test(normalized)
}

export function normalizeHexDisplay(value?: string | number | null, placeholder = '-') {
  if (value === null || value === undefined) return placeholder
  const text = String(value).trim()
  if (!text || text === '-' || text.toLowerCase() === 'null' || text.toLowerCase() === 'undefined') return placeholder
  if (!isHexLikeValue(text)) return text

  const normalized = text.replace(/^0x/i, '').replace(/^0+/, '')
  return `0x${normalized || '0'}`
}

export function compactAnalyticsLabel(
  value?: string | null,
  mode: 'chain' | 'domain' | 'app' | 'generic' = 'generic',
  placeholder = '-',
) {
  const text = normalizeHexDisplay(value, placeholder)
  if (!text) return placeholder

  if (mode === 'domain') return text

  const limit = mode === 'app' ? 18 : 24
  if (text.length <= limit) return text

  const head = mode === 'app' ? 8 : 10
  const tail = mode === 'app' ? 6 : 8
  return `${text.slice(0, head)}…${text.slice(-tail)}`
}
