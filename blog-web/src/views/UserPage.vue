<template>
  <div class="user-page">
    <div class="container">
      <!-- 作者卡片 -->
      <div class="author-card fade-in-up">
        <div class="author-banner"></div>
        <div v-if="authorLoading" class="author-info author-info-skeleton">
          <el-skeleton animated>
            <template #template>
              <div style="display: flex; align-items: center; gap: 20px;">
                <el-skeleton-item variant="circle" style="width: 84px; height: 84px; flex-shrink: 0;" />
                <div class="author-text-skeleton">
                  <el-skeleton-item variant="h3" style="width: 140px; height: 22px; margin-bottom: 12px;" />
                  <el-skeleton-item variant="text" style="width: 200px;" />
                </div>
              </div>
            </template>
          </el-skeleton>
        </div>
        <div v-else class="author-info">
          <el-avatar :size="84" :src="authorAvatar" class="author-avatar" />
          <div class="author-text">
            <h1 class="author-name">{{ authorName }}</h1>
            <div class="author-stats">
              <span><b>{{ formatNumber(stats.followers) }}</b> 粉丝</span>
              <span class="sep">·</span>
              <span><b>{{ formatNumber(stats.following) }}</b> 关注</span>
              <span class="sep">·</span>
              <span><b>{{ formatNumber(articleTotal) }}</b> 文章</span>
            </div>
          </div>
          <el-button
            v-if="userStore.isLoggedIn && authorId !== userStore.userInfo?.id"
            :type="following ? 'default' : 'primary'"
            round
            :loading="followLoading"
            @click="toggleFollowAuthor"
          >
            <el-icon v-if="!following"><Plus /></el-icon>
            {{ following ? '已关注' : '关注' }}
          </el-button>
          <span v-else-if="authorId === userStore.userInfo?.id" class="self-tip">这是你自己</span>
        </div>
      </div>

      <!-- 文章列表 -->
      <div class="section-title">
        <span class="title-text">{{ authorName }} 的文章</span>
      </div>

      <div v-if="loading" class="skeleton-wrap">
        <el-skeleton :rows="4" animated />
      </div>

      <div v-else-if="!articles.length" class="empty-wrap">
        <el-empty description="这位作者还没有发布文章" />
      </div>

      <div v-else class="article-grid">
        <ArticleCard
          v-for="a in articles"
          :key="a.id"
          :article="a"
          layout="horizontal"
        />
        <div v-if="articles.length < articleTotal" class="load-more-wrap">
          <el-button type="primary" round :loading="loadingMore" @click="loadMore">
            <el-icon><ArrowDown /></el-icon> 加载更多
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getArticles } from '@/api/article'
import { getFollowStatus, toggleFollow, getFollowStats } from '@/api/follow'
import { getPublicUserProfile } from '@/api/user'
import { formatNumber, utf8ToBase64 } from '@/utils/format'
import ArticleCard from '@/components/ArticleCard.vue'
import { Plus, ArrowDown } from '@element-plus/icons-vue'

const route = useRoute()
const userStore = useUserStore()

const authorId = computed(() => Number(route.params.id))
const articles = ref([])
const articleTotal = ref(0)
const pageNum = ref(1)
const pageSize = 9
const loading = ref(true)
const loadingMore = ref(false)

const following = ref(false)
const followLoading = ref(false)
const stats = reactive({ followers: 0, following: 0 })
const author = ref(null)
const authorLoading = ref(true)

const defaultAvatar =
  'data:image/svg+xml;base64,' +
  utf8ToBase64(
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40"><rect width="40" height="40" rx="20" fill="#e8c39e"/><text x="20" y="26" text-anchor="middle" font-family="serif" font-size="16" font-weight="600" fill="#1a1a2e">游</text></svg>`
  )

// 从独立公开资料接口获取作者信息，避免无文章时显示“作者”
const authorName = computed(() => author.value?.nickname || author.value?.username || '作者')
const authorAvatar = computed(() => author.value?.avatar || defaultAvatar)

async function loadAuthor() {
  authorLoading.value = true
  try {
    author.value = await getPublicUserProfile(authorId.value)
  } catch (e) {
    author.value = null
  } finally {
    authorLoading.value = false
  }
}

async function loadArticles(reset = true) {
  if (reset) {
    loading.value = true
    pageNum.value = 1
  } else {
    loadingMore.value = true
  }
  try {
    const data = await getArticles({
      userId: authorId.value,
      status: 1,
      pageNum: pageNum.value,
      pageSize
    })
    const rows = data?.list || []
    if (reset) {
      articles.value = rows
      articleTotal.value = data?.total || 0
    } else {
      articles.value = [...articles.value, ...rows]
    }
  } catch (e) {
    // error handled
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

async function loadMore() {
  pageNum.value++
  await loadArticles(false)
}

async function loadFollow() {
  try {
    const s = await getFollowStats(authorId.value)
    stats.followers = s?.followers ?? 0
    stats.following = s?.following ?? 0
  } catch (e) {
    /* ignore */
  }
  if (userStore.isLoggedIn && userStore.userInfo?.id !== authorId.value) {
    try {
      const st = await getFollowStatus(authorId.value)
      following.value = !!st?.following
    } catch (e) {
      /* ignore */
    }
  }
}

async function toggleFollowAuthor() {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  followLoading.value = true
  try {
    const res = await toggleFollow(authorId.value)
    following.value = !!res?.following
    ElMessage.success(following.value ? '已关注' : '已取消关注')
    const s = await getFollowStats(authorId.value)
    stats.followers = s?.followers ?? stats.followers
  } catch (e) {
    /* ignore */
  } finally {
    followLoading.value = false
  }
}

onMounted(() => {
  loadAuthor()
  loadArticles(true)
  loadFollow()
})

watch(
  () => route.params.id,
  () => {
    // 不立即清空 author，避免旧用户数据闪回默认占位头像；
    // loadAuthor 会先把 authorLoading 置为 true，由骨架屏覆盖过渡。
    following.value = false
    loadAuthor()
    loadArticles(true)
    loadFollow()
  }
)
</script>

<style lang="scss" scoped>
.user-page {
  padding: 32px 0 48px;
}

.container {
  max-width: 880px;
}

.author-card {
  position: relative;
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-md);
  margin-bottom: 32px;

  .author-banner {
    height: 120px;
    background: linear-gradient(135deg, #f3e7e9 0%, #e3eeff 50%, #fdfbfb 100%);
    position: relative;
    border-radius: var(--radius-lg) var(--radius-lg) 0 0;
    &::after {
      content: '';
      position: absolute;
      inset: 0;
      background-image: var(--paper-noise);
      background-size: 200px;
      opacity: 0.3;
      mix-blend-mode: overlay;
    }
  }

  .author-info {
    display: flex;
    align-items: center;
    gap: 20px;
    padding: 24px 28px;

    &.author-info-skeleton {
      align-items: flex-start;
      .author-text-skeleton {
        flex: 1;
        min-width: 0;
        padding: 10px 0;
      }
    }

    .author-avatar {
      border: 4px solid #fff;
      box-shadow: var(--shadow-sm);
      background: var(--color-bg-alt);
      flex-shrink: 0;
    }

    .author-text {
      flex: 1;
      min-width: 0;

      .author-name {
        font-family: var(--font-serif);
        font-size: 22px;
        font-weight: 700;
        color: var(--color-ink);
        margin: 0 0 6px;
      }
      .author-stats {
        font-size: 13px;
        color: var(--color-text-muted);
        display: flex;
        align-items: center;
        gap: 8px;
        b {
          color: var(--color-ink);
          font-weight: 600;
        }
        .sep {
          color: var(--color-border);
        }
      }
    }

    .self-tip {
      font-size: 13px;
      color: var(--color-text-muted);
    }
  }
}

.section-title {
  margin-bottom: 20px;
  .title-text {
    font-family: var(--font-serif);
    font-size: 18px;
    font-weight: 600;
    color: var(--color-ink);
    letter-spacing: 1px;
    padding-left: 12px;
    border-left: 3px solid var(--color-primary);
  }
}

.skeleton-wrap {
  background: #fff;
  border-radius: var(--radius-lg);
  padding: 32px;
  box-shadow: var(--shadow-sm);
}

.empty-wrap {
  background: #fff;
  border-radius: var(--radius-lg);
  padding: 48px;
  box-shadow: var(--shadow-sm);
}

.article-grid {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.load-more-wrap {
  text-align: center;
  padding: 20px 0;
}

@media (max-width: 640px) {
  .author-info {
    flex-wrap: wrap;
    .author-text {
      flex-basis: 100%;
      order: 3;
    }
  }
}
</style>
