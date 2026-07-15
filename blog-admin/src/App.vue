<template>
  <router-view />
</template>

<script setup>
import { onMounted } from 'vue'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

// 登录态（含从前台带 adminToken 进入）统一由 router 守卫处理。
// 此处仅作兜底：已有 token 但本地无用户信息时补全，避免刷新后空白。
onMounted(() => {
  if (userStore.token && !userStore.userInfo) {
    userStore.refreshProfile().catch(() => null)
  }
})
</script>

<style lang="scss">
html,
body,
#app {
  height: 100%;
  margin: 0;
  padding: 0;
}
</style>
