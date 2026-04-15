<template>
  <div class="page-stack">
    <div class="panel-card trace-search">
      <div class="panel-header">
        <div>
          <div class="panel-eyebrow">消息定位</div>
          <h3>单条跨链交易生命周期追踪</h3>
        </div>
      </div>
      <div class="trace-search-bar">
        <el-input v-model="searchValue" placeholder="请输入 UCP ID（统一跨链消息标识）" @keyup.enter="submitSearch" />
        <el-button type="primary" @click="submitSearch">查询</el-button>
      </div>
    </div>

    <LifecycleTracePanel :trace="trace" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getTrace } from '@/api/trace'
import LifecycleTracePanel from '@/components/LifecycleTracePanel.vue'
import { isMockMode } from '@/config/dataMode'
import { REFRESH_INTERVAL_MS } from '@/config/refresh'
import { mockTrace } from '@/mock/relayer'
import type { MessageTrace } from '@/types/api'

const route = useRoute()
const router = useRouter()

const trace = ref<MessageTrace | undefined>(isMockMode ? mockTrace : undefined)
const searchValue = ref<string>((route.params.messageId as string) || (isMockMode ? (mockTrace.ucpId || mockTrace.messageId) : ''))
const currentTraceId = computed(() => ((route.params.messageId as string) || '').trim())
const loading = ref(false)
let timer: ReturnType<typeof setInterval> | null = null

async function loadTrace(id: string) {
  if (loading.value) return
  if (!id || isMockMode) {
    trace.value = isMockMode ? mockTrace : undefined
    return
  }
  loading.value = true
  try {
    const res = await getTrace(id)
    if (res.data && res.data.messageKey) {
      trace.value = res.data
      return
    }
  } catch (error) {
    console.warn('Trace API unavailable.', error)
  } finally {
    loading.value = false
  }
  trace.value = undefined
}

function submitSearch() {
  const value = searchValue.value.trim()
  if (!value) return
  router.push(`/trace/${value}`)
}

watch(
  () => route.params.messageId,
  (value) => {
    const id = (value as string) || (isMockMode ? (mockTrace.ucpId || mockTrace.messageId) : '')
    searchValue.value = id
    void loadTrace(id)
  },
  { immediate: true },
)

onMounted(() => {
  if (isMockMode) return
  timer = setInterval(() => {
    if (!currentTraceId.value) return
    void loadTrace(currentTraceId.value)
  }, REFRESH_INTERVAL_MS.trace)
})

onUnmounted(() => {
  if (timer !== null) clearInterval(timer)
})
</script>
