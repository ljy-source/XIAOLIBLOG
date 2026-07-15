<template>
  <div class="tag-page">
    <!-- Hero when no specific tag selected -->
    <section v-if="!tagId || tagId === 'all'" class="tag-hero">
      <div class="hero-decor hero-decor-1"></div>
      <div class="hero-decor hero-decor-2"></div>
      <div class="hero-decor hero-decor-3">标</div>
      <div class="container hero-inner">
        <div class="hero-tag">
          <span class="dot"></span>
          TAGS
        </div>
        <h1 class="hero-title">标 签 云</h1>
        <p class="hero-subtitle">以关键词串起文章，让相同主题的内容自然聚集</p>
        <div class="hero-stats" v-if="tags.length">
          <div class="stat">
            <span class="stat-num">{{ tags.length }}</span>
            <span class="stat-label">个标签</span>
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
      <!-- All tags view -->
      <div v-if="!tagId || tagId === 'all'">
        <div class="tag-cloud" v-if="tags.length">
          <router-link
            v-for="(t, i) in tags"
            :key="t.id"
            :to="`/tag/${t.id}`"
            class="tag-tile fade-in-up"
            :style="{ animationDelay: i * 30 + 'ms' }"
            :class="sizeClass(t.articleCount)"
          >
            <span class="tile-name">
              <span class="tile-hash">#</span>
              {{ t.name }}
            </span>
            <span class="tile-count">{{ t.articleCount || 0 }}</span>
          </router-link>
        </div>
        <el-empty v-else description="暂无标签" :image-size="120" />
      </div>

      <!-- Single tag view -->
      <div v-else class="tag-detail">
        <header class="detail-header fade-in-up">
          <div class="back-row">
            <router-link to="/tag/all" class="back-link">
              <el-icon><ArrowLeft /></el-icon>
              <span>全部标签</span>
            </router-link>
          </div>
          <div class="detail-title-row">
            <div class="detail-icon">
              <el-icon><PriceTag /></el-icon>
            </div>
            <div class="detail-info">
              <h1 class="detail-title">
                <span class="title-hash">#</span>
                {{ tag?.name || '标签' }}
              </h1>
              <p class="detail-desc">该标签下的所有文章</p>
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
            <el-empty v-if="!articles.length" description="该标签下暂无文章" :image-size="120" />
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
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useSiteStore } from '@/stores/site'
import { getArticles, getOverview } from '@/api/article'
import ArticleCard from '@/components/ArticleCard.vue'
import { ArrowLeft, PriceTag } from '@element-plus/icons-vue'

const route = useRoute()
const siteStore = useSiteStore()

const articles = ref([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const publishedCount = ref(0)

const tagId = computed(() => route.params.id)
const tag = computed(() => siteStore.tags.find((t) => String(t.id) === String(tagId.value)))
const tags = computed(() => siteStore.tags)

const totalTagArticles = computed(() =>
  tags.value.reduce((s, t) => s + (t.articleCount || 0), 0)
)

function sizeClass(count) {
  const c = count || 0
  if (c >= 8) return 'size-xl'
  if (c >= 5) return 'size-lg'
  if (c >= 3) return 'size-md'
  return 'size-sm'
}

async function loadArticles() {
  if (!tagId.value || tagId.value === 'all') return
  loading.value = true
  try {
    const data = await getArticles({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      tagId: tagId.value,
      status: 1 // 标签详情页只展示已发布文章，与标签云计数口径一致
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
  if (siteStore.tags.length === 0) {
    siteStore.fetchTags()
  }
  // hero 上的"篇文章"用 overview.published, 避免和 (tag, article) 关联数混淆
  getOverview()
    .then((d) => (publishedCount.value = d?.published ?? 0))
    .catch(() => (publishedCount.value = 0))
})
</script>

<style lang="scss" scoped>
.tag-page {
  padding-bottom: 24px;
}

// ============================================
// Hero
// ============================================
.tag-hero {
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
// All tag cloud
// ============================================
.main-wrap {
  padding: 0 24px;
}

.tag-cloud {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  justify-content: center;
  padding: 32px 24px;
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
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

.tag-tile {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  background: linear-gradient(180deg, #fff 0%, #f4ede0 100%);
  color: var(--color-ink);
  border: 1px solid var(--color-border);
  border-radius: 22px;
  transition: all 0.3s var(--ease-out);
  font-family: var(--font-serif);
  font-weight: 500;
  position: relative;
  z-index: 1;
  letter-spacing: 0.5px;

  .tile-name {
    display: inline-flex;
    align-items: baseline;
    gap: 1px;
  }
  .tile-hash {
    color: var(--color-primary);
    font-weight: 600;
    margin-right: 1px;
    font-size: 0.9em;
  }
  .tile-count {
    font-family: var(--font-sans);
    font-size: 11px;
    background: rgba(196, 69, 54, 0.1);
    color: var(--color-primary);
    padding: 1px 8px;
    border-radius: 10px;
    font-weight: 500;
  }

  &:hover {
    transform: translateY(-3px) scale(1.04);
    box-shadow: var(--shadow-md);
    border-color: var(--color-primary);
    background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-primary-dark) 100%);
    color: #fff;
    .tile-hash, .tile-count {
      color: rgba(255, 255, 255, 0.95);
    }
    .tile-count {
      background: rgba(255, 255, 255, 0.2);
    }
  }

  &.size-xl {
    font-size: 22px;
    padding: 12px 22px;
  }
  &.size-lg {
    font-size: 18px;
    padding: 10px 18px;
  }
  &.size-md {
    font-size: 16px;
    padding: 9px 16px;
  }
  &.size-sm {
    font-size: 14px;
    padding: 6px 14px;
  }
}

// ============================================
// Detail view
// ============================================
.tag-detail {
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
  background: rgba(196, 69, 54, 0.12);
  color: var(--color-primary);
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
  display: flex;
  align-items: baseline;
  gap: 4px;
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
  .title-hash {
    color: var(--color-primary);
    font-size: 0.7em;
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
  .tag-hero {
    padding: 48px 0 56px;
  }
  .hero-title {
    font-size: 32px;
    letter-spacing: 8px;
  }
  .hero-decor-3 {
    font-size: 160px;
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
