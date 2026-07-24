<template>
  <div class="app-shell" :class="{ 'app-shell-expanded': sidebarExpanded }">
    <aside
      class="app-sidebar"
      :class="{ expanded: sidebarExpanded }"
      @mouseenter="handleSidebarEnter"
      @mouseleave="handleSidebarLeave"
    >
      <div class="sidebar-toggle-row">
        <button class="sidebar-toggle-btn" :class="{ active: sidebarExpanded }" @click="toggleSidebar" :title="sidebarExpanded ? '收起导航' : '展开导航'">
          <span class="sidebar-toggle-icon"></span>
        </button>
      </div>

      <div class="brand-panel" :class="{ collapsed: !sidebarExpanded }">
        <div class="brand-icon">
          <span>MR</span>
        </div>
        <div v-if="sidebarExpanded">
          <div class="brand-eyebrow">多链互联中继系统可视化</div>
          <div class="brand-title">可视化平台</div>
          <div class="brand-subtitle">链路可视化控制台</div>
        </div>
      </div>

      <nav class="nav-menu">
        <RouterLink
          v-for="item in navItems"
          :key="item.to"
          class="nav-item"
          :class="{ collapsed: !sidebarExpanded }"
          :to="item.to"
          :title="item.label"
        >
          <span class="nav-icon">{{ item.icon }}</span>
          <span v-if="sidebarExpanded" class="nav-content">
            <span class="nav-row">
              <span class="nav-text">{{ item.label }}</span>
              <span class="nav-code">{{ item.code }}</span>
            </span>
            <span class="nav-desc">{{ item.desc }}</span>
          </span>
        </RouterLink>
      </nav>
    </aside>

    <main class="app-main">
      <header class="page-banner">
        <div>
          <h1>多链互联中继系统可视化</h1>
          <p class="banner-grant">国家重点研发计划&nbsp;&nbsp;编号：2023XXXXXXXXXX</p>
        </div>
      </header>
      <RouterView />
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'

const sidebarPinned = ref(false)
const sidebarHovered = ref(false)
const sidebarCollapsedByClick = ref(false)
const sidebarExpanded = computed(() => sidebarPinned.value || (sidebarHovered.value && !sidebarCollapsedByClick.value))

function handleSidebarEnter() {
  if (!sidebarCollapsedByClick.value) sidebarHovered.value = true
}

function handleSidebarLeave() {
  sidebarHovered.value = false
  sidebarCollapsedByClick.value = false
}

function toggleSidebar() {
  if (sidebarExpanded.value) {
    sidebarPinned.value = false
    sidebarHovered.value = false
    sidebarCollapsedByClick.value = true
    return
  }

  sidebarPinned.value = true
  sidebarCollapsedByClick.value = false
}

const navItems = [
  { to: '/overview', label: '全局概览', icon: '◎', code: '01', desc: '接入能力与多链拓扑' },
  { to: '/trace', label: '消息追踪', icon: '⇄', code: '02', desc: '跨链消息生命周期' },
  { to: '/analytics', label: '统计热力图', icon: '▦', code: '03', desc: '路径流量与趋势分析' },
]
</script>
