<template>
  <span class="status-pill" :class="statusClass">{{ label }}</span>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { translateStatus } from '@/utils/display'

const props = defineProps<{ status?: string | null }>()

const statusClass = computed(() => {
  const status = props.status || 'UNKNOWN'
  return `status-${status.toLowerCase().replace(/_/g, '-')}`
})

const label = computed(() => translateStatus(props.status))
</script>
