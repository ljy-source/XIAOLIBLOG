<template>
  <router-view v-slot="{ Component }">
    <transition name="app-page" mode="out-in">
      <component :is="Component" />
    </transition>
  </router-view>
</template>

<script setup>
</script>

<style lang="scss">
html,
body,
#app {
  margin: 0;
  padding: 0;
}

#app {
  min-height: 100vh;
}

// 顶层路由切换动画（登录页 ↔ 主站布局）
// 注意：这里不再用 :key="route.fullPath"，否则每次站内跳转都会重挂载 DefaultLayout
// （顶栏/页脚/音乐播放器被重建），并叠加一次多余动画。去掉 key 后，
// 该过渡仅在「登录页 ↔ 主站」这种顶层组件真正切换时才触发。
.app-page-enter-active {
  transition: opacity 0.4s var(--ease-out), transform 0.4s var(--ease-out);
}
.app-page-leave-active {
  transition: opacity 0.2s var(--ease), transform 0.2s var(--ease);
}
.app-page-enter-from {
  opacity: 0;
  transform: translateY(16px);
}
.app-page-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}

// 尊重系统「减少动态效果」偏好，关闭切换动画避免不适
@media (prefers-reduced-motion: reduce) {
  .app-page-enter-active,
  .app-page-leave-active,
  .page-enter-active,
  .page-leave-active {
    transition: none !important;
  }
}
</style>
