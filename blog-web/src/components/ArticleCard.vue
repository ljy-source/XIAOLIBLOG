<template>
  <article class="article-card" :class="`card-${layout}`" @click="handleClick">
    <div class="card-cover" v-if="layout !== 'mini'">
      <div class="cover-img" :style="coverStyle">
        <div class="cover-pattern">
          <span class="pattern-text">{{ article.categoryName || '随笔' }}</span>
        </div>
        <div class="cover-overlay"></div>
        <div class="cover-deco-line"></div>
        <span v-if="article.categoryName" class="cover-cat">
          {{ article.categoryName }}
        </span>
        <div v-if="article.isTop" class="cover-badge top">
          <el-icon><Top /></el-icon>
          <span>置顶</span>
        </div>
        <div v-else-if="article.isFeatured" class="cover-badge feat">
          <el-icon><Star /></el-icon>
          <span>精选</span>
        </div>
      </div>
    </div>
    <div class="card-body">
      <h3 class="card-title">{{ article.title }}</h3>
      <p v-if="layout !== 'mini' && article.summary" class="card-summary">
        {{ article.summary }}
      </p>
      <div class="card-meta">
        <span class="meta-author">
          <el-icon><User /></el-icon>
          {{ article.authorName || article.nickname || '佚名' }}
        </span>
        <span class="meta-date">{{ formatDate(article.publishTime || article.createTime) }}</span>
        <template v-if="layout !== 'mini'">
          <span class="meta-views" v-if="article.viewCount !== undefined">
            <el-icon><View /></el-icon>
            {{ formatNumber(article.viewCount) }}
          </span>
          <span class="meta-likes" v-if="article.likeCount !== undefined">
            <el-icon><Star /></el-icon>
            {{ formatNumber(article.likeCount) }}
          </span>
          <span class="meta-comments" v-if="article.commentCount !== undefined">
            <el-icon><ChatDotRound /></el-icon>
            {{ article.commentCount || 0 }}
          </span>
          <span class="meta-time" v-if="readMinutes">
            <el-icon><Timer /></el-icon>
            {{ readMinutes }} 分钟
          </span>
        </template>
      </div>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { formatDate, formatNumber } from '@/utils/format'
import { User, View, Star, ChatDotRound, Top, Timer } from '@element-plus/icons-vue'

const props = defineProps({
  article: { type: Object, required: true },
  layout: { type: String, default: 'default' } // default | horizontal | mini
})

const router = useRouter()

const gradients = [
  'linear-gradient(135deg, #c44536 0%, #e8c39e 100%)',
  'linear-gradient(135deg, #1a1a2e 0%, #4a6c8c 100%)',
  'linear-gradient(135deg, #4a7c59 0%, #c89b3c 100%)',
  'linear-gradient(135deg, #c89b3c 0%, #e8c39e 100%)',
  'linear-gradient(135deg, #2d2d44 0%, #c44536 100%)',
  'linear-gradient(135deg, #6b6b7b 0%, #e8c39e 100%)',
  'linear-gradient(135deg, #5e7356 0%, #e3b76a 100%)',
  'linear-gradient(135deg, #9c2e23 0%, #c89b3c 100%)'
]

const coverStyle = computed(() => {
  if (props.article.coverImage) {
    return { backgroundImage: `url(${props.article.coverImage})` }
  }
  const idx = (props.article.id || 0) % gradients.length
  return { backgroundImage: gradients[idx] }
})

// 估算阅读时间（按每分钟 300 字）
const readMinutes = computed(() => {
  const content = props.article.content || props.article.summary || ''
  if (!content) return 0
  const chars = content.length
  return Math.max(1, Math.ceil(chars / 300))
})

function handleClick() {
  router.push(`/article/${props.article.id}`)
}
</script>

<style lang="scss" scoped>
.article-card {
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  overflow: hidden;
  cursor: pointer;
  transition: all 0.4s var(--ease-out);
  display: flex;
  flex-direction: column;
  position: relative;
  box-shadow: var(--shadow-sm);

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: var(--paper-noise);
    background-size: 180px;
    opacity: 0.25;
    pointer-events: none;
    mix-blend-mode: multiply;
    z-index: 0;
  }

  &:hover {
    transform: translateY(-5px);
    box-shadow: var(--shadow-lg);
    border-color: var(--color-accent);

    .cover-img {
      transform: scale(1.08);
    }
    .cover-deco-line {
      width: 80%;
    }
    .cover-pattern .pattern-text {
      letter-spacing: 4px;
      opacity: 0.5;
    }
    .card-title {
      color: var(--color-primary);
    }
    .card-arrow {
      transform: translateX(0);
      opacity: 1;
    }
  }
}

.card-cover {
  position: relative;
  width: 100%;
  aspect-ratio: 16 / 9;
  overflow: hidden;
}

.cover-img {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
  transition: transform 0.7s var(--ease-out);
}

.cover-pattern {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  pointer-events: none;
  .pattern-text {
    font-family: var(--font-serif);
    font-size: 56px;
    color: rgba(255, 255, 255, 0.18);
    letter-spacing: 2px;
    font-weight: 700;
    transition: all 0.5s var(--ease-out);
    user-select: none;
  }
}

.cover-overlay {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(180deg, transparent 30%, rgba(26, 26, 46, 0.6) 100%),
    linear-gradient(45deg, rgba(196, 69, 54, 0.05) 0%, transparent 50%);
}

.cover-deco-line {
  position: absolute;
  bottom: 0;
  left: 0;
  height: 3px;
  width: 0;
  background: linear-gradient(90deg, var(--color-accent), var(--color-primary));
  transition: width 0.6s var(--ease-out);
  z-index: 2;
}

.cover-cat {
  position: absolute;
  top: 14px;
  left: 14px;
  background: rgba(255, 255, 255, 0.92);
  color: var(--color-ink);
  font-size: 11px;
  padding: 4px 12px;
  border-radius: 14px;
  font-weight: 500;
  letter-spacing: 0.5px;
  backdrop-filter: blur(4px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  z-index: 2;
}

.cover-badge {
  position: absolute;
  top: 14px;
  right: 14px;
  display: flex;
  align-items: center;
  gap: 3px;
  font-size: 11px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 14px;
  letter-spacing: 1px;
  backdrop-filter: blur(4px);
  z-index: 2;

  &.top {
    background: rgba(196, 69, 54, 0.95);
    color: #fff;
  }
  &.feat {
    background: rgba(200, 155, 60, 0.95);
    color: #fff;
  }
}

.card-body {
  padding: 20px 24px 18px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  flex: 1;
  position: relative;
  z-index: 1;
}

.card-title {
  font-family: var(--font-serif);
  font-size: 18px;
  font-weight: 600;
  color: var(--color-ink);
  line-height: 1.45;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  letter-spacing: 0.5px;
  transition: color 0.25s var(--ease-out);
}

.card-summary {
  font-size: 13px;
  line-height: 1.75;
  color: var(--color-text-secondary);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
  font-size: 12px;
  color: var(--color-text-muted);
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px dashed var(--color-border-light);

  span {
    display: inline-flex;
    align-items: center;
    gap: 4px;
  }

  .el-icon {
    font-size: 13px;
    opacity: 0.7;
  }

  .meta-author {
    color: var(--color-ink-soft);
    font-weight: 500;
  }
}

.card-horizontal {
  flex-direction: row;
  .card-cover {
    width: 240px;
    flex-shrink: 0;
    aspect-ratio: auto;
  }
  .card-body {
    flex: 1;
  }
  .card-title {
    font-size: 18px;
  }
}

.card-mini {
  flex-direction: row;
  gap: 14px;
  padding: 14px 4px;
  align-items: center;
  background: none !important;
  border: none !important;
  box-shadow: none !important;
  border-radius: 0;

  &::before { display: none; }

  &:hover {
    transform: none;
    box-shadow: none;
    background: var(--color-bg-alt) !important;
    border-radius: var(--radius-md);
    padding: 14px;
  }

  .card-title {
    font-size: 14px;
    -webkit-line-clamp: 1;
    font-weight: 500;
  }
  .card-meta {
    margin-top: 6px;
    padding-top: 0;
    border-top: none;
    gap: 10px;
    font-size: 11px;
  }
}

@media (max-width: 720px) {
  .card-horizontal {
    flex-direction: column;
    .card-cover {
      width: 100%;
      aspect-ratio: 16 / 9;
    }
  }
}
</style>
