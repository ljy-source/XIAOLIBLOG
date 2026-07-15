<template>
  <header class="app-header" :class="{ scrolled }">
    <!-- 顶部细装饰线 -->
    <div class="header-top-line">
      <span class="line-l"></span>
      <span class="line-c">小 李 日 记 · XIAO LI'S DIARY</span>
      <span class="line-r"></span>
    </div>

    <div class="container header-inner">
      <div class="header-left">
        <router-link to="/" class="logo">
          <span class="logo-text-wrap">
            <span class="logo-text">小李日记</span>
            <span class="logo-sub">一处安静的写作角落</span>
          </span>
        </router-link>
      </div>

      <nav class="nav" ref="navRef">
        <!-- 单个激活指示器（深色 pill，无 bounce，平滑跟随 active 切换） -->
        <span
          class="nav-indicator"
          :style="indicatorStyle"
          v-show="indicatorStyle.width"
        ></span>
        <router-link
          v-for="item in navItems"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: isActive(item) }"
          @mouseenter="onNavEnter($event, item)"
          @mouseleave="onNavLeave"
          @click="onNavClick($event)"
        >
          <span class="nav-name">{{ item.name }}</span>
          <span class="nav-en">{{ item.en }}</span>
          <!-- hover 时从中点展开的下划线 -->
          <span class="nav-underline"></span>
          <!-- 激活项顶部的高光带 -->
          <span class="nav-top-shine" aria-hidden="true"></span>
        </router-link>
      </nav>

      <div class="header-right">
        <div class="search-wrap" :class="{ focus: searchFocus }">
          <el-icon class="search-icon"><Search /></el-icon>
          <input
            v-model="searchKeyword"
            class="search-input"
            placeholder="搜些什么…"
            @keyup.enter="handleSearch"
            @focus="searchFocus = true"
            @blur="searchFocus = false"
            clearable
          />
          <span class="search-underline"></span>
        </div>

        <!-- 深色模式切换 -->
        <button
          class="theme-toggle"
          :title="themeStore.theme === 'dark' ? '切换为日间模式' : '切换为夜间模式'"
          @click="themeStore.toggle()"
        >
          <el-icon v-if="themeStore.theme === 'dark'"><Sunny /></el-icon>
          <el-icon v-else><Moon /></el-icon>
        </button>

        <!-- 通知中心 -->
        <button
          v-if="userStore.isLoggedIn"
          class="notify-btn"
          :title="unreadCount > 0 ? `你有 ${unreadCount} 条未读消息` : '通知中心'"
          @click="goNotifications"
        >
          <el-icon><Bell /></el-icon>
          <span v-if="unreadCount > 0" class="notify-badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</span>
        </button>

        <template v-if="userStore.isLoggedIn">
          <el-dropdown trigger="click" @command="handleCommand">
            <div class="user-trigger">
              <span class="avatar-ring">
                <el-avatar
                  :size="36"
                  :src="userStore.avatar || defaultAvatar"
                  :alt="userStore.nickname"
                />
                <span class="ring-pulse"></span>
              </span>
              <span class="user-info">
                <span class="user-name">{{ userStore.nickname }}</span>
                <span class="user-role">{{ userStore.isAdmin ? '管理员' : '普通用户' }}</span>
              </span>
              <el-icon class="user-arrow"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu class="user-menu">
                <el-dropdown-item command="post">
                  <el-icon><Plus /></el-icon> 发布帖子
                </el-dropdown-item>
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon> 个人中心
                </el-dropdown-item>
                <el-dropdown-item command="password">
                  <el-icon><Lock /></el-icon> 修改密码
                </el-dropdown-item>
                <el-dropdown-item v-if="userStore.isAdmin" divided>
                  <a :href="adminUrl" target="_blank" rel="noopener noreferrer" class="admin-entry">
                    <el-icon><Setting /></el-icon> 后台管理
                  </a>
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <template v-else>
          <el-button type="primary" class="login-btn" @click="goLogin">
            <span>登录</span>
          </el-button>
        </template>

        <!-- 移动端菜单按钮 -->
        <button class="menu-toggle" @click="mobileOpen = true" aria-label="菜单">
          <span class="bar"></span>
          <span class="bar"></span>
          <span class="bar"></span>
        </button>
      </div>
    </div>

    <!-- 移动端菜单抽屉 -->
    <transition name="drawer">
      <div v-if="mobileOpen" class="mobile-drawer" @click.self="mobileOpen = false">
        <div class="drawer-panel">
          <div class="drawer-head">
            <div class="drawer-logo">
              <span>小李日记</span>
            </div>
            <button class="drawer-close" @click="mobileOpen = false">
              <el-icon><Close /></el-icon>
            </button>
          </div>
          <nav class="drawer-nav">
            <router-link
              v-for="item in navItems"
              :key="item.path"
              :to="item.path"
              class="drawer-item"
              :class="{ active: isActive(item) }"
              @click="mobileOpen = false"
            >
              <span class="di-mark">·</span>
              <span class="di-name">{{ item.name }}</span>
              <span class="di-en">{{ item.en }}</span>
              <el-icon class="di-arrow"><ArrowRight /></el-icon>
            </router-link>
          </nav>
          <div class="drawer-foot">
            <template v-if="!userStore.isLoggedIn">
              <el-button type="primary" round class="drawer-login" @click="goLogin">立即登录</el-button>
            </template>
            <template v-else>
              <div class="drawer-user">
                <el-avatar :size="42" :src="userStore.avatar || defaultAvatar" />
                <div>
                  <div class="du-name">{{ userStore.nickname }}</div>
                  <div class="du-role">{{ userStore.isAdmin ? '管理员' : '普通用户' }}</div>
                </div>
              </div>
            </template>
          </div>
        </div>
      </div>
    </transition>
  </header>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick, watch, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useThemeStore } from '@/stores/theme'
import { ElMessageBox, ElMessage } from 'element-plus'
import { Search, ArrowDown, User, Lock, Setting, SwitchButton, Close, ArrowRight, Plus, Moon, Sunny, Bell } from '@element-plus/icons-vue'
import { utf8ToBase64 } from '@/utils/format'
import { getUnreadCount } from '@/api/notification'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const themeStore = useThemeStore()

// 后台管理：用真正的 <a target="_blank"> 打开, 避免 window.open 被浏览器弹窗拦截(静默失败)
// 不再把 token 拼到 URL（防止泄露到历史/Referer/日志）；登录态由后端 HttpOnly Cookie
// (Domain=localhost) 在 web(5174) 与 admin(5175) 间共享，后台自动带 cookie 访问。
// 后台地址从环境变量读取（部署到非 localhost 或改端口时通过 VITE_ADMIN_URL 覆盖），
// 保留 localhost:5175 作为本地开发兜底。登录态由后端 HttpOnly Cookie 在 web/admin 间共享。
const adminUrl = computed(() => import.meta.env.VITE_ADMIN_URL || 'http://localhost:5175')

const scrolled = ref(false)
const searchKeyword = ref('')
const searchFocus = ref(false)
const mobileOpen = ref(false)
const navRef = ref(null)
const indicatorStyle = ref({ left: '0px', width: '0px', opacity: '0' })
let resizeObserver = null

// 通知未读数量轮询
const unreadCount = ref(0)
let unreadTimer = null

async function fetchUnread() {
  if (!userStore.isLoggedIn) {
    unreadCount.value = 0
    return
  }
  try {
    const data = await getUnreadCount()
    unreadCount.value = data ?? 0
  } catch (e) {
    // 忽略轮询异常
  }
}

function goNotifications() {
  mobileOpen.value = false
  router.push('/notifications')
}

function startUnreadPoll() {
  fetchUnread()
  if (unreadTimer) return
  unreadTimer = setInterval(fetchUnread, 30000)
}

function stopUnreadPoll() {
  if (unreadTimer) {
    clearInterval(unreadTimer)
    unreadTimer = null
  }
}

watch(
  () => userStore.isLoggedIn,
  (val) => {
    if (val) startUnreadPoll()
    else stopUnreadPoll()
  }
)

const defaultAvatar =
  'data:image/svg+xml;base64,' +
  utf8ToBase64(
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40"><rect width="40" height="40" rx="20" fill="#e8c39e"/><text x="20" y="26" text-anchor="middle" font-family="serif" font-size="16" font-weight="600" fill="#1a1a2e">小</text></svg>`
  )

// match: 该导航项激活时所对应的路由 name（基于 name 精确匹配，避免 startsWith 误判）
const navItems = [
  { name: '首页', en: 'HOME', path: '/', match: ['Home', 'ArticleDetail'] },
  { name: '分类', en: 'CATEGORIES', path: '/category/all', match: ['CategoryArticles'] },
  { name: '标签', en: 'TAGS', path: '/tag/all', match: ['TagArticles'] },
  { name: '归档', en: 'ARCHIVE', path: '/archive', match: ['Archive'] },
  { name: '关于', en: 'ABOUT', path: '/about', match: ['About'] }
]

function isActive(item) {
  return item.match.includes(route.name)
}

function moveIndicatorToActive() {
  if (!navRef.value) return
  const activeEl = navRef.value.querySelector('.nav-item.active')
  if (!activeEl) {
    // 无激活项：保留上次位置只淡出，下次激活时从原位平滑滑入，避免从左侧突兀滑入
    indicatorStyle.value = { ...indicatorStyle.value, opacity: '0' }
    return
  }
  const rect = activeEl.getBoundingClientRect()
  const parentRect = navRef.value.getBoundingClientRect()
  if (rect.width === 0 || parentRect.width === 0) return
  indicatorStyle.value = {
    left: rect.left - parentRect.left + 'px',
    width: rect.width + 'px',
    opacity: '1'
  }
}

function onNavEnter(e, item) {
  // hover 效果已完全交给 CSS opacity
}

function onNavLeave() {
  // hover 效果已完全交给 CSS opacity
}

function onNavClick(e) {
  // 不再添加波纹效果
}

function updateIndicator() {
  // 等 DOM 全部更新 + 字体加载完成再定位
  nextTick(() => {
    requestAnimationFrame(() => moveIndicatorToActive())
  })
}

function handleSearch() {
  const kw = (searchKeyword.value || '').trim()
  if (!kw) {
    ElMessage.warning('请输入搜索关键词')
    return
  }
  router.push({ path: '/search', query: { keyword: kw } })
}

function goLogin() {
  mobileOpen.value = false
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

function handleCommand(cmd) {
  if (cmd === 'post') {
    router.push('/post/create')
  } else if (cmd === 'profile') {
    router.push('/profile')
  } else if (cmd === 'password') {
    router.push('/profile/password')
  } else if (cmd === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      type: 'warning',
      confirmButtonText: '退出',
      cancelButtonText: '取消'
    })
      .then(async () => {
        await userStore.logout()
        ElMessage.success('已退出登录')
        router.push('/')
      })
      .catch(() => {})
  }
}

function onScroll() {
  scrolled.value = window.scrollY > 12
}

watch(
  () => route.path,
  () => {
    // 路由切换：DOM 树里 nav-item.active 已经被 router-link 同步更新，
    // 但因为 v-for 没重新创建节点，class 切换可能在下一个 tick
    updateIndicator()
    mobileOpen.value = false
    // 切换路由后刷新未读数量（例如从通知页返回时清零徽标）
    fetchUnread()
  }
)

onMounted(() => {
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('resize', updateIndicator)
  onScroll()
  // 首次定位：等字体加载完后立即定位（不再多次 setTimeout）
  if (document.fonts && document.fonts.ready) {
    document.fonts.ready.then(() => updateIndicator())
  }
  // 兜底：字体 API 不支持时延迟定位一次
  setTimeout(updateIndicator, 200)
  // 监听 nav 容器尺寸变化
  if (typeof ResizeObserver !== 'undefined' && navRef.value) {
    resizeObserver = new ResizeObserver(() => updateIndicator())
    resizeObserver.observe(navRef.value)
  }
  // 已登录则启动未读通知轮询
  if (userStore.isLoggedIn) startUnreadPoll()
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('resize', updateIndicator)
  if (resizeObserver) resizeObserver.disconnect()
  stopUnreadPoll()
})
</script>

<style lang="scss" scoped>
.app-header {
  position: sticky;
  top: 0;
  z-index: var(--z-header);
  background: rgba(250, 247, 241, 0.78);
  backdrop-filter: blur(18px) saturate(160%);
  -webkit-backdrop-filter: blur(18px) saturate(160%);
  border-bottom: 1px solid transparent;
  isolation: isolate;

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: var(--paper-noise);
    background-size: 240px;
    opacity: 0.35;
    pointer-events: none;
    mix-blend-mode: multiply;
    z-index: -1;
  }

  &.scrolled {
    background: rgba(250, 247, 241, 0.96);
    border-bottom-color: var(--color-border);
    box-shadow: 0 4px 24px rgba(26, 26, 46, 0.06);

    .header-top-line {
      height: 0;
      opacity: 0;
      overflow: hidden;
    }
  }
}

// 顶部细装饰带
.header-top-line {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  height: 24px;
  font-family: var(--font-serif);
  font-size: 10px;
  letter-spacing: 6px;
  color: var(--color-text-muted);
  border-bottom: 1px dashed var(--color-border-light);

  .line-l,
  .line-r {
    flex: 1;
    height: 1px;
    max-width: 220px;
    background: linear-gradient(90deg, transparent, var(--color-border), transparent);
  }
  .line-c {
    text-transform: uppercase;
  }
}

.header-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: var(--header-height);
  gap: 20px;
  // 防止子元素溢出
  min-width: 0;
}

.header-left {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

// Logo - 去掉图标，仅留文字
.logo {
  display: inline-flex;
  align-items: center;
  color: var(--color-ink);

  &:hover {
    opacity: 0.85;
    color: var(--color-ink);
  }

  .logo-text-wrap {
    display: flex;
    flex-direction: column;
    line-height: 1.1;
  }
  .logo-text {
    font-family: var(--font-serif);
    font-size: 20px;
    font-weight: 700;
    letter-spacing: 3px;
  }
  .logo-sub {
    font-family: var(--font-sans);
    font-size: 10px;
    letter-spacing: 3px;
    color: var(--color-text-muted);
    margin-top: 2px;
  }
}

// Navigation
.nav {
  position: relative;
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1 1 auto;
  justify-content: center;
  padding: 6px;
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid var(--color-border-light);
  border-radius: 30px;
  max-width: 520px;
  margin: 0 auto;
  min-width: 0;
}

// 激活指示器 - 简洁滑动动画
.nav-indicator {
  position: absolute;
  top: 6px;
  bottom: 6px;
  background: linear-gradient(135deg, var(--color-ink) 0%, #2d2d44 100%);
  border-radius: 24px;
  transition:
    left 0.25s ease-out,
    width 0.25s ease-out,
    opacity 0.15s ease;
  z-index: 0;
  box-shadow: 0 2px 8px rgba(26, 26, 46, 0.15);
  pointer-events: none;
}

.nav-item {
  position: relative;
  z-index: 1;
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  padding: 8px 14px;
  color: var(--color-text-secondary);
  border-radius: 22px;
  text-align: center;
  min-width: 72px;
  text-decoration: none;
  white-space: nowrap;
  overflow: hidden;

  .nav-name {
    font-size: 14.5px;
    font-weight: 600;
    letter-spacing: 1px;
    line-height: 1.2;
    position: relative;
    z-index: 2;
  }
  .nav-en {
    font-family: var(--font-sans);
    font-size: 9px;
    letter-spacing: 1.5px;
    opacity: 0.55;
    margin-top: 2px;
    font-weight: 500;
    position: relative;
    z-index: 2;
  }

  // hover 下划线 - 简洁fade动画
  .nav-underline {
    position: absolute;
    left: 14px;
    bottom: 4px;
    width: calc(100% - 28px);
    height: 2px;
    background: var(--color-primary);
    border-radius: 1px;
    opacity: 0;
    transition: opacity 0.2s ease;
    z-index: 2;
  }

  // 激活项顶部装饰线
  .nav-top-shine {
    position: absolute;
    top: 1px;
    left: 20%;
    right: 20%;
    height: 1px;
    background: rgba(255, 255, 255, 0.6);
    opacity: 0;
    transition: opacity 0.2s ease;
    z-index: 2;
    pointer-events: none;
  }

  // hover 效果 - 简洁高亮
  &:hover:not(.active) {
    color: var(--color-primary);
    .nav-underline {
      opacity: 1;
    }
    .nav-en {
      opacity: 0.75;
    }
  }

  &.active {
    color: #fff;
    mix-blend-mode: difference;
    text-shadow: 0 1px 1px rgba(0, 0, 0, 0.15);
    .nav-en {
      opacity: 0.75;
    }
    .nav-top-shine {
      opacity: 1;
    }
    &:hover {
      color: #fff;
    }
  }
}

// Header Right - 固定不收缩
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

// 自定义搜索框
.search-wrap {
  position: relative;
  display: flex;
  align-items: center;
  width: 200px;
  height: 38px;
  padding: 0 14px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid var(--color-border);
  border-radius: 22px;
  flex-shrink: 0;

  .search-icon {
    color: var(--color-text-muted);
    font-size: 16px;
    flex-shrink: 0;
  }

  .search-input {
    flex: 1;
    height: 100%;
    border: none;
    background: transparent;
    font-size: 13.5px;
    color: var(--color-text);
    padding: 0 8px;
    min-width: 0;

    &::placeholder {
      color: var(--color-text-muted);
      font-family: var(--font-serif);
      letter-spacing: 1px;
    }
  }

  .search-kbd {
    font-family: var(--font-mono);
    font-size: 10px;
    color: var(--color-text-muted);
    background: var(--color-bg-alt);
    padding: 2px 6px;
    border-radius: 4px;
    border: 1px solid var(--color-border-light);
    flex-shrink: 0;
  }

  .search-underline {
    position: absolute;
    left: 14px;
    right: 14px;
    bottom: -1px;
    height: 2px;
    background: var(--color-primary);
    border-radius: 2px;
    opacity: 0;
    transition: opacity 0.2s ease;
  }

  &.focus {
    background: #fff;
    border-color: var(--color-primary);
    box-shadow: 0 0 0 3px rgba(196, 69, 54, 0.08);
    .search-icon {
      color: var(--color-primary);
    }
    .search-underline {
      opacity: 1;
    }
  }
}

// 用户触发器
.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 3px 10px 3px 3px;
  border-radius: 30px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid var(--color-border-light);
  flex-shrink: 0;

  &:hover {
    background: #fff;
    border-color: var(--color-primary);
  }

  .avatar-ring {
    position: relative;
    display: inline-flex;
    flex-shrink: 0;

    .ring-pulse {
      position: absolute;
      inset: -2px;
      border-radius: 50%;
      border: 2px solid var(--color-accent);
      opacity: 0;
    }
  }

  .user-info {
    display: flex;
    flex-direction: column;
    line-height: 1.1;
    min-width: 0;
  }
  .user-name {
    font-family: var(--font-serif);
    font-size: 14px;
    font-weight: 600;
    color: var(--color-ink);
    max-width: 72px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .user-role {
    font-size: 10px;
    letter-spacing: 1px;
    color: var(--color-primary);
    margin-top: 2px;
  }
  .user-arrow {
    color: var(--color-text-muted);
    font-size: 12px;
    flex-shrink: 0;
  }
  &:hover .user-arrow {
    color: var(--color-primary);
  }
}

// 深色模式切换按钮
.theme-toggle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.6);
  border: 1px solid var(--color-border);
  color: var(--color-ink);
  transition: all 0.25s var(--ease-out);

  .el-icon {
    font-size: 18px;
  }
  &:hover {
    background: #fff;
    border-color: var(--color-primary);
    color: var(--color-primary);
    transform: rotate(12deg);
  }
}

// 通知铃铛
.notify-btn {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.6);
  border: 1px solid var(--color-border);
  color: var(--color-ink);
  transition: all 0.25s var(--ease-out);

  .el-icon {
    font-size: 18px;
  }
  &:hover {
    background: #fff;
    border-color: var(--color-primary);
    color: var(--color-primary);
    transform: rotate(-8deg);
  }

  .notify-badge {
    position: absolute;
    top: -3px;
    right: -3px;
    min-width: 16px;
    height: 16px;
    padding: 0 4px;
    border-radius: 8px;
    background: var(--color-primary);
    color: #fff;
    font-size: 10px;
    line-height: 16px;
    text-align: center;
    box-shadow: 0 0 0 2px var(--color-bg, #fdfaf3);
    font-family: var(--font-sans);
  }
}

.login-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  border-radius: 22px;
  padding: 9px 22px;
  font-weight: 600;
  letter-spacing: 2px;
  flex-shrink: 0;
  position: relative;
  overflow: hidden;

  span {
    position: relative;
    z-index: 1;
    display: inline-block;
  }

  &:hover {
    box-shadow: 0 2px 8px rgba(196, 69, 54, 0.25);
  }
}

// 移动端菜单按钮
.menu-toggle {
  display: none;
  width: 38px;
  height: 38px;
  background: rgba(255, 255, 255, 0.6);
  border: 1px solid var(--color-border);
  border-radius: 10px;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 4px;
  flex-shrink: 0;

  .bar {
    display: block;
    width: 18px;
    height: 2px;
    background: var(--color-ink);
    border-radius: 1px;
  }

  &:hover {
    background: #fff;
    border-color: var(--color-primary);
  }
}

// 移动端抽屉
.mobile-drawer {
  position: fixed;
  inset: 0;
  z-index: var(--z-drawer);
  background: rgba(26, 26, 46, 0.5);
  backdrop-filter: blur(4px);
  display: flex;
  justify-content: flex-end;
}

.drawer-panel {
  width: 300px;
  max-width: 85vw;
  height: 100%;
  background: linear-gradient(180deg, #fdfaf3 0%, #f7f3ea 100%);
  box-shadow: -16px 0 40px rgba(26, 26, 46, 0.15);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  position: relative;

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: var(--paper-noise);
    background-size: 200px;
    opacity: 0.4;
    mix-blend-mode: multiply;
    pointer-events: none;
  }
}

.drawer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 22px;
  border-bottom: 1px solid var(--color-border-light);
  position: relative;
  z-index: 1;

  .drawer-logo {
    display: flex;
    align-items: center;
    font-family: var(--font-serif);
    font-size: 18px;
    font-weight: 700;
    color: var(--color-ink);
    letter-spacing: 3px;
  }

  .drawer-close {
    width: 32px;
    height: 32px;
    background: rgba(0, 0, 0, 0.04);
    border-radius: 8px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    color: var(--color-text-secondary);

    &:hover {
      background: var(--color-primary);
      color: #fff;
    }
  }
}

.drawer-nav {
  flex: 1;
  padding: 16px 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  overflow-y: auto;
  position: relative;
  z-index: 1;
}

.drawer-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 10px;
  color: var(--color-text);
  font-size: 15px;
  position: relative;

  .di-mark {
    color: var(--color-primary);
    font-size: 18px;
    line-height: 1;
  }
  .di-name {
    flex: 1;
    font-family: var(--font-serif);
    font-weight: 600;
    letter-spacing: 1px;
  }
  .di-en {
    font-size: 10px;
    letter-spacing: 2px;
    color: var(--color-text-muted);
  }
  .di-arrow {
    color: var(--color-text-muted);
  }

  &:hover {
    background: var(--color-bg-alt);
    color: var(--color-primary);
    .di-arrow {
      color: var(--color-primary);
    }
  }

  &.active {
    background: linear-gradient(90deg, rgba(196, 69, 54, 0.1) 0%, transparent 100%);
    color: var(--color-primary);
    .di-mark {
      font-size: 22px;
    }
  }
}

.drawer-foot {
  padding: 20px 22px;
  border-top: 1px solid var(--color-border-light);
  position: relative;
  z-index: 1;

  .drawer-login {
    width: 100%;
    height: 42px;
    font-size: 15px;
    letter-spacing: 4px;
  }

  .drawer-user {
    display: flex;
    align-items: center;
    gap: 12px;
    .du-name {
      font-family: var(--font-serif);
      font-size: 15px;
      font-weight: 600;
      color: var(--color-ink);
    }
    .du-role {
      font-size: 11px;
      color: var(--color-primary);
      margin-top: 2px;
    }
  }
}

@media (max-width: 1100px) {
  .user-trigger .user-info {
    display: none;
  }
  .search-wrap {
    width: 180px;
  }
  .nav {
    max-width: 460px;
  }
  .nav-item {
    min-width: 64px;
    padding: 8px 12px;
  }
}

@media (max-width: 960px) {
  .nav {
    display: none;
  }
  .header-inner {
    gap: 12px;
  }
  .search-wrap {
    width: 160px;
  }
  .menu-toggle {
    display: inline-flex;
  }
  .header-top-line .line-l,
  .header-top-line .line-r {
    max-width: 100px;
  }
}

@media (max-width: 640px) {
  .search-wrap {
    width: 130px;
    padding: 0 10px;
    .search-kbd {
      display: none;
    }
  }
  .logo-sub {
    display: none;
  }
  .header-top-line {
    font-size: 9px;
    letter-spacing: 4px;
  }
}

/* 后台管理：以真实链接打开新标签, 避免被弹窗拦截器静默拦截 */
.admin-entry {
  display: flex;
  align-items: center;
  gap: 6px;
  color: inherit;
  text-decoration: none;
  width: 100%;
  box-sizing: border-box;
}
</style>

<style>
/* 全局样式：覆盖下拉菜单 */
.el-dropdown-menu.user-menu {
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-md);
  box-shadow: 0 12px 32px rgba(26, 26, 46, 0.1);
  padding: 6px;
  background: rgba(253, 250, 243, 0.98);
  backdrop-filter: blur(8px);
  min-width: 160px;
}
.el-dropdown-menu.user-menu .el-dropdown-menu__item {
  border-radius: 6px;
  font-size: 13.5px;
  padding: 10px 14px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.el-dropdown-menu.user-menu .el-dropdown-menu__item:hover {
  background: rgba(196, 69, 54, 0.08);
  color: var(--color-primary);
}
.el-dropdown-menu.user-menu .el-dropdown-menu__item.divided {
  border-top: 1px dashed var(--color-border-light);
  margin-top: 4px;
  padding-top: 10px;
}
.el-dropdown-menu.user-menu .el-dropdown-menu__item .el-icon {
  font-size: 15px;
  color: var(--color-text-secondary);
}
.el-dropdown-menu.user-menu .el-dropdown-menu__item:hover .el-icon {
  color: var(--color-primary);
}
</style>
