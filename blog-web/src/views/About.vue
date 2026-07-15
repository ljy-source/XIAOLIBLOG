<template>
  <div class="about-page">
    <!-- Hero -->
    <section class="about-hero">
      <div class="hero-decor hero-decor-1"></div>
      <div class="hero-decor hero-decor-2"></div>
      <div class="container hero-inner">
        <div class="hero-tag">
          <span class="dot"></span>
          ABOUT
        </div>
        <div class="hero-avatar">
          <img :src="nailongUrl" alt="avatar" />
          <span class="avatar-ring"></span>
        </div>
        <h1 class="hero-name">{{ siteName }}</h1>
        <p class="hero-tagline">{{ siteTag }}</p>
        <p class="hero-desc">{{ siteDesc }}</p>
      </div>
    </section>

    <div class="container main-wrap">
      <!-- 关于这里 -->
      <section class="about-section fade-in-up">
        <header class="section-head">
          <span class="section-mark">·</span>
          <h2 class="section-h">
            <span>关于这里</span>
            <span class="en">ABOUT</span>
          </h2>
          <span class="section-line"></span>
        </header>
        <div class="prose paper-block">
          <p>{{ aboutBody }}</p>
          <p>如果你也喜欢阅读、写作或者折腾，欢迎常来坐坐 ☕️</p>
        </div>
      </section>

      <!-- 站点数据 -->
      <section class="about-section fade-in-up">
        <header class="section-head">
          <span class="section-mark">·</span>
          <h2 class="section-h">
            <span>站点数据</span>
            <span class="en">STATS</span>
          </h2>
          <span class="section-line"></span>
        </header>
        <div class="stats-grid">
          <div class="stat-card">
            <div class="stat-icon icon-1">
              <el-icon><Notebook /></el-icon>
            </div>
            <div class="stat-num">{{ overview.articleCount || 0 }}</div>
            <div class="stat-label">文章数</div>
          </div>
          <div class="stat-card">
            <div class="stat-icon icon-2">
              <el-icon><Files /></el-icon>
            </div>
            <div class="stat-num">{{ overview.categoryCount || 0 }}</div>
            <div class="stat-label">分类数</div>
          </div>
          <div class="stat-card">
            <div class="stat-icon icon-3">
              <el-icon><PriceTag /></el-icon>
            </div>
            <div class="stat-num">{{ overview.tagCount || 0 }}</div>
            <div class="stat-label">标签数</div>
          </div>
          <div class="stat-card">
            <div class="stat-icon icon-4">
              <el-icon><View /></el-icon>
            </div>
            <div class="stat-num">{{ formatNumber(overview.totalViews) || 0 }}</div>
            <div class="stat-label">总访问</div>
          </div>
          <div class="stat-card">
            <div class="stat-icon icon-5">
              <el-icon><Star /></el-icon>
            </div>
            <div class="stat-num">{{ formatNumber(overview.totalLikes) || 0 }}</div>
            <div class="stat-label">总点赞</div>
          </div>
        </div>
      </section>

      <!-- 友情链接 -->
      <section v-if="friendLinks.length" class="about-section fade-in-up">
        <header class="section-head">
          <span class="section-mark">·</span>
          <h2 class="section-h">
            <span>友情链接</span>
            <span class="en">FRIENDS</span>
          </h2>
          <span class="section-line"></span>
        </header>
        <div class="friend-grid">
          <a
            v-for="link in friendLinks"
            :key="link.id"
            :href="link.url"
            target="_blank"
            rel="noopener"
            class="friend-card"
          >
            <div class="friend-logo">
              <img v-if="link.logo" :src="link.logo" :alt="link.name" loading="lazy" />
              <span v-else>{{ link.name.charAt(0) }}</span>
            </div>
            <div class="friend-body">
              <div class="friend-name">{{ link.name }}</div>
              <div class="friend-desc">{{ link.description || '—' }}</div>
            </div>
            <el-icon class="friend-arrow"><ArrowRight /></el-icon>
          </a>
        </div>
      </section>

      <!-- 联系 -->
      <section class="about-section contact-section fade-in-up">
        <header class="section-head">
          <span class="section-mark">·</span>
          <h2 class="section-h">
            <span>联系</span>
            <span class="en">CONTACT</span>
          </h2>
          <span class="section-line"></span>
        </header>
        <ul class="contact-list paper-block">
          <li v-if="email">
            <span class="contact-icon">
              <el-icon><Message /></el-icon>
            </span>
            <div class="contact-body">
              <span class="contact-label">邮箱</span>
              <a :href="`mailto:${email}`">{{ email }}</a>
            </div>
          </li>
          <li v-if="github">
            <span class="contact-icon">
              <el-icon><Link /></el-icon>
            </span>
            <div class="contact-body">
              <span class="contact-label">GitHub</span>
              <a :href="github" target="_blank" rel="noopener">{{ github }}</a>
            </div>
          </li>
          <li v-if="wechat">
            <span class="contact-icon">
              <el-icon><ChatDotRound /></el-icon>
            </span>
            <div class="contact-body">
              <span class="contact-label">微信</span>
              <span>{{ wechat }}</span>
            </div>
          </li>
        </ul>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useSiteStore } from '@/stores/site'
import { getOverview } from '@/api/article'
import { formatNumber } from '@/utils/format'
import {
  Message,
  Link,
  ChatDotRound,
  Notebook,
  Files,
  PriceTag,
  View,
  Star,
  ArrowRight
} from '@element-plus/icons-vue'

const siteStore = useSiteStore()
const overview = ref({})

// 奶龙奔跑 GIF（本地静态资源）
const nailongUrl = '/long.gif'

const siteConfig = computed(() => siteStore.siteConfig)
const siteName = computed(() => siteStore.getConfig('siteName', '小李日记'))
const siteTag = computed(() => siteStore.getConfig('siteTag', '记录 · 思考 · 生活'))
const siteDesc = computed(() => siteStore.getConfig('siteDesc', '在喧嚣的网络里，留一处安静的角落。'))
const aboutBody = computed(() =>
  siteStore.getConfig(
    'aboutBody',
    '这是一座小小的文字花园，我把日常所学、所见、所想都种在这里。种下的不一定是真理，但求真诚。'
  )
)
const email = computed(() => siteStore.getConfig('email', ''))
const github = computed(() => siteStore.getConfig('github', ''))
const wechat = computed(() => siteStore.getConfig('wechat', ''))
const friendLinks = computed(() => siteStore.friendLinks)

onMounted(async () => {
  try {
    overview.value = (await getOverview()) || {}
  } catch (e) {
    overview.value = {}
  }
  if (!siteStore.loaded) siteStore.fetchAll()
})
</script>

<style lang="scss" scoped>
.about-page {
  padding-bottom: 24px;
}

// ============================================
// Hero
// ============================================
.about-hero {
  background: linear-gradient(135deg, #1a1a2e 0%, #2d2d44 50%, #4a3a4a 100%);
  color: #fff;
  padding: 88px 0 96px;
  position: relative;
  overflow: hidden;
  margin-bottom: 56px;

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: var(--paper-noise);
    background-size: 240px;
    opacity: 0.4;
    mix-blend-mode: overlay;
    pointer-events: none;
  }
}

.hero-decor {
  position: absolute;
  pointer-events: none;
}
.hero-decor-1 {
  top: -120px;
  right: -100px;
  width: 400px;
  height: 400px;
  background: radial-gradient(circle, rgba(232, 195, 158, 0.18) 0%, transparent 65%);
  border-radius: 50%;
  filter: blur(2px);
}
.hero-decor-2 {
  bottom: -60px;
  left: 6%;
  width: 240px;
  height: 240px;
  background: radial-gradient(circle, rgba(196, 69, 54, 0.16) 0%, transparent 70%);
  border-radius: 50%;
  filter: blur(4px);
}

.hero-inner {
  position: relative;
  z-index: 1;
  text-align: center;
  max-width: 720px;
  margin: 0 auto;
}

.hero-tag {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-sans);
  font-size: 11px;
  letter-spacing: 6px;
  color: var(--color-accent);
  margin-bottom: 22px;
  font-weight: 500;

  .dot {
    display: inline-block;
    width: 5px;
    height: 5px;
    background: var(--color-accent);
    border-radius: 50%;
    box-shadow: 0 0 10px var(--color-accent);
  }
}

.hero-avatar {
  position: relative;
  width: 110px;
  height: 110px;
  margin: 0 auto 22px;
  border-radius: 50%;
  overflow: hidden;
  background: var(--color-bg-alt);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.3);

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.avatar-fallback {
  font-family: var(--font-serif);
  font-size: 48px;
  font-weight: 700;
  color: var(--color-primary);
}

.avatar-ring {
  position: absolute;
  inset: -6px;
  border: 2px solid var(--color-accent);
  border-radius: 50%;
  opacity: 0.4;
  pointer-events: none;
  animation: ringPulse 3s ease-in-out infinite;
}

@keyframes ringPulse {
  0%, 100% { transform: scale(1); opacity: 0.4; }
  50% { transform: scale(1.06); opacity: 0.6; }
}

.hero-name {
  font-family: var(--font-serif);
  font-size: 44px;
  font-weight: 700;
  letter-spacing: 6px;
  margin-bottom: 10px;
  background: linear-gradient(135deg, #fff 0%, #e8c39e 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.hero-tagline {
  font-size: 13px;
  color: var(--color-accent);
  letter-spacing: 5px;
  margin-bottom: 18px;
  text-transform: uppercase;
}

.hero-desc {
  font-size: 14.5px;
  color: rgba(255, 255, 255, 0.78);
  line-height: 1.9;
  letter-spacing: 0.5px;
  max-width: 540px;
  margin: 0 auto;
}

// ============================================
// Main
// ============================================
.main-wrap {
  padding: 0 24px;
  max-width: 920px;
  margin: 0 auto;
}

.about-section {
  margin-bottom: 56px;
}

.section-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 24px;
  position: relative;

  .section-mark {
    color: var(--color-primary);
    font-size: 22px;
    line-height: 1;
  }
}

.section-h {
  display: flex;
  align-items: baseline;
  gap: 12px;
  font-family: var(--font-serif);
  font-size: 24px;
  font-weight: 600;
  color: var(--color-ink);
  letter-spacing: 1px;

  .en {
    font-family: var(--font-sans);
    font-size: 11px;
    color: var(--color-text-muted);
    letter-spacing: 5px;
    text-transform: uppercase;
    font-weight: 500;
  }
}

.section-line {
  flex: 1;
  height: 1px;
  background: linear-gradient(90deg, var(--color-border), transparent);
}

.paper-block {
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  padding: 28px 32px;
  position: relative;
  overflow: hidden;
  box-shadow: var(--shadow-sm);

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: var(--paper-noise);
    background-size: 180px;
    opacity: 0.3;
    pointer-events: none;
    mix-blend-mode: multiply;
  }
}

.prose {
  font-family: var(--font-serif);
  font-size: 15.5px;
  line-height: 2;
  color: var(--color-text);
  position: relative;
  z-index: 1;

  p {
    margin-bottom: 12px;
    text-indent: 2em;
    &:last-child {
      margin-bottom: 0;
    }
  }
}

// ============================================
// Stats
// ============================================
.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 14px;
}

.stat-card {
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  padding: 22px 18px;
  text-align: center;
  transition: all 0.3s var(--ease-out);
  position: relative;
  overflow: hidden;
  box-shadow: var(--shadow-sm);

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: var(--paper-noise);
    background-size: 180px;
    opacity: 0.3;
    pointer-events: none;
    mix-blend-mode: multiply;
  }

  &:hover {
    transform: translateY(-3px);
    box-shadow: var(--shadow-md);
    .stat-num {
      color: var(--color-primary-dark);
    }
    .stat-icon {
      transform: scale(1.08) rotate(-4deg);
    }
  }
}

.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  margin-bottom: 12px;
  transition: transform 0.4s var(--ease-out);
  position: relative;
  z-index: 1;

  &.icon-1 { background: rgba(196, 69, 54, 0.12); color: #c44536; }
  &.icon-2 { background: rgba(122, 144, 112, 0.16); color: #5e7356; }
  &.icon-3 { background: rgba(200, 155, 60, 0.16); color: #9c7820; }
  &.icon-4 { background: rgba(74, 108, 140, 0.14); color: #3d5b80; }
  &.icon-5 { background: rgba(168, 83, 62, 0.14); color: #8a3a2a; }
}

.stat-num {
  font-family: var(--font-serif);
  font-size: 28px;
  font-weight: 600;
  color: var(--color-primary);
  line-height: 1.2;
  position: relative;
  z-index: 1;
  transition: color 0.2s var(--ease);
}

.stat-label {
  font-size: 12px;
  color: var(--color-text-muted);
  margin-top: 6px;
  letter-spacing: 2px;
  position: relative;
  z-index: 1;
}

// ============================================
// Friend
// ============================================
.friend-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 14px;
}

.friend-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  transition: all 0.3s var(--ease-out);
  position: relative;
  overflow: hidden;
  box-shadow: var(--shadow-sm);

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: var(--paper-noise);
    background-size: 180px;
    opacity: 0.3;
    pointer-events: none;
    mix-blend-mode: multiply;
  }

  &:hover {
    transform: translateY(-2px);
    box-shadow: var(--shadow-md);
    border-color: var(--color-accent);
    .friend-name {
      color: var(--color-primary);
    }
    .friend-arrow {
      transform: translateX(0);
      color: var(--color-primary);
    }
  }
}

.friend-logo {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  background: var(--color-bg-alt);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  font-family: var(--font-serif);
  font-size: 20px;
  font-weight: 600;
  color: var(--color-primary);
  flex-shrink: 0;
  position: relative;
  z-index: 1;
  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.friend-body {
  flex: 1;
  min-width: 0;
  position: relative;
  z-index: 1;

  .friend-name {
    font-size: 14.5px;
    font-weight: 600;
    color: var(--color-ink);
    margin-bottom: 2px;
    transition: color 0.2s var(--ease);
  }
  .friend-desc {
    font-size: 12px;
    color: var(--color-text-muted);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.friend-arrow {
  color: var(--color-text-muted);
  font-size: 16px;
  transform: translateX(-4px);
  opacity: 0.6;
  transition: all 0.25s var(--ease-out);
  position: relative;
  z-index: 1;
}

// ============================================
// Contact
// ============================================
.contact-list {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 24px 28px;
  position: relative;
  z-index: 1;

  li {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 8px 0;
    border-bottom: 1px dashed var(--color-border-light);
    &:last-child {
      border-bottom: none;
    }
  }
}

.contact-icon {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: var(--color-bg-alt);
  color: var(--color-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
}

.contact-body {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
  min-width: 0;
}

.contact-label {
  font-size: 11px;
  color: var(--color-text-muted);
  letter-spacing: 2px;
}

.contact-body a, .contact-body span {
  font-size: 14px;
  color: var(--color-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: var(--font-serif);
  letter-spacing: 0.5px;
}

.contact-body a:hover {
  color: var(--color-primary);
}

@media (max-width: 960px) {
  .about-hero {
    padding: 60px 0 72px;
  }
  .hero-name {
    font-size: 32px;
  }
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .paper-block {
    padding: 22px 20px;
  }
}

@media (max-width: 720px) {
  .hero-name {
    font-size: 26px;
    letter-spacing: 3px;
  }
  .section-h {
    font-size: 20px;
  }
  .prose p {
    text-indent: 1.5em;
  }
  .hero-tag {
    letter-spacing: 4px;
  }
}
</style>
