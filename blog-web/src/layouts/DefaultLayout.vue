<template>
  <div class="app-layout">
    <AppHeader />
    <main class="app-main">
      <router-view v-slot="{ Component, route }">
        <transition name="page" mode="out-in">
          <div :key="route.fullPath" class="page-wrap">
            <!-- 仅缓存 Home 页（从发帖页返回时复用列表数据，触发 onActivated 刷新分类计数），
                 其他页面（文章详情等）每次切换重新挂载，避免旧内容残留 -->
            <keep-alive include="Home">
              <component :is="Component" />
            </keep-alive>
          </div>
        </transition>
      </router-view>
    </main>
    <AppFooter />
    <el-backtop :right="32" :bottom="96" />
    <!-- 全局浮动音乐播放器 -->
    <MusicPlayer />
    <!-- 全局 AI 对话浮窗 -->
    <AgentChat />
  </div>
</template>

<script setup>
import AppHeader from './components/AppHeader.vue'
import AppFooter from './components/AppFooter.vue'
import MusicPlayer from '@/components/MusicPlayer.vue'
import AgentChat from '@/components/AgentChat.vue'
</script>

<style lang="scss" scoped>
.app-layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: var(--color-bg);
}

.app-main {
  flex: 1;
  width: 100%;
  position: relative;
  // 不使用 overflow:hidden，否则 translateY 进入动画时内容会被顶部裁剪
  overflow-x: hidden;
}

.page-wrap {
  width: 100%;
  will-change: opacity, transform;
  transform: translateZ(0); // 提升为独立合成层，动画更顺滑
}

// 页面切换动画（内容区）
// 去掉昂贵的 filter: blur（长页面上极易卡顿），改为更自然的「淡入 + 轻微上移」
.page-enter-active {
  transition:
    opacity 0.4s var(--ease-out),
    transform 0.4s var(--ease-out);
}
.page-leave-active {
  transition:
    opacity 0.22s var(--ease),
    transform 0.22s var(--ease);
}
.page-enter-from {
  opacity: 0;
  transform: translateY(14px);
}
.page-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
