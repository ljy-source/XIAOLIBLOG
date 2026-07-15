<template>
  <div class="home-page">
    <!-- Hero - 大幅留白 + 装饰元素 -->
    <section class="hero">
      <div class="hero-decor hero-decor-1"></div>
      <div class="hero-decor hero-decor-2"></div>
      <div class="hero-decor hero-decor-3"></div>

      <div class="container hero-inner">
        <div class="hero-text">
          <div class="hero-tag anim-in" style="--anim-delay: 80ms">
            <span class="dot"></span>
            {{ heroTag }}
          </div>
          <h1 class="hero-title anim-in" style="--anim-delay: 200ms">
            <span class="line">
              <span
                v-for="(ch, i) in t1Chars"
                :key="`t1-${i}`"
                class="ch"
                :class="{ shown: ch.shown }"
              >{{ ch.ch }}</span>
              <span v-if="typingLine === 1" class="cursor" :class="{ blink: true }"></span>
            </span>
            <span class="line accent">
              <em>
                <span
                  v-for="(ch, i) in t2Chars"
                  :key="`t2-${i}`"
                  class="ch"
                  :class="{ shown: ch.shown }"
                >{{ ch.ch }}</span>
              </em>
              <span v-if="typingLine === 2 || typingLine === 0" class="cursor" :class="{ blink: true }"></span>
            </span>
          </h1>
          <p class="hero-subtitle anim-in" style="--anim-delay: 360ms">{{ heroSubtitle }}</p>

          <div class="hero-search anim-in" style="--anim-delay: 480ms">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索感兴趣的内容…"
              size="large"
              @keyup.enter="handleSearch"
              clearable
            >
              <template #prefix>
                <el-icon class="search-icon"><Search /></el-icon>
              </template>
            </el-input>
            <div class="hot-keywords">
              <span class="kw-label">热门：</span>
              <a
                v-for="t in tags.slice(0, 4)"
                :key="t.id"
                class="kw-chip"
                @click="quickSearch(t.name)"
              >
                #{{ t.name }}
              </a>
            </div>
          </div>
        </div>

        <div class="hero-side anim-in" style="--anim-delay: 600ms">
          <div class="overview-card" v-if="loaded">
            <div class="overview-head">
              <span class="ov-mark">·</span>
              <span class="ov-head-text">站点概览</span>
            </div>
            <div class="overview-grid">
              <div class="overview-item">
                <div class="ov-num">{{ overview.articleCount || 0 }}</div>
                <div class="ov-label">文章</div>
              </div>
              <div class="overview-item">
                <div class="ov-num">{{ overview.categoryCount || 0 }}</div>
                <div class="ov-label">分类</div>
              </div>
              <div class="overview-item">
                <div class="ov-num">{{ overview.tagCount || 0 }}</div>
                <div class="ov-label">标签</div>
              </div>
              <div class="overview-item highlight">
                <div class="ov-num">{{ formatNumber(overview.totalViews) || 0 }}</div>
                <div class="ov-label">总访问</div>
              </div>
            </div>
            <div class="overview-foot">
              <span>记录所学 · 所想 · 所爱</span>
            </div>
          </div>
          <el-skeleton v-else :rows="3" animated class="overview-skeleton" />
        </div>
      </div>
    </section>

    <div class="container main-wrap">
      <!-- 分类导航 -->
      <section class="block fade-in-up" style="animation-delay: 100ms">
        <div class="section-title">
          <div>
            <span class="title-text">分类</span>
            <span class="title-en">CATEGORIES</span>
          </div>
          <router-link to="/category/all" class="more-link">
            全部 <el-icon><ArrowRight /></el-icon>
          </router-link>
        </div>
        <div class="category-grid" v-if="categories.length">
          <router-link
            v-for="(c, i) in categories"
            :key="c.id"
            :to="`/category/${c.id}`"
            class="category-tile stagger-1"
          >
            <div class="ct-icon" :style="iconStyle(c.id)">
              <el-icon><component :is="categoryIcons[i % categoryIcons.length]" /></el-icon>
            </div>
            <div class="ct-body">
              <div class="ct-name">{{ c.name }}</div>
              <div class="ct-desc">{{ c.description || '记录与思考' }}</div>
            </div>
            <div class="ct-count">
              <span class="ct-count-num">{{ c.articleCount || 0 }}</span>
              <span class="ct-count-label">篇</span>
            </div>
            <div class="ct-arrow">
              <el-icon><ArrowRight /></el-icon>
            </div>
          </router-link>
        </div>
        <el-empty v-else description="暂无分类" />
      </section>

      <div class="deco-divider">
        <span class="deco-mark">· · ·</span>
      </div>

      <!-- 热门文章 -->
      <section class="block fade-in-up" style="animation-delay: 220ms">
        <div class="section-title">
          <div>
            <span class="title-text">热门推荐</span>
            <span class="title-en">HOT</span>
          </div>
          <span class="title-tip">读者最爱的内容</span>
        </div>
        <el-skeleton v-if="loading.hot" :rows="3" animated />
        <div v-else class="hot-list">
          <ArticleCard
            v-for="a in hotArticles"
            :key="a.id"
            :article="a"
            layout="horizontal"
            class="fade-in-up"
          />
          <el-empty v-if="!hotArticles.length" description="暂无热门文章" />
        </div>
      </section>

      <div class="two-col">
        <section class="block fade-in-up" style="animation-delay: 340ms">
          <div class="section-title">
            <div>
              <span class="title-text">最新发布</span>
              <span class="title-en">LATEST</span>
            </div>
          </div>
          <el-skeleton v-if="loading.latest" :rows="4" animated />
          <div v-else class="card-grid">
            <ArticleCard
              v-for="a in latestArticles"
              :key="a.id"
              :article="a"
              class="fade-in-up"
            />
            <el-empty v-if="!latestArticles.length" description="暂无最新文章" />
          </div>
        </section>

        <aside class="side-col">
          <section class="block side-block fade-in-up">
            <div class="section-title">
              <div>
                <span class="title-text">精选</span>
                <span class="title-en">FEATURED</span>
              </div>
            </div>
            <el-skeleton v-if="loading.featured" :rows="3" animated />
            <div v-else class="featured-list">
              <ArticleCard
                v-for="a in featuredArticles"
                :key="a.id"
                :article="a"
                layout="mini"
                class="fade-in-up"
              />
              <el-empty v-if="!featuredArticles.length" description="暂无精选" :image-size="60" />
            </div>
          </section>

          <section class="block side-block fade-in-up">
            <div class="section-title">
              <div>
                <span class="title-text">标签云</span>
                <span class="title-en">TAGS</span>
              </div>
              <router-link to="/tag/all" class="more-link">
                全部 <el-icon><ArrowRight /></el-icon>
              </router-link>
            </div>
            <TagCloud :tags="tags" />
          </section>

          <section class="block side-block side-quote fade-in-up">
            <div class="quote-mark">"</div>
            <p class="quote-text">{{ quote.text }}</p>
            <div class="quote-from">— {{ quote.from }}</div>
          </section>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, onActivated, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useSiteStore } from '@/stores/site'

// 显式声明组件名，供 <keep-alive include="Home"> 匹配
defineOptions({ name: 'Home' })
import {
  getHotArticles,
  getLatestArticles,
  getFeaturedArticles,
  getOverview
} from '@/api/article'
import ArticleCard from '@/components/ArticleCard.vue'
import TagCloud from '@/components/TagCloud.vue'
import { formatNumber } from '@/utils/format'
import {
  Search,
  ArrowRight,
  Notebook,
  Reading,
  DataAnalysis,
  EditPen,
  Sunny
} from '@element-plus/icons-vue'

const router = useRouter()
const siteStore = useSiteStore()

const hotArticles = ref([])
const latestArticles = ref([])
const featuredArticles = ref([])
const overview = ref({})
const loading = ref({ hot: true, latest: true, featured: true })
const loaded = ref(false)
const searchKeyword = ref('')

const categories = computed(() => siteStore.categories)
const tags = computed(() => siteStore.tags)

const heroTag = computed(() => siteStore.getConfig('heroTag', '小李日记 · 写一点东西'))
const heroTitle1 = computed(() => siteStore.getConfig('heroTitle1', '慢慢写，'))
const heroTitle2 = computed(() => siteStore.getConfig('heroTitle2', '慢慢生活'))
const heroSubtitle = computed(() =>
  siteStore.getConfig('heroSubtitle', '在喧嚣的网络里，留一处安静的角落。记录所学、所想、所爱。')
)

// ============== 标题打字机效果 ==============
// 0=静止 1=正在打第一行 2=正在打第二行
const typingLine = ref(0)
const t1Chars = ref([]) // [{ ch, shown }, ...]
const t2Chars = ref([])

let typeTimer = null
let typeChain = Promise.resolve()
const PER_CHAR_MS = 140
const LINE_GAP_MS = 320
const PAUSE_MS = 3200

function splitToChars(str) {
  // 使用 Array.from 以正确处理中文字符
  return Array.from(str || '').map((ch) => ({ ch, shown: false }))
}

function resetChars() {
  t1Chars.value = splitToChars(heroTitle1.value)
  t2Chars.value = splitToChars(heroTitle2.value)
}

function delay(ms) {
  return new Promise((resolve) => {
    typeTimer = setTimeout(resolve, ms)
  })
}

async function runTypewriter() {
  // 清空再走一遍
  resetChars()
  typingLine.value = 0
  await delay(500)
  while (true) {
    // 准备新的一轮
    resetChars()
    await delay(220)

    // 第一行
    typingLine.value = 1
    for (let i = 0; i < t1Chars.value.length; i++) {
      t1Chars.value[i].shown = true
      await delay(PER_CHAR_MS)
    }
    typingLine.value = 0
    await delay(LINE_GAP_MS)

    // 第二行
    typingLine.value = 2
    for (let i = 0; i < t2Chars.value.length; i++) {
      t2Chars.value[i].shown = true
      await delay(PER_CHAR_MS)
    }
    typingLine.value = 0

    // 停一会儿再重置
    await delay(PAUSE_MS)
  }
}

function startTypewriter() {
  if (typeTimer) {
    clearTimeout(typeTimer)
    typeTimer = null
  }
  typeChain = runTypewriter()
}

// 当标题文本变化时,重新构建字符列表
watch([heroTitle1, heroTitle2], () => {
  resetChars()
  startTypewriter()
})

const categoryIcons = [Notebook, Reading, DataAnalysis, EditPen, Sunny]

const quotes = [
  { text: '我写下的每一个字，都是与时间对话的痕迹。', from: '小李日记' },
  { text: '阅读是一座随身携带的小型避难所。', from: '毛姆' },
  { text: '生活不止眼前的苟且，还有诗和远方的田野。', from: '高晓松' },
  { text: '时间是一只藏在黑暗中的温柔的手。', from: '三毛' }
]
const quote = computed(() => quotes[(Date.now() / 1000 / 60) % quotes.length | 0])

function handleSearch() {
  const kw = (searchKeyword.value || '').trim()
  if (!kw) return
  router.push({ path: '/search', query: { keyword: kw } })
}

function quickSearch(name) {
  router.push({ path: '/search', query: { keyword: name } })
}

function iconStyle(id) {
  const palette = [
    { bg: 'rgba(196, 69, 54, 0.12)', fg: '#c44536' },
    { bg: 'rgba(122, 144, 112, 0.16)', fg: '#5e7356' },
    { bg: 'rgba(200, 155, 60, 0.16)', fg: '#9c7820' },
    { bg: 'rgba(74, 108, 140, 0.14)', fg: '#3d5b80' },
    { bg: 'rgba(168, 83, 62, 0.14)', fg: '#8a3a2a' }
  ]
  const p = palette[(id || 0) % palette.length]
  return {
    background: p.bg,
    color: p.fg
  }
}

onMounted(async () => {
  // 启动打字机
  startTypewriter()

  try {
    overview.value = (await getOverview()) || {}
  } catch (e) {
    overview.value = {}
  } finally {
    loaded.value = true
  }

  Promise.allSettled([
    getHotArticles(6).then((d) => (hotArticles.value = d || [])).finally(() => (loading.value.hot = false)),
    getLatestArticles(6)
      .then((d) => (latestArticles.value = d || []))
      .finally(() => (loading.value.latest = false)),
    getFeaturedArticles(5)
      .then((d) => (featuredArticles.value = d || []))
      .finally(() => (loading.value.featured = false))
  ])

  // 进入首页始终重新拉取分类（含计数），避免发帖/删帖后计数未刷新
  siteStore.fetchCategories().catch(() => {})
})

onBeforeUnmount(() => {
  if (typeTimer) {
    clearTimeout(typeTimer)
    typeTimer = null
  }
})

onActivated(() => {
  // 从发帖页/编辑页返回时，分类计数可能已变化，重新拉取
  siteStore.fetchCategories().catch(() => {})
})
</script>

<style lang="scss" scoped>
.home-page {
  padding-bottom: 24px;
}

// 通用进场动画（搭配 style="--anim-delay: ..." 错开）
.anim-in {
  animation: heroIn 0.8s var(--ease-out) both;
  animation-delay: var(--anim-delay, 0ms);
}

@keyframes heroIn {
  from {
    opacity: 0;
    transform: translateY(28px);
    filter: blur(6px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
    filter: blur(0);
  }
}

// ============================================
// Hero - 编辑风大留白
// ============================================
.hero {
  background: linear-gradient(135deg, #1a1a2e 0%, #2d2d44 50%, #4a3a4a 100%);
  color: #fff;
  padding: 88px 0 100px;
  position: relative;
  overflow: hidden;
  margin-bottom: 64px;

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
  top: -180px;
  right: -120px;
  width: 500px;
  height: 500px;
  background: radial-gradient(circle, rgba(232, 195, 158, 0.22) 0%, transparent 65%);
  border-radius: 50%;
  filter: blur(2px);
}
.hero-decor-2 {
  bottom: -80px;
  left: 8%;
  width: 280px;
  height: 280px;
  background: radial-gradient(circle, rgba(196, 69, 54, 0.18) 0%, transparent 70%);
  border-radius: 50%;
  filter: blur(4px);
}
.hero-decor-3 {
  top: 30%;
  right: 20%;
  width: 6px;
  height: 6px;
  background: rgba(232, 195, 158, 0.5);
  border-radius: 50%;
  box-shadow:
    60px 80px 0 rgba(232, 195, 158, 0.3),
    -120px 40px 0 rgba(232, 195, 158, 0.4),
    180px -20px 0 rgba(232, 195, 158, 0.2);
}

.hero-inner {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 60px;
  align-items: center;
  position: relative;
  z-index: 1;
}

.hero-tag {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  font-family: var(--font-sans);
  font-size: 12px;
  letter-spacing: 4px;
  color: var(--color-accent);
  text-transform: uppercase;
  margin-bottom: 22px;
  font-weight: 500;

  .dot {
    display: inline-block;
    width: 6px;
    height: 6px;
    background: var(--color-accent);
    border-radius: 50%;
    box-shadow: 0 0 12px var(--color-accent);
    animation: pulse 2.4s ease-in-out infinite;
  }
}

@keyframes pulse {
  0%, 100% { transform: scale(1); opacity: 1; }
  50% { transform: scale(1.3); opacity: 0.7; }
}

.hero-title {
  font-family: var(--font-serif);
  font-size: 60px;
  font-weight: 700;
  line-height: 1.2;
  margin-bottom: 28px;
  letter-spacing: 4px;

  .line {
    display: block;
    min-height: 1.2em;
  }
  .accent {
    color: var(--color-accent);
    font-style: normal;
    position: relative;
    display: inline-flex;
    align-items: baseline;
    gap: 4px;
  }
  em {
    font-style: normal;
    background: linear-gradient(135deg, var(--color-accent) 0%, #f1d8b8 100%);
    -webkit-background-clip: text;
    background-clip: text;
    -webkit-text-fill-color: transparent;
  }
  .cursor {
    display: inline-block;
    width: 4px;
    height: 0.9em;
    background: var(--color-accent);
    margin-left: 6px;
    transform: translateY(-2px);
    border-radius: 1px;
  }
  .cursor.blink {
    animation: blink 1.1s steps(2) infinite;
  }
  // 字符:默认隐藏,打到了再淡入
  .ch {
    display: inline-block;
    opacity: 0;
    transform: translateY(0.18em) scale(0.92);
    filter: blur(4px);
    transition:
      opacity 0.32s var(--ease-out),
      transform 0.32s var(--ease-out),
      filter 0.32s var(--ease-out);
  }
  .ch.shown {
    opacity: 1;
    transform: translateY(0) scale(1);
    filter: blur(0);
  }
  // 第二行的渐变:必须下放到 ch 上(em 的 background-clip: text 只作用于 em 自身的文本,
  // 而 ch 是 inline-block 有自己的盒,不会继承 em 的文字背景)
  .accent .ch {
    background: linear-gradient(135deg, var(--color-accent) 0%, #f1d8b8 100%);
    -webkit-background-clip: text;
    background-clip: text;
    -webkit-text-fill-color: transparent;
  }
}
@keyframes blink {
  50% { opacity: 0; }
}

.hero-subtitle {
  font-size: 15px;
  line-height: 1.85;
  color: rgba(255, 255, 255, 0.72);
  margin-bottom: 36px;
  max-width: 480px;
  letter-spacing: 0.5px;
}

.hero-search {
  max-width: 500px;
  :deep(.el-input__wrapper) {
    background: rgba(255, 255, 255, 0.96);
    border-radius: 28px;
    padding: 4px 8px 4px 20px;
    box-shadow: 0 12px 40px rgba(0, 0, 0, 0.28);
    transition: all 0.3s var(--ease-out);
    &:hover {
      transform: translateY(-1px);
      box-shadow: 0 16px 48px rgba(0, 0, 0, 0.32);
    }
  }
  :deep(.el-input__inner) {
    height: 44px;
    font-size: 14px;
  }
  .search-icon {
    color: var(--color-text-muted);
  }
}

.hot-keywords {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 18px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.55);

  .kw-label {
    letter-spacing: 1px;
  }
  .kw-chip {
    padding: 4px 12px;
    background: rgba(255, 255, 255, 0.08);
    border: 1px solid rgba(255, 255, 255, 0.12);
    border-radius: 12px;
    color: rgba(255, 255, 255, 0.75);
    cursor: pointer;
    transition: all 0.2s var(--ease-out);
    font-size: 12px;
    &:hover {
      background: rgba(232, 195, 158, 0.18);
      border-color: var(--color-accent);
      color: var(--color-accent);
      transform: translateY(-1px);
    }
  }
}

.hero-side {
  display: flex;
  justify-content: center;
}

.overview-card {
  background: rgba(255, 255, 255, 0.04);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(232, 195, 158, 0.22);
  border-radius: var(--radius-lg);
  padding: 28px 32px;
  width: 100%;
  max-width: 340px;
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 1px;
    background: linear-gradient(90deg, transparent, var(--color-accent), transparent);
    opacity: 0.4;
  }
}

.overview-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 22px;
  padding-bottom: 14px;
  border-bottom: 1px solid rgba(232, 195, 158, 0.15);

  .ov-mark {
    color: var(--color-accent);
    font-size: 16px;
  }
  .ov-head-text {
    font-family: var(--font-serif);
    font-size: 14px;
    color: var(--color-accent);
    letter-spacing: 2px;
  }
}

.overview-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px 20px;
}

.overview-item {
  text-align: center;
  position: relative;
  padding: 8px 0;

  .ov-num {
    font-family: var(--font-serif);
    font-size: 36px;
    font-weight: 600;
    color: var(--color-accent);
    line-height: 1.1;
    letter-spacing: 1px;
  }
  .ov-label {
    font-size: 12px;
    color: rgba(255, 255, 255, 0.55);
    letter-spacing: 3px;
    margin-top: 6px;
  }

  &.highlight {
    .ov-num {
      color: #f1d8b8;
    }
  }
}

.overview-foot {
  text-align: center;
  margin-top: 22px;
  padding-top: 14px;
  border-top: 1px solid rgba(232, 195, 158, 0.15);
  font-family: var(--font-serif);
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
  letter-spacing: 3px;
}

.overview-skeleton {
  width: 100%;
  max-width: 340px;
  :deep(.el-skeleton__item) {
    background: rgba(255, 255, 255, 0.08);
  }
}

// ============================================
// 主体内容
// ============================================
.main-wrap {
  display: flex;
  flex-direction: column;
  gap: 56px;
}

.title-tip {
  font-size: 12px;
  color: var(--color-text-muted);
  letter-spacing: 2px;
  font-family: var(--font-serif);
}

// 分类网格
.category-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
}

.category-tile {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 22px 24px;
  background: linear-gradient(180deg, var(--color-paper) 0%, var(--color-paper-warm) 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  transition: all 0.4s var(--ease-out);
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
    box-shadow: var(--shadow-lg);
    border-color: var(--color-accent);
    .ct-name {
      color: var(--color-primary);
    }
    .ct-arrow {
      transform: translateX(0);
      opacity: 1;
    }
    .ct-icon {
      transform: scale(1.06) rotate(-4deg);
    }
  }
}

.ct-icon {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  flex-shrink: 0;
  transition: transform 0.4s var(--ease-out);
}

.ct-body {
  flex: 1;
  min-width: 0;
  .ct-name {
    font-family: var(--font-serif);
    font-size: 17px;
    font-weight: 600;
    color: var(--color-ink);
    margin-bottom: 4px;
    letter-spacing: 0.5px;
    transition: color 0.2s var(--ease);
  }
  .ct-desc {
    font-size: 12px;
    color: var(--color-text-muted);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.ct-count {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
  padding: 0 8px;

  .ct-count-num {
    font-family: var(--font-serif);
    font-size: 22px;
    font-weight: 600;
    color: var(--color-primary);
    line-height: 1;
  }
  .ct-count-label {
    font-size: 10px;
    color: var(--color-text-muted);
    letter-spacing: 1px;
    margin-top: 2px;
  }
}

.ct-arrow {
  color: var(--color-text-muted);
  font-size: 16px;
  transform: translateX(-6px);
  opacity: 0;
  transition: all 0.3s var(--ease-out);
}

// 热门列表
.hot-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.two-col {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 40px;
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 22px;
}

.side-col {
  display: flex;
  flex-direction: column;
  gap: 40px;
}

.side-block {
  padding: 24px;
  background: linear-gradient(180deg, var(--color-paper) 0%, var(--color-paper-warm) 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  position: relative;
  overflow: hidden;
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
  .section-title {
    margin-bottom: 22px;
    padding-bottom: 12px;
  }
}

.featured-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.side-quote {
  background: linear-gradient(135deg, #1a1a2e 0%, #2d2d44 100%);
  color: #fff;
  border: none;

  &::before { display: none; }

  .quote-mark {
    font-family: var(--font-display);
    font-size: 60px;
    line-height: 1;
    color: var(--color-accent);
    opacity: 0.6;
    margin-bottom: -8px;
  }
  .quote-text {
    font-family: var(--font-serif);
    font-size: 15px;
    line-height: 1.8;
    color: rgba(255, 255, 255, 0.88);
    letter-spacing: 1px;
    margin-bottom: 14px;
  }
  .quote-from {
    font-size: 12px;
    color: var(--color-accent);
    letter-spacing: 2px;
    font-family: var(--font-serif);
    text-align: right;
  }
}

@media (max-width: 960px) {
  .hero {
    padding: 56px 0 64px;
  }
  .hero-inner {
    grid-template-columns: 1fr;
    gap: 40px;
  }
  .hero-title {
    font-size: 40px;
    letter-spacing: 2px;
  }
  .two-col {
    grid-template-columns: 1fr;
    gap: 32px;
  }
  .overview-card {
    max-width: 100%;
  }
  .category-grid {
    grid-template-columns: 1fr;
  }
}
</style>
