<template>
  <div class="app-shell" :class="{ 'app-shell-expanded': sidebarExpanded }">
    <aside
      class="app-sidebar"
      :class="{ expanded: sidebarExpanded }"
      @mouseenter="sidebarHovered = true"
      @mouseleave="sidebarHovered = false"
    >
      <div class="sidebar-toggle-row">
        <button class="sidebar-toggle-btn" @click="sidebarPinned = !sidebarPinned" :title="sidebarPinned ? '取消固定展开' : '固定展开导航'">
          {{ sidebarPinned ? '⇤' : '⇥' }}
        </button>
      </div>

      <div class="brand-panel" :class="{ collapsed: !sidebarExpanded }">
        <div class="brand-icon">MR</div>
        <div v-if="sidebarExpanded">
          <div class="brand-eyebrow">多链互联中继系统浏览器</div>
          <div class="brand-title">控制台</div>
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
          <span v-if="sidebarExpanded" class="nav-text">{{ item.label }}</span>
        </RouterLink>
      </nav>
    </aside>

    <main class="app-main">
      <header class="page-banner">
        <div>
          <h1>多链互联中继系统</h1>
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
const sidebarExpanded = computed(() => sidebarPinned.value || sidebarHovered.value)

const navItems = [
  { to: '/overview', label: '全局概览', icon: '览' },
  { to: '/trace', label: '消息追踪', icon: '追' },
  { to: '/analytics', label: '统计热力图', icon: '析' },
]
</script>
