<template>
  <div class="category-page">
    <!-- Compact hero when no specific category selected -->
    <section v-if="!categoryId || categoryId === 'all'" class="cat-hero">
      <div class="hero-decor hero-decor-1"></div>
      <div class="hero-decor hero-decor-2"></div>
      <div class="hero-decor hero-decor-3">分</div>
      <div class="container hero-inner">
        <div class="hero-tag">
          <span class="dot"></span>
          CATEGORIES
        </div>
        <h1 class="hero-title">文 章 分 类</h1>
        <p class="hero-subtitle">不同主题的写作归集，便于发现感兴趣的内容</p>
        <div class="hero-stats" v-if="categories.length">
          <div class="stat">
            <span class="stat-num">{{ categories.length }}</span>
            <span class="stat-label">个分类</span>
          </div>
          <span class="stat-sep">·</span>
          <div class="stat">
            <span class="stat-num">{{ publishedCount }}</span>
            <span class="stat-label">篇文章</span>
          </div>
        </div>
      </div>
    </section>

    <div class="container main-wrap">
      <!-- All categories view -->
      <div v-if="!categoryId || categoryId === 'all'">
        <div class="cat-grid" v-if="categories.length">
          <router-link
            v-for="(c, i) in categories"
            :key="c.id"
            :to="`/category/${c.id}`"
            class="cat-card fade-in-up"
            :style="{ animationDelay: i * 60 + 'ms' }"
          >
            <div class="card-deco" :style="iconStyle(c.id)">
              <el-icon><component :is="categoryIcons[i % categoryIcons.length]" /></el-icon>
            </div>
            <div class="card-body">
              <h3 class="cat-name">{{ c.name }}</h3>
              <p class="cat-desc">{{ c.description || '记录与思考' }}</p>
            </div>
            <div class="card-foot">
              <div class="cat-count">
                <span class="cat-num">{{ c.articleCount || 0 }}</span>
                <span class="cat-label">篇</span>
              </div>
              <span class="cat-arrow">
                <el-icon><ArrowRight /></el-icon>
              </span>
            </div>
          </router-link>
        </div>
        <el-empty v-else description="暂无分类" :image-size="120" />
      </div>

      <!-- Single category view -->
      <div v-else class="cat-detail">
        <header class="detail-header fade-in-up">
          <div class="back-row">
            <router-link to="/category/all" class="back-link">
              <el-icon><ArrowLeft /></el-icon>
              <span>全部分类</span>
            </router-link>
          </div>
          <div class="detail-title-row">
            <div class="detail-icon" :style="iconStyle(categoryId)">
              <el-icon><Notebook /></el-icon>
            </div>
            <div class="detail-info">
              <h1 class="detail-title">{{ category?.name || '分类' }}</h1>
              <p class="detail-desc">{{ category?.description || '该分类下的所有文章' }}</p>
            </div>
            <div class="detail-count">
              <div class="dc-num">{{ total || 0 }}</div>
              <div class="dc-label">篇文章</div>
            </div>
          </div>
        </header>

        <el-skeleton v-if="loading" :rows="6" animated />
        <template v-else>
          <div class="article-list">
            <ArticleCard
              v-for="(a, i) in articles"
              :key="a.id"
              :article="a"
              layout="horizontal"
              class="fade-in-up"
              :style="{ animationDelay: i * 60 + 'ms' }"
            />
            <el-empty v-if="!articles.length" description="该分类下暂无文章" :image-size="120" />
          </div>
          <el-pagination
            v-if="total > pageSize"
            v-model:current-page="pageNum"
            :total="total"
            :page-size="pageSize"
            layout="prev, pager, next, total"
            background
            @current-change="loadArticles"
          />
        </template>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onActivated, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useSiteStore } from '@/stores/site'
import { getArticles, getOverview } from '@/api/article'
import ArticleCard from '@/components/ArticleCard.vue'
import { ArrowRight, ArrowLeft, Notebook, Reading, DataAnalysis, EditPen, Sunny } from '@element-plus/icons-vue'

const route = useRoute()
const siteStore = useSiteStore()

const articles = ref([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const publishedCount = ref(0)

const categoryId = computed(() => route.params.id)
const category = computed(() =>
  siteStore.categories.find((c) => String(c.id) === String(categoryId.value))
)
const categories = computed(() => siteStore.categories)

const totalCategoryArticles = computed(() =>
  categories.value.reduce((s, c) => s + (c.articleCount || 0), 0)
)

const categoryIcons = [Notebook, Reading, DataAnalysis, EditPen, Sunny]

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

async function loadArticles() {
  if (!categoryId.value || categoryId.value === 'all') return
  loading.value = true
  try {
    const data = await getArticles({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      categoryId: categoryId.value,
      status: 1 // 分类页只展示已发布文章，避免泄露草稿/待审核内容
    })
    articles.value = data?.list || []
    total.value = data?.total || 0
  } catch (e) {
    articles.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

watch(
  () => route.params.id,
  () => {
    pageNum.value = 1
    loadArticles()
  }
)

onMounted(() => {
  loadArticles()
  // 进入分类页始终重新拉取分类（含计数），避免发帖/删帖后计数未刷新
  siteStore.fetchCategories().catch(() => {})
  // hero 上的"篇文章"用 overview.published, 避免和 (category, article) 累加混淆
  getOverview()
    .then((d) => (publishedCount.value = d?.published ?? 0))
    .catch(() => (publishedCount.value = 0))
})

onActivated(() => {
  // 从发帖/编辑页返回时，分类计数可能已变化，重新拉取
  siteStore.fetchCategories().catch(() => {})
})
</script>

<style lang="scss" scoped>
.category-page {
  padding-bottom: 24px;
}

// ============================================
// Hero
// ============================================
.cat-hero {
  background: linear-gradient(135deg, #1a1a2e 0%, #2d2d44 50%, #4a3a4a 100%);
  color: #fff;
  padding: 64px 0 72px;
  position: relative;
  overflow: hidden;
  margin-bottom: 48px;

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
  width: 360px;
  height: 360px;
  background: radial-gradient(circle, rgba(232, 195, 158, 0.18) 0%, transparent 65%);
  border-radius: 50%;
  filter: blur(2px);
}
.hero-decor-2 {
  bottom: -60px;
  left: 6%;
  width: 220px;
  height: 220px;
  background: radial-gradient(circle, rgba(196, 69, 54, 0.16) 0%, transparent 70%);
  border-radius: 50%;
  filter: blur(4px);
}
.hero-decor-3 {
  font-family: var(--font-serif);
  font-size: 240px;
  font-weight: 700;
  color: rgba(232, 195, 158, 0.05);
  top: -20px;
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
  margin-bottom: 16px;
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
  font-size: 44px;
  font-weight: 700;
  letter-spacing: 14px;
  margin-bottom: 12px;
  background: linear-gradient(135deg, #fff 0%, #e8c39e 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  text-indent: 14px;
}

.hero-subtitle {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.7);
  letter-spacing: 2px;
  margin-bottom: 24px;
}

.hero-stats {
  display: inline-flex;
  align-items: center;
  gap: 18px;
  padding: 10px 24px;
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
    font-size: 20px;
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
// All grid
// ============================================
.main-wrap {
  padding: 0 24px;
}

.cat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 18px;
}

.cat-card {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 24px;
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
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

  &::after {
    content: '';
    position: absolute;
    left: 0;
    top: 0;
    width: 3px;
    height: 100%;
    background: var(--color-primary);
    transform: scaleY(0);
    transform-origin: top;
    transition: transform 0.3s var(--ease);
  }

  &:hover {
    transform: translateY(-3px);
    box-shadow: var(--shadow-lg);
    border-color: var(--color-accent);
    &::after {
      transform: scaleY(1);
    }
    .cat-name {
      color: var(--color-primary);
    }
    .card-deco {
      transform: scale(1.08) rotate(-4deg);
    }
    .cat-arrow {
      transform: translateX(0);
      color: var(--color-primary);
    }
  }
}

.card-deco {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  transition: transform 0.4s var(--ease-out);
  position: relative;
  z-index: 1;
}

.card-body {
  flex: 1;
  position: relative;
  z-index: 1;
}

.cat-name {
  font-family: var(--font-serif);
  font-size: 19px;
  font-weight: 600;
  color: var(--color-ink);
  margin-bottom: 6px;
  letter-spacing: 0.5px;
  transition: color 0.2s var(--ease);
}

.cat-desc {
  font-size: 13px;
  color: var(--color-text-secondary);
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 14px;
  border-top: 1px dashed var(--color-border-light);
  position: relative;
  z-index: 1;
}

.cat-count {
  display: flex;
  align-items: baseline;
  gap: 4px;
  .cat-num {
    font-family: var(--font-serif);
    font-size: 22px;
    font-weight: 600;
    color: var(--color-primary);
  }
  .cat-label {
    font-size: 11px;
    color: var(--color-text-muted);
    letter-spacing: 1px;
  }
}

.cat-arrow {
  color: var(--color-text-muted);
  font-size: 18px;
  transform: translateX(-6px);
  transition: all 0.3s var(--ease-out);
}

// ============================================
// Detail view
// ============================================
.cat-detail {
  display: flex;
  flex-direction: column;
  gap: 32px;
}

.detail-header {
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

.back-row {
  margin-bottom: 18px;
  position: relative;
  z-index: 1;
}

.back-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: var(--color-text-muted);
  letter-spacing: 1px;
  transition: color 0.2s var(--ease);
  &:hover {
    color: var(--color-primary);
  }
}

.detail-title-row {
  display: flex;
  align-items: center;
  gap: 20px;
  position: relative;
  z-index: 1;
}

.detail-icon {
  width: 64px;
  height: 64px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  flex-shrink: 0;
  box-shadow: var(--shadow-sm);
}

.detail-info {
  flex: 1;
  min-width: 0;
}

.detail-title {
  font-family: var(--font-serif);
  font-size: 28px;
  font-weight: 700;
  color: var(--color-ink);
  margin-bottom: 6px;
  letter-spacing: 1px;
  position: relative;
  padding-left: 14px;
  &::before {
    content: '';
    position: absolute;
    left: 0;
    top: 8px;
    bottom: 8px;
    width: 4px;
    background: linear-gradient(180deg, var(--color-primary), var(--color-gold));
    border-radius: 2px;
  }
}

.detail-desc {
  font-size: 14px;
  color: var(--color-text-secondary);
  letter-spacing: 0.5px;
}

.detail-count {
  text-align: center;
  padding: 0 18px;
  border-left: 1px solid var(--color-border-light);
  .dc-num {
    font-family: var(--font-serif);
    font-size: 30px;
    font-weight: 600;
    color: var(--color-primary);
    line-height: 1.1;
  }
  .dc-label {
    font-size: 12px;
    color: var(--color-text-muted);
    letter-spacing: 2px;
    margin-top: 4px;
  }
}

.article-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

@media (max-width: 960px) {
  .cat-hero {
    padding: 48px 0 56px;
  }
  .hero-title {
    font-size: 32px;
    letter-spacing: 8px;
  }
  .hero-decor-3 {
    font-size: 160px;
  }
  .cat-grid {
    grid-template-columns: 1fr;
  }
  .detail-title-row {
    flex-wrap: wrap;
  }
  .detail-count {
    width: 100%;
    padding: 12px 0 0;
    border-left: none;
    border-top: 1px dashed var(--color-border-light);
    text-align: left;
  }
  .detail-header {
    padding: 22px 20px;
  }
}

@media (max-width: 720px) {
  .hero-title {
    font-size: 24px;
    letter-spacing: 6px;
  }
  .detail-title {
    font-size: 22px;
  }
}
</style>
