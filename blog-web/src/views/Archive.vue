<template>
  <div class="archive-page">
    <!-- Hero Banner -->
    <section class="archive-hero">
      <div class="hero-decor hero-decor-1"></div>
      <div class="hero-decor hero-decor-2"></div>
      <div class="hero-decor hero-decor-3">年</div>
      <div class="container hero-inner">
        <div class="hero-tag">
          <span class="dot"></span>
          ARCHIVE
        </div>
        <h1 class="hero-title">时 间 足 迹</h1>
        <p class="hero-subtitle">按时间脉络，整理写作的每一个脚印</p>
        <div class="hero-stats" v-if="!loading && archives.length">
          <div class="stat">
            <span class="stat-num">{{ totalYears }}</span>
            <span class="stat-label">年</span>
          </div>
          <span class="stat-sep">·</span>
          <div class="stat">
            <span class="stat-num">{{ totalArticles }}</span>
            <span class="stat-label">篇文章</span>
          </div>
          <span class="stat-sep">·</span>
          <div class="stat">
            <span class="stat-num">{{ totalMonths }}</span>
            <span class="stat-label">个月</span>
          </div>
        </div>
      </div>
    </section>

    <div class="container main-wrap">
      <div class="archive-layout">
        <main class="archive-main">
          <el-skeleton v-if="loading" :rows="8" animated />
          <div v-else class="archive-list">
            <section
              v-for="(year, yi) in archives"
              :key="year.year"
              :id="`year-${year.year}`"
              class="archive-year fade-in-up"
              :style="{ animationDelay: yi * 80 + 'ms' }"
            >
              <header class="year-head">
                <span class="year-line"></span>
                <h2 class="year-title">
                  <span class="year-num">{{ year.year }}</span>
                  <span class="year-unit">YEAR</span>
                </h2>
                <span class="year-meta">{{ yearTotalCount(year) }} 篇 · {{ year.months.length }} 月</span>
                <span class="year-line flex"></span>
              </header>

              <div class="month-list">
                <div
                  v-for="(month, mi) in year.months"
                  :key="month.month"
                  class="month-group"
                >
                  <div class="month-label">
                    <span class="month-num">{{ String(month.month).padStart(2, '0') }}</span>
                    <span class="month-name">月</span>
                    <span class="month-count">{{ month.articles?.length || 0 }}</span>
                  </div>
                  <ul class="article-list">
                    <li
                      v-for="(a, ai) in month.articles"
                      :key="a.id"
                      class="arc-item"
                    >
                      <router-link :to="`/article/${a.id}`" class="arc-link">
                        <span class="arc-date">{{ formatDate(a.publishTime, 'MM-DD') }}</span>
                        <span class="arc-dot"></span>
                        <span class="arc-title">{{ a.title }}</span>
                        <span class="arc-cat" v-if="a.categoryName">{{ a.categoryName }}</span>
                        <el-icon class="arc-arrow"><ArrowRight /></el-icon>
                      </router-link>
                    </li>
                    <li v-if="!month.articles?.length" class="arc-empty">本月尚无文章</li>
                  </ul>
                </div>
              </div>
            </section>
            <el-empty v-if="!archives.length" description="暂无归档" :image-size="120" />
          </div>
        </main>

        <aside class="archive-side" v-if="!loading && archives.length">
          <div class="side-card">
            <h3 class="side-title">
              <span class="title-mark">·</span>
              年份速览
            </h3>
            <ul class="year-nav">
              <li
                v-for="year in archives"
                :key="year.year"
                class="year-nav-item"
                :class="{ active: activeYear === year.year }"
                @click="scrollToYear(year.year)"
              >
                <span class="yn-num">{{ year.year }}</span>
                <span class="yn-count">{{ yearTotalCount(year) }}</span>
              </li>
            </ul>
          </div>

          <div class="side-card quote-card">
            <div class="quote-mark">"</div>
            <p class="quote-text">时间是最伟大的作者，她会写下每一个故事最后的答案。</p>
            <div class="quote-from">— 小李日记</div>
          </div>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { getArchives } from '@/api/article'
import { formatDate } from '@/utils/format'
import { ArrowRight } from '@element-plus/icons-vue'

const archives = ref([])
const loading = ref(false)
const activeYear = ref(null)

const totalYears = computed(() => archives.value.length)
const totalMonths = computed(() =>
  archives.value.reduce((s, y) => s + y.months.length, 0)
)
const totalArticles = computed(() =>
  archives.value.reduce(
    (s, y) => s + y.months.reduce((ss, m) => ss + (m.articles?.length || 0), 0),
    0
  )
)

async function load() {
  loading.value = true
  try {
    const data = await getArchives()
    const raw = Array.isArray(data) ? data : []
    const grouped = {}
    raw.forEach((item) => {
      if (!grouped[item.year]) {
        grouped[item.year] = { year: item.year, months: [] }
      }
      grouped[item.year].months.push(item)
    })
    Object.values(grouped).forEach((y) => {
      y.months.sort((a, b) => b.month - a.month)
    })
    archives.value = Object.values(grouped).sort((a, b) => b.year - a.year)
    if (archives.value.length) activeYear.value = archives.value[0].year
  } catch (e) {
    archives.value = []
  } finally {
    loading.value = false
  }
}

function yearTotalCount(year) {
  return year.months.reduce((s, m) => s + (m.articles?.length || m.count || 0), 0)
}

function scrollToYear(year) {
  const el = document.getElementById(`year-${year}`)
  if (el) {
    const offset = el.getBoundingClientRect().top + window.scrollY - 96
    window.scrollTo({ top: offset, behavior: 'smooth' })
  }
}

function onScroll() {
  if (!archives.value.length) return
  for (const y of archives.value) {
    const el = document.getElementById(`year-${y.year}`)
    if (el) {
      const rect = el.getBoundingClientRect()
      if (rect.top <= 120) {
        activeYear.value = y.year
        break
      }
    }
  }
}

onMounted(() => {
  load()
  window.addEventListener('scroll', onScroll, { passive: true })
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
})
</script>

<style lang="scss" scoped>
.archive-page {
  padding-bottom: 24px;
}

// ============================================
// Hero
// ============================================
.archive-hero {
  background: linear-gradient(135deg, #1a1a2e 0%, #2d2d44 50%, #4a3a4a 100%);
  color: #fff;
  padding: 72px 0 84px;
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
.hero-decor-3 {
  font-family: var(--font-serif);
  font-size: 280px;
  font-weight: 700;
  color: rgba(232, 195, 158, 0.05);
  top: -30px;
  right: 8%;
  line-height: 1;
  user-select: none;
}

.hero-inner {
  position: relative;
  z-index: 1;
  text-align: center;
}

.hero-tag {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-sans);
  font-size: 11px;
  letter-spacing: 6px;
  color: var(--color-accent);
  margin-bottom: 18px;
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

.hero-title {
  font-family: var(--font-serif);
  font-size: 52px;
  font-weight: 700;
  letter-spacing: 18px;
  margin-bottom: 14px;
  background: linear-gradient(135deg, #fff 0%, #e8c39e 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  text-indent: 18px;
}

.hero-subtitle {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.7);
  letter-spacing: 2px;
  margin-bottom: 28px;
}

.hero-stats {
  display: inline-flex;
  align-items: center;
  gap: 18px;
  padding: 12px 28px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(232, 195, 158, 0.18);
  border-radius: 40px;
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);

  .stat {
    display: flex;
    align-items: baseline;
    gap: 6px;
  }
  .stat-num {
    font-family: var(--font-serif);
    font-size: 22px;
    font-weight: 600;
    color: var(--color-accent);
  }
  .stat-label {
    font-size: 12px;
    color: rgba(255, 255, 255, 0.6);
    letter-spacing: 1px;
  }
  .stat-sep {
    color: rgba(255, 255, 255, 0.3);
  }
}

// ============================================
// Layout
// ============================================
.main-wrap {
  padding: 0 24px;
}

.archive-layout {
  display: grid;
  grid-template-columns: 1fr 260px;
  gap: 40px;
  align-items: start;
}

.archive-main {
  min-width: 0;
}

// ============================================
// Year Block
// ============================================
.archive-list {
  display: flex;
  flex-direction: column;
  gap: 48px;
}

.archive-year {
  position: relative;
}

.year-head {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 24px;

  .year-line {
    height: 1px;
    width: 40px;
    background: var(--color-primary);
    flex-shrink: 0;
  }
  .year-line.flex {
    flex: 1;
    background: linear-gradient(90deg, var(--color-border), transparent);
  }
}

.year-title {
  display: flex;
  align-items: baseline;
  gap: 8px;
  font-family: var(--font-serif);

  .year-num {
    font-size: 38px;
    font-weight: 700;
    color: var(--color-ink);
    letter-spacing: 2px;
    line-height: 1;
  }
  .year-unit {
    font-size: 11px;
    color: var(--color-text-muted);
    letter-spacing: 4px;
    font-weight: 500;
  }
}

.year-meta {
  font-size: 12px;
  color: var(--color-text-muted);
  letter-spacing: 1px;
  font-family: var(--font-sans);
  padding: 4px 12px;
  background: var(--color-bg-alt);
  border-radius: 14px;
}

// ============================================
// Month Group
// ============================================
.month-list {
  display: flex;
  flex-direction: column;
  gap: 24px;
  padding-left: 54px;
}

.month-group {
  display: grid;
  grid-template-columns: 72px 1fr;
  gap: 24px;
  align-items: start;
  position: relative;

  &::before {
    content: '';
    position: absolute;
    left: 30px;
    top: 0;
    bottom: -24px;
    width: 1px;
    background: linear-gradient(180deg, var(--color-border), transparent);
  }
  &:last-child::before {
    display: none;
  }
}

.month-label {
  text-align: center;
  padding: 12px 6px;
  background: linear-gradient(180deg, var(--color-paper) 0%, var(--color-paper-warm) 100%);
  border: 1px solid var(--color-border);
  border-radius: 10px;
  position: relative;
  z-index: 1;
  box-shadow: var(--shadow-sm);

  .month-num {
    display: block;
    font-family: var(--font-serif);
    font-size: 22px;
    font-weight: 600;
    color: var(--color-primary);
    line-height: 1;
  }
  .month-name {
    font-size: 10px;
    color: var(--color-text-muted);
    letter-spacing: 2px;
    margin-top: 2px;
  }
  .month-count {
    display: block;
    font-size: 10px;
    color: var(--color-text-muted);
    margin-top: 4px;
    padding-top: 4px;
    border-top: 1px dashed var(--color-border-light);
  }
}

.article-list {
  list-style: none;
  display: flex;
  flex-direction: column;
  padding-top: 6px;
}

.arc-item {
  border-bottom: 1px dashed var(--color-border-light);
  transition: all 0.2s var(--ease);
  &:last-child {
    border-bottom: none;
  }
  &:hover {
    .arc-link {
      padding-left: 8px;
    }
    .arc-title {
      color: var(--color-primary);
    }
    .arc-dot {
      background: var(--color-primary);
      transform: scale(1.6);
    }
    .arc-arrow {
      opacity: 1;
      transform: translateX(0);
    }
  }
}

.arc-link {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 0;
  font-size: 14.5px;
  color: var(--color-text);
  transition: all 0.25s var(--ease-out);
  position: relative;
}

.arc-date {
  font-family: var(--font-mono);
  font-size: 11px;
  color: var(--color-text-muted);
  min-width: 36px;
  background: var(--color-bg-alt);
  padding: 3px 7px;
  border-radius: 4px;
  text-align: center;
  letter-spacing: 1px;
}

.arc-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--color-border);
  flex-shrink: 0;
  transition: all 0.3s var(--ease-out);
}

.arc-title {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: var(--font-serif);
  transition: color 0.2s var(--ease);
  letter-spacing: 0.5px;
}

.arc-cat {
  font-size: 11px;
  color: var(--color-text-muted);
  padding: 2px 8px;
  background: var(--color-bg-alt);
  border-radius: 10px;
  letter-spacing: 0.5px;
}

.arc-arrow {
  color: var(--color-text-muted);
  font-size: 14px;
  opacity: 0;
  transform: translateX(-6px);
  transition: all 0.25s var(--ease-out);
}

.arc-empty {
  font-size: 13px;
  color: var(--color-text-muted);
  font-style: italic;
  padding: 8px 0;
  font-family: var(--font-serif);
}

// ============================================
// Side
// ============================================
.archive-side {
  position: sticky;
  top: 96px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.side-card {
  background: linear-gradient(180deg, var(--color-paper) 0%, var(--color-paper-warm) 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  padding: 22px;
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

.side-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-serif);
  font-size: 15px;
  font-weight: 600;
  color: var(--color-ink);
  margin-bottom: 16px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--color-border-light);
  position: relative;
  z-index: 1;

  .title-mark {
    color: var(--color-primary);
    font-size: 18px;
  }
}

.year-nav {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 4px;
  position: relative;
  z-index: 1;
}

.year-nav-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 14px;
  border-radius: 8px;
  cursor: pointer;
  font-family: var(--font-serif);
  transition: all 0.2s var(--ease);
  font-size: 14px;

  .yn-num {
    font-weight: 600;
    color: var(--color-text);
  }
  .yn-count {
    font-family: var(--font-sans);
    font-size: 11px;
    color: var(--color-text-muted);
    background: var(--color-bg-alt);
    padding: 1px 8px;
    border-radius: 10px;
  }

  &:hover {
    background: var(--color-bg-alt);
    .yn-num {
      color: var(--color-primary);
    }
  }

  &.active {
    background: rgba(196, 69, 54, 0.08);
    border-left: 2px solid var(--color-primary);
    padding-left: 12px;
    .yn-num {
      color: var(--color-primary);
    }
  }
}

.quote-card {
  background: linear-gradient(135deg, #1a1a2e 0%, #2d2d44 100%);
  color: #fff;
  border: none;
  &::before { display: none; }

  .quote-mark {
    font-family: var(--font-display);
    font-size: 48px;
    line-height: 1;
    color: var(--color-accent);
    opacity: 0.6;
    margin-bottom: -4px;
    position: relative;
    z-index: 1;
  }
  .quote-text {
    font-family: var(--font-serif);
    font-size: 14px;
    line-height: 1.8;
    color: rgba(255, 255, 255, 0.88);
    letter-spacing: 1px;
    margin-bottom: 12px;
    position: relative;
    z-index: 1;
  }
  .quote-from {
    font-size: 11px;
    color: var(--color-accent);
    letter-spacing: 2px;
    text-align: right;
    font-family: var(--font-serif);
    position: relative;
    z-index: 1;
  }
}

@media (max-width: 960px) {
  .archive-hero {
    padding: 56px 0 64px;
  }
  .hero-title {
    font-size: 36px;
    letter-spacing: 10px;
  }
  .hero-decor-3 {
    font-size: 180px;
  }
  .archive-layout {
    grid-template-columns: 1fr;
  }
  .archive-side {
    position: static;
    flex-direction: row;
    overflow-x: auto;
  }
  .side-card {
    min-width: 200px;
  }
  .quote-card {
    min-width: 240px;
  }
  .month-list {
    padding-left: 0;
  }
  .month-group {
    grid-template-columns: 60px 1fr;
    gap: 14px;
  }
  .month-group::before {
    left: 24px;
  }
}

@media (max-width: 720px) {
  .month-list {
    padding-left: 0;
  }
  .month-group {
    grid-template-columns: 56px 1fr;
  }
  .hero-title {
    font-size: 28px;
    letter-spacing: 6px;
  }
  .hero-stats {
    flex-wrap: wrap;
    padding: 10px 18px;
  }
  .arc-cat {
    display: none;
  }
}
</style>
