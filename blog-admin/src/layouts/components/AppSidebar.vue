<template>
  <aside class="app-sidebar" :class="{ collapsed: appStore.sidebarCollapsed }">
    <div class="logo">
      <span v-show="!appStore.sidebarCollapsed" class="logo-text">小李日记 · 后台</span>
    </div>

    <el-scrollbar class="menu-scroll">
      <el-menu
        :default-active="activePath"
        :collapse="appStore.sidebarCollapsed"
        :collapse-transition="false"
        background-color="#1e293b"
        text-color="#cbd5e1"
        active-text-color="#ffffff"
        router
        unique-opened
      >
        <template v-for="item in menuItems" :key="item.path || item.name">
          <el-sub-menu v-if="item.children" :index="item.path">
            <template #title>
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.title }}</span>
            </template>
            <el-menu-item
              v-for="child in item.children"
              :key="child.path"
              :index="`${item.path}/${child.path}`"
            >
              <el-icon><Document /></el-icon>
              <template #title>{{ child.title }}</template>
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <template #title>{{ item.title }}</template>
          </el-menu-item>
        </template>
      </el-menu>
    </el-scrollbar>

    <div class="collapse-btn" @click="appStore.toggleSidebar()">
      <el-icon>
        <component :is="appStore.sidebarCollapsed ? 'Expand' : 'Fold'" />
      </el-icon>
      <span v-show="!appStore.sidebarCollapsed">收起菜单</span>
    </div>
  </aside>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { menuRoutes } from '@/router'
import { useAppStore } from '@/stores/app'

const route = useRoute()
const appStore = useAppStore()

const menuItems = computed(() =>
  menuRoutes
    .filter((r) => !r.hidden)
    .map((r) => {
      if (r.children) {
        return {
          path: r.path,
          title: r.title,
          icon: r.icon,
          children: r.children.filter((c) => !c.hidden)
        }
      }
      return { path: r.path, title: r.title, icon: r.icon }
    })
)

const activePath = computed(() => route.path)
</script>

<style lang="scss" scoped>
@use '@/styles/variables.scss' as *;

.app-sidebar {
  width: $sidebar-width;
  background: $sidebar-bg;
  color: $sidebar-text;
  display: flex;
  flex-direction: column;
  transition: width 0.25s cubic-bezier(0.22, 1, 0.36, 1);
  height: 100vh;
  position: relative;
  z-index: 30;
  &.collapsed {
    width: $sidebar-width-collapsed;
  }
  :deep(.el-menu) {
    border-right: none;
  }
  :deep(.el-menu-item),
  :deep(.el-sub-menu__title) {
    color: $sidebar-text !important;
    transition:
      background-color 0.28s cubic-bezier(0.22, 1, 0.36, 1),
      color 0.28s cubic-bezier(0.22, 1, 0.36, 1),
      padding-left 0.25s cubic-bezier(0.22, 1, 0.36, 1) !important;
    &:hover {
      background-color: $sidebar-hover-bg !important;
    }
  }
  :deep(.el-menu-item.is-active) {
    background: linear-gradient(
      90deg,
      rgba(64, 158, 255, 0.18) 0%,
      rgba(64, 158, 255, 0.06) 100%
    ) !important;
    color: $sidebar-text-active !important;
    font-weight: 500;
    box-shadow: inset 0 0 0 1px rgba(64, 158, 255, 0.08);
    &::before {
      content: '';
      position: absolute;
      left: 0;
      top: 8px;
      bottom: 8px;
      width: 3px;
      border-radius: 0 3px 3px 0;
      background: linear-gradient(180deg, $primary-color, #36cfc9);
      box-shadow: 0 0 10px rgba(64, 158, 255, 0.6);
      animation: adminIndicatorIn 0.4s cubic-bezier(0.34, 1.4, 0.64, 1) both;
    }
    // 内侧伪元素作为发光边缘
    &::after {
      content: '';
      position: absolute;
      left: 0;
      right: 0;
      top: 0;
      bottom: 0;
      pointer-events: none;
      border-radius: 0;
      background: linear-gradient(
        90deg,
        rgba(64, 158, 255, 0.15),
        transparent 30%
      );
      opacity: 0.6;
    }
  }
  :deep(.el-sub-menu .el-menu-item) {
    background-color: rgba(0, 0, 0, 0.18) !important;
    min-width: 0;
  }
  :deep(.el-menu--collapse) {
    width: $sidebar-width-collapsed;
  }
}

@keyframes adminIndicatorIn {
  0% {
    transform: scaleY(0);
    opacity: 0;
  }
  100% {
    transform: scaleY(1);
    opacity: 1;
  }
}

.logo {
    height: $sidebar-logo-height;
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 0 16px;
    color: #fff;
    font-weight: 600;
    font-size: 16px;
    border-bottom: 1px solid rgba(255, 255, 255, 0.06);
    white-space: nowrap;
    overflow: hidden;
  .logo-text {
    transition: opacity 0.2s;
  }
}

.menu-scroll {
  flex: 1;
  :deep(.el-scrollbar__wrap) {
    overflow-x: hidden;
  }
}

.collapse-btn {
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: $sidebar-text;
  cursor: pointer;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  font-size: 13px;
  user-select: none;
  transition: background 0.15s;
  &:hover {
    background: $sidebar-hover-bg;
    color: #fff;
  }
}
</style>
