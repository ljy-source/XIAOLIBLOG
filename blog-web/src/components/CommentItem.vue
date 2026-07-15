<template>
  <div class="comment-item" :class="{ 'is-child': isChild }">
    <div class="comment-avatar">
      <el-avatar :size="isChild ? 36 : 44" :src="comment.avatar || defaultAvatar" />
    </div>
    <div class="comment-main">
      <div class="comment-head">
        <span class="comment-name">{{ comment.nickname || '匿名' }}</span>
        <el-tag v-if="comment.userRole === 'ADMIN'" type="danger" size="small" effect="dark" round>博主</el-tag>
        <span class="comment-time">{{ fromNow(comment.createTime) }}</span>
      </div>
      <div class="comment-content">{{ comment.content }}</div>
      <div class="comment-actions">
        <span class="action" @click="$emit('reply', comment)">
          <el-icon><ChatLineSquare /></el-icon> 回复
        </span>
        <span class="action" @click="handleLike">
          <el-icon><Star /></el-icon>
          <span v-if="comment.likeCount">{{ comment.likeCount }}</span>
          <span v-else>点赞</span>
        </span>
        <span v-if="canReport" class="action" @click="handleReport">
          <el-icon><Warning /></el-icon> 举报
        </span>
        <span v-if="canDelete" class="action danger" @click="handleDelete">
          <el-icon><Delete /></el-icon> 删除
        </span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { fromNow, utf8ToBase64 } from '@/utils/format'
import { likeComment, deleteComment, reportComment } from '@/api/comment'
import { ChatLineSquare, Star, Delete, Warning } from '@element-plus/icons-vue'

const props = defineProps({
  comment: { type: Object, required: true },
  isChild: { type: Boolean, default: false },
  articleAuthorId: { type: Number, default: null }
})

const emit = defineEmits(['reply', 'refresh'])

const userStore = useUserStore()

const defaultAvatar =
  'data:image/svg+xml;base64,' +
  utf8ToBase64(
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40"><rect width="40" height="40" rx="20" fill="#e8c39e"/><text x="20" y="26" text-anchor="middle" font-family="serif" font-size="16" font-weight="600" fill="#1a1a2e">游</text></svg>`
  )

const canDelete = computed(() => {
  if (!userStore.isLoggedIn) return false
  if (userStore.isAdmin) return true
  if (userStore.userInfo?.id === props.comment.userId) return true
  // 文章作者可删除自己文章下的任意评论
  if (props.articleAuthorId && userStore.userInfo?.id === props.articleAuthorId) return true
  return false
})

// 登录用户均可举报（无需是作者/管理员）
const canReport = computed(() => userStore.isLoggedIn)

async function handleLike() {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    const res = await likeComment(props.comment.id)
    if (res?.liked) {
      props.comment.likeCount = (props.comment.likeCount || 0) + 1
    } else {
      props.comment.likeCount = Math.max(0, (props.comment.likeCount || 0) - 1)
    }
  } catch (e) {
    /* error handled in interceptor */
  }
}

async function handleDelete() {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '提示', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await deleteComment(props.comment.id)
    ElMessage.success('已删除')
    emit('refresh')
  } catch (e) {
    /* cancelled */
  }
}

async function handleReport() {
  try {
    const { value } = await ElMessageBox.prompt('请简要说明举报理由', '举报评论', {
      confirmButtonText: '提交',
      cancelButtonText: '取消',
      inputType: 'textarea',
      inputMaxlength: 200,
      inputPlaceholder: '例如：含有广告 / 人身攻击 / 垃圾信息'
    })
    if (!value || !value.trim()) {
      ElMessage.warning('举报理由不能为空')
      return
    }
    await reportComment(props.comment.id, value.trim())
    ElMessage.success('举报已提交，感谢你的反馈')
  } catch (e) {
    /* 取消或异常 */
  }
}
</script>

<style lang="scss" scoped>
.comment-item {
  display: flex;
  gap: 14px;
  padding: 16px 0;
  border-bottom: 1px dashed var(--color-border-light);

  &.is-child {
    padding: 12px 0 12px 0;
    border-bottom: none;
    background: var(--color-bg-alt);
    margin-top: 8px;
    padding: 12px 14px;
    border-radius: 6px;
  }
}

.comment-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 6px;

  .comment-name {
    font-weight: 600;
    color: var(--color-ink);
    font-size: 14px;
  }
  .comment-time {
    font-size: 12px;
    color: var(--color-text-muted);
  }
}

.comment-content {
  font-size: 14.5px;
  line-height: 1.7;
  color: var(--color-text);
  white-space: pre-wrap;
  word-wrap: break-word;
}

.comment-actions {
  display: flex;
  gap: 18px;
  margin-top: 8px;
  .action {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    color: var(--color-text-muted);
    cursor: pointer;
    transition: color 0.2s var(--ease);
    &:hover {
      color: var(--color-primary);
    }
    &.danger:hover {
      color: var(--color-danger);
    }
  }
}
</style>
