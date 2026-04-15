<template>
  <div class="kpi-card" :class="tone ? `kpi-card--${tone}` : undefined">
    <div class="kpi-label">{{ title }}</div>
    <div class="kpi-value" :class="{ updated: updated }">
      {{ value }}
      <span v-if="suffix" class="kpi-suffix">{{ suffix }}</span>
    </div>
    <div class="kpi-foot">
      <StatusPill v-if="status" :status="status" />
      <span v-if="hint" class="kpi-hint">{{ hint }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import StatusPill from './StatusPill.vue'

defineProps<{
  title: string
  value: string | number
  suffix?: string
  status?: string
  hint?: string
  updated?: boolean
  tone?: 'chain' | 'domain' | 'message' | 'success' | 'warning' | 'danger' | 'performance'
}>()
</script>
