<template>
  <div class="profile-page">
    <!-- Compact hero header -->
    <section class="profile-hero">
      <div class="hero-decor hero-decor-1"></div>
      <div class="hero-decor hero-decor-2"></div>
      <div class="container hero-inner">
        <div class="hero-tag">
          <span class="dot"></span>
          PROFILE
        </div>
        <h1 class="hero-title">个 人 中 心</h1>
        <p class="hero-subtitle">管理你的资料与内容</p>
      </div>
    </section>

    <div class="container main-wrap">
      <div class="profile-grid">
        <aside class="profile-side fade-in-up">
          <div class="user-card">
            <div class="avatar-wrap">
              <el-avatar :size="84" :src="userStore.avatar || defaultAvatar" />
              <span class="avatar-ring"></span>
            </div>
            <h3 class="user-name">{{ userStore.nickname }}</h3>
            <p class="user-username">@{{ userStore.userInfo?.username }}</p>
            <el-tag v-if="userStore.isAdmin" type="danger" effect="dark" round class="role-tag">
              管理员
            </el-tag>
            <el-tag v-else type="info" effect="plain" round class="role-tag">
              普通用户
            </el-tag>
          </div>

          <!-- 统计卡片 -->
        <div class="stats-card">
          <div class="stat-item" @click="activeTab = 'posts'">
            <span class="stat-num">{{ stats.postCount || 0 }}</span>
            <span class="stat-label">帖子</span>
          </div>
          <div class="stat-item" @click="activeTab = 'likes'">
            <span class="stat-num">{{ stats.likeCount || 0 }}</span>
            <span class="stat-label">点赞</span>
          </div>
          <div class="stat-item" @click="activeTab = 'collects'">
            <span class="stat-num">{{ stats.collectCount || 0 }}</span>
            <span class="stat-label">收藏</span>
          </div>
          <div class="stat-item" @click="activeTab = 'comments'">
            <span class="stat-num">{{ stats.commentCount || 0 }}</span>
            <span class="stat-label">评论</span>
          </div>
          <div class="stat-item" @click="activeTab = 'following'">
            <span class="stat-num">{{ stats.followingCount || 0 }}</span>
            <span class="stat-label">关注</span>
          </div>
          <div class="stat-item" @click="activeTab = 'followers'">
            <span class="stat-num">{{ stats.followerCount || 0 }}</span>
            <span class="stat-label">粉丝</span>
          </div>
        </div>

        <nav class="side-nav">
            <div
              class="nav-link"
              :class="{ active: activeTab === 'profile' }"
              @click="switchTab('profile')"
            >
              <el-icon><User /></el-icon>
              <span>个人资料</span>
              <el-icon class="link-arrow"><ArrowRight /></el-icon>
            </div>
            <div
              class="nav-link"
              :class="{ active: activeTab === 'posts' }"
              @click="switchTab('posts')"
            >
              <el-icon><Document /></el-icon>
              <span>我的帖子</span>
              <el-icon class="link-arrow"><ArrowRight /></el-icon>
            </div>
            <div
              class="nav-link"
              :class="{ active: activeTab === 'likes' }"
              @click="switchTab('likes')"
            >
              <el-icon><Star /></el-icon>
              <span>我的点赞</span>
              <el-icon class="link-arrow"><ArrowRight /></el-icon>
            </div>
            <div
              class="nav-link"
              :class="{ active: activeTab === 'collects' }"
              @click="switchTab('collects')"
            >
              <el-icon><CollectionTag /></el-icon>
              <span>我的收藏</span>
              <el-icon class="link-arrow"><ArrowRight /></el-icon>
            </div>
            <div
              class="nav-link"
              :class="{ active: activeTab === 'comments' }"
              @click="switchTab('comments')"
            >
              <el-icon><ChatDotSquare /></el-icon>
              <span>我的评论</span>
              <el-icon class="link-arrow"><ArrowRight /></el-icon>
            </div>
            <div
              class="nav-link"
              :class="{ active: activeTab === 'following' }"
              @click="switchTab('following')"
            >
              <el-icon><View /></el-icon>
              <span>我的关注</span>
              <el-icon class="link-arrow"><ArrowRight /></el-icon>
            </div>
            <div
              class="nav-link"
              :class="{ active: activeTab === 'followers' }"
              @click="switchTab('followers')"
            >
              <el-icon><User /></el-icon>
              <span>我的粉丝</span>
              <el-icon class="link-arrow"><ArrowRight /></el-icon>
            </div>
          </nav>

          <div class="side-actions">
            <el-button type="primary" @click="goToPostEditor" round>
              <el-icon><Plus /></el-icon>
              发布帖子
            </el-button>
          </div>
        </aside>

        <main class="profile-main fade-in-up" style="animation-delay: 80ms">
          <!-- 个人资料表单 -->
          <template v-if="activeTab === 'profile'">
            <el-form
              ref="formRef"
              :model="form"
              :rules="rules"
              label-position="top"
            >
              <div class="form-section">
                <header class="form-section-head">
                  <span class="head-mark">·</span>
                  <h3 class="form-section-title">头像</h3>
                  <span class="head-line"></span>
                </header>
                <div class="avatar-row">
                  <div class="avatar-preview">
                    <el-avatar :size="72" :src="form.avatar || defaultAvatar" />
                  </div>
                  <div class="avatar-actions">
                    <el-upload
                      :show-file-list="false"
                      :before-upload="beforeUpload"
                      :http-request="handleUpload"
                      accept="image/*"
                    >
                      <el-button :loading="uploading" round>
                        <el-icon><Upload /></el-icon>
                        上传新头像
                      </el-button>
                    </el-upload>
                    <span class="upload-tip">支持 JPG / PNG，建议 200×200 以上 · 不超过 5MB</span>
                  </div>
                </div>
              </div>

              <div class="form-section">
                <header class="form-section-head">
                  <span class="head-mark">·</span>
                  <h3 class="form-section-title">基础信息</h3>
                  <span class="head-line"></span>
                </header>
                <div class="form-grid">
                  <el-form-item label="昵称" prop="nickname">
                    <el-input v-model="form.nickname" placeholder="显示给其他人看的名字" />
                  </el-form-item>
                  <el-form-item label="邮箱" prop="email">
                    <el-input v-model="form.email" placeholder="可选，用于通知" />
                  </el-form-item>
                </div>
                <el-form-item v-if="emailChanged" label="邮箱验证码" prop="emailCode" class="email-code-item">
                  <div class="email-code-row">
                    <el-input
                      v-model="form.emailCode"
                      placeholder="请输入新邮箱收到的验证码"
                      maxlength="6"
                    />
                    <el-button
                      :disabled="codeCountdown > 0"
                      :loading="sendingCode"
                      @click="onSendEmailCode"
                      round
                    >
                      {{ codeCountdown > 0 ? `${codeCountdown}s 后重发` : '发送验证码' }}
                    </el-button>
                  </div>
                  <span class="email-code-tip">修改邮箱需验证新邮箱所有权，验证码将发送至上方新邮箱</span>
                </el-form-item>
                <el-form-item label="个人简介" prop="bio">
                  <el-input
                    v-model="form.bio"
                    type="textarea"
                    :rows="4"
                    placeholder="一句话介绍下你自己吧…"
                    maxlength="200"
                    show-word-limit
                  />
                </el-form-item>
              </div>

              <div class="form-actions">
                <el-button type="primary" size="large" :loading="saving" @click="onSave" round>
                  <el-icon><Check /></el-icon>
                  保 存
                </el-button>
                <el-button size="large" @click="reset" round>重 置</el-button>
              </div>
            </el-form>
          </template>

          <!-- 我的帖子 -->
          <template v-else-if="activeTab === 'posts'">
            <header class="section-head">
              <h3 class="section-title">我的帖子</h3>
              <el-button type="primary" size="small" @click="goToPostEditor" round>
                <el-icon><Plus /></el-icon> 发帖
              </el-button>
            </header>
            <div class="post-list">
              <div v-if="postList.length === 0 && !listLoading" class="empty-state">
                <el-icon><Document /></el-icon>
                <p>还没有发布帖子</p>
                <el-button type="primary" @click="goToPostEditor" round>立即发帖</el-button>
              </div>
              <div v-else class="post-grid">
                <div v-for="post in postList" :key="post.id" class="post-card" @click="viewPost(post.id)">
                  <div v-if="post.coverImage" class="post-cover">
                    <img :src="post.coverImage" alt="" loading="lazy" />
                    <div v-if="post.type === 1" class="type-badge">
                      <el-icon><Picture /></el-icon>
                    </div>
                    <div v-if="post.type === 2" class="type-badge">
                      <el-icon><VideoPlay /></el-icon>
                    </div>
                  </div>
                  <div class="post-info">
                    <div class="post-title-row">
                      <h4 class="post-title">{{ post.title }}</h4>
                      <el-tag v-if="post.status === 0" size="small" type="info" class="status-tag">草稿</el-tag>
                      <el-tag v-if="post.status === 2" size="small" type="warning" class="status-tag">已下架</el-tag>
                      <el-tag v-if="post.status === 3" size="small" type="danger" class="status-tag">待审核</el-tag>
                    </div>
                    <p v-if="post.summary" class="post-summary">{{ post.summary }}</p>
                    <div class="post-stats">
                      <span><el-icon><View /></el-icon> {{ post.viewCount || 0 }}</span>
                      <span><el-icon><Star /></el-icon> {{ post.likeCount || 0 }}</span>
                      <span><el-icon><ChatDotSquare /></el-icon> {{ post.commentCount || 0 }}</span>
                    </div>
                    <div class="post-time">{{ formatDate(post.createTime) }}</div>
                  </div>
                  <div class="post-actions">
                    <el-button size="small" @click.stop="editPost(post.id)" round>编辑</el-button>
                    <el-button size="small" type="danger" @click.stop="confirmDeletePost(post.id)" round>删除</el-button>
                  </div>
                </div>
              </div>
              <el-pagination
                v-if="postTotal > pageSize"
                :current-page="pageNum"
                :page-size="pageSize"
                :total="postTotal"
                layout="prev, pager, next"
                @current-change="handlePageChange"
                class="pagination"
              />
            </div>
          </template>

          <!-- 我的点赞 -->
          <template v-else-if="activeTab === 'likes'">
            <header class="section-head">
              <h3 class="section-title">我的点赞</h3>
              <div class="like-sub-tabs">
                <span :class="{ active: likeSubTab === 'article' }" @click="switchLikeSubTab('article')">
                  文章 ({{ likeTotal }})
                </span>
                <span :class="{ active: likeSubTab === 'comment' }" @click="switchLikeSubTab('comment')">
                  评论 ({{ commentLikeTotal }})
                </span>
              </div>
            </header>

            <!-- 文章点赞 -->
            <div v-show="likeSubTab === 'article'" class="post-list">
              <div v-if="likeList.length === 0 && !listLoading" class="empty-state">
                <el-icon><Star /></el-icon>
                <p>还没有点赞过任何帖子</p>
              </div>
              <div v-else class="post-grid">
                <div v-for="post in likeList" :key="post.id" class="post-card" @click="viewPost(post.id)">
                  <div v-if="post.coverImage" class="post-cover">
                    <img :src="post.coverImage" alt="" loading="lazy" />
                  </div>
                  <div class="post-info">
                    <h4 class="post-title">{{ post.title }}</h4>
                    <p v-if="post.summary" class="post-summary">{{ post.summary }}</p>
                    <div class="post-stats">
                      <span><el-icon><View /></el-icon> {{ post.viewCount || 0 }}</span>
                      <span><el-icon><Star /></el-icon> {{ post.likeCount || 0 }}</span>
                    </div>
                  </div>
                </div>
              </div>
              <el-pagination
                v-if="likeTotal > pageSize"
                :current-page="pageNum"
                :page-size="pageSize"
                :total="likeTotal"
                layout="prev, pager, next"
                @current-change="handlePageChange"
                class="pagination"
              />
            </div>

            <!-- 评论点赞 -->
            <div v-show="likeSubTab === 'comment'" class="comment-like-list">
              <div v-if="commentLikeList.length === 0 && !listLoading" class="empty-state">
                <el-icon><Star /></el-icon>
                <p>还没有点赞过任何评论</p>
              </div>
              <div v-else class="comment-like-items">
                <div
                  v-for="item in commentLikeList"
                  :key="item.commentId"
                  class="comment-like-item"
                  @click="viewPost(item.articleId)"
                >
                  <div class="cl-content">{{ item.content }}</div>
                  <div class="cl-meta">
                    <span class="cl-article">
                      <el-icon><Document /></el-icon> {{ item.articleTitle || '未知文章' }}
                    </span>
                    <span class="cl-time">{{ formatDate(item.likeTime) }}</span>
                  </div>
                </div>
              </div>
              <el-pagination
                v-if="commentLikeTotal > pageSize"
                :current-page="pageNum"
                :page-size="pageSize"
                :total="commentLikeTotal"
                layout="prev, pager, next"
                @current-change="handlePageChange"
                class="pagination"
              />
            </div>
          </template>

          <!-- 我的评论 -->
          <template v-else-if="activeTab === 'comments'">
            <header class="section-head">
              <h3 class="section-title">我的评论</h3>
            </header>
            <div class="comment-list">
              <div v-if="commentList.length === 0 && !listLoading" class="empty-state">
                <el-icon><ChatDotSquare /></el-icon>
                <p>还没有发表过评论</p>
              </div>
              <div v-else class="comment-items">
                <div v-for="c in commentList" :key="c.commentId" class="comment-item" @click="viewPost(c.articleId)">
                  <div class="comment-article">
                    <img v-if="c.articleCover" :src="c.articleCover" alt="" class="article-cover" loading="lazy" />
                    <div class="article-info">
                      <h4 class="article-title">{{ c.articleTitle || '未知文章' }}</h4>
                    </div>
                  </div>
                  <div class="comment-content">
                    <p>{{ c.content }}</p>
                    <div class="comment-meta">
                      <span><el-icon><Star /></el-icon> {{ c.likeCount || 0 }}</span>
                      <span>{{ formatDate(c.createTime) }}</span>
                    </div>
                  </div>
                </div>
              </div>
              <el-pagination
                v-if="commentTotal > pageSize"
                :current-page="pageNum"
                :page-size="pageSize"
                :total="commentTotal"
                layout="prev, pager, next"
                @current-change="handlePageChange"
                class="pagination"
              />
            </div>
          </template>

          <!-- 我的收藏 -->
          <template v-else-if="activeTab === 'collects'">
            <header class="section-head">
              <h3 class="section-title">我的收藏</h3>
            </header>
            <div class="post-list">
              <div v-if="collectList.length === 0 && !listLoading" class="empty-state">
                <el-icon><CollectionTag /></el-icon>
                <p>还没有收藏过任何帖子</p>
              </div>
              <div v-else class="post-grid">
                <div v-for="post in collectList" :key="post.id" class="post-card" @click="viewPost(post.id)">
                  <div v-if="post.coverImage" class="post-cover">
                    <img :src="post.coverImage" alt="" loading="lazy" />
                  </div>
                  <div class="post-info">
                    <h4 class="post-title">{{ post.title }}</h4>
                    <p v-if="post.summary" class="post-summary">{{ post.summary }}</p>
                    <div class="post-stats">
                      <span><el-icon><View /></el-icon> {{ post.viewCount || 0 }}</span>
                      <span><el-icon><CollectionTag /></el-icon> {{ post.collectCount || 0 }}</span>
                    </div>
                  </div>
                </div>
              </div>
              <el-pagination
                v-if="collectTotal > pageSize"
                :current-page="pageNum"
                :page-size="pageSize"
                :total="collectTotal"
                layout="prev, pager, next"
                @current-change="handlePageChange"
                class="pagination"
              />
            </div>
          </template>

          <!-- 我的关注 -->
          <template v-else-if="activeTab === 'following'">
            <header class="section-head">
              <h3 class="section-title">我的关注</h3>
            </header>
            <div class="user-list">
              <div v-if="followingList.length === 0 && !listLoading" class="empty-state">
                <el-icon><View /></el-icon>
                <p>还没有关注任何人</p>
              </div>
              <div v-else class="user-items">
                <div v-for="u in followingList" :key="u.id" class="user-item" @click="viewUser(u.id)">
                  <el-avatar :size="48" :src="u.avatar || defaultAvatar" />
                  <div class="user-meta">
                    <div class="user-nickname">{{ u.nickname || u.username }}</div>
                    <div class="user-bio">{{ u.bio || '这个人很懒，什么也没写' }}</div>
                  </div>
                </div>
              </div>
              <el-pagination
                v-if="followingTotal > pageSize"
                :current-page="pageNum"
                :page-size="pageSize"
                :total="followingTotal"
                layout="prev, pager, next"
                @current-change="handlePageChange"
                class="pagination"
              />
            </div>
          </template>

          <!-- 我的粉丝 -->
          <template v-else-if="activeTab === 'followers'">
            <header class="section-head">
              <h3 class="section-title">我的粉丝</h3>
            </header>
            <div class="user-list">
              <div v-if="followerList.length === 0 && !listLoading" class="empty-state">
                <el-icon><User /></el-icon>
                <p>还没有粉丝</p>
              </div>
              <div v-else class="user-items">
                <div v-for="u in followerList" :key="u.id" class="user-item" @click="viewUser(u.id)">
                  <el-avatar :size="48" :src="u.avatar || defaultAvatar" />
                  <div class="user-meta">
                    <div class="user-nickname">{{ u.nickname || u.username }}</div>
                    <div class="user-bio">{{ u.bio || '这个人很懒，什么也没写' }}</div>
                  </div>
                </div>
              </div>
              <el-pagination
                v-if="followerTotal > pageSize"
                :current-page="pageNum"
                :page-size="pageSize"
                :total="followerTotal"
                layout="prev, pager, next"
                @current-change="handlePageChange"
                class="pagination"
              />
            </div>
          </template>
        </main>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, watch, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { sendEmailCode } from '@/api/auth'
import { uploadImage } from '@/api/upload'
import { utf8ToBase64 } from '@/utils/format'
import { getMyPosts, getMyLikes, getMyCollects, getMyComments, getMyCommentLikes, getUserStats, deletePost } from '@/api/userPost'
import { getMyFollowing, getFollowers, getFollowStats } from '@/api/follow'
import {
  User, Upload, Check, ArrowRight, Plus, Document, Star, CollectionTag, ChatDotSquare,
  View, Picture, VideoPlay, Refresh
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const statsLoading = ref(false)
const listLoading = ref(false)

const defaultAvatar =
  'data:image/svg+xml;base64,' +
  utf8ToBase64(
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 80 80"><rect width="80" height="80" rx="40" fill="#e8c39e"/><text x="40" y="52" text-anchor="middle" font-family="serif" font-size="34" font-weight="700" fill="#1a1a2e">李</text></svg>`
  )

const form = reactive({
  nickname: '',
  email: '',
  emailCode: '',
  bio: '',
  avatar: ''
})

// 原始邮箱，用于判断是否发生修改
const originalEmail = ref('')
// 是否修改了邮箱（新邮箱非空且与原邮箱不同）
const emailChanged = computed(() => {
  const val = (form.email || '').trim()
  return !!val && val !== (originalEmail.value || '')
})
// 验证码发送状态与倒计时
const sendingCode = ref(false)
const codeCountdown = ref(0)
let codeTimer = null

const rules = {
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  email: [
    {
      validator: (rule, value, cb) => {
        if (!value) return cb()
        if (!/^[\w.+-]+@[\w-]+\.[\w.-]+$/.test(value)) {
          return cb(new Error('邮箱格式不正确'))
        }
        cb()
      },
      trigger: 'blur'
    }
  ]
}

// 标签页状态
const activeTab = ref('profile')

// 统计数据
const stats = ref({})

// 列表数据
const pageNum = ref(1)
const pageSize = ref(10)
const postList = ref([])
const postTotal = ref(0)
const likeList = ref([])
const likeTotal = ref(0)
const likeSubTab = ref('article') // article | comment
const commentLikeList = ref([])
const commentLikeTotal = ref(0)
const collectList = ref([])
const collectTotal = ref(0)
const commentList = ref([])
const commentTotal = ref(0)
const followingList = ref([])
const followingTotal = ref(0)
const followerList = ref([])
const followerTotal = ref(0)

// 用 sessionStorage 持久化 tab 状态（组件重挂载/从文章页返回时仍可恢复）
// 注意：不能用 URL query，因为 DefaultLayout 用 :key="route.fullPath"，
// 改 query 会触发整页重挂载导致 activeTab 被重置
function saveTabState() {
  sessionStorage.setItem('profileTab', activeTab.value)
  sessionStorage.setItem('profileSubTab', likeSubTab.value)
}

// 在进入 watch 前先尝试恢复（setup 阶段）
const savedTab = sessionStorage.getItem('profileTab')
if (savedTab && ['profile', 'posts', 'likes', 'collects', 'comments', 'following', 'followers'].includes(savedTab)) {
  activeTab.value = savedTab
}
const savedSub = sessionStorage.getItem('profileSubTab')
if (savedSub && ['article', 'comment'].includes(savedSub)) {
  likeSubTab.value = savedSub
}

// 监听 activeTab 变化：加载数据 + 持久化（用户点击侧边栏时触发）
watch(activeTab, (tab) => {
  saveTabState()
  if (tab === 'posts') loadMyPosts()
  else if (tab === 'likes') {
    loadMyLikes()
    loadMyCommentLikes()
  }
  else if (tab === 'collects') loadMyCollects()
  else if (tab === 'comments') loadMyComments()
  else if (tab === 'following') loadMyFollowing()
  else if (tab === 'followers') loadMyFollowers()
}, { immediate: true })

// 子标签变化也持久化
watch(likeSubTab, () => {
  saveTabState()
})

// 侧边栏点击：仅切换右侧内容，不跳路由（避免整页重挂载）
function switchTab(tab) {
  activeTab.value = tab
}

function fillForm(info) {
  form.nickname = info?.nickname || ''
  form.email = info?.email || ''
  form.emailCode = ''
  form.bio = info?.bio || ''
  form.avatar = info?.avatar || ''
  originalEmail.value = info?.email || ''
}

// 发送新邮箱验证码
async function onSendEmailCode() {
  const email = (form.email || '').trim()
  if (!email) {
    ElMessage.warning('请先填写新邮箱')
    return
  }
  if (!/^[\w.+-]+@[\w-]+\.[\w.-]+$/.test(email)) {
    ElMessage.warning('邮箱格式不正确')
    return
  }
  sendingCode.value = true
  try {
    await sendEmailCode(email, 'update-email')
    ElMessage.success('验证码已发送，请查收新邮箱')
    codeCountdown.value = 60
    codeTimer = setInterval(() => {
      codeCountdown.value--
      if (codeCountdown.value <= 0) {
        clearInterval(codeTimer)
        codeTimer = null
      }
    }, 1000)
  } catch (e) {
    /* error handled */
  } finally {
    sendingCode.value = false
  }
}

async function loadProfile() {
  loading.value = true
  try {
    const data = await userStore.refreshProfile()
    fillForm(data || userStore.userInfo)
  } catch (e) {
    fillForm(userStore.userInfo)
  } finally {
    loading.value = false
  }
}

async function loadStats() {
  statsLoading.value = true
  try {
    const data = await getUserStats()
    stats.value = data || {}
  } catch (e) {
    // ignore
  }
  try {
    const followData = await getFollowStats(userStore.userInfo?.id)
    stats.value.followingCount = followData?.following ?? 0
    stats.value.followerCount = followData?.followers ?? 0
  } catch (e) {
    // ignore
  } finally {
    statsLoading.value = false
  }
}

async function loadMyPosts() {
  listLoading.value = true
  try {
    const data = await getMyPosts({ pageNum: pageNum.value, pageSize: pageSize.value })
    postList.value = data?.list || []
    postTotal.value = data?.total || 0
  } catch (e) {
    // ignore
  } finally {
    listLoading.value = false
  }
}

async function loadMyLikes() {
  listLoading.value = true
  try {
    const data = await getMyLikes({ pageNum: pageNum.value, pageSize: pageSize.value })
    likeList.value = data?.list || []
    likeTotal.value = data?.total || 0
  } catch (e) {
    // ignore
  } finally {
    listLoading.value = false
  }
}

async function loadMyCommentLikes() {
  listLoading.value = true
  try {
    const data = await getMyCommentLikes({ pageNum: pageNum.value, pageSize: pageSize.value })
    commentLikeList.value = data?.list || []
    commentLikeTotal.value = data?.total || 0
  } catch (e) {
    // ignore
  } finally {
    listLoading.value = false
  }
}

function switchLikeSubTab(tab) {
  likeSubTab.value = tab
  pageNum.value = 1
  syncTabToUrl()
  if (tab === 'article') loadMyLikes()
  else loadMyCommentLikes()
}

async function loadMyCollects() {
  listLoading.value = true
  try {
    const data = await getMyCollects({ pageNum: pageNum.value, pageSize: pageSize.value })
    collectList.value = data?.list || []
    collectTotal.value = data?.total || 0
  } catch (e) {
    // ignore
  } finally {
    listLoading.value = false
  }
}

async function loadMyComments() {
  listLoading.value = true
  try {
    const data = await getMyComments({ pageNum: pageNum.value, pageSize: pageSize.value })
    commentList.value = data?.list || []
    commentTotal.value = data?.total || 0
  } catch (e) {
    // ignore
  } finally {
    listLoading.value = false
  }
}

async function loadMyFollowing() {
  listLoading.value = true
  try {
    const data = await getMyFollowing(pageNum.value, pageSize.value)
    followingList.value = data?.list || []
    followingTotal.value = data?.total || 0
  } catch (e) {
    // ignore
  } finally {
    listLoading.value = false
  }
}

async function loadMyFollowers() {
  listLoading.value = true
  try {
    const data = await getFollowers(userStore.userInfo?.id, pageNum.value, pageSize.value)
    followerList.value = data?.list || []
    followerTotal.value = data?.total || 0
  } catch (e) {
    // ignore
  } finally {
    listLoading.value = false
  }
}

function beforeUpload(file) {
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('文件大小不能超过 5MB')
    return false
  }
  if (!file.type.startsWith('image/')) {
    ElMessage.error('请上传图片文件')
    return false
  }
  return true
}

async function handleUpload(option) {
  uploading.value = true
  try {
    const res = await uploadImage(option.file)
    form.avatar = res.url
    ElMessage.success('上传成功，记得保存哦')
  } catch (e) {
    /* error handled */
  } finally {
    uploading.value = false
  }
}

async function onSave() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  // 修改了邮箱但未填验证码，拦截提示
  if (emailChanged.value && !(form.emailCode || '').trim()) {
    ElMessage.warning('修改邮箱需要先获取并填写验证码')
    return
  }
  saving.value = true
  try {
    const payload = {
      nickname: form.nickname,
      bio: form.bio,
      avatar: form.avatar,
      email: form.email
    }
    if (emailChanged.value) {
      payload.emailCode = (form.emailCode || '').trim()
    }
    await userStore.updateProfile(payload)
    ElMessage.success('保存成功')
    // 保存成功后同步原始邮箱并清空验证码
    originalEmail.value = form.email || ''
    form.emailCode = ''
    loadStats()
  } catch (e) {
    /* error handled */
  } finally {
    saving.value = false
  }
}

function reset() {
  fillForm(userStore.userInfo)
}

function goToPostEditor() {
  router.push('/post/create')
}

function viewPost(id) {
  router.push(`/article/${id}`)
}

function viewUser(id) {
  router.push(`/user/${id}`)
}

function editPost(id) {
  router.push(`/post/edit/${id}`)
}

async function handleDeletePost(id) {
  try {
    await deletePost(id)
    ElMessage.success('删除成功')
    loadMyPosts()
    loadStats()
  } catch (e) {
    // error handled
  }
}

function confirmDeletePost(id) {
  ElMessageBox.confirm('确定要删除这篇帖子吗？', '删除确认', {
    type: 'warning'
  }).then(() => {
    handleDeletePost(id)
  }).catch(() => {})
}

function handlePageChange(p) {
  pageNum.value = p
  if (activeTab.value === 'posts') loadMyPosts()
  else if (activeTab.value === 'likes') {
    if (likeSubTab.value === 'comment') loadMyCommentLikes()
    else loadMyLikes()
  }
  else if (activeTab.value === 'collects') loadMyCollects()
  else if (activeTab.value === 'comments') loadMyComments()
  else if (activeTab.value === 'following') loadMyFollowing()
  else if (activeTab.value === 'followers') loadMyFollowers()
}

function formatDate(date) {
  if (!date) return ''
  const d = new Date(date)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

onMounted(() => {
  loadProfile()
  loadStats()
})

onBeforeUnmount(() => {
  if (codeTimer) {
    clearInterval(codeTimer)
    codeTimer = null
  }
})
</script>

<style lang="scss" scoped>
.profile-page {
  padding-bottom: 24px;
}

.profile-hero {
  background: linear-gradient(135deg, #1a1a2e 0%, #2d2d44 50%, #4a3a4a 100%);
  color: #fff;
  padding: 56px 0 64px;
  position: relative;
  overflow: hidden;
  margin-bottom: 40px;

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
  top: -100px;
  right: -80px;
  width: 320px;
  height: 320px;
  background: radial-gradient(circle, rgba(232, 195, 158, 0.18) 0%, transparent 65%);
  border-radius: 50%;
  filter: blur(2px);
}
.hero-decor-2 {
  bottom: -60px;
  left: 5%;
  width: 200px;
  height: 200px;
  background: radial-gradient(circle, rgba(196, 69, 54, 0.16) 0%, transparent 70%);
  border-radius: 50%;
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
  font-family: var(--font-sans);
  font-size: 11px;
  letter-spacing: 6px;
  color: var(--color-accent);
  margin-bottom: 14px;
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
  font-size: 36px;
  font-weight: 700;
  letter-spacing: 10px;
  margin-bottom: 10px;
  background: linear-gradient(135deg, #fff 0%, #e8c39e 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  text-indent: 10px;
}

.hero-subtitle {
  font-size: 13.5px;
  color: rgba(255, 255, 255, 0.7);
  letter-spacing: 2px;
}

.main-wrap {
  padding: 0 24px;
}

.profile-grid {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 28px;
  align-items: start;
}

.profile-side {
  background: var(--color-paper);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  padding: 32px 24px;
  position: sticky;
  top: 96px;
  box-shadow: var(--shadow-sm);
  overflow: hidden;
  z-index: 1;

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

.user-card {
  text-align: center;
  padding-bottom: 20px;
  border-bottom: 1px dashed var(--color-border-light);
  margin-bottom: 20px;
  position: relative;
  z-index: 1;
}

.avatar-wrap {
  position: relative;
  display: inline-block;
  margin-bottom: 14px;
}

.avatar-ring {
  position: absolute;
  inset: -5px;
  border: 2px solid var(--color-accent);
  border-radius: 50%;
  opacity: 0.4;
  pointer-events: none;
  animation: ringPulse 3s ease-in-out infinite;
}

@keyframes ringPulse {
  0%, 100% { transform: scale(1); opacity: 0.4; }
  50% { transform: scale(1.06); opacity: 0.6; }
}

.user-name {
  font-family: var(--font-serif);
  font-size: 20px;
  font-weight: 600;
  color: var(--color-ink);
  margin-bottom: 4px;
  letter-spacing: 1px;
}

.user-username {
  font-size: 12px;
  color: var(--color-text-muted);
  margin-bottom: 12px;
  letter-spacing: 1px;
}

.role-tag {
  font-family: var(--font-serif);
  letter-spacing: 1px;
}

.stats-card {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 12px;
  padding: 16px 0;
  margin-bottom: 16px;
  border-bottom: 1px dashed var(--color-border-light);
  position: relative;
  z-index: 1;
}

@media (max-width: 960px) {
  .stats-card {
    grid-template-columns: repeat(3, 1fr);
  }
}

.stat-item {
  text-align: center;
  cursor: pointer;
  padding: 8px;
  border-radius: 8px;
  transition: all 0.2s var(--ease);

  &:hover {
    background: rgba(196, 69, 54, 0.08);
  }

  .stat-num {
    display: block;
    font-size: 20px;
    font-weight: 600;
    color: var(--color-primary);
    font-family: var(--font-serif);
  }

  .stat-label {
    display: block;
    font-size: 12px;
    color: var(--color-text-muted);
    margin-top: 4px;
  }
}

.side-nav {
  display: flex;
  flex-direction: column;
  gap: 6px;
  position: relative;
  z-index: 1;

  .nav-link {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 11px 14px;
    border-radius: 8px;
    font-size: 14px;
    color: var(--color-text);
    transition: all 0.2s var(--ease);
    position: relative;

    .link-arrow {
      margin-left: auto;
      color: var(--color-text-muted);
      font-size: 14px;
      opacity: 0;
      transform: translateX(-4px);
      transition: all 0.25s var(--ease-out);
    }

    &:hover {
      background: var(--color-bg-alt);
      .link-arrow {
        opacity: 1;
        transform: translateX(0);
      }
    }
    &.active {
      background: rgba(196, 69, 54, 0.08);
      color: var(--color-primary);
      font-weight: 500;
      .link-arrow {
        opacity: 1;
        transform: translateX(0);
        color: var(--color-primary);
      }
      &::before {
        content: '';
        position: absolute;
        left: 0;
        top: 8px;
        bottom: 8px;
        width: 3px;
        background: var(--color-primary);
        border-radius: 0 2px 2px 0;
      }
    }
  }
}

.side-actions {
  margin-top: 20px;
  position: relative;
  z-index: 1;
  text-align: center;
}

.profile-main {
  background: var(--color-paper);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  padding: 36px 40px;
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

.form-section {
  margin-bottom: 36px;

  &:last-of-type {
    margin-bottom: 24px;
  }
}

.form-section-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 18px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--color-border-light);

  .head-mark {
    color: var(--color-primary);
    font-size: 20px;
    line-height: 1;
  }
  .head-line {
    flex: 1;
    height: 1px;
    background: linear-gradient(90deg, var(--color-border), transparent);
  }
}

.form-section-title {
  font-family: var(--font-serif);
  font-size: 18px;
  font-weight: 600;
  color: var(--color-ink);
  letter-spacing: 1px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

.email-code-item {
  :deep(.el-form-item__content) {
    flex-direction: column;
    align-items: stretch;
  }
}

.email-code-row {
  display: flex;
  gap: 12px;
  width: 100%;

  .el-input {
    flex: 1;
  }
}

.email-code-tip {
  font-size: 12px;
  color: var(--color-text-muted);
  margin-top: 6px;
  letter-spacing: 0.3px;
}

.avatar-row {
  display: flex;
  align-items: center;
  gap: 22px;
}

.avatar-preview {
  flex-shrink: 0;
  :deep(.el-avatar) {
    border: 3px solid var(--color-accent);
  }
}

.avatar-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;

  .upload-tip {
    font-size: 12px;
    color: var(--color-text-muted);
    letter-spacing: 0.5px;
  }
}

.form-actions {
  display: flex;
  gap: 12px;
  margin-top: 8px;
  padding-top: 24px;
  border-top: 1px dashed var(--color-border);
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px dashed var(--color-border);

  .section-title {
    font-family: var(--font-serif);
    font-size: 18px;
    font-weight: 600;
    color: var(--color-ink);
    letter-spacing: 1px;
  }
  .like-sub-tabs {
    display: flex;
    gap: 8px;
    span {
      font-size: 13px;
      color: var(--color-text-muted);
      padding: 5px 14px;
      border-radius: 16px;
      cursor: pointer;
      border: 1px solid var(--color-border);
      transition: all 0.2s var(--ease);
      &:hover {
        color: var(--color-primary);
      }
      &.active {
        color: #fff;
        background: var(--color-primary);
        border-color: var(--color-primary);
      }
    }
  }
}

.comment-like-list {
  min-height: 120px;
}
.comment-like-items {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.comment-like-item {
  background: var(--color-bg-alt);
  border: 1px solid var(--color-border-light);
  border-radius: 10px;
  padding: 14px 16px;
  cursor: pointer;
  transition: all 0.2s var(--ease);
  &:hover {
    border-color: var(--color-primary);
    transform: translateY(-1px);
  }
  .cl-content {
    font-size: 14px;
    line-height: 1.6;
    color: var(--color-text);
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }
  .cl-meta {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: 8px;
    font-size: 12px;
    color: var(--color-text-muted);
    .cl-article {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      max-width: 70%;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }
}

.empty-state {
  text-align: center;
  padding: 48px 24px;

  .el-icon {
    font-size: 48px;
    color: var(--color-text-muted);
    margin-bottom: 16px;
  }

  p {
    color: var(--color-text-muted);
    margin-bottom: 24px;
  }
}

.post-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
}

.post-card {
  background: var(--color-bg-alt);
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.2s var(--ease);
  border: 1px solid var(--color-border-light);

  &:hover {
    transform: translateY(-2px);
    box-shadow: var(--shadow-md);
  }

  .post-cover {
    height: 160px;
    overflow: hidden;
    position: relative;

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    .type-badge {
      position: absolute;
      bottom: 8px;
      right: 8px;
      background: rgba(0, 0, 0, 0.6);
      color: #fff;
      padding: 4px 8px;
      border-radius: 4px;

      .el-icon {
        font-size: 14px;
      }
    }
  }

  .post-info {
    padding: 16px;

    .post-title-row {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 8px;
    }

    .post-title {
      font-size: 16px;
      font-weight: 600;
      color: var(--color-ink);
      font-family: var(--font-serif);
    }

    .status-tag {
      font-size: 11px;
      letter-spacing: 0.5px;
    }

    .post-summary {
      font-size: 13px;
      color: var(--color-text-muted);
      margin-bottom: 12px;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
      overflow: hidden;
    }

    .post-stats {
      display: flex;
      gap: 12px;
      font-size: 12px;
      color: var(--color-text-muted);

      span {
        display: flex;
        align-items: center;
        gap: 4px;
      }
    }

    .post-time {
      font-size: 12px;
      color: var(--color-text-muted);
      margin-top: 8px;
    }
  }

  .post-actions {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
    padding: 12px 16px;
    background: rgba(196, 69, 54, 0.04);
    border-top: 1px solid var(--color-border-light);
  }
}

.comment-items {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.comment-item {
  display: flex;
  gap: 16px;
  padding: 16px;
  background: var(--color-bg-alt);
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s var(--ease);
  border: 1px solid var(--color-border-light);

  &:hover {
    background: rgba(196, 69, 54, 0.04);
  }

  .comment-article {
    flex-shrink: 0;
    width: 120px;

    .article-cover {
      width: 100%;
      height: 80px;
      border-radius: 8px;
      object-fit: cover;
    }

    .article-info {
      margin-top: 8px;

      .article-title {
        font-size: 13px;
        font-weight: 500;
        color: var(--color-ink);
      }
    }
  }

  .comment-content {
    flex: 1;

    p {
      font-size: 14px;
      color: var(--color-text);
      margin-bottom: 12px;
      display: -webkit-box;
      -webkit-line-clamp: 3;
      -webkit-box-orient: vertical;
      overflow: hidden;
    }

    .comment-meta {
      display: flex;
      gap: 12px;
      font-size: 12px;
      color: var(--color-text-muted);

      span {
        display: flex;
        align-items: center;
        gap: 4px;
      }
    }
  }
}

.pagination {
  margin-top: 24px;
  justify-content: center;
}

.user-list {
  min-height: 120px;
}

.user-items {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.user-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 16px;
  background: var(--color-bg-alt);
  border: 1px solid var(--color-border-light);
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s var(--ease);

  &:hover {
    border-color: var(--color-primary);
    transform: translateY(-1px);
  }

  .user-meta {
    flex: 1;
    min-width: 0;

    .user-nickname {
      font-size: 15px;
      font-weight: 600;
      color: var(--color-ink);
      margin-bottom: 4px;
    }

    .user-bio {
      font-size: 12px;
      color: var(--color-text-muted);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  }
}

@media (max-width: 960px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
  .profile-side {
    position: static;
  }
  .form-grid {
    grid-template-columns: 1fr;
  }
  .profile-main {
    padding: 28px 24px;
  }
  .hero-title {
    font-size: 28px;
    letter-spacing: 6px;
  }
}

@media (max-width: 720px) {
  .avatar-row {
    flex-direction: column;
    align-items: flex-start;
    gap: 14px;
  }
  .post-grid {
    grid-template-columns: 1fr;
  }
  .comment-item {
    flex-direction: column;
    .comment-article {
      width: 100%;
    }
  }
}
</style>