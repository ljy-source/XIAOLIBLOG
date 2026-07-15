<template>
  <div class="search-page">
    <!-- Hero -->
    <section class="search-hero">
      <div class="hero-decor hero-decor-1"></div>
      <div class="hero-decor hero-decor-2"></div>
      <div class="hero-decor hero-decor-3">搜</div>
      <div class="container hero-inner">
        <div class="hero-tag">
          <span class="dot"></span>
          SEARCH
        </div>
        <h1 class="hero-title">寻 一 段 印 记</h1>
        <p class="hero-subtitle">在文字的海洋里，打捞你想要的那一颗</p>
        <div class="search-bar">
          <el-input
            v-model="keyword"
            placeholder="输入关键词…"
            size="large"
            clearable
            @keyup.enter="doSearch"
          >
            <template #prefix>
              <el-icon class="search-icon"><Search /></el-icon>
            </template>
            <template #append>
              <el-button type="primary" @click="doSearch">
                <el-icon><Search /></el-icon>
                <span>搜索</span>
              </el-button>
            </template>
          </el-input>
        </div>
        <p v-if="hasSearched" class="result-tip">
          关键词「<strong>{{ keyword }}</strong>」共找到 <strong>{{ total }}</strong> 条结果
        </p>
      </div>
    </section>

    <div class="container main-wrap">
      <div v-if="!hasSearched" class="suggest-block fade-in-up">
        <header class="block-head">
          <span class="title-mark">·</span>
          <h3>热门标签</h3>
          <span class="title-tip">点击即可搜索</span>
        </header>
        <TagCloud :tags="tags" />
        <div class="suggest-tips">
          <h4>搜索小贴士</h4>
          <ul>
            <li>
              <el-icon><CircleCheck /></el-icon>
              支持搜索文章标题、摘要与正文内容
            </li>
            <li>
              <el-icon><CircleCheck /></el-icon>
              使用多个关键词以空格分隔可获得更精准的结果
            </li>
            <li>
              <el-icon><CircleCheck /></el-icon>
              也可以从热门标签或分类进入浏览，并用筛选项精确过滤
            </li>
          </ul>
        </div>
      </div>

      <template v-else>
        <!-- 多维筛选栏 -->
        <div class="search-filters fade-in-up">
          <el-select
            v-model="categoryId"
            placeholder="全部分类"
            clearable
            class="filter-item"
            @change="onFilterChange"
          >
            <el-option label="全部分类" :value="null" />
            <el-option
              v-for="c in categories"
              :key="c.id"
              :label="c.name"
              :value="c.id"
            />
          </el-select>

          <el-select
            v-model="tagId"
            placeholder="全部标签"
            clearable
            class="filter-item"
            @change="onFilterChange"
          >
            <el-option label="全部标签" :value="null" />
            <el-option
              v-for="t in tagOptions"
              :key="t.id"
              :label="t.name"
              :value="t.id"
            />
          </el-select>

          <el-select
            v-model="orderBy"
            placeholder="排序"
            class="filter-item"
            @change="onFilterChange"
          >
            <el-option label="综合排序" value="" />
            <el-option label="最新发布" value="create_time_desc" />
            <el-option label="最多浏览" value="view_count_desc" />
            <el-option label="最多点赞" value="like_count_desc" />
          </el-select>

          <el-date-picker
            v-model="dateRange"
            type="daterange"
            unlink-panels
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            class="filter-item filter-date"
            @change="onFilterChange"
          />

          <el-button
            v-if="hasActiveFilter"
            text
            class="filter-reset"
            @click="resetFilters"
          >
            <el-icon><Close /></el-icon> 清除筛选
          </el-button>
        </div>

        <el-skeleton v-if="loading" :rows="6" animated />
        <template v-else>
          <div class="result-list">
            <ArticleCard
              v-for="(a, i) in articles"
              :key="a.id"
              :article="a"
              layout="horizontal"
              class="fade-in-up"
              :style="{ animationDelay: i * 60 + 'ms' }"
            />
            <el-empty v-if="!articles.length" description="没有找到相关结果，换个词试试？" :image-size="120" />
          </div>
          <el-pagination
            v-if="total > pageSize"
            v-model:current-page="pageNum"
            :total="total"
            :page-size="pageSize"
            layout="prev, pager, next, total"
            background
            @current-change="doSearch"
          />
        </template>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useSiteStore } from '@/stores/site'
import { searchArticles } from '@/api/search'
import { getCategories } from '@/api/category'
import { getTags } from '@/api/tag'
import ArticleCard from '@/components/ArticleCard.vue'
import TagCloud from '@/components/TagCloud.vue'
import { Search, CircleCheck, Close } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const siteStore = useSiteStore()

const keyword = ref(route.query.keyword || '')
const articles = ref([])
const total = ref(0)
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const hasSearched = computed(() => !!(route.query.keyword || '').trim())

// 多维筛选状态
const categories = ref([])
const tagOptions = ref([])
const categoryId = ref(null)
const tagId = ref(null)
const orderBy = ref('')
const dateRange = ref(null)

const tags = computed(() => siteStore.tags)

const hasActiveFilter = computed(
  () => categoryId.value != null || tagId.value != null || !!orderBy.value || !!dateRange.value
)

function buildParams() {
  const params = {
    keyword: (keyword.value || '').trim(),
    pageNum: pageNum.value,
    pageSize: pageSize.value
  }
  if (categoryId.value != null) params.categoryId = categoryId.value
  if (tagId.value != null) params.tagId = tagId.value
  if (orderBy.value) params.orderBy = orderBy.value
  if (dateRange.value && dateRange.value.length === 2) {
    params.startTime = dateRange.value[0]
    params.endTime = dateRange.value[1]
  }
  return params
}

async function doSearch() {
  // 纯筛选（无关键词）也允许发起请求，但首页/分类/标签页有专门入口，
  // 这里要求至少有一个条件（关键词或筛选），避免无意义全表扫描。
  const hasAny = (keyword.value || '').trim() || hasActiveFilter.value
  if (!hasAny) {
    articles.value = []
    total.value = 0
    return
  }
  loading.value = true
  try {
    const data = await searchArticles(buildParams())
    articles.value = data?.list || []
    total.value = data?.total || 0
  } catch (e) {
    articles.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function onFilterChange() {
  pageNum.value = 1
  doSearch()
}

function resetFilters() {
  categoryId.value = null
  tagId.value = null
  orderBy.value = ''
  dateRange.value = null
  onFilterChange()
}

watch(
  () => route.query.keyword,
  (v) => {
    keyword.value = v || ''
    pageNum.value = 1
    if (hasSearched.value) doSearch()
  }
)

onMounted(() => {
  if (siteStore.tags.length === 0) siteStore.fetchTags()
  // 拉取分类/标签供筛选器使用
  getCategories().then((r) => { categories.value = r || [] }).catch(() => {})
  getTags().then((r) => { tagOptions.value = r || [] }).catch(() => {})
  if (hasSearched.value) doSearch()
})
</script>

<style lang="scss" scoped>
.search-page {
  padding-bottom: 24px;
}

// ============================================
// Hero
// ============================================
.search-hero {
  background: linear-gradient(135deg, #1a1a2e 0%, #2d2d44 50%, #4a3a4a 100%);
  color: #fff;
  padding: 72px 0 84px;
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
  margin-bottom: 28px;
}

.search-bar {
  max-width: 560px;
  margin: 0 auto 18px;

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
  :deep(.el-input-group__append) {
    background: var(--color-primary);
    border: none;
    color: #fff;
    border-radius: 0 28px 28px 0;
    padding: 0 20px;
    .el-button {
      color: #fff;
      background: transparent;
      font-weight: 500;
      display: flex;
      align-items: center;
      gap: 6px;
    }
  }
  .search-icon {
    color: var(--color-text-muted);
  }
}

.result-tip {
  font-size: 13.5px;
  color: rgba(255, 255, 255, 0.7);
  letter-spacing: 1px;
  strong {
    color: var(--color-accent);
    font-weight: 600;
  }
}

// ============================================
// 多维筛选栏
// ============================================
.search-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  padding: 16px 20px;
  margin-bottom: 24px;
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  position: relative;
  z-index: 1;

  .filter-item {
    width: auto;
    min-width: 140px;
  }
  .filter-date {
    min-width: 240px;
  }
  .filter-reset {
    margin-left: auto;
    color: var(--color-text-muted);
    .el-icon {
      margin-right: 2px;
    }
    &:hover {
      color: var(--color-primary);
    }
  }
}

@media (max-width: 720px) {
  .search-filters {
    padding: 14px 16px;
    gap: 10px;
    .filter-item,
    .filter-date {
      min-width: 100%;
      width: 100%;
    }
    .filter-reset {
      margin-left: 0;
    }
  }
}

// ============================================
// Main
// ============================================
.main-wrap {
  padding: 0 24px;
}

.suggest-block {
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

.block-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 18px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--color-border-light);
  position: relative;
  z-index: 1;

  .title-mark {
    color: var(--color-primary);
    font-size: 22px;
    line-height: 1;
  }
  h3 {
    font-family: var(--font-serif);
    font-size: 18px;
    font-weight: 600;
    color: var(--color-ink);
    letter-spacing: 1px;
  }
  .title-tip {
    font-size: 12px;
    color: var(--color-text-muted);
    margin-left: auto;
    letter-spacing: 1px;
  }
}

.suggest-tips {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px dashed var(--color-border-light);
  position: relative;
  z-index: 1;

  h4 {
    font-family: var(--font-serif);
    font-size: 14px;
    color: var(--color-ink);
    margin-bottom: 12px;
    letter-spacing: 1px;
  }
  ul {
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  li {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 13px;
    color: var(--color-text-secondary);
    .el-icon {
      color: var(--color-success);
      font-size: 14px;
    }
  }
}

.result-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

@media (max-width: 960px) {
  .search-hero {
    padding: 56px 0 64px;
  }
  .hero-title {
    font-size: 30px;
    letter-spacing: 8px;
  }
  .hero-decor-3 {
    font-size: 160px;
  }
  .suggest-block {
    padding: 22px 20px;
  }
}

@media (max-width: 720px) {
  .hero-title {
    font-size: 22px;
    letter-spacing: 6px;
  }
}
</style>
