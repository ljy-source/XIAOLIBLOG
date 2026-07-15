<template>
  <div class="sitemap-page">
    <!-- Hero -->
    <section class="sitemap-hero">
      <div class="hero-decor hero-decor-1"></div>
      <div class="hero-decor hero-decor-2"></div>
      <div class="container hero-inner">
        <div class="hero-tag">
          <span class="dot"></span>
          SITEMAP
        </div>
        <h1 class="hero-title">站 点 地 图</h1>
        <p class="hero-subtitle">一览全站页面，快速找到你想看的内容</p>
      </div>
    </section>

    <div class="container main-wrap">
      <!-- 主要页面 -->
      <section class="map-section fade-in-up">
        <h2 class="section-title"><span class="mark">·</span> 主要页面</h2>
        <div class="link-grid">
          <router-link v-for="p in staticPages" :key="p.path" :to="p.path" class="map-link">
            <span class="ml-dot"></span>{{ p.name }}
          </router-link>
        </div>
      </section>

      <!-- 分类 -->
      <section class="map-section fade-in-up" style="animation-delay:80ms">
        <h2 class="section-title">
          <span class="mark">·</span> 文章分类
          <span class="count" v-if="categories.length">{{ categories.length }}</span>
        </h2>
        <el-skeleton v-if="loading" :rows="2" animated />
        <div v-else-if="categories.length" class="link-grid">
          <router-link
            v-for="c in categories"
            :key="c.id"
            :to="`/category/${c.id}`"
            class="map-link"
          >
            <span class="ml-dot"></span>{{ c.name }}
            <span class="ml-count" v-if="c.articleCount != null">{{ c.articleCount }}</span>
          </router-link>
        </div>
        <p v-else class="empty-tip">暂无分类</p>
      </section>

      <!-- 标签 -->
      <section class="map-section fade-in-up" style="animation-delay:160ms">
        <h2 class="section-title">
          <span class="mark">·</span> 文章标签
          <span class="count" v-if="tags.length">{{ tags.length }}</span>
        </h2>
        <el-skeleton v-if="loading" :rows="2" animated />
        <div v-else-if="tags.length" class="tag-cloud">
          <router-link
            v-for="t in tags"
            :key="t.id"
            :to="`/tag/${t.id}`"
            class="tag-chip"
          >
            {{ t.name }}
          </router-link>
        </div>
        <p v-else class="empty-tip">暂无标签</p>
      </section>

      <!-- 全部文章 -->
      <section class="map-section fade-in-up" style="animation-delay:240ms">
        <h2 class="section-title">
          <span class="mark">·</span> 全部文章
          <span class="count" v-if="articles.length">{{ articles.length }}</span>
        </h2>
        <el-skeleton v-if="loading" :rows="6" animated />
        <ul v-else-if="articles.length" class="article-links">
          <li v-for="a in articles" :key="a.id">
            <router-link :to="`/article/${a.id}`" class="art-link">
              <span class="art-date">{{ formatDate(a.publishTime || a.createTime, 'YYYY-MM-DD') }}</span>
              <span class="art-title">{{ a.title }}</span>
            </router-link>
          </li>
        </ul>
        <p v-else class="empty-tip">暂无文章</p>
      </section>

      <div class="raw-row">
        <a class="raw-link" :href="sitemapUrl" target="_blank" rel="noopener">
          查看给搜索引擎用的原始 Sitemap（XML）→
        </a>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getCategories } from '@/api/category'
import { getTags } from '@/api/tag'
import { getArchives } from '@/api/article'
import { formatDate } from '@/utils/format'

const apiBase = import.meta.env.VITE_API_BASE || '/api'
const sitemapUrl = `${apiBase}/v1/feed/sitemap`

const staticPages = [
  { name: '首页', path: '/' },
  { name: '归档', path: '/archive' },
  { name: '分类', path: '/category/all' },
  { name: '标签', path: '/tag/all' },
  { name: '搜索', path: '/search' },
  { name: '关于', path: '/about' }
]

const categories = ref([])
const tags = ref([])
const articles = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const [cats, tgs, archs] = await Promise.all([
      getCategories().catch(() => []),
      getTags().catch(() => []),
      getArchives().catch(() => [])
    ])
    categories.value = Array.isArray(cats) ? cats : (cats?.list || [])
    tags.value = Array.isArray(tgs) ? tgs : (tgs?.list || [])
    // 归档数据按年月分组，展开成扁平文章列表（按时间倒序）
    const flat = []
    const raw = Array.isArray(archs) ? archs : []
    raw.forEach((group) => {
      const list = group.articles || []
      list.forEach((a) => flat.push(a))
    })
    flat.sort((a, b) => {
      const ta = new Date(a.publishTime || a.createTime || 0).getTime()
      const tb = new Date(b.publishTime || b.createTime || 0).getTime()
      return tb - ta
    })
    articles.value = flat
  } catch (e) {
    /* ignore */
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style lang="scss" scoped>
.sitemap-page {
  padding-bottom: 48px;
}

.sitemap-hero {
  background: linear-gradient(135deg, #1a1a2e 0%, #2d2d44 50%, #4a3a4a 100%);
  color: #fff;
  padding: 64px 0 72px;
  position: relative;
  overflow: hidden;
  margin-bottom: 48px;
}
.hero-decor {
  position: absolute;
  pointer-events: none;
  border-radius: 50%;
}
.hero-decor-1 {
  top: -120px;
  right: -80px;
  width: 360px;
  height: 360px;
  background: radial-gradient(circle, rgba(232, 195, 158, 0.18) 0%, transparent 65%);
}
.hero-decor-2 {
  bottom: -60px;
  left: 6%;
  width: 220px;
  height: 220px;
  background: radial-gradient(circle, rgba(196, 69, 54, 0.16) 0%, transparent 70%);
  filter: blur(4px);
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
  font-size: 11px;
  letter-spacing: 6px;
  color: var(--color-accent);
  margin-bottom: 16px;
  font-weight: 500;
  .dot {
    width: 5px;
    height: 5px;
    background: var(--color-accent);
    border-radius: 50%;
    box-shadow: 0 0 10px var(--color-accent);
  }
}
.hero-title {
  font-family: var(--font-serif);
  font-size: 46px;
  font-weight: 700;
  letter-spacing: 16px;
  margin-bottom: 12px;
  background: linear-gradient(135deg, #fff 0%, #e8c39e 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  text-indent: 16px;
}
.hero-subtitle {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.7);
  letter-spacing: 2px;
}

.main-wrap {
  padding: 0 24px;
}

.map-section {
  margin-bottom: 40px;
}
.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-serif);
  font-size: 18px;
  font-weight: 600;
  color: var(--color-ink);
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--color-border-light);
  .mark {
    color: var(--color-primary);
    font-size: 20px;
  }
  .count {
    font-family: var(--font-sans);
    font-size: 12px;
    font-weight: 500;
    color: var(--color-text-muted);
    background: var(--color-bg-alt);
    padding: 2px 10px;
    border-radius: 12px;
  }
}

.link-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 10px;
}
.map-link {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 11px 16px;
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: 10px;
  font-size: 14px;
  color: #1f2937;
  transition: all 0.2s var(--ease);
  .ml-dot {
    width: 5px;
    height: 5px;
    border-radius: 50%;
    background: #9ca3af;
    flex-shrink: 0;
    transition: all 0.2s var(--ease);
  }
  .ml-count {
    margin-left: auto;
    font-size: 11px;
    color: #6b7280;
    background: #f3f4f6;
    padding: 1px 8px;
    border-radius: 10px;
  }
  &:hover {
    border-color: var(--color-primary);
    color: var(--color-primary);
    transform: translateY(-2px);
    box-shadow: var(--shadow-sm);
    .ml-dot { background: var(--color-primary); transform: scale(1.5); }
  }
}

.tag-cloud {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.tag-chip {
  font-size: 13px;
  padding: 6px 14px;
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: 16px;
  color: #374151;
  transition: all 0.2s var(--ease);
  &:hover {
    border-color: var(--color-primary);
    color: var(--color-primary);
    transform: translateY(-2px);
  }
}

.article-links {
  list-style: none;
  columns: 2;
  column-gap: 32px;
  li {
    break-inside: avoid;
    border-bottom: 1px dashed var(--color-border-light);
  }
}
.art-link {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  font-size: 14px;
  color: var(--color-text);
  transition: all 0.2s var(--ease);
  .art-date {
    font-family: var(--font-mono);
    font-size: 11px;
    color: var(--color-text-muted);
    flex-shrink: 0;
  }
  .art-title {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-family: var(--font-serif);
  }
  &:hover {
    padding-left: 6px;
    .art-title { color: var(--color-primary); }
  }
}

.empty-tip {
  font-size: 13px;
  color: var(--color-text-muted);
  font-style: italic;
  font-family: var(--font-serif);
}

.raw-row {
  margin-top: 8px;
  padding-top: 24px;
  border-top: 1px dashed var(--color-border-light);
  text-align: center;
}
.raw-link {
  font-size: 12.5px;
  color: var(--color-text-muted);
  transition: color 0.2s var(--ease);
  &:hover { color: var(--color-primary); }
}

@media (max-width: 720px) {
  .hero-title { font-size: 32px; letter-spacing: 8px; }
  .article-links { columns: 1; }
}
</style>
