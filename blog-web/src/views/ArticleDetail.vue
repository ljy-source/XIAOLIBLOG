<template>
  <div class="article-detail-page">
    <!-- 阅读进度条 -->
    <div class="reading-progress" :style="{ width: progress + '%' }"></div>

    <div v-if="loading" class="container">
      <div class="skeleton-wrap">
        <el-skeleton :rows="3" animated style="margin-bottom: 32px;" />
        <el-skeleton :rows="10" animated />
      </div>
    </div>

    <div v-else-if="!article" class="container empty-wrap">
      <div class="empty-card">
        <div class="empty-mark">{{ emptyMark }}</div>
        <h3 class="empty-title">{{ emptyTitle }}</h3>
        <p class="empty-desc">{{ emptyDesc }}</p>
        <el-button type="primary" round @click="$router.push('/')">返回首页</el-button>
      </div>
    </div>

    <div v-else class="container article-wrap">
      <article class="article-main fade-in-up">
        <!-- 文章顶部装饰条 -->
        <div class="article-top-deco">
          <span class="deco-line"></span>
          <span class="deco-dot"></span>
          <span class="deco-line short"></span>
        </div>

        <!-- 预览横幅：作者本人查看自己尚未公开的草稿/待审核文章 -->
        <div v-if="isPreview" class="preview-banner" :class="{ 'is-draft': article?.status === 0 }">
          <el-icon class="pb-icon">
            <Lock v-if="article?.status === 3" />
            <View v-else />
          </el-icon>
          <div class="pb-text">
            <strong>预览模式</strong>
            <span v-if="article?.status === 3"> · 文章正在等待审核，仅你本人可见</span>
            <span v-else> · 这是你的草稿，尚未发布，仅你本人可见</span>
          </div>
        </div>

        <header class="article-header">
          <div class="article-cat">
            <router-link v-if="article.categoryId" :to="`/category/${article.categoryId}`">
              <span class="cat-line"></span>
              {{ article.categoryName || '随笔' }}
            </router-link>
            <span v-else>
              <span class="cat-line"></span> 随笔
            </span>
          </div>
          <h1 class="article-title">{{ article.title }}</h1>
          <div class="article-meta">
            <span class="meta-item">
              <el-icon><User /></el-icon>
              {{ article.authorName || article.nickname || '佚名' }}
            </span>
            <span class="meta-sep">·</span>
            <span class="meta-item">
              <el-icon><Calendar /></el-icon>
              {{ formatDate(article.publishTime || article.createTime, 'YYYY年M月D日') }}
            </span>
            <span class="meta-sep">·</span>
            <span class="meta-item">
              <el-icon><Timer /></el-icon>
              {{ readMinutes }} 分钟
            </span>
            <span class="meta-sep">·</span>
            <span class="meta-item">
              <el-icon><View /></el-icon>
              {{ formatNumber(article.viewCount) }} 阅读
            </span>
            <span class="meta-sep">·</span>
            <span class="meta-item">
              <el-icon><ChatDotRound /></el-icon>
              {{ article.commentCount || 0 }} 评论
            </span>
          </div>
        </header>

        <!-- 作者信息 + 关注 -->
        <div class="article-author" v-if="article.userId">
          <router-link :to="`/user/${article.userId}`" class="author-link">
            <el-avatar :size="44" :src="authorAvatarSrc" :key="authorAvatarSrc" @error="onAuthorAvatarError" />
            <div class="author-meta">
              <span class="author-name">{{ article.authorName || '佚名' }}</span>
              <span class="author-stats">{{ formatNumber(followStats.followers) }} 粉丝 · {{ formatNumber(followStats.following) }} 关注</span>
            </div>
          </router-link>
          <el-button
            v-if="userStore.isLoggedIn && article.userId !== userStore.userInfo?.id"
            :type="following ? 'default' : 'primary'"
            size="small"
            round
            :loading="followLoading"
            @click="toggleFollowAuthor"
          >
            <el-icon v-if="!following"><Plus /></el-icon>
            {{ following ? '已关注' : '关注' }}
          </el-button>
        </div>

        <div class="article-cover" v-if="article.coverImage">
          <img :src="article.coverImage" :alt="article.title" />
        </div>

        <div class="article-body" v-if="article.type === 0">
          <MarkdownView :content="article.htmlContent || article.content" />
        </div>

        <!-- 图片帖子：多图展示 -->
        <div
          class="article-images"
          v-else-if="article.type === 1 && displayImages.length"
        >
          <img
            v-for="(img, i) in displayImages"
            :key="i"
            loading="lazy"
            :src="img"
            class="article-image"
            :alt="`${article.title} - 图 ${i + 1}`"
          />
        </div>

        <!-- 视频帖子：视频播放器 -->
        <div class="article-video" v-else-if="article.type === 2 && article.videoUrl">
          <video
            :src="article.videoUrl"
            controls
            class="article-video-el"
            :poster="article.coverImage || ''"
          ></video>
        </div>

        <div class="article-tags" v-if="article.tags && article.tags.length">
          <el-icon><CollectionTag /></el-icon>
          <router-link
            v-for="t in article.tags"
            :key="t.id"
            :to="`/tag/${t.id}`"
            class="tag-link"
          >
            #{{ t.name }}
          </router-link>
        </div>

        <!-- 文章目录（TOC） — 仅对长文(文字帖子)显示 -->
        <div v-if="tocItems.length > 1" class="article-toc">
          <div class="toc-title">
            <el-icon><List /></el-icon>
            文章目录
          </div>
          <ul class="toc-list">
            <li v-for="item in tocItems" :key="item.id" class="toc-item" :class="{ active: activeTocId === item.id }">
              <a :href="'#' + item.id" @click.prevent="scrollToToc(item.id)">{{ item.text }}</a>
            </li>
          </ul>
        </div>

        <!-- 相关推荐 -->
        <div v-if="relatedArticles.length" class="article-related">
          <div class="related-title">
            <el-icon><Connection /></el-icon>
            相关推荐
          </div>
          <div class="related-list">
            <router-link v-for="ra in relatedArticles" :key="ra.id" :to="`/article/${ra.id}`" class="related-item">
              <span class="ri-title">{{ ra.title }}</span>
              <span class="ri-meta">{{ formatDate(ra.publishTime || ra.createTime, 'YYYY/M/D') }} · {{ formatNumber(ra.viewCount) }} 阅读</span>
            </router-link>
          </div>
        </div>

        <div class="article-actions" v-if="!isPreview">
          <el-button
            :type="article.liked ? 'danger' : 'default'"
            round
            size="large"
            @click="handleLike"
          >
            <el-icon><Star /></el-icon>
            <span v-if="article.liked">已点赞</span>
            <span v-else>点赞</span>
            <span class="num">({{ article.likeCount ?? 0 }})</span>
          </el-button>
          <el-button
            :type="article.collected ? 'warning' : 'default'"
            round
            size="large"
            @click="handleCollect"
          >
            <el-icon><Collection /></el-icon>
            <span v-if="article.collected">已收藏</span>
            <span v-else>收藏</span>
            <span class="num">({{ article.collectCount ?? 0 }})</span>
          </el-button>
          <el-button round size="large" @click="copyLink">
            <el-icon><Share /></el-icon> 分享
          </el-button>
        </div>

        <div class="article-prev-next">
          <router-link
            v-if="article.prevId"
            :to="`/article/${article.prevId}`"
            class="pn-item prev"
          >
            <span class="pn-label">
              <el-icon><ArrowLeft /></el-icon> 上一篇
            </span>
            <span class="pn-title">{{ article.prevTitle }}</span>
          </router-link>
          <span v-else class="pn-item disabled">
            <span class="pn-label">
              <el-icon><ArrowLeft /></el-icon> 上一篇
            </span>
            <span class="pn-title">没有了</span>
          </span>

          <router-link
            v-if="article.nextId"
            :to="`/article/${article.nextId}`"
            class="pn-item next"
          >
            <span class="pn-label">
              下一篇 <el-icon><ArrowRight /></el-icon>
            </span>
            <span class="pn-title">{{ article.nextTitle }}</span>
          </router-link>
          <span v-else class="pn-item disabled">
            <span class="pn-label">
              下一篇 <el-icon><ArrowRight /></el-icon>
            </span>
            <span class="pn-title">没有了</span>
          </span>
        </div>
      </article>

      <!-- 评论区 -->
      <section class="comments-section fade-in-up" v-if="!isPreview">
        <div class="section-title">
          <div>
            <span class="title-text">评论</span>
            <span class="title-en">COMMENTS ({{ commentTotal }})</span>
          </div>
        </div>

        <div class="comment-form">
          <el-input
            v-model="newComment"
            type="textarea"
            :rows="4"
            :maxlength="2000"
            show-word-limit
            placeholder="留下你的想法，与作者对话…"
            :disabled="!userStore.isLoggedIn"
          />
          <div class="form-bottom">
            <span v-if="!userStore.isLoggedIn" class="login-tip">
              <el-icon><InfoFilled /></el-icon>
              请先
              <router-link to="/login" class="link">登录</router-link>
              后再评论
            </span>
            <span v-else class="login-tip">
              <el-avatar :size="22" :src="userStore.avatar" />
              以「{{ userStore.nickname }}」的身份发布
            </span>
            <el-button
              type="primary"
              :disabled="!newComment.trim() || !userStore.isLoggedIn"
              :loading="submitting"
              @click="submitNewComment"
            >
              发布评论
            </el-button>
          </div>
        </div>

        <div class="comment-list">
          <div v-for="c in comments" :key="c.id" class="comment-thread">
            <CommentItem :comment="c" :article-author-id="article?.userId" @reply="onReply" @refresh="loadComments" />
            <div v-if="c.children && c.children.length" class="comment-children">
              <CommentItem
                v-for="child in c.children"
                :key="child.id"
                :comment="child"
                :article-author-id="article?.userId"
                is-child
                @reply="onReply"
                @refresh="loadComments"
              />
            </div>
          </div>
          <el-empty v-if="!comments.length && !loadingComments" description="还没有人评论过，快来抢沙发吧 ✨" />
          <div v-if="comments.length < commentTotal && !loadingComments" class="load-more-wrap">
            <el-button type="primary" round @click="loadMoreComments" :loading="loadingMore">
              <el-icon><ArrowDown /></el-icon> 加载更多评论
            </el-button>
            <span class="load-more-info">已显示 {{ comments.length }} / {{ commentTotal }} 条</span>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getArticleDetail, getRelatedArticles } from '@/api/article'
import { likeArticle, collectArticle } from '@/api/interact'
import { getComments, getCommentsPage, postComment } from '@/api/comment'
import { getFollowStatus, toggleFollow, getFollowStats } from '@/api/follow'
import { searchArticles } from '@/api/search'
import { formatDate, formatNumber, utf8ToBase64 } from '@/utils/format'
import { setPageMeta } from '@/utils/meta'
import MarkdownView from '@/components/MarkdownView.vue'
import CommentItem from '@/components/CommentItem.vue'
import {
  User,
  Calendar,
  View,
  Lock,
  ChatDotRound,
  CollectionTag,
  Star,
  Collection,
  Share,
  ArrowLeft,
  ArrowRight,
  ArrowDown,
  InfoFilled,
  Timer,
  List,
  Connection,
  Plus
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const article = ref(null)
// 预览模式：作者本人查看自己尚未公开发布的草稿/待审核文章
const isPreview = ref(false)
const comments = ref([])
const commentTotal = ref(0)
const commentPage = ref(1)
const loading = ref(true)
const loadingComments = ref(false)
const loadingMore = ref(false)
const newComment = ref('')
const submitting = ref(false)
const relatedArticles = ref([])
const tocItems = ref([])
const activeTocId = ref('')

// 关注状态
const following = ref(false)
const followLoading = ref(false)
const followStats = reactive({ followers: 0, following: 0 })

const defaultAvatar =
  'data:image/svg+xml;base64,' +
  utf8ToBase64(
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40"><rect width="40" height="40" rx="20" fill="#e8c39e"/><text x="20" y="26" text-anchor="middle" font-family="serif" font-size="16" font-weight="600" fill="#1a1a2e">游</text></svg>`
  )

// 作者头像：过滤被墙外链(dicebear) 与空值，加载失败时回退到默认文字头像，避免显示小人占位
const authorAvatarSrc = ref(defaultAvatar)
watch(
  () => article.value?.authorAvatar,
  (v) => {
    authorAvatarSrc.value = !v || v.includes('dicebear.com') ? defaultAvatar : v
  },
  { immediate: true }
)
function onAuthorAvatarError() {
  authorAvatarSrc.value = defaultAvatar
}

// 图片帖子：封面已是第一张图时，画廊里去掉它避免重复展示
const displayImages = computed(() => {
  if (article.value?.type !== 1) return []
  const imgs = article.value.images || []
  if (imgs.length && article.value.coverImage && imgs[0] === article.value.coverImage) {
    return imgs.slice(1)
  }
  return imgs
})
const replyTo = ref(null)
const replyTopId = ref(null)
const progress = ref(0)

const readMinutes = computed(() => {
  if (!article.value?.content) return 1
  return Math.max(1, Math.ceil(article.value.content.length / 400))
})

// 区分空状态：404(真删除) / 草稿(未发布) / 无权限(待审核)
const emptyMark = computed(() => {
  if (articleError.value === 'draft') return '📝'
  if (articleError.value === 'pending_review') return '🔒'
  return '404'
})
const emptyTitle = computed(() => {
  if (articleError.value === 'draft') return '这篇文章仍在创作中'
  if (articleError.value === 'pending_review') return '这篇文章正在等待审核'
  return '这篇文章已不在书架上'
})
const emptyDesc = computed(() => {
  if (articleError.value === 'draft') return '作者还没发布它，请过段时间再来看看。'
  if (articleError.value === 'pending_review') return '内容正在审核中，审核通过后即可阅读。'
  return '它可能已删除，或地址有误。请返回首页继续浏览。'
})
const articleError = ref('')

async function loadArticle() {
  const id = route.params.id
  loading.value = true
  try {
    const data = await getArticleDetail(id)
    article.value = data
    isPreview.value = !!data.preview
    // 注入 OG / Twitter Card 元信息，提升社交分享预览体验
    setPageMeta({
      title: data.title,
      description: data.summary,
      image: data.coverImage,
      url: `${window.location.origin}/article/${id}`
    })
    // 加载完文章后提取 TOC 和相关推荐
    extractToc()
    loadRelatedArticles()
    loadFollowInfo()
  } catch (e) {
    article.value = null
    isPreview.value = false
    // 从 error 对象中提取 errorCode 以区分不同非发布状态
    if (e?.errorCode) {
      articleError.value = e.errorCode
    }
  } finally {
    loading.value = false
    window.scrollTo({ top: 0, behavior: 'smooth' })
    await nextTick()
    setTimeout(() => updateProgress(), 200)
  }
}

// 从渲染后的 HTML 中提取 h2/h3 标题作为 TOC
function extractToc() {
  if (!article.value || article.value.type !== 0) {
    tocItems.value = []
    return
  }
  nextTick(() => {
    const body = document.querySelector('.article-body')
    if (!body) { tocItems.value = []; return }
    const headings = body.querySelectorAll('h2, h3')
    const items = []
    headings.forEach((h, i) => {
      const id = 'toc-' + i
      h.id = id
      items.push({ id, text: h.textContent, level: h.tagName === 'H2' ? 2 : 3 })
    })
    tocItems.value = items
  })
}

// 加载相关推荐文章（基于标签共现，而非标题分词）
async function loadRelatedArticles() {
  if (!article.value) return
  try {
    const data = await getRelatedArticles(article.value.id, 5)
    relatedArticles.value = (data || [])
      .filter((a) => a.id !== article.value.id)
      .slice(0, 4)
  } catch (e) {
    relatedArticles.value = []
  }
}

// 加载作者关注信息（统计始终加载；关注状态仅登录后加载）
async function loadFollowInfo() {
  const authorId = article.value?.userId
  if (!authorId) return
  try {
    const stats = await getFollowStats(authorId)
    followStats.followers = stats?.followers ?? 0
    followStats.following = stats?.following ?? 0
  } catch (e) {
    /* ignore */
  }
  if (userStore.isLoggedIn && userStore.userInfo?.id !== authorId) {
    try {
      const st = await getFollowStatus(authorId)
      following.value = !!st?.following
    } catch (e) {
      /* ignore */
    }
  }
}

async function toggleFollowAuthor() {
  const authorId = article.value?.userId
  if (!authorId) return
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  followLoading.value = true
  try {
    const res = await toggleFollow(authorId)
    following.value = !!res?.following
    ElMessage.success(following.value ? '已关注' : '已取消关注')
    const stats = await getFollowStats(authorId)
    followStats.followers = stats?.followers ?? followStats.followers
  } catch (e) {
    /* ignore */
  } finally {
    followLoading.value = false
  }
}

function scrollToToc(id) {
  const el = document.getElementById(id)
  if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
  activeTocId.value = id
}

async function loadComments() {
  const id = route.params.id
  if (isPreview.value) {
    comments.value = []
    commentTotal.value = 0
    return
  }
  loadingComments.value = true
  commentPage.value = 1
  try {
    const data = await getCommentsPage(id, 1, 10)
    comments.value = data?.list || []
    commentTotal.value = data?.total || 0
  } catch (e) {
    comments.value = []
    commentTotal.value = 0
  } finally {
    loadingComments.value = false
  }
}

async function loadMoreComments() {
  const id = route.params.id
  loadingMore.value = true
  commentPage.value++
  try {
    const data = await getCommentsPage(id, commentPage.value, 10)
    const newComments = data?.list || []
    comments.value = [...comments.value, ...newComments]
    commentTotal.value = data?.total || commentTotal.value
  } catch (e) {
    commentPage.value--
  } finally {
    loadingMore.value = false
  }
}

function updateProgress() {
  const doc = document.documentElement
  const total = doc.scrollHeight - window.innerHeight
  if (total <= 0) {
    progress.value = 0
    return
  }
  const cur = window.scrollY
  progress.value = Math.min(100, Math.max(0, (cur / total) * 100))
}

function onScroll() {
  updateProgress()
  // header 阴影
  const header = document.querySelector('.app-header')
  if (header) {
    if (window.scrollY > 12) header.classList.add('scrolled')
    else header.classList.remove('scrolled')
  }
}

async function handleLike() {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    const res = await likeArticle(article.value.id)
    article.value.liked = res.liked
    // 服务端只保证“是否点赞”状态准确；计数的增减在本地完成，
    // 避免服务端去规范化字段 like_count 与 like_collect 实际记录不同步导致的跳变(如 23→1→空)
    const delta = res.liked ? 1 : -1
    article.value.likeCount = Math.max(0, (article.value.likeCount ?? 0) + delta)
  } catch (e) {/* error handled */}
}

async function handleCollect() {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    const res = await collectArticle(article.value.id)
    article.value.collected = res.collected
    const delta = res.collected ? 1 : -1
    article.value.collectCount = Math.max(0, (article.value.collectCount ?? 0) + delta)
  } catch (e) {/* error handled */}
}

function copyLink() {
  const url = window.location.href
  if (navigator.clipboard) {
    navigator.clipboard.writeText(url)
      .then(() => ElMessage.success('链接已复制'))
      .catch(() => ElMessage.error('复制失败'))
  } else {
    ElMessage.info(url)
  }
}

function onReply(comment) {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  replyTo.value = comment
  // 评论仅两级：回复始终挂到顶层评论ID，避免嵌套回复查询不到
  replyTopId.value = (comment.parentId && comment.parentId !== 0) ? comment.parentId : comment.id
  newComment.value = `@${comment.nickname} `
  document.querySelector('.comment-form')?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

async function submitNewComment() {
  const text = (newComment.value || '').trim()
  if (!text) return
  if (text.length > 2000) {
    ElMessage.warning('评论内容过长，请控制在 2000 字以内')
    return
  }
  submitting.value = true
  try {
    await postComment({
      articleId: article.value.id,
      parentId: replyTopId.value,
      replyUserId: replyTo.value ? replyTo.value.userId : null,
      replyNickname: replyTo.value ? replyTo.value.nickname : null,
      content: text
    })
    ElMessage.success('评论成功')
    newComment.value = ''
    replyTo.value = null
    replyTopId.value = null
    await loadComments()
  } catch (e) {/* error handled */}
  finally {
    submitting.value = false
  }
}

watch(
  () => route.params.id,
  () => {
    replyTo.value = null
    replyTopId.value = null
    newComment.value = ''
    loadArticle()
    loadComments()
  }
)

onMounted(() => {
  loadArticle()
  loadComments()
  window.addEventListener('scroll', onScroll, { passive: true })
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
})
</script>

<style lang="scss" scoped>
.article-detail-page {
  padding: 32px 0 48px;
  position: relative;
}

.reading-progress {
  position: fixed;
  top: 0;
  left: 0;
  height: 3px;
  background: linear-gradient(90deg, var(--color-primary), var(--color-gold), var(--color-accent));
  z-index: var(--z-progress);
  transition: width 0.1s linear;
  box-shadow: 0 2px 8px rgba(196, 69, 54, 0.3);
}

.skeleton-wrap {
  max-width: 880px;
  margin: 60px auto;
  padding: 48px;
  background: var(--color-paper);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  position: relative;
  overflow: hidden;
  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: var(--paper-noise);
    background-size: 200px;
    opacity: 0.35;
    pointer-events: none;
    mix-blend-mode: multiply;
  }
}

.article-wrap {
  max-width: 880px;
}

.empty-wrap {
  padding: 80px 0;
  display: flex;
  justify-content: center;
}
.empty-card {
  text-align: center;
  background: var(--color-paper);
  padding: 60px 80px;
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  .empty-mark {
    font-family: var(--font-display);
    font-size: 96px;
    font-weight: 700;
    background: linear-gradient(135deg, var(--color-primary), var(--color-gold));
    -webkit-background-clip: text;
    background-clip: text;
    -webkit-text-fill-color: transparent;
    line-height: 1;
    letter-spacing: 4px;
  }
  .empty-title {
    font-family: var(--font-serif);
    font-size: 22px;
    color: var(--color-ink);
    margin: 16px 0 8px;
  }
  .empty-desc {
    color: var(--color-text-muted);
    margin-bottom: 24px;
  }
}

.article-main {
  background: linear-gradient(180deg, var(--color-paper) 0%, var(--color-paper-warm) 100%);
  border-radius: var(--radius-lg);
  padding: 56px 64px 48px;
  border: 1px solid var(--color-border-light);
  box-shadow: var(--shadow-md);
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: var(--paper-noise);
    background-size: 200px;
    opacity: 0.35;
    pointer-events: none;
    mix-blend-mode: multiply;
  }

  > * {
    position: relative;
    z-index: 1;
  }
}

.article-top-deco {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  margin-bottom: 28px;
  .deco-line {
    width: 60px;
    height: 1px;
    background: linear-gradient(90deg, transparent, var(--color-primary), transparent);
    &.short {
      width: 30px;
    }
  }
  .deco-dot {
    width: 6px;
    height: 6px;
    background: var(--color-primary);
    border-radius: 50%;
    box-shadow: 0 0 0 4px rgba(196, 69, 54, 0.15);
  }
}

.preview-banner {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 28px;
  padding: 12px 18px;
  border-radius: var(--radius-md);
  background: rgba(230, 162, 60, 0.12);
  border: 1px solid rgba(230, 162, 60, 0.4);
  color: #b8740a;
  font-size: 13.5px;
  line-height: 1.5;
  &.is-draft {
    background: rgba(144, 147, 153, 0.12);
    border-color: rgba(144, 147, 153, 0.4);
    color: #6b6e76;
  }
  .pb-icon {
    font-size: 18px;
    flex-shrink: 0;
  }
  .pb-text strong {
    font-weight: 600;
  }
}

.article-header {
  text-align: center;
  margin-bottom: 36px;
  padding-bottom: 28px;
  border-bottom: 1px dashed var(--color-border);
}

.article-cat {
  font-size: 13px;
  color: var(--color-primary);
  letter-spacing: 3px;
  margin-bottom: 18px;
  font-weight: 500;
  text-transform: uppercase;
  a {
    color: var(--color-primary);
    display: inline-flex;
    align-items: center;
    gap: 8px;
  }
  .cat-line {
    display: inline-block;
    width: 16px;
    height: 1px;
    background: var(--color-primary);
  }
}

.article-title {
  font-family: var(--font-serif);
  font-size: 38px;
  font-weight: 700;
  color: var(--color-ink);
  line-height: 1.4;
  margin-bottom: 22px;
  letter-spacing: 1.5px;
  text-shadow: 0 1px 0 rgba(255, 255, 255, 0.6);
}

.article-meta {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  gap: 4px;
  font-size: 13px;
  color: var(--color-text-muted);
  font-family: var(--font-serif);
  letter-spacing: 0.5px;

  .meta-item {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 0 4px;
  }
  .meta-sep {
    color: var(--color-border);
  }
}

.article-cover {
  margin: 0 0 36px;
  border-radius: var(--radius-md);
  overflow: hidden;
  box-shadow: var(--shadow-md);
  img {
    width: 100%;
    display: block;
  }
}

.article-author {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 24px;
  padding: 16px 20px;
  border-radius: var(--radius-md);
  background: var(--color-bg-alt);
  border: 1px solid var(--color-border-light);

  .author-link {
    display: flex;
    align-items: center;
    gap: 12px;
    text-decoration: none;
    min-width: 0;

    .author-meta {
      display: flex;
      flex-direction: column;
      line-height: 1.3;
      min-width: 0;
    }
    .author-name {
      font-family: var(--font-serif);
      font-size: 15px;
      font-weight: 600;
      color: var(--color-ink);
    }
    .author-stats {
      font-size: 12px;
      color: var(--color-text-muted);
      margin-top: 2px;
    }
  }
}

.article-body {
  font-family: var(--font-serif);
  font-size: 16.5px;
  line-height: 1.9;
  color: var(--color-text);
  letter-spacing: 0.3px;
}

.article-images {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  margin-bottom: 28px;

  .article-image {
    width: 100%;
    max-height: 440px;
    object-fit: cover;
    border-radius: var(--radius-md);
    display: block;
    background: var(--color-bg-alt);
    transition: transform 0.3s var(--ease);

    &:hover {
      transform: scale(1.02);
    }
  }
}

.article-video {
  margin-bottom: 28px;

  .article-video-el {
    width: 100%;
    max-height: 540px;
    border-radius: var(--radius-md);
    background: #000;
    display: block;
  }
}

.article-tags {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 40px;
  padding-top: 24px;
  border-top: 1px solid var(--color-border-light);
  font-size: 13px;
  color: var(--color-text-muted);

  .tag-link {
    color: var(--color-primary);
    padding: 4px 12px;
    background: rgba(196, 69, 54, 0.08);
    border: 1px solid rgba(196, 69, 54, 0.18);
    border-radius: 14px;
    transition: all 0.2s var(--ease-out);
    font-family: var(--font-sans);
    &:hover {
      background: var(--color-primary);
      color: #fff;
      transform: translateY(-1px);
    }
  }
}

.article-actions {
  display: flex;
  justify-content: center;
  gap: 14px;
  margin-top: 32px;
  padding: 28px 0;
  border-top: 1px dashed var(--color-border);
  border-bottom: 1px dashed var(--color-border);

  .num {
    margin-left: 2px;
  }
}

.article-toc {
  margin-top: 32px;
  padding: 20px 24px;
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-md);
  background: var(--color-bg-alt);

  .toc-title {
    display: flex;
    align-items: center;
    gap: 6px;
    font-family: var(--font-serif);
    font-size: 14px;
    font-weight: 600;
    color: var(--color-ink);
    letter-spacing: 1px;
    margin-bottom: 12px;
    padding-bottom: 8px;
    border-bottom: 1px dashed var(--color-border-light);
  }

  .toc-list {
    list-style: none;
    padding: 0;
    margin: 0;
  }

  .toc-item {
    padding: 4px 0;
    font-size: 13px;
    a {
      color: var(--color-text-secondary);
      text-decoration: none;
      transition: color 0.2s;
      &:hover { color: var(--color-primary); }
    }
    &.active a {
      color: var(--color-primary);
      font-weight: 500;
    }
  }
}

.article-related {
  margin-top: 32px;
  padding: 20px 24px;
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-md);
  background: var(--color-bg-alt);

  .related-title {
    display: flex;
    align-items: center;
    gap: 6px;
    font-family: var(--font-serif);
    font-size: 14px;
    font-weight: 600;
    color: var(--color-ink);
    letter-spacing: 1px;
    margin-bottom: 12px;
    padding-bottom: 8px;
    border-bottom: 1px dashed var(--color-border-light);
  }

  .related-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .related-item {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 8px 12px;
    border-radius: 8px;
    transition: background 0.2s;
    text-decoration: none;

    &:hover {
      background: rgba(196, 69, 54, 0.06);
      .ri-title { color: var(--color-primary); }
    }

    .ri-title {
      font-family: var(--font-serif);
      font-size: 14px;
      color: var(--color-ink);
      font-weight: 500;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      flex: 1;
      min-width: 0;
    }

    .ri-meta {
      font-size: 12px;
      color: var(--color-text-muted);
      flex-shrink: 0;
      margin-left: 8px;
    }
  }
}

.article-prev-next {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-top: 28px;

  .pn-item {
    display: flex;
    flex-direction: column;
    gap: 4px;
    padding: 16px 20px;
    border: 1px solid var(--color-border-light);
    border-radius: var(--radius-md);
    transition: all 0.3s var(--ease-out);
    text-align: left;
    background: var(--color-bg-alt);

    &:not(.disabled):hover {
      border-color: var(--color-primary);
      background: rgba(196, 69, 54, 0.04);
      transform: translateY(-2px);
      box-shadow: var(--shadow-sm);
    }

    &.next {
      text-align: right;
      align-items: flex-end;
    }

    &.disabled {
      opacity: 0.5;
      cursor: not-allowed;
    }
  }

  .pn-label {
    font-size: 12px;
    color: var(--color-text-muted);
    display: inline-flex;
    align-items: center;
    gap: 4px;
    letter-spacing: 1px;
  }
  .pn-title {
    font-size: 14px;
    color: var(--color-ink);
    font-weight: 500;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-family: var(--font-serif);
  }
}

.comments-section {
  margin-top: 40px;
  background: linear-gradient(180deg, var(--color-paper) 0%, var(--color-paper-warm) 100%);
  border-radius: var(--radius-lg);
  padding: 40px 56px;
  border: 1px solid var(--color-border-light);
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
  > * {
    position: relative;
    z-index: 1;
  }
}

.comment-form {
  margin-bottom: 28px;
  :deep(.el-textarea__inner) {
    border-radius: var(--radius-md);
    background: var(--color-paper);
    color: var(--color-text);
    font-family: var(--font-serif);
    font-size: 14px;
    line-height: 1.7;
    box-shadow: 0 0 0 1px var(--color-border) inset;
    &::placeholder {
      color: var(--color-text-muted);
    }
  }
  :deep(.el-textarea__inner.is-disabled) {
    background: var(--color-bg-alt);
  }
  .form-bottom {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-top: 12px;
  }
  .login-tip {
    font-size: 13px;
    color: var(--color-text-muted);
    display: inline-flex;
    align-items: center;
    gap: 6px;
    .link {
      color: var(--color-primary);
      font-weight: 500;
    }
  }
}

.comment-list {
  margin-top: 16px;
}

.comment-thread {
  border-bottom: 1px dashed var(--color-border-light);
  &:last-child {
    border-bottom: none;
  }
}

.comment-children {
  margin-left: 56px;
  padding-bottom: 12px;
  padding-left: 16px;
  border-left: 2px solid var(--color-border-light);
}

.load-more-wrap {
  text-align: center;
  padding: 24px 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;

  .load-more-info {
    font-size: 12px;
    color: var(--color-text-muted);
  }
}

@media (max-width: 720px) {
  .article-main {
    padding: 32px 24px;
  }
  .article-title {
    font-size: 26px;
  }
  .comments-section {
    padding: 28px 24px;
  }
  .article-prev-next {
    grid-template-columns: 1fr;
  }
  .comment-children {
    margin-left: 28px;
  }
}
</style>
