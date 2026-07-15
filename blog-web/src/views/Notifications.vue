<template>
  <div class="notifications-page">
    <div class="container">
      <div class="page-head">
        <div class="head-left">
          <h1 class="page-title">通知中心</h1>
          <p class="page-sub">评论、点赞与关注都会在这里提醒你</p>
        </div>
        <el-button
          v-if="list.length"
          size="small"
          round
          :disabled="!hasUnread"
          @click="markAll"
        >
          <el-icon><Check /></el-icon> 全部已读
        </el-button>
      </div>

      <div v-if="loading" class="skeleton-wrap">
        <el-skeleton :rows="6" animated />
      </div>

      <div v-else-if="!list.length" class="empty-wrap">
        <el-empty description="暂时还没有新消息">
          <el-button type="primary" round @click="$router.push('/')">去逛逛</el-button>
        </el-empty>
      </div>

      <div v-else class="noti-list">
        <div
          v-for="n in list"
          :key="n.id"
          class="noti-item"
          :class="{ unread: n.isRead !== 1 }"
          @click="goRelated(n)"
        >
          <div class="noti-icon" :class="typeMeta[n.type]?.cls">
            <el-icon><component :is="typeMeta[n.type]?.icon || ChatDotRound" /></el-icon>
          </div>
          <el-avatar class="noti-avatar" :size="40" :src="n.actorAvatar || defaultAvatar" />
          <div class="noti-body">
            <div class="noti-line">
              <span class="noti-actor">{{ n.actorName || '有人' }}</span>
              <span class="noti-action">{{ typeMeta[n.type]?.label || '互动' }}</span>
            </div>
            <p class="noti-content">{{ n.content }}</p>
            <div class="noti-time">{{ formatDate(n.createTime, 'YYYY年M月D日 HH:mm') }}</div>
          </div>
          <span v-if="n.isRead !== 1" class="noti-dot"></span>
          <el-button
            class="noti-delete"
            size="small"
            text
            circle
            :icon="Close"
            title="删除"
            @click.stop="handleDelete(n)"
          />
        </div>

        <div v-if="list.length < total" class="load-more-wrap">
          <el-button type="primary" round :loading="loadingMore" @click="loadMore">
            <el-icon><ArrowDown /></el-icon> 加载更多
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  getNotifications,
  markNotificationRead,
  markAllRead,
  deleteNotification
} from '@/api/notification'
import { formatDate, utf8ToBase64 } from '@/utils/format'
import {
  ChatDotRound,
  Comment,
  Star,
  Plus,
  Check,
  ArrowDown,
  Delete,
  Close
} from '@element-plus/icons-vue'

const router = useRouter()

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(true)
const loadingMore = ref(false)

const defaultAvatar =
  'data:image/svg+xml;base64,' +
  utf8ToBase64(
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40"><rect width="40" height="40" rx="20" fill="#e8c39e"/><text x="20" y="26" text-anchor="middle" font-family="serif" font-size="16" font-weight="600" fill="#1a1a2e">游</text></svg>`
  )

const typeMeta = {
  1: { label: '回复了你的评论', icon: ChatDotRound, cls: 't-comment' },
  2: { label: '评论了你的文章', icon: Comment, cls: 't-comment' },
  3: { label: '赞了你的文章', icon: Star, cls: 't-like' },
  4: { label: '关注了你', icon: Plus, cls: 't-follow' },
  5: { label: '取消了点赞', icon: Star, cls: 't-like' },
  6: { label: '取消了对你的关注', icon: Plus, cls: 't-follow' },
  7: { label: '删除了你的评论', icon: Delete, cls: 't-comment' }
}

const hasUnread = computed(() => list.value.some((n) => n.isRead !== 1))

async function loadData(reset = true) {
  if (reset) {
    loading.value = true
    pageNum.value = 1
  } else {
    loadingMore.value = true
  }
  try {
    const data = await getNotifications(pageNum.value, pageSize)
    const rows = data?.list || []
    if (reset) {
      list.value = rows
      total.value = data?.total || 0
    } else {
      list.value = [...list.value, ...rows]
    }
  } catch (e) {
    // error handled in interceptor
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

async function loadMore() {
  pageNum.value++
  await loadData(false)
}

async function goRelated(n) {
  // 标记已读
  if (n.isRead !== 1) {
    n.isRead = 1
    try {
      await markNotificationRead(n.id)
    } catch (e) {
      /* ignore */
    }
  }
  // 关注 / 取消关注 → 跳转到触发者主页；其余跳转到文章
  if ((n.type === 4 || n.type === 6) && n.relatedUserId) {
    router.push(`/user/${n.relatedUserId}`)
  } else if (n.relatedId) {
    router.push(`/article/${n.relatedId}`)
  }
}

async function handleDelete(n) {
  try {
    await deleteNotification(n.id)
    list.value = list.value.filter((item) => item.id !== n.id)
    total.value = Math.max(0, total.value - 1)
    ElMessage.success('已删除')
  } catch (e) {
    /* ignore */
  }
}

async function markAll() {
  try {
    await markAllRead()
    list.value.forEach((n) => (n.isRead = 1))
    ElMessage.success('已全部标记为已读')
  } catch (e) {
    /* ignore */
  }
}

onMounted(() => loadData(true))
</script>

<style lang="scss" scoped>
.notifications-page {
  padding: 32px 0 48px;
}

.container {
  max-width: 760px;
}

.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 24px;

  .page-title {
    font-family: var(--font-serif);
    font-size: 28px;
    font-weight: 700;
    color: var(--color-ink);
    letter-spacing: 2px;
  }
  .page-sub {
    font-size: 13px;
    color: var(--color-text-muted);
    margin-top: 6px;
    letter-spacing: 0.5px;
  }
}

.skeleton-wrap {
  background: var(--color-paper);
  border-radius: var(--radius-lg);
  padding: 32px;
  box-shadow: var(--shadow-sm);
}

.empty-wrap {
  background: var(--color-paper);
  border-radius: var(--radius-lg);
  padding: 48px;
  box-shadow: var(--shadow-sm);
}

.noti-list {
  background: linear-gradient(180deg, var(--color-paper) 0%, var(--color-paper-warm) 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}

.noti-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px 20px;
  border-bottom: 1px dashed var(--color-border-light);
  cursor: pointer;
  position: relative;
  transition: background 0.2s var(--ease);

  &:last-child {
    border-bottom: none;
  }
  &:hover {
    background: rgba(196, 69, 54, 0.05);
  }
  &.unread {
    background: rgba(196, 69, 54, 0.06);
  }

  .noti-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 34px;
    height: 34px;
    border-radius: 10px;
    flex-shrink: 0;
    color: #fff;
    &.t-comment { background: linear-gradient(135deg, #4a6c8c, #2d2d44); }
    &.t-like { background: linear-gradient(135deg, #c44536, #e8c39e); }
    &.t-follow { background: linear-gradient(135deg, #4a7c59, #c89b3c); }
  }

  .noti-avatar {
    flex-shrink: 0;
  }

  .noti-body {
    flex: 1;
    min-width: 0;

    .noti-line {
      font-size: 14px;
      .noti-actor {
        font-weight: 600;
        color: var(--color-ink);
      }
      .noti-action {
        color: var(--color-text-secondary);
        margin-left: 4px;
      }
    }
    .noti-content {
      font-size: 13px;
      color: var(--color-text);
      margin: 4px 0 0;
      line-height: 1.6;
      word-break: break-word;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
      overflow: hidden;
    }
    .noti-time {
      font-size: 11px;
      color: var(--color-text-muted);
      margin-top: 4px;
    }
  }

  .noti-delete {
    position: absolute;
    top: 12px;
    right: 12px;
    color: var(--color-text-muted);
    opacity: 0;
    transform: scale(0.9);
    transition: all 0.2s var(--ease);
    &:hover {
      color: var(--color-primary);
    }
  }

  &:hover .noti-delete {
    opacity: 1;
    transform: scale(1);
  }

  .noti-dot {
    position: absolute;
    top: 18px;
    right: 16px;
    width: 8px;
    height: 8px;
    border-radius: 50%;
    background: var(--color-primary);
    box-shadow: 0 0 0 3px rgba(196, 69, 54, 0.18);
  }

  &:hover .noti-dot {
    right: 40px;
  }
}

.load-more-wrap {
  text-align: center;
  padding: 20px 0;
}

// 暗色模式下，未读/ hover 的浅红强调需加深才看得清
:root[data-theme="dark"] {
  .noti-item {
    &:hover {
      background: rgba(217, 107, 93, 0.14);
    }
    &.unread {
      background: rgba(217, 107, 93, 0.16);
    }
    .noti-delete {
      color: var(--color-text-muted);
    }
  }
}
</style>
