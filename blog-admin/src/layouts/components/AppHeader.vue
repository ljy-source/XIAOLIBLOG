<template>
  <header class="app-header">
    <div class="header-left">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item v-for="b in breadcrumbs" :key="b.path">
          {{ b.title }}
        </el-breadcrumb-item>
      </el-breadcrumb>
    </div>
    <div class="header-right">
      <el-tooltip content="刷新当前页" placement="bottom">
        <el-icon class="action-icon" @click="refreshPage"><Refresh /></el-icon>
      </el-tooltip>
      <el-tooltip content="访问前台" placement="bottom">
        <el-icon class="action-icon" @click="openWeb"><Position /></el-icon>
      </el-tooltip>
        <div class="user-info">
          <el-avatar
            :size="32"
            :src="avatarSrc"
            :key="avatarSrc"
            @error="onAvatarError"
          >
            {{ userStore.nickname?.slice(0, 1) }}
          </el-avatar>
          <span class="user-name">{{ userStore.nickname }}</span>
        </div>
    </div>
  </header>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 生成 SVG 文字头像(昵称首字)，作为任意加载失败/无效 URL 的兜底，避免出现空白或小人占位
function buildAvatar(char) {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40"><rect width="40" height="40" rx="20" fill="#e8c39e"/><text x="20" y="26" text-anchor="middle" font-family="serif" font-size="16" font-weight="600" fill="#1a1a2e">${char}</text></svg>`
  return 'data:image/svg+xml;base64,' + btoa(unescape(encodeURIComponent(svg)))
}

const firstChar = computed(() => userStore.nickname?.slice(0, 1) || '游')
const avatarSrc = ref(userStore.avatar || buildAvatar(firstChar.value))
watch(
  [() => userStore.avatar, firstChar],
  () => {
    avatarSrc.value = userStore.avatar || buildAvatar(firstChar.value)
  },
  { immediate: true }
)
// 后端返回的头像 URL 失效(本地图片 404 / 外链被墙)时，回退到默认文字头像
function onAvatarError() {
  avatarSrc.value = buildAvatar(firstChar.value)
}

const breadcrumbs = computed(() => {
  const matched = route.matched.filter((m) => m.meta?.title)
  return matched.map((m) => ({ path: m.path, title: m.meta.title }))
})

function refreshPage() {
  router.replace({ path: '/redirect' + route.fullPath }).catch(() => {
    location.reload()
  })
}

function openWeb() {
  window.open('http://localhost:5174/', '_blank')
}
</script>

<style lang="scss" scoped>
@use '@/styles/variables.scss' as *;

.app-header {
  height: $header-height;
  background: $header-bg;
  border-bottom: 1px solid $header-border-color;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: center;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 18px;
}
.action-icon {
  font-size: 18px;
  color: $text-secondary;
  cursor: pointer;
  padding: 6px;
  border-radius: 4px;
  transition: all 0.15s;
  &:hover {
    color: $primary-color;
    background: rgba(64, 158, 255, 0.08);
  }
}
.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  .user-name {
    font-size: 14px;
    color: $text-regular;
    max-width: 100px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}
</style>
