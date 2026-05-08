export type ChainEcosystem = 'international' | 'consortium' | 'unknown'

type ChainPreset = {
  normalizedProduct: string
  aliases: string[]
  catalogName: string
  chainLabel: string
  typeText: string
  consensusText: string
  ecosystem: ChainEcosystem
}

export type ChainProfile = {
  normalizedProduct: string
  catalogName: string
  chainLabel: string
  typeText: string
  consensusText: string
  ecosystem: ChainEcosystem
}

const CHAIN_PRESETS: ChainPreset[] = [
  {
    normalizedProduct: 'ethereum2',
    aliases: ['ethereum2', 'ethereum', 'geth', 'nimbus', 'eth'],
    catalogName: '以太坊',
    chainLabel: '以太坊链',
    typeText: '以太坊链',
    consensusText: 'PoS 共识 / EVM 兼容',
    ecosystem: 'international',
  },
  {
    normalizedProduct: 'dioxide',
    aliases: ['dioxide'],
    catalogName: 'Dioxide',
    chainLabel: 'Dioxide 链',
    typeText: 'Dioxide 国际开放链',
    consensusText: '国际开放网络 / Dioxide 运行环境',
    ecosystem: 'international',
  },
  {
    normalizedProduct: 'polygon',
    aliases: ['polygon', 'matic'],
    catalogName: 'Polygon',
    chainLabel: 'Polygon 链',
    typeText: 'Polygon 链',
    consensusText: 'PoS 共识 / EVM 兼容',
    ecosystem: 'international',
  },
  {
    normalizedProduct: 'eosio',
    aliases: ['eosio', 'eos'],
    catalogName: 'EOSIO',
    chainLabel: 'EOSIO 链',
    typeText: 'EOSIO 链',
    consensusText: '开放网络执行环境',
    ecosystem: 'international',
  },
  {
    normalizedProduct: 'fisco-bcos',
    aliases: ['fisco-bcos', 'fisco', 'bcos', '飞梭'],
    catalogName: '飞梭链',
    chainLabel: 'FISCO BCOS 联盟链',
    typeText: 'FISCO BCOS 联盟链',
    consensusText: '联盟链共识 / 企业级执行环境',
    ecosystem: 'consortium',
  },
  {
    normalizedProduct: 'chainmaker',
    aliases: ['chainmaker', '长安'],
    catalogName: '长安链',
    chainLabel: '长安链',
    typeText: '长安链',
    consensusText: '联盟链共识 / 国产密码体系',
    ecosystem: 'consortium',
  },
  {
    normalizedProduct: 'antchain',
    aliases: ['antchain', '蚂蚁'],
    catalogName: '蚂蚁链',
    chainLabel: '蚂蚁链',
    typeText: '蚂蚁链',
    consensusText: '联盟链共识 / 企业级执行环境',
    ecosystem: 'consortium',
  },
  {
    normalizedProduct: 'hyperchain',
    aliases: ['hyperchain', '趣链'],
    catalogName: '趣链',
    chainLabel: '趣链',
    typeText: '趣链',
    consensusText: '联盟链共识 / 企业级执行环境',
    ecosystem: 'consortium',
  },
  {
    normalizedProduct: 'spark',
    aliases: ['spark', '星火'],
    catalogName: '星火链',
    chainLabel: '星火链',
    typeText: '星火链',
    consensusText: '联盟链协同网络',
    ecosystem: 'consortium',
  },
  {
    normalizedProduct: 'cita',
    aliases: ['cita', '溪塔'],
    catalogName: '溪塔链',
    chainLabel: '溪塔链',
    typeText: '溪塔链',
    consensusText: '联盟链执行环境',
    ecosystem: 'consortium',
  },
  {
    normalizedProduct: 'xuperchain',
    aliases: ['xuperchain', '超级链'],
    catalogName: '百度超级链',
    chainLabel: '百度超级链',
    typeText: '百度超级链',
    consensusText: '联盟链执行环境',
    ecosystem: 'consortium',
  },
]

export const INTERNATIONAL_CHAIN_CATALOG = CHAIN_PRESETS
  .filter((item) => item.ecosystem === 'international')
  .map((item) => item.catalogName)

export const CONSORTIUM_CHAIN_CATALOG = CHAIN_PRESETS
  .filter((item) => item.ecosystem === 'consortium')
  .map((item) => item.catalogName)

function normalizeKeyword(value: unknown) {
  return String(value || '').trim().toLowerCase()
}

function buildKeywordText(source?: Record<string, unknown>, extraValues: unknown[] = []) {
  return [
    source?.blockchainProduct,
    source?.product,
    source?.blockchainType,
    source?.chainType,
    source?.chainLabel,
    source?.blockchainId,
    source?.domain,
    ...extraValues,
  ]
    .map(normalizeKeyword)
    .filter(Boolean)
    .join(' ')
}

function findPreset(keywordText: string) {
  return CHAIN_PRESETS.find((preset) =>
    preset.aliases.some((alias) => keywordText.includes(alias.toLowerCase())),
  )
}

export function detectChainProfile(source?: Record<string, unknown>, extraValues: unknown[] = []): ChainProfile {
  const keywordText = buildKeywordText(source, extraValues)
  const preset = findPreset(keywordText)

  if (preset) {
    return {
      normalizedProduct: preset.normalizedProduct,
      catalogName: preset.catalogName,
      chainLabel: preset.chainLabel,
      typeText: preset.typeText,
      consensusText: source?.consensus ? String(source.consensus) : preset.consensusText,
      ecosystem: preset.ecosystem,
    }
  }

  const fallbackName = String(source?.chainLabel || source?.blockchainProduct || source?.product || source?.blockchainId || '未识别区块链')
  return {
    normalizedProduct: normalizeKeyword(fallbackName) || 'unknown',
    catalogName: fallbackName,
    chainLabel: fallbackName,
    typeText: '区块链类型待识别',
    consensusText: source?.consensus ? String(source.consensus) : '链路配置已接入',
    ecosystem: 'unknown',
  }
}

