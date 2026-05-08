<template>
  <el-popover
    v-if="expandable"
    :trigger="trigger"
    :placement="placement"
    :width="popoverWidth"
    :show-after="showAfter"
    :hide-after="hideAfter"
  >
    <template #reference>
      <button class="expandable-value" :class="{ mono }" type="button">
        {{ shortText }}
      </button>
    </template>
    <div class="expandable-panel">
      <div class="expandable-label">完整内容</div>
      <div class="expandable-content" :class="{ mono }">{{ normalizedText }}</div>
    </div>
  </el-popover>
  <span v-else class="expandable-plain" :class="{ mono }">{{ normalizedText }}</span>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { normalizeHexDisplay } from '@/utils/display'

const props = withDefaults(defineProps<{
  value?: string | number | null
  placeholder?: string
  mono?: boolean
  maxLength?: number
  popoverWidth?: number
  trigger?: 'click' | 'hover' | 'focus' | 'contextmenu'
  placement?: string
  showAfter?: number
  hideAfter?: number
  alwaysPopover?: boolean
}>(), {
  placeholder: '未记录',
  mono: false,
  maxLength: 26,
  popoverWidth: 460,
  trigger: 'click',
  placement: 'top-start',
  showAfter: 80,
  hideAfter: 80,
  alwaysPopover: false,
})

const normalizedText = computed(() => {
  const raw = props.value
  if (raw === null || raw === undefined) return props.placeholder
  const text = normalizeHexDisplay(raw, props.placeholder)
  if (!text || text === '-' || text === '-1') return props.placeholder
  return text
})

const expandable = computed(() =>
  (props.alwaysPopover && normalizedText.value !== props.placeholder) || normalizedText.value.length > props.maxLength,
)
const shortText = computed(() =>
  normalizedText.value.length > props.maxLength
    ? `${normalizedText.value.slice(0, props.maxLength)}…`
    : normalizedText.value,
)
</script>

<style scoped>
.expandable-value {
  padding: 0;
  border: none;
  background: transparent;
  color: inherit;
  font: inherit;
  text-align: left;
  cursor: pointer;
  word-break: break-all;
}

.expandable-value:hover {
  color: #2563EB;
}

.expandable-plain {
  word-break: break-all;
  overflow-wrap: anywhere;
}

.expandable-panel {
  display: grid;
  gap: 8px;
}

.expandable-label {
  font-size: 11px;
  font-weight: 700;
  color: #2563EB;
  letter-spacing: 0.06em;
}

.expandable-content {
  max-height: 220px;
  overflow: auto;
  line-height: 1.6;
  color: #111827;
  word-break: break-all;
  overflow-wrap: anywhere;
}

.mono {
  font-family: "JetBrains Mono", "Fira Mono", monospace;
  font-size: 11px;
}
</style>
