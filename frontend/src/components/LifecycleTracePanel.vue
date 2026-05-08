<template>
  <!-- 空状态 -->
  <div v-if="!trace" class="panel-card empty-panel">
    <div>
      <div class="panel-eyebrow">消息详情</div>
      <h3>当前暂无可展示的真实消息</h3>
      <p>请输入真实的 UCP ID（统一跨链消息标识），或先在本地完成一次跨链交易触发。</p>
    </div>
  </div>

  <div v-else class="tv2-root">

    <!-- ① 顶部摘要条 -->
    <div class="tv2-header panel-card">
      <div class="tv2-header-left">
        <div class="panel-eyebrow">消息详情</div>
        <div class="tv2-msg-id">
          <span>UCP ID：</span>
          <ExpandableValue :value="props.trace?.ucpId || props.trace?.messageId || props.trace?.messageKey || '-'" mono />
        </div>
        <div class="tv2-msg-key">内部追踪键：{{ trace.messageKey }}</div>
      </div>
      <div class="tv2-header-right">
        <StatusPill :status="trace.overallStatus" />
        <div class="tv2-meta-row">
          <div class="tv2-meta-item">
            <span class="tv2-meta-label">总耗时</span>
            <strong class="tv2-meta-val">{{ formatDuration(trace.totalDurationMs) }}</strong>
          </div>
          <div class="tv2-meta-item">
            <span class="tv2-meta-label">当前状态</span>
            <strong class="tv2-meta-val">{{ overallStageText }}</strong>
          </div>
          <div class="tv2-meta-item">
            <span class="tv2-meta-label">源域名</span>
            <strong class="tv2-meta-val">{{ src.domain }}</strong>
          </div>
          <div class="tv2-meta-item">
            <span class="tv2-meta-label">目标域名</span>
            <strong class="tv2-meta-val">{{ tgt.domain }}</strong>
          </div>
        </div>
      </div>
    </div>

    <!-- ② 纵向瀑布流 -->
    <div class="tv2-waterfall">

      <!-- 源端区域 -->
      <div class="tv2-col panel-card tv2-col-wide">
        <div class="tv2-col-eyebrow">源端区域</div>
        <div class="tv2-col-title">源链发起</div>
        <div class="tv2-inner">
          <!-- 链类型徽章 -->
          <div class="tv2-chain-badge" :class="src.chainType">
            <span class="tv2-chain-icon">⛓</span>
            <div>
              <div class="tv2-chain-name">{{ sourceChainLabelText }}</div>
              <div class="tv2-chain-type">{{ sourceChainTypeText }}</div>
              <div class="tv2-chain-consensus">{{ sourceConsensusText }}</div>
            </div>
          </div>

          <!-- 业务发起 -->
          <div class="tv2-section">
            <div class="tv2-section-title">交易发起</div>
            <table class="tv2-kv-table">
              <tr v-for="row in sourceLaunchRows" :key="row.key">
                <td>{{ row.key }}</td>
                <td>
                  <ExpandableValue v-if="row.mono" :value="row.value" mono />
                  <template v-else>{{ row.value }}</template>
                </td>
              </tr>
            </table>
          </div>

          <!-- AM 协议存证 -->
          <div class="tv2-section">
            <div class="tv2-section-title">可认证消息协议（AM）事件</div>
            <table v-if="sourceEventRows.length" class="tv2-kv-table">
              <tr v-for="row in sourceEventRows" :key="row.key">
                <td>{{ row.key }}</td>
                <td>
                  <ExpandableValue v-if="row.mono" :value="row.value" mono />
                  <template v-else>{{ row.value }}</template>
                </td>
              </tr>
            </table>
            <div v-else class="tv2-empty-hint">当前演示记录未返回可展示的 AM 事件原始字段</div>
          </div>

          <!-- 阶段卡片：SOURCE_EMITTED -->
          <div
            class="tv2-stage-card"
            :class="{ active: activeKey === 'SOURCE_EMITTED', failed: getStage('SOURCE_EMITTED')?.status === 'FAILED' }"
            @click="toggleDetail('SOURCE_EMITTED')"
          >
            <div class="tv2-stage-hd">
              <StatusPill :status="getStage('SOURCE_EMITTED')?.status || 'PENDING'" />
              <span>源链发起</span>
            </div>
            <span class="tv2-stage-dur">{{ formatDuration(getStage('SOURCE_EMITTED')?.durationMs) }}</span>
          </div>
        </div>
      </div>

      <!-- 连接箭头 A → B -->
      <div class="tv2-arrow-row">
        <div class="tv2-arrow-wrap" :class="{ failed: isFailed }">
          <span class="tv2-arrow-label">链下中继组件接收</span>
          <span class="tv2-arrow-glyph">{{ isFailed ? '⇡' : '↓' }}</span>
          <span v-if="isFailed" class="tv2-arrow-err">已记录异常反馈</span>
        </div>
      </div>

      <!-- 中继区域 -->
      <div class="tv2-col tv2-col-relay tv2-col-wide panel-card">
        <div class="tv2-col-eyebrow">中继区域</div>
        <div class="tv2-col-title">中继处理</div>
        <div class="tv2-layers">
          <!-- Layer 1: Relayer 接收 -->
          <div
            class="tv2-layer-card"
            :class="{ active: activeKey === 'relayer', failed: relayStage?.status === 'FAILED' }"
            @click="toggleDetail('relayer')"
          >
            <div class="tv2-layer-hd">
              <span class="tv2-layer-badge bbc">Relayer</span>
              <span class="tv2-layer-name">Relayer 接收与证明构造</span>
              <StatusPill :status="relayStage?.status || 'PENDING'" />
            </div>
            <p class="tv2-layer-desc">
              链下中继组件监听源链事件，提取回执与日志，生成<strong>统一跨链消息（UCP）</strong>与统一证明材料
            </p>
            <div class="tv2-layer-ft">
              <span class="tv2-pool-tag">ucp_pool / auth_msg_pool</span>
              <span class="tv2-stage-dur">{{ formatDuration(relayStage?.durationMs) }}</span>
            </div>
          </div>

          <!-- Layer 2: PTC -->
          <div
            class="tv2-layer-card tv2-layer-ptc"
            :class="{ active: activeKey === 'ptc', failed: getStage('PTC_VERIFIED')?.status === 'FAILED' }"
            @click="toggleDetail('ptc')"
          >
            <div class="tv2-layer-hd">
              <span class="tv2-layer-badge ptc">PTC</span>
              <span class="tv2-layer-name">PTC 验证</span>
              <StatusPill :status="getStage('PTC_VERIFIED')?.status || 'PENDING'" />
            </div>
            <p class="tv2-layer-desc">
              Relayer 将统一证明提交至 PTC 委员会，完成证明校验、阈值签名与背书
            </p>

            <!-- 4 节点委员会 -->
            <div class="tv2-committee">
              <div
                v-for="node in committeeNodes"
                :key="node.nodeId"
                class="tv2-cn"
                :class="node.status === 'SIGNED' ? 'signed' : 'abstain'"
              >
                <div class="tv2-cn-id">{{ node.nodeId }}</div>
                <div class="tv2-cn-wt">权重 {{ node.weight }}%</div>
                <div class="tv2-cn-sig">
                  <span v-if="node.status === 'SIGNED'" class="tv2-signed">✓ 已签名</span>
                  <span v-else class="tv2-abstain">— 弃权</span>
                </div>
              </div>
            </div>

            <div class="tv2-layer-ft">
              <span class="tv2-pool-tag">{{ ptcPassRate }}</span>
              <span class="tv2-stage-dur">{{ formatDuration(getStage('PTC_VERIFIED')?.durationMs) }}</span>
            </div>
          </div>

          <!-- Layer 3: 目标链转发 -->
          <div
            class="tv2-layer-card"
            :class="{ active: activeKey === 'target-forward', failed: getStage('TARGET_EXECUTED')?.status === 'FAILED' }"
            @click="toggleDetail('target-forward')"
          >
            <div class="tv2-layer-hd">
              <span class="tv2-layer-badge sdp">转发</span>
              <span class="tv2-layer-name">目标链转发与执行</span>
              <StatusPill :status="getStage('TARGET_EXECUTED')?.status || 'PENDING'" />
            </div>
            <p class="tv2-layer-desc">
              链下中继组件基于智能合约数据包协议（SDP）将 UCP 转发至目标链，触发目标链验证与执行
            </p>
            <div class="tv2-layer-ft">
              <span class="tv2-pool-tag">sdp_msg_pool ← 写入</span>
              <span class="tv2-stage-dur">{{ formatDuration(getStage('TARGET_EXECUTED')?.durationMs) }}</span>
            </div>
          </div>
        </div>

        <!-- 异常回滚提示（仅 FAILED 时） -->
        <div v-if="isFailed" class="tv2-exception-box" style="margin-top:14px">
          <div class="tv2-exception-title">异常反馈已记录</div>
          <p>系统已将本次目标链执行反馈回写至中继处理链路，当前可据此继续核查授权关系、参数配置或目标链执行条件。</p>
        </div>
      </div>

      <!-- 连接箭头 B → C -->
      <div class="tv2-arrow-row">
        <div class="tv2-arrow-wrap" :class="{ failed: isFailed }">
          <span class="tv2-arrow-label">转发到目标链</span>
          <span class="tv2-arrow-glyph">{{ isFailed ? '✕' : '↓' }}</span>
        </div>
      </div>

      <!-- 目标端区域 -->
      <div class="tv2-col tv2-col-wide panel-card" :class="{ 'tv2-dimmed': isFailed }">
        <div class="tv2-col-eyebrow">目标端区域</div>
        <div class="tv2-col-title">目标链执行</div>
        <div class="tv2-inner">
          <!-- 链类型徽章 -->
          <div class="tv2-chain-badge" :class="tgt.chainType">
            <span class="tv2-chain-icon">⛓</span>
            <div>
              <div class="tv2-chain-name">{{ targetChainLabelText }}</div>
              <div class="tv2-chain-type">{{ targetChainTypeText }}</div>
              <div class="tv2-chain-consensus">{{ targetConsensusText }}</div>
            </div>
          </div>

          <!-- 路由递送 -->
          <div class="tv2-section">
            <div class="tv2-section-title">目标链接收</div>
            <table class="tv2-kv-table">
              <tr><td>目标域名</td><td>{{ tgt.domain }}</td></tr>
              <tr><td>链类型</td><td>{{ targetChainTypeText }}</td></tr>
              <tr><td>目标链</td><td>{{ tgt.blockchainId }}</td></tr>
            </table>
          </div>

          <!-- 业务触发链路 -->
          <div class="tv2-section">
            <div class="tv2-section-title">合约执行链路</div>
            <div class="tv2-call-chain">
              <div class="tv2-call-item">可认证消息协议（AM）</div>
              <div class="tv2-call-arrow">↓</div>
              <div class="tv2-call-item">智能合约数据包协议（SDP）解析</div>
              <div class="tv2-call-arrow">↓</div>
              <div class="tv2-call-item">目标应用合约</div>
            </div>
          </div>

          <!-- 阶段卡片：TARGET_EXECUTED -->
          <div
            class="tv2-stage-card"
            :class="{ active: activeKey === 'TARGET_EXECUTED', failed: isFailed }"
            @click="toggleDetail('TARGET_EXECUTED')"
          >
            <div class="tv2-stage-hd">
              <StatusPill :status="getStage('TARGET_EXECUTED')?.status || 'PENDING'" />
              <span>目标链执行</span>
            </div>
            <table v-if="targetExecutionRows.length" class="tv2-kv-table" style="margin-top:8px">
              <tr v-for="row in targetExecutionRows" :key="row.key">
                <td>{{ row.key }}</td>
                <td>
                  <ExpandableValue v-if="row.mono" :value="row.value" mono />
                  <template v-else>{{ row.value }}</template>
                </td>
              </tr>
            </table>
            <div v-else class="tv2-empty-hint" style="margin-top:8px">当前演示记录未返回目标链执行明细字段</div>
          </div>
        </div>
      </div>
    </div>

    <!-- ③ 元数据详情表（点击后展开） -->
    <div v-if="activeDetail" class="tv2-detail panel-card">
      <div class="tv2-detail-hd">
        <div>
          <div class="panel-eyebrow">元数据详情</div>
          <h3>{{ activeDetail.title }}</h3>
        </div>
        <button class="tv2-close-btn" @click="activeKey = ''">✕ 关闭</button>
      </div>
      <table class="tv2-meta-table">
        <thead>
          <tr><th>协议层 / 字段</th><th>值</th></tr>
        </thead>
        <tbody>
          <tr v-for="(row, i) in activeDetail.rows" :key="i" :class="i % 2 === 0 ? 'tv2-tr-even' : 'tv2-tr-odd'">
            <td class="tv2-mt-key">
              <span v-if="row.layer" class="tv2-mt-layer">{{ row.layer }}</span>
              {{ row.key }}
            </td>
            <td class="tv2-mt-val" :class="{ 'mono-sm': row.mono }">{{ row.value }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- ④ 底部生命周期进度条 -->
    <div class="tv2-progress panel-card">
      <div class="panel-eyebrow" style="margin-bottom:12px">交易生命周期</div>
      <div class="tv2-stepper">
        <template v-for="(step, i) in lifecycleSteps" :key="step.code">
          <div class="tv2-step" :class="stepClass(step.status)">
            <div class="tv2-step-dot"></div>
            <div class="tv2-step-name">{{ step.name }}</div>
            <div v-if="step.durationMs" class="tv2-step-dur">{{ formatDuration(step.durationMs) }}</div>
          </div>
          <div v-if="i < lifecycleSteps.length - 1" class="tv2-step-line" :class="step.status === 'SUCCESS' ? 'done' : ''"></div>
        </template>
      </div>
    </div>

  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import ExpandableValue from './ExpandableValue.vue'
import StatusPill from './StatusPill.vue'
import type { MessageTrace, TraceStage } from '@/types/api'
import { detectChainProfile } from '@/utils/chainProfile'
import { formatDuration, normalizeHexDisplay } from '@/utils/display'

const props = defineProps<{ trace?: MessageTrace }>()

// ── 便捷访问器 ──────────────────────────────────────────────
const src  = computed(() => (props.trace?.source  as any) || {})
const tgt  = computed(() => (props.trace?.target  as any) || {})
const ptcO = computed(() => (props.trace?.ptc     as any) || {})

const isFailed = computed(() => props.trace?.overallStatus === 'FAILED')

const stageMap = computed(() => {
  const m: Record<string, TraceStage & { rawData?: any }> = {}
  for (const s of props.trace?.stages || []) m[s.code] = s as any
  return m
})
function getStage(code: string) { return stageMap.value[code] }
const relayStage = computed(() => {
  const capture = getStage('RELAYER_CAPTURED')
  const proof = getStage('UNIFIED_PROOF_BUILT')
  if (!capture && !proof) return undefined
  return {
    ...(proof || capture || {}),
    status: proof?.status || capture?.status || 'PENDING',
    durationMs: Number(capture?.durationMs || 0) + Number(proof?.durationMs || 0),
  }
})

const committeeNodes = computed(() => ptcO.value.committeeNodes || [])
const ptcPassRate = computed(() => {
  const nodes = committeeNodes.value as any[]
  if (!nodes.length) return '-'
  const signed = nodes.filter((n) => n.status === 'SIGNED').length
  return `${signed}/${nodes.length} 节点背书 · 阈值 ${ptcO.value.threshold ?? 75}%`
})

function resolveChainType(side: Record<string, any>) {
  return detectChainProfile(side).typeText
}

function resolveChainLabel(side: Record<string, any>) {
  return detectChainProfile(side).chainLabel
}

function resolveConsensusText(side: Record<string, any>) {
  return detectChainProfile(side).consensusText
}

const sourceChainTypeText = computed(() => resolveChainType(src.value))
const targetChainTypeText = computed(() => resolveChainType(tgt.value))
const sourceChainLabelText = computed(() => resolveChainLabel(src.value))
const targetChainLabelText = computed(() => resolveChainLabel(tgt.value))
const sourceConsensusText = computed(() => resolveConsensusText(src.value))
const targetConsensusText = computed(() => resolveConsensusText(tgt.value))
const overallStageText = computed(() => {
  const steps = lifecycleSteps.value
  const done = steps.filter((step) => step.status === 'SUCCESS').length
  const current = steps.find((step) => step.status === 'PROCESSING' || step.status === 'FAILED')
  if (current?.status === 'FAILED') return `${current.name} / 失败`
  if (current?.status === 'PROCESSING') return `${current.name} / 处理中`
  if (done >= steps.length) return '目标链执行 / 成功'
  return `${steps[Math.max(done, 0)]?.name || '源链发起'} / 处理中`
})

function beautifyReason(value?: unknown) {
  const text = String(value ?? '').trim()
  if (!text || text === '-' || text.toLowerCase() === 'null' || text.toLowerCase() === 'undefined') {
    return '当前未返回明确异常原因，可继续结合链路日志核查。'
  }
  if (text.includes('sender not valid relayer')) {
    return '目标链侧对中继身份校验较为严格，当前提示中继授权关系仍需进一步对齐。'
  }
  if (/revert/i.test(text)) {
    return '目标链合约返回了回退信号，建议结合目标链执行参数继续核查。'
  }
  return text
}

// ── 截断辅助函数 ─────────────────────────────────────────────
function hasTextValue(value?: unknown) {
  const text = String(value ?? '').trim()
  return Boolean(text && text !== '-' && text.toLowerCase() !== 'null' && text.toLowerCase() !== 'undefined')
}
function hasNumberValue(value?: unknown) {
  if (value === null || value === undefined || value === '') return false
  const num = Number(value)
  return Number.isFinite(num) && num >= 0
}
function hasIdentityValue(value?: string | null) {
  return Boolean(value)
}
function displayTextValue(value?: unknown, placeholder = '未记录') {
  const text = String(value ?? '').trim()
  if (!text || text === '-' || text.toLowerCase() === 'null' || text.toLowerCase() === 'undefined') return placeholder
  return text
}
function displayNumberValue(value?: unknown, placeholder = '未记录') {
  if (value === null || value === undefined || value === '') return placeholder
  const num = Number(value)
  if (Number.isNaN(num) || num < 0) return placeholder
  return String(value)
}
function displayIdentity(value?: string | null, full = false) {
  if (!value) return '未记录'
  const normalized = normalizeHexDisplay(value, '未记录')
  return full ? normalized : truncH(normalized)
}
function displayLongValue(value?: string | null, full = false) {
  if (!value) return '未记录'
  const normalized = normalizeHexDisplay(value, '未记录')
  return full ? normalized : truncL(normalized)
}
function truncH(s?: string | null): string {
  if (!s) return '-'
  const normalized = normalizeHexDisplay(s, '-')
  return normalized.length > 20 ? `${normalized.slice(0, 10)}…${normalized.slice(-8)}` : normalized
}
function truncL(s?: string | null): string {
  if (!s || s === '-') return s ?? '-'
  const normalized = normalizeHexDisplay(s, '-')
  return normalized.length > 44 ? `${normalized.slice(0, 22)}…${normalized.slice(-12)}` : normalized
}

type ViewRow = { key: string; value: string; mono?: boolean }

const sourceLaunchRows = computed<ViewRow[]>(() => {
  const rows: ViewRow[] = [
    { key: '源域名', value: src.value.domain || '-' },
    { key: '链类型', value: sourceChainTypeText.value },
  ]
  if (hasIdentityValue(src.value.senderContract)) {
    rows.push({ key: '应用合约', value: displayIdentity(src.value.senderContract, true), mono: true })
  }
  if (hasIdentityValue(src.value.txHash)) {
    rows.push({ key: '交易哈希', value: displayLongValue(src.value.txHash, true), mono: true })
  }
  if (hasNumberValue(src.value.blockHeight)) {
    rows.push({ key: '区块高度', value: displayNumberValue(src.value.blockHeight) })
  }
  return rows
})

const sourceEventRows = computed<ViewRow[]>(() => {
  const rows: ViewRow[] = []
  if (hasTextValue(src.value.eventSummary?.event)) {
    rows.push({ key: '事件类型', value: displayTextValue(src.value.eventSummary?.event) })
  }
  if (hasNumberValue(src.value.eventSummary?.nonce)) {
    rows.push({ key: '消息序号', value: displayNumberValue(src.value.eventSummary?.nonce) })
  }
  if (hasIdentityValue(src.value.eventSummary?.payloadHash)) {
    rows.push({ key: '载荷哈希', value: displayLongValue(src.value.eventSummary?.payloadHash, true), mono: true })
  }
  return rows
})

const targetExecutionRows = computed<ViewRow[]>(() => {
  const rows: ViewRow[] = []
  if (hasIdentityValue(tgt.value.txHash)) {
    rows.push({ key: '交易哈希', value: displayLongValue(tgt.value.txHash, true), mono: true })
  }
  if (hasNumberValue(tgt.value.receipt?.gasUsed)) {
    rows.push({ key: 'Gas 消耗', value: displayNumberValue(tgt.value.receipt?.gasUsed) })
  }
  if (hasTextValue(tgt.value.receipt?.resultSummary)) {
    rows.push({ key: '执行反馈', value: beautifyReason(tgt.value.receipt?.resultSummary) })
  }
  return rows
})

// ── 详情弹出 ─────────────────────────────────────────────────
const activeKey = ref('')
function toggleDetail(key: string) {
  activeKey.value = activeKey.value === key ? '' : key
}

type DetailRow = { key: string; value: string; layer?: string; mono?: boolean }

function keepDetailRow(row: DetailRow) {
  const value = String(row.value || '').trim()
  if (!value) return false
  return !['-', '未记录', '待补录', '系统占位标识'].includes(value)
}

const activeDetail = computed<{ title: string; rows: DetailRow[] } | null>(() => {
  if (!activeKey.value || !props.trace) return null
  const s = src.value, t = tgt.value, p = ptcO.value

  if (activeKey.value === 'SOURCE_EMITTED') {
    const st = getStage('SOURCE_EMITTED')
    return {
      title: '源链发起详情',
      rows: [
        { key: '协议层',      value: '可认证消息协议（AM）',                              layer: '协议层' },
        { key: '链类型',      value: sourceChainTypeText.value,                         layer: '区块链' },
        { key: '链标识',      value: sourceChainLabelText.value,                        layer: '区块链' },
        { key: '共识机制',    value: sourceConsensusText.value,                         layer: '区块链' },
        { key: '事件类型',    value: displayTextValue(s.eventSummary?.event),           layer: '事件' },
        { key: '消息序号',    value: displayNumberValue(s.eventSummary?.nonce),         layer: '事件', mono: true },
        { key: '载荷哈希',    value: displayLongValue(s.eventSummary?.payloadHash, true), layer: '哈希', mono: true },
        { key: '区块高度',    value: displayNumberValue(s.blockHeight),                 layer: '区块链' },
        { key: '交易哈希',    value: displayLongValue(s.txHash, true),                  layer: '区块链', mono: true },
        { key: 'Gas 消耗',    value: displayNumberValue(st?.rawData?.gasUsed ?? s.receipt?.gasUsed), layer: '区块链' },
        { key: '区块哈希',    value: displayLongValue(st?.rawData?.blockHash, true),    layer: '区块链', mono: true },
        { key: '发送合约',    value: displayIdentity(s.senderContract, true),           layer: '合约', mono: true },
        { key: '接收合约',    value: displayIdentity(s.receiverContract, true),         layer: '合约', mono: true },
      ].filter(keepDetailRow),
    }
  }

  if (activeKey.value === 'relayer') {
    const st = getStage('RELAYER_CAPTURED')
    const proof = getStage('UNIFIED_PROOF_BUILT')
    const proofModel = (props.trace?.proof as any) || {}
    return {
      title: 'Relayer 接收与证明构造',
      rows: [
        { key: '组件层',                  value: '链下中继组件',                                                layer: '组件' },
        { key: '写入消息池',              value: 'ucp_pool / auth_msg_pool',                                   layer: '存储' },
        { key: 'UCP ID',                  value: displayLongValue(st?.rawData?.ucpId ?? props.trace?.ucpId, true),  layer: 'UCP', mono: true },
        { key: 'UCP 版本',                value: String(st?.rawData?.ucpVersion ?? '1'),                      layer: 'UCP' },
        { key: '捕获材料',                value: (st?.rawData?.capturedMaterials as string[] ?? []).join('、') || 'receipt、eventLog、blockHeader', layer: '材料' },
        { key: '证明类型',                value: String(proof?.rawData?.proofType ?? proofModel.materials?.proofType ?? '-'), layer: '证明' },
        { key: '回执证明',                value: displayLongValue(proof?.rawData?.receiptProofHex, true),     layer: '证明', mono: true },
        { key: '默克尔根',                value: displayLongValue(proof?.rawData?.merkleRoot, true),          layer: '证明', mono: true },
        { key: 'RLP 编码载荷',            value: displayLongValue(st?.rawData?.rlpEncodedPayload, true),      layer: '载荷', mono: true },
        { key: '处理耗时',                value: formatDuration(relayStage.value?.durationMs),                layer: '耗时' },
      ].filter(keepDetailRow),
    }
  }

  if (activeKey.value === 'ptc') {
    const st  = getStage('PTC_VERIFIED')
    const st2 = getStage('UNIFIED_PROOF_BUILT')
    const nodeRows: DetailRow[] = (committeeNodes.value as any[]).map((n) => ({
      key:   n.nodeId,
      value: n.status === 'SIGNED'
        ? `✓ 已签名  权重 ${n.weight}%  ${n.address}  sig: ${truncL(n.signature)}`
        : `— 弃权   权重 ${n.weight}%  ${n.address}`,
      layer: 'Committee',
      mono:  true,
    }))
    return {
      title: 'PTC 验证详情',
      rows: [
        { key: '协议层',          value: '证明转换组件（PTC）',                            layer: '协议层' },
        { key: 'PTC 服务 ID',    value: p.serviceId || '-',                               layer: 'PTC' },
        { key: '委员会 ID',      value: st?.rawData?.committeeId || '-',                  layer: 'PTC' },
        { key: '验证锚定版本',   value: String(p.verifyAnchorVersion ?? '-'),             layer: 'PTC' },
        { key: '阈值',           value: `${p.threshold ?? 75}%`,                         layer: 'PTC' },
        { key: '已达权重',       value: `${p.achievedWeight ?? 75}%`,                    layer: 'PTC' },
        { key: '证明类型',       value: st2?.rawData?.proofType || '-',                  layer: '证明' },
        { key: '默克尔根',                  value: displayLongValue(st2?.rawData?.merkleRoot, true),      layer: '证明', mono: true },
        { key: '回执证明',                  value: displayLongValue(st2?.rawData?.receiptProofHex, true), layer: '证明', mono: true },
        ...nodeRows,
        { key: '裁决结果',       value: st?.rawData?.decision ?? p.response?.decision ?? '-', layer: '裁决' },
        { key: '背书签名',       value: displayLongValue(st?.rawData?.endorsementSignature, true), layer: '裁决', mono: true },
        { key: 'PTC 总耗时',     value: formatDuration(p.durationMs),                  layer: '耗时' },
      ].filter(keepDetailRow),
    }
  }

  if (activeKey.value === 'target-forward') {
    const st = getStage('TARGET_EXECUTED')
    return {
      title: '目标链转发详情',
      rows: [
        { key: '协议层',          value: '智能合约数据包协议（SDP）',                layer: '协议层' },
        { key: '写入消息池',      value: 'sdp_msg_pool',                             layer: '存储' },
        { key: 'SDP 版本',       value: String(st?.rawData?.sdpVersion ?? '1'),     layer: 'SDP' },
        { key: 'SDP 载荷哈希',   value: displayLongValue(st?.rawData?.sdpPayloadHash, true), layer: 'SDP', mono: true },
        { key: '目标域名',        value: t.domain || '-',                           layer: '路由' },
        { key: '目标链',          value: t.blockchainId || '-',                     layer: '路由' },
        { key: '目标交易哈希',    value: displayLongValue(st?.rawData?.targetTxHash ?? t.txHash, true), layer: '区块链', mono: true },
        { key: 'Gas 消耗',        value: displayNumberValue(st?.rawData?.targetGasUsed ?? t.receipt?.gasUsed), layer: '区块链' },
        { key: '目标区块',        value: displayNumberValue(st?.rawData?.targetBlockHeight), layer: '区块链' },
        { key: '执行反馈',        value: beautifyReason(st?.rawData?.friendlyReason ?? t.receipt?.resultSummary), layer: '执行结果' },
        { key: '处理耗时',        value: formatDuration(st?.durationMs),           layer: '耗时' },
      ].filter(keepDetailRow),
    }
  }

  if (activeKey.value === 'TARGET_EXECUTED') {
    const st = getStage('TARGET_EXECUTED')
    return {
      title: '目标链执行详情',
      rows: [
        { key: '协议层',      value: '可认证消息协议（AM）→ 智能合约数据包协议（SDP）→ 目标应用', layer: '协议层' },
        { key: '链类型',      value: targetChainTypeText.value,              layer: '区块链' },
        { key: '链标识',      value: targetChainLabelText.value,             layer: '区块链' },
        { key: '共识机制',    value: targetConsensusText.value,              layer: '区块链' },
        { key: '目标域名',    value: t.domain || '-',                        layer: '目标端' },
        { key: '目标链 ID',  value: t.blockchainId || '-',                  layer: '目标端' },
        { key: '交易哈希',    value: displayLongValue(t.txHash, true),       layer: '区块链', mono: true },
        { key: 'Gas 消耗',    value: displayNumberValue(t.receipt?.gasUsed), layer: '区块链' },
        { key: '执行反馈',    value: beautifyReason(t.receipt?.resultSummary), layer: '执行结果' },
        { key: '最终状态',    value: t.finalStatus || '-',                   layer: '状态' },
        { key: '执行耗时',    value: formatDuration(st?.durationMs),         layer: '耗时' },
      ].filter(keepDetailRow),
    }
  }

  return null
})

// ── 生命周期步骤 ─────────────────────────────────────────────
const LIFECYCLE_DEF = [
  { code: 'SOURCE_EMITTED',    name: '源链发起' },
  { code: 'RELAYER_CAPTURED',  name: 'Relayer 接收' },
  { code: 'PTC_VERIFIED',      name: 'PTC 验证' },
  { code: 'TARGET_EXECUTED',   name: '目标链执行' },
]
const lifecycleSteps = computed(() =>
  LIFECYCLE_DEF.map((def) => {
    if (def.code === 'RELAYER_CAPTURED') {
      return {
        ...def,
        ...(relayStage.value || {}),
        code: def.code,
        name: def.name,
      }
    }
    const stage = def.code === 'TARGET_EXECUTED'
      ? (getStage('TARGET_EXECUTED') || getStage('TARGET_SUBMITTED'))
      : stageMap.value[def.code]
    return { ...def, ...(stage || {}) }
  })
)
function stepClass(status?: string) {
  if (status === 'SUCCESS')    return 'step-done'
  if (status === 'PROCESSING') return 'step-active'
  if (status === 'FAILED')     return 'step-failed'
  return 'step-pending'
}
</script>

<style scoped>
/* ── 根容器 ── */
.tv2-root { display: grid; gap: 18px; }

/* ── 顶部摘要条 ── */
.tv2-header { display: flex; justify-content: space-between; align-items: flex-start; gap: 24px; }
.tv2-msg-id { font-size: 18px; font-weight: 700; color: #111827; font-family: "JetBrains Mono", monospace; margin-top: 4px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.tv2-msg-key { font-size: 11px; color: #6B7280; font-family: monospace; margin-top: 2px; }
.tv2-header-right { display: flex; flex-direction: column; align-items: flex-end; gap: 10px; }
.tv2-meta-row { display: flex; gap: 20px; }
.tv2-meta-item { display: flex; flex-direction: column; align-items: flex-end; }
.tv2-meta-label { font-size: 11px; color: #9CA3AF; }
.tv2-meta-val { font-size: 13px; font-weight: 700; color: #111827; }

/* ── 瀑布流布局（纵向） ── */
.tv2-waterfall {
  display: flex;
  flex-direction: column;
  gap: 0;
}
.tv2-col { padding: 20px 24px; border-radius: 14px; }
.tv2-col-wide { width: 100%; }
/* 各 panel 内部横向展开 */
.tv2-col-wide .tv2-inner {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 20px;
  align-items: start;
}
.tv2-col-wide .tv2-inner > * { min-width: 0; }
/* Panel B 三层卡片横排 */
.tv2-col-relay .tv2-layers {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 14px;
  align-items: start;
}
.tv2-col-relay .tv2-layers > * { min-width: 0; }
.tv2-col-relay { background: #FAFBFF; border: 1px solid #DBEAFE; }
.tv2-col-eyebrow { font-size: 10px; font-weight: 700; color: #3B82F6; letter-spacing: 0.1em; text-transform: uppercase; }
.tv2-col-title { font-size: 17px; font-weight: 700; color: #111827; margin: 4px 0 14px; }

/* ── 链类型徽章 ── */
.tv2-chain-badge {
  display: flex; align-items: center; gap: 10px;
  padding: 10px 12px; border-radius: 10px; margin-bottom: 14px;
  border: 1px solid #DBEAFE; background: linear-gradient(135deg, #EFF6FF, #DBEAFE);
}
.tv2-chain-badge.public { border-color: #BFDBFE; background: linear-gradient(135deg, #EFF6FF, #DBEAFE); }
.tv2-chain-badge.consortium { border-color: #C7D2FE; background: linear-gradient(135deg, #EEF2FF, #C7D2FE); }
.tv2-chain-icon { font-size: 18px; }
.tv2-chain-name { font-size: 13px; font-weight: 700; color: #1D4ED8; }
.tv2-chain-type { font-size: 11px; color: #2563EB; margin-top: 2px; font-weight: 600; }
.tv2-chain-consensus { font-size: 11px; color: #6B7280; margin-top: 2px; }

/* ── Section ── */
.tv2-section {
  margin-bottom: 12px;
  padding: 12px;
  border: 1px solid #EEF2F7;
  border-radius: 12px;
  background: #FFFFFF;
  min-width: 0;
  overflow: hidden;
}
.tv2-section-title {
  font-size: 11px; font-weight: 700; color: #6B7280; letter-spacing: 0.06em;
  text-transform: uppercase; margin-bottom: 6px; padding-bottom: 4px;
  border-bottom: 1px dashed #E5E7EB;
}

/* ── KV 表格 ── */
.tv2-kv-table { width: 100%; border-collapse: collapse; font-size: 12px; table-layout: fixed; }
.tv2-kv-table tr:nth-child(even) td { background: #F9FAFB; }
.tv2-kv-table td { padding: 4px 6px; color: #374151; }
.tv2-kv-table td:first-child { color: #9CA3AF; width: 76px; white-space: nowrap; }
.tv2-kv-table td:last-child { word-break: break-all; overflow-wrap: anywhere; }

/* ── 阶段卡片 ── */
.tv2-stage-card {
  margin-top: 8px; padding: 10px 12px; border-radius: 10px;
  border: 1px solid #E5E7EB; background: #F9FAFB;
  cursor: pointer; transition: border-color 0.15s, box-shadow 0.15s;
  min-width: 0;
  overflow: hidden;
}
.tv2-stage-card:hover { border-color: #3B82F6; }
.tv2-stage-card.active { border-color: #3B82F6; background: #EFF6FF; box-shadow: 0 0 0 3px rgba(59,130,246,0.12); }
.tv2-stage-card.failed { border-color: #EF4444; background: #FFF5F5; }
.tv2-stage-hd { display: flex; align-items: center; gap: 8px; font-size: 13px; font-weight: 600; }
.tv2-stage-dur { font-size: 11px; color: #9CA3AF; margin-top: 4px; }

/* ── 连接箭头行（纵向） ── */
.tv2-arrow-row {
  display: flex; align-items: center; justify-content: center;
  padding: 4px 0;
}
.tv2-arrow-wrap {
  display: flex; flex-direction: row; align-items: center; gap: 10px;
  padding: 6px 18px; border-radius: 20px;
  background: #F0F7FF; border: 1px solid #BFDBFE;
}
.tv2-arrow-wrap.failed { background: #FFF5F5; border-color: #FECACA; }
.tv2-arrow-wrap.failed .tv2-arrow-glyph { color: #EF4444; }
.tv2-arrow-label { font-size: 11px; font-weight: 600; color: #3B82F6; }
.tv2-arrow-glyph { font-size: 18px; color: #3B82F6; font-weight: 700; }
.tv2-arrow-err { font-size: 10px; color: #EF4444; }

/* ── 中继 Panel B 层级卡片 ── */
.tv2-layer-card {
  margin-bottom: 12px; padding: 12px 14px; border-radius: 10px;
  border: 1px solid #E5E7EB; background: #ffffff;
  cursor: pointer; transition: border-color 0.15s, box-shadow 0.15s;
  min-width: 0;
  overflow: hidden;
}
.tv2-layer-card:hover { border-color: #3B82F6; }
.tv2-layer-card.active { border-color: #3B82F6; background: #F0F7FF; box-shadow: 0 0 0 3px rgba(59,130,246,0.10); }
.tv2-layer-card.failed { border-color: #EF4444; background: #FFF5F5; }
.tv2-layer-ptc { border-color: #FDE68A; background: #FFFBEB; }
.tv2-layer-ptc:hover { border-color: #F59E0B; }
.tv2-layer-ptc.active { border-color: #F59E0B; background: #FEF3C7; box-shadow: 0 0 0 3px rgba(245,158,11,0.12); }

.tv2-layer-hd { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; flex-wrap: wrap; }
.tv2-layer-name { font-size: 13px; font-weight: 700; color: #111827; flex: 1; }
.tv2-layer-badge {
  padding: 2px 8px; border-radius: 6px; font-size: 11px; font-weight: 800;
  letter-spacing: 0.06em;
}
.tv2-layer-badge.bbc { background: #DBEAFE; color: #1D4ED8; }
.tv2-layer-badge.ptc { background: #FEF3C7; color: #92400E; }
.tv2-layer-badge.sdp { background: #D1FAE5; color: #065F46; }
.tv2-layer-desc { font-size: 12px; color: #6B7280; margin: 0 0 8px; line-height: 1.6; }
.tv2-layer-desc strong { color: #1D4ED8; }
.tv2-layer-ft { display: flex; justify-content: space-between; align-items: center; }
.tv2-pool-tag {
  font-size: 11px; color: #059669; background: #D1FAE5;
  padding: 2px 8px; border-radius: 6px; font-weight: 600;
}
.tv2-empty-hint { font-size: 12px; color: #98A2B3; line-height: 1.6; }

/* ── PTC 委员会节点 ── */
.tv2-committee { display: grid; grid-template-columns: 1fr 1fr; gap: 7px; margin: 10px 0; }
.tv2-cn {
  padding: 8px 10px; border-radius: 8px; font-size: 11px;
  border: 1px solid #E5E7EB; background: #F9FAFB;
}
.tv2-cn.signed { border-color: #86EFAC; background: #F0FDF4; }
.tv2-cn.abstain { border-color: #E5E7EB; background: #F9FAFB; opacity: 0.7; }
.tv2-cn-id { font-weight: 700; color: #111827; font-size: 12px; }
.tv2-cn-wt { color: #6B7280; margin-top: 2px; }
.tv2-signed { color: #10B981; font-weight: 700; }
.tv2-abstain { color: #9CA3AF; }

/* ── 异常框 ── */
.tv2-exception-box {
  margin-top: 8px; padding: 12px; border-radius: 10px;
  border: 1px dashed #EF4444; background: #FFF5F5;
}
.tv2-exception-title { font-weight: 700; color: #EF4444; margin-bottom: 6px; }
.tv2-exception-box p { margin: 0; font-size: 12px; color: #374151; line-height: 1.6; }
.tv2-exception-box code { font-family: monospace; background: #FEE2E2; padding: 0 4px; border-radius: 3px; }

/* ── 目标链侧 ── */
.tv2-dimmed { opacity: 0.45; }
.tv2-call-chain { display: flex; flex-direction: column; align-items: flex-start; gap: 0; }
.tv2-call-item {
  padding: 6px 12px; border-radius: 6px;
  background: #EFF6FF; border: 1px solid #BFDBFE;
  font-size: 12px; font-weight: 600; color: #1D4ED8;
  max-width: 100%;
}
.tv2-call-arrow { color: #3B82F6; font-size: 14px; padding: 2px 14px; }

/* ── 元数据详情表 ── */
.tv2-detail-hd { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 14px; }
.tv2-close-btn {
  padding: 4px 12px; border-radius: 6px; border: 1px solid #E5E7EB;
  background: #F9FAFB; font-size: 12px; color: #6B7280; cursor: pointer;
}
.tv2-close-btn:hover { border-color: #EF4444; color: #EF4444; }

.tv2-meta-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.tv2-meta-table thead th {
  background: #F3F4F6; padding: 8px 12px; text-align: left;
  font-size: 11px; font-weight: 700; color: #6B7280; text-transform: uppercase; letter-spacing: 0.06em;
  border-bottom: 2px solid #E5E7EB;
}
.tv2-tr-even td { background: #ffffff; }
.tv2-tr-odd td { background: #F9FAFB; }
.tv2-meta-table td { padding: 8px 12px; border-bottom: 1px solid #F3F4F6; }
.tv2-mt-key { color: #374151; font-weight: 600; white-space: nowrap; width: 200px; }
.tv2-mt-layer {
  display: inline-block; margin-right: 8px; padding: 1px 6px; border-radius: 4px;
  font-size: 10px; font-weight: 700; color: #3B82F6; background: #DBEAFE; letter-spacing: 0.04em;
}
.tv2-mt-val { color: #111827; word-break: break-all; }

/* ── 底部进度条 ── */
.tv2-stepper { display: flex; align-items: center; }
.tv2-step { display: flex; flex-direction: column; align-items: center; gap: 4px; min-width: 80px; }
.tv2-step-dot {
  width: 14px; height: 14px; border-radius: 50%; border: 2px solid #E5E7EB; background: #fff;
}
.step-done .tv2-step-dot  { background: #10B981; border-color: #10B981; }
.step-active .tv2-step-dot { background: #3B82F6; border-color: #3B82F6; box-shadow: 0 0 0 4px rgba(59,130,246,0.18); }
.step-failed .tv2-step-dot { background: #EF4444; border-color: #EF4444; }
.step-pending .tv2-step-dot { background: #fff; border-color: #D1D5DB; }
.tv2-step-name { font-size: 11px; font-weight: 600; color: #374151; text-align: center; }
.tv2-step-dur  { font-size: 10px; color: #9CA3AF; }
.step-done .tv2-step-name  { color: #10B981; }
.step-active .tv2-step-name { color: #3B82F6; }
.step-failed .tv2-step-name { color: #EF4444; }
.tv2-step-line { flex: 1; height: 2px; background: #E5E7EB; margin: 0 2px; align-self: flex-start; margin-top: 6px; }
.tv2-step-line.done { background: #10B981; }

/* ── 通用 ── */
.mono-sm { font-family: "JetBrains Mono", "Fira Mono", monospace; font-size: 11px; }
</style>
