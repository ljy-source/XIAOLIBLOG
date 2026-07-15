<template>
  <div class="post-editor-page">
    <!-- Hero header -->
    <section class="editor-hero">
      <div class="hero-decor hero-decor-1"></div>
      <div class="hero-decor hero-decor-2"></div>
      <div class="container hero-inner">
        <div class="hero-tag">
          <span class="dot"></span>
          {{ isEdit ? 'EDIT' : 'CREATE' }}
        </div>
        <h1 class="hero-title">{{ isEdit ? '编 辑 帖 子' : '发 布 帖 子' }}</h1>
        <p class="hero-subtitle">{{ isEdit ? '修改并保存你的帖子' : '分享你的想法、照片或视频' }}</p>
      </div>
    </section>

    <div class="container main-wrap">
      <div class="editor-card fade-in-up">
        <!-- 帖子类型选择 -->
        <div class="type-selector">
          <div class="type-option" :class="{ active: postType === 0 }" @click="postType = 0">
            <el-icon><EditPen /></el-icon>
            <span>文字</span>
          </div>
          <div class="type-option" :class="{ active: postType === 1 }" @click="postType = 1">
            <el-icon><Picture /></el-icon>
            <span>图片</span>
          </div>
          <div class="type-option" :class="{ active: postType === 2 }" @click="postType = 2">
            <el-icon><VideoPlay /></el-icon>
            <span>视频</span>
          </div>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" v-loading="loading">
          <!-- 标题 -->
          <el-form-item label="标题" prop="title">
            <el-input v-model="form.title" placeholder="给你的帖子起个标题" maxlength="200" show-word-limit />
          </el-form-item>

          <!-- 文字帖子：Markdown编辑 -->
          <div v-if="postType === 0" class="content-section">
            <el-form-item label="内容" prop="content">
              <el-input
                v-model="form.content"
                type="textarea"
                :rows="12"
                placeholder="写下你想说的话...支持Markdown格式"
                maxlength="10000"
                show-word-limit
              />
            </el-form-item>

            <!-- AI 写作助手 -->
            <div v-if="aiEnabled" class="ai-assistant">
              <div class="ai-head">
                <span class="ai-title">
                  <el-icon><MagicStick /></el-icon>
                  AI 写作助手
                </span>
                <span v-if="aiMock" class="ai-badge">本地演示</span>
              </div>
              <div class="ai-actions">
                <el-button
                  :loading="aiLoading.summary"
                  :disabled="aiBusy"
                  @click="onGenSummary"
                  round
                >生成摘要</el-button>
                <el-button
                  :loading="aiLoading.tags"
                  :disabled="aiBusy"
                  @click="onGenTags"
                  round
                >建议标签</el-button>
                <el-button
                  :loading="aiLoading.polish"
                  :disabled="aiBusy"
                  @click="onPolish"
                  round
                >润色全文</el-button>
              </div>
              <p class="ai-tip">AI 生成结果需你确认后才会写入，随时可撤销。</p>

              <!-- 润色结果预览 -->
              <div v-if="polishResult" class="ai-result">
                <div class="ai-result-head">润色结果预览</div>
                <div class="ai-result-body">{{ polishResult }}</div>
                <div class="ai-result-actions">
                  <el-button size="small" type="primary" @click="applyPolish" round>应用到正文</el-button>
                  <el-button size="small" @click="polishResult = ''" round>放弃</el-button>
                </div>
              </div>
            </div>
          </div>

          <!-- 图片帖子：多图上传 -->
          <div v-if="postType === 1" class="content-section">
            <el-form-item label="图片">
              <div class="image-upload-area">
                <el-upload
                  v-model:file-list="imageFileList"
                  list-type="picture-card"
                  :multiple="true"
                  :limit="9"
                  :before-upload="beforeImageUpload"
                  :http-request="handleImageUpload"
                  accept="image/*"
                >
                  <el-icon><Plus /></el-icon>
                </el-upload>
                <p class="upload-tip">最多上传9张图片，单张不超过5MB</p>
              </div>
            </el-form-item>
          </div>

          <!-- 视频帖子：视频上传 -->
          <div v-if="postType === 2" class="content-section">
            <el-form-item label="视频">
              <div class="video-upload-area">
                <div v-if="!form.videoUrl" class="video-upload-box" @click="!videoUploading && triggerVideoUpload()">
                  <template v-if="!videoUploading">
                    <el-icon class="upload-icon"><VideoPlay /></el-icon>
                    <span>点击上传视频</span>
                    <p class="upload-tip">支持 MP4/WebM 等格式，不超过100MB</p>
                  </template>
                  <template v-else>
                    <el-icon class="upload-icon is-loading"><Loading /></el-icon>
                    <span>视频上传中…</span>
                  </template>
                </div>
                <div v-else class="video-preview">
                  <video :src="form.videoUrl" controls class="preview-video"></video>
                  <el-button type="danger" size="small" @click="removeVideo" class="remove-btn">
                    <el-icon><Delete /></el-icon> 移除
                  </el-button>
                </div>
                <input
                  ref="videoInputRef"
                  type="file"
                  accept="video/*"
                  style="display: none"
                  @change="handleVideoChange"
                />
              </div>
            </el-form-item>
            <el-form-item label="视频封面">
              <div class="cover-upload-area">
                <el-upload
                  :show-file-list="false"
                  :before-upload="beforeImageUpload"
                  :http-request="handleCoverUpload"
                  accept="image/*"
                >
                  <div v-if="!form.coverImage" class="cover-upload-box">
                    <el-icon><Plus /></el-icon>
                    <span>上传封面</span>
                  </div>
                  <div v-else class="cover-preview">
                    <img :src="form.coverImage" alt="封面" />
                    <el-icon class="replace-icon"><Refresh /></el-icon>
                  </div>
                </el-upload>
                <p class="upload-tip">可选，建议上传封面图</p>
              </div>
            </el-form-item>
          </div>

          <!-- 摘要（可选） -->
          <el-form-item label="摘要（可选）">
            <el-input
              v-model="form.summary"
              type="textarea"
              :rows="2"
              placeholder="简单描述一下这篇帖子..."
              maxlength="500"
              show-word-limit
            />
          </el-form-item>

          <!-- 分类（可选） -->
          <el-form-item label="分类（可选）">
            <el-select v-model="form.categoryId" placeholder="选择分类" clearable>
              <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
            </el-select>
          </el-form-item>

          <!-- 标签（可选，输入 # 添加） -->
          <el-form-item label="标签（可选）">
            <div class="tag-input-wrap">
              <div class="tag-chips" v-if="form.tags.length">
                <el-tag
                  v-for="(tag, idx) in selectedTagDisplay"
                  :key="idx"
                  closable
                  :type="tag.isNew ? 'warning' : ''"
                  @close="removeTag(idx)"
                  class="tag-chip"
                >
                  {{ tag.label }}
                </el-tag>
              </div>
              <el-input
                v-model="tagInput"
                placeholder="输入 # 添加标签，回车确认新标签"
                @input="onTagInput"
                @keydown.enter.prevent="onTagEnter"
                @keydown.backspace="onTagBackspace"
                @focus="onTagFocus"
                @blur="onTagBlur"
              />
              <div class="tag-suggestions" v-show="showSuggestions && filteredSuggestions.length">
                <div
                  v-for="t in filteredSuggestions"
                  :key="t.id"
                  class="suggestion-item"
                  @mousedown.prevent="selectExistingTag(t)"
                >
                  <span class="dot" :style="{ background: t.color || '#909399' }"></span>
                  {{ t.name }}
                </div>
              </div>
            </div>
          </el-form-item>

          <!-- 操作按钮 -->
          <div class="form-actions">
            <el-button size="large" @click="goBack" round>
              <el-icon><Back /></el-icon>
              取 消
            </el-button>
            <el-button v-if="!isEdit" size="large" @click="onSaveDraft" plain round>
              <el-icon><Document /></el-icon>
              保存草稿
            </el-button>
            <el-button type="primary" size="large" :loading="submitting" @click="handleSubmit" round>
              <el-icon><Check /></el-icon>
              {{ isEdit ? '保 存' : '发 布' }}
            </el-button>
          </div>
          <p v-if="draftSavedAt && !isEdit" class="draft-tip">
            草稿已自动保存于 {{ draftSavedAt }}
            <span class="draft-clear" @click="clearDraft">放弃草稿</span>
          </p>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { EditPen, Picture, VideoPlay, Plus, Delete, Refresh, Back, Check, MagicStick, Document, Loading } from '@element-plus/icons-vue'
import { createPost, updatePost, getMyPostDetail } from '@/api/userPost'
import { uploadImage, uploadVideo } from '@/api/upload'
import { getCategories } from '@/api/category'
import { getAgentStatus, genSummary, genTags, polishContent } from '@/api/agent'
import { useSiteStore } from '@/stores/site'

const router = useRouter()
const route = useRoute()
const siteStore = useSiteStore()
const formRef = ref()
const videoInputRef = ref()
const loading = ref(false)
const submitting = ref(false)
const videoUploading = ref(false)
const categories = ref([])
const allTags = computed(() => siteStore.tags)
const tagInput = ref('')
const showSuggestions = ref(false)

const postType = ref(0) // 0文字 1图片 2视频
const imageFileList = ref([]) // 图片列表
const uploadedImageUrls = ref([]) // 已上传的图片URL
const editId = ref(null) // 编辑模式下的帖子ID
const isEdit = computed(() => !!editId.value)

const form = reactive({
  title: '',
  content: '',
  summary: '',
  coverImage: '',
  categoryId: null,
  tags: [],
  images: [],
  videoUrl: ''
})

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }]
}

// ---------- AI 写作助手 ----------
const aiEnabled = ref(false)
const aiMock = ref(false)
const aiLoading = reactive({ summary: false, tags: false, polish: false })
const polishResult = ref('')
// 任一 AI 操作进行中时禁用其它按钮，避免并发
const aiBusy = computed(() => aiLoading.summary || aiLoading.tags || aiLoading.polish)

async function loadAgentStatus() {
  try {
    const data = await getAgentStatus()
    aiEnabled.value = !!data?.enabled
    aiMock.value = !!data?.mock
  } catch (e) {
    aiEnabled.value = false
  }
}

// 校验正文非空，AI 操作前的统一前置
function ensureContent() {
  if (!form.content || !form.content.trim()) {
    ElMessage.warning('请先填写正文内容')
    return false
  }
  return true
}

// 真实本地模型（非 mock）生成较慢，开始前提示等待时长，避免误以为卡死
function notifyAiStart() {
  if (!aiMock.value) {
    ElMessage.info('AI 正在生成，本地模型约需 30 秒，请稍候…')
  }
}

async function onGenSummary() {
  if (!ensureContent()) return
  notifyAiStart()
  aiLoading.summary = true
  try {
    const data = await genSummary({ title: form.title, content: form.content })
    if (data?.summary) {
      form.summary = data.summary
      ElMessage.success('摘要已生成并填入')
    }
  } catch (e) {
    /* error handled by interceptor */
  } finally {
    aiLoading.summary = false
  }
}

async function onGenTags() {
  if (!ensureContent()) return
  notifyAiStart()
  aiLoading.tags = true
  try {
    const data = await genTags({ title: form.title, content: form.content, topN: 5 })
    const tags = Array.isArray(data?.tags) ? data.tags : []
    let added = 0
    tags.forEach((name) => {
      const t = String(name).trim()
      if (!t) return
      // 已有同名标签(id 或字符串)则跳过
      const existId = allTags.value.find((x) => x.name.toLowerCase() === t.toLowerCase())
      if (existId) {
        if (!form.tags.includes(existId.id)) {
          form.tags.push(existId.id)
          added++
        }
      } else if (!form.tags.some((x) => typeof x === 'string' && x.toLowerCase() === t.toLowerCase())) {
        form.tags.push(t)
        added++
      }
    })
    ElMessage.success(added > 0 ? `已添加 ${added} 个标签` : '没有新增标签（可能已存在）')
  } catch (e) {
    /* error handled */
  } finally {
    aiLoading.tags = false
  }
}

async function onPolish() {
  if (!ensureContent()) return
  notifyAiStart()
  aiLoading.polish = true
  try {
    const data = await polishContent({ title: form.title, content: form.content })
    if (data?.content) {
      polishResult.value = data.content
    }
  } catch (e) {
    /* error handled */
  } finally {
    aiLoading.polish = false
  }
}

function applyPolish() {
  if (polishResult.value) {
    form.content = polishResult.value
    polishResult.value = ''
    ElMessage.success('已应用润色结果')
  }
}

// 加载分类列表（标签已从 siteStore.tags 同步获取，无需单独加载）
async function loadCategories() {
  try {
    const data = await getCategories()
    categories.value = Array.isArray(data) ? data : (data?.list || [])
  } catch (e) {
    // ignore
  }
  // 始终以最新标签数据填充下拉。
  // 注意: 不能只在 siteStore.tags 为空时才拉取——否则在后台/其它页面新建标签后,
  // 当前 SPA 的 store 仍是旧值, 这里就不会重新拉取, 导致下拉"缺少"最新标签。
  siteStore.fetchTags().catch(() => {})
}

// ---------- 标签输入（hashtag 模式） ----------
const selectedTagDisplay = computed(() => {
  return form.tags.map((tag) => {
    if (typeof tag === 'number') {
      const found = allTags.value.find((t) => t.id === tag)
      return { label: found ? found.name : `#${tag}`, isNew: false }
    }
    return { label: String(tag), isNew: true }
  })
})

const filteredSuggestions = computed(() => {
  const raw = tagInput.value
  // 仅在输入 # 后才显示建议下拉
  if (!raw.startsWith('#')) return []
  const query = raw.slice(1).trim().toLowerCase()
  const selectedIds = form.tags.filter((x) => typeof x === 'number')
  if (!query) {
    // 只输入 #，显示所有未选中的已有标签
    return allTags.value.filter((t) => !selectedIds.includes(t.id))
  }
  // 有搜索词，过滤匹配的未选中标签
  return allTags.value.filter((t) => {
    if (selectedIds.includes(t.id)) return false
    return t.name.toLowerCase().includes(query)
  })
})

function onTagInput() {
  showSuggestions.value = tagInput.value.startsWith('#')
}

function onTagEnter() {
  const raw = tagInput.value.trim()
  if (!raw) return
  const name = raw.startsWith('#') ? raw.slice(1).trim() : raw.trim()
  if (!name) return
  // 检查是否精确匹配已有标签（用户输入了完整标签名但没从下拉选）
  const existing = allTags.value.find((t) => t.name.toLowerCase() === name.toLowerCase())
  if (existing) {
    if (!form.tags.includes(existing.id)) {
      form.tags.push(existing.id)
    }
  } else {
    if (!form.tags.some((x) => typeof x === 'string' && x.toLowerCase() === name.toLowerCase())) {
      form.tags.push(name)
    }
  }
  tagInput.value = ''
  showSuggestions.value = false
}

function selectExistingTag(t) {
  if (!form.tags.includes(t.id)) {
    form.tags.push(t.id)
  }
  tagInput.value = ''
  showSuggestions.value = false
}

function removeTag(idx) {
  form.tags.splice(idx, 1)
}

function onTagBackspace() {
  if (tagInput.value === '' && form.tags.length > 0) {
    form.tags.pop()
  }
}

function onTagFocus() {
  // 聚焦时同步一次最新标签, 保证下拉包含刚新建的标签(即便本页 store 尚未刷新)
  siteStore.fetchTags().catch(() => {})
  if (tagInput.value.startsWith('#')) {
    showSuggestions.value = true
  }
}

function onTagBlur() {
  // 延迟关闭，让 mousedown 点击建议项先执行
  setTimeout(() => {
    showSuggestions.value = false
    // blur 时处理残留输入（用户打字后直接点击其他区域）
    if (tagInput.value.trim()) {
      onTagEnter()
    }
  }, 150)
}

// ---------- 图片/视频上传 ----------
function beforeImageUpload(file) {
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片大小不能超过5MB')
    return false
  }
  if (!file.type.startsWith('image/')) {
    ElMessage.error('请上传图片文件')
    return false
  }
  return true
}

async function handleImageUpload(option) {
  try {
    const res = await uploadImage(option.file)
    uploadedImageUrls.value.push(res.url)
    // 更新form.images
    form.images = uploadedImageUrls.value
  } catch (e) {
    ElMessage.error('图片上传失败')
  }
}

function triggerVideoUpload() {
  videoInputRef.value?.click()
}

async function handleVideoChange(e) {
  const file = e.target.files[0]
  if (!file) return
  if (!file.type.startsWith('video/')) {
    ElMessage.error('请上传视频文件')
    e.target.value = ''
    return
  }
  if (file.size > 100 * 1024 * 1024) {
    ElMessage.error('视频大小不能超过100MB')
    e.target.value = ''
    return
  }
  videoUploading.value = true
  try {
    const res = await uploadVideo(file)
    form.videoUrl = res.url
    ElMessage.success('视频上传成功')
  } catch (e) {
    ElMessage.error('视频上传失败')
  } finally {
    videoUploading.value = false
    // 允许再次选择同一文件
    e.target.value = ''
  }
}

function removeVideo() {
  form.videoUrl = ''
}

async function handleCoverUpload(option) {
  try {
    const res = await uploadImage(option.file)
    form.coverImage = res.url
  } catch (e) {
    ElMessage.error('封面上传失败')
  }
}

// ---------- 草稿保护（仅新建模式自动保存） ----------
const DRAFT_KEY = 'blog_post_draft'
let draftTimer = null
const draftSavedAt = ref('')

function buildDraft() {
  return {
    postType: postType.value,
    title: form.title,
    content: form.content,
    summary: form.summary,
    coverImage: form.coverImage,
    categoryId: form.categoryId,
    tags: [...form.tags],
    images: [...form.images],
    videoUrl: form.videoUrl,
    savedAt: Date.now()
  }
}

function saveDraft() {
  if (isEdit.value) return
  try {
    localStorage.setItem(DRAFT_KEY, JSON.stringify(buildDraft()))
    draftSavedAt.value = new Date().toLocaleTimeString()
  } catch (e) {
    /* 忽略持久化异常（如隐私模式/超额） */
  }
}

function loadDraft() {
  try {
    const raw = localStorage.getItem(DRAFT_KEY)
    return raw ? JSON.parse(raw) : null
  } catch (e) {
    return null
  }
}

function clearDraft() {
  localStorage.removeItem(DRAFT_KEY)
  draftSavedAt.value = ''
}

function applyDraft(d) {
  if (!d) return
  postType.value = d.postType ?? 0
  form.title = d.title || ''
  form.content = d.content || ''
  form.summary = d.summary || ''
  form.coverImage = d.coverImage || ''
  form.categoryId = d.categoryId ?? null
  form.tags = Array.isArray(d.tags) ? [...d.tags] : []
  form.images = Array.isArray(d.images) ? [...d.images] : []
  uploadedImageUrls.value = [...form.images]
  imageFileList.value = form.images.map((url, i) => ({ name: `img${i}`, url }))
  form.videoUrl = d.videoUrl || ''
  draftSavedAt.value = d.savedAt ? new Date(d.savedAt).toLocaleTimeString() : ''
}

function onSaveDraft() {
  saveDraft()
  ElMessage.success(draftSavedAt.value ? `草稿已保存（${draftSavedAt.value}）` : '草稿已保存')
}

// 表单任意变化后 800ms 防抖写入 localStorage（仅新建模式）
watch([form, postType], () => {
  if (isEdit.value) return
  if (draftTimer) clearTimeout(draftTimer)
  draftTimer = setTimeout(saveDraft, 800)
}, { deep: true })

// 监听图片上传状态
watch(imageFileList, (list) => {
  // 当用户移除图片时，同步更新uploadedImageUrls
  if (list.length < uploadedImageUrls.value.length) {
    uploadedImageUrls.value = uploadedImageUrls.value.slice(0, list.length)
    form.images = uploadedImageUrls.value
  }
})

async function handleSubmit() {
  if (!formRef.value) return

  // 提交前处理 tagInput 中残留的未确认标签（用户打字后直接点保存，没有按回车）
  if (tagInput.value.trim()) {
    onTagEnter()
  }

  // 根据类型验证
  if (postType.value === 0) {
    try {
      await formRef.value.validate()
    } catch {
      return
    }
  } else if (postType.value === 1) {
    if (form.images.length === 0) {
      ElMessage.error('请至少上传一张图片')
      return
    }
  } else if (postType.value === 2) {
    if (!form.videoUrl) {
      ElMessage.error('请上传视频')
      return
    }
  }

  submitting.value = true
  try {
    const data = {
      title: form.title,
      summary: form.summary,
      coverImage: form.coverImage,
      categoryId: form.categoryId,
  type: postType.value,
  // 标签：数字为已存在标签ID，字符串为需新建的标签名
  tagIds: form.tags.filter((x) => typeof x === 'number'),
  tagNames: form.tags
    .filter((x) => typeof x === 'string')
    .map((x) => String(x).trim())
    .filter((s) => s.length > 0)
}
    // 新建时不传 status，由后端根据 article.audit 配置决定是直接发布(1)还是待审核(3)
    if (!isEdit.value) {
      // data.status 不传，后端自动填充
    }

    if (postType.value === 0) {
      data.content = form.content
    } else if (postType.value === 1) {
      data.images = form.images
    } else if (postType.value === 2) {
      data.videoUrl = form.videoUrl
    }

    if (isEdit.value) {
      await updatePost(editId.value, data)
      ElMessage.success('更新成功')
    } else {
      const res = await createPost(data)
      // 后端返回 { id, status }，根据 status 给不同提示
      if (res?.status === 3) {
        ElMessage.success('提交成功，等待审核')
      } else {
        ElMessage.success('发布成功')
      }
    }
    // 刷新分类/标签计数（发布/保存会改变分类、标签文章数，需同步到首页/分类页/标签云）
    await siteStore.fetchCategories().catch(() => {})
    await siteStore.fetchTags().catch(() => {})
    // 发布成功后清除本地草稿
    clearDraft()
    router.push('/profile/posts')
  } catch (e) {
    // error handled
  } finally {
    submitting.value = false
  }
}

// 编辑模式：加载帖子并回填表单
async function loadPost() {
  loading.value = true
  try {
    const data = await getMyPostDetail(editId.value)
    postType.value = data.type ?? 0
    form.title = data.title || ''
    form.content = data.content || ''
    form.summary = data.summary || ''
    form.coverImage = data.coverImage || ''
    form.categoryId = data.categoryId || null
    // 编辑回填：已有标签用其 id 预选（支持多选/新建）
    form.tags = Array.isArray(data.tags) ? data.tags.map((t) => t.id) : []
    if (data.type === 1 && Array.isArray(data.images)) {
      uploadedImageUrls.value = [...data.images]
      form.images = [...data.images]
      imageFileList.value = data.images.map((url, i) => ({ name: `img${i}`, url }))
    } else if (data.type === 2) {
      form.videoUrl = data.videoUrl || ''
    }
  } catch (e) {
    ElMessage.error('加载帖子失败')
  } finally {
    loading.value = false
  }
}

function goBack() {
  router.back()
}

onMounted(() => {
  loadCategories()
  loadAgentStatus()
  const id = route.params.id
  if (id) {
    editId.value = id
    loadPost()
  } else if (!isEdit.value) {
    // 新建模式：尝试恢复上次未发布的草稿
    const d = loadDraft()
    if (d && (d.title || d.content || (d.images && d.images.length) || d.videoUrl)) {
      applyDraft(d)
      ElMessage.info('已为你恢复上次未发布的草稿')
    }
  }
})
</script>

<style lang="scss" scoped>
.post-editor-page {
  padding-bottom: 48px;
}

.editor-hero {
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
  max-width: 800px;
}

.editor-card {
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  padding: 36px 40px;
  box-shadow: var(--shadow-sm);
  position: relative;
  /* 去掉 overflow: hidden —— 它会裁剪绝对定位的子元素(如标签下拉),
     导致下拉被截断且无法滚动。::before 装饰层用 inset:0 + border-radius 已由圆角自然裁剪。 */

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

.type-selector {
  display: flex;
  gap: 16px;
  margin-bottom: 32px;
  padding-bottom: 20px;
  border-bottom: 1px dashed var(--color-border);
}

.type-option {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 16px;
  border-radius: 12px;
  background: var(--color-bg-alt);
  cursor: pointer;
  transition: all 0.2s var(--ease);
  font-family: var(--font-sans);

  .el-icon {
    font-size: 28px;
    color: var(--color-text-muted);
  }

  span {
    font-size: 14px;
    color: var(--color-text);
    letter-spacing: 1px;
  }

  &:hover {
    background: rgba(196, 69, 54, 0.06);
  }

  &.active {
    background: rgba(196, 69, 54, 0.12);
    border: 2px solid var(--color-primary);

    .el-icon,
    span {
      color: var(--color-primary);
    }
  }
}

.content-section {
  margin-bottom: 24px;
}

.ai-assistant {
  margin-top: -8px;
  margin-bottom: 24px;
  padding: 16px 18px;
  border: 1px dashed var(--color-border);
  border-radius: 12px;
  background: linear-gradient(135deg, rgba(196, 69, 54, 0.04), rgba(232, 195, 158, 0.08));
}

.ai-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;

  .ai-title {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-family: var(--font-sans);
    font-size: 14px;
    font-weight: 600;
    color: var(--color-primary);
    letter-spacing: 1px;
  }

  .ai-badge {
    font-size: 11px;
    padding: 2px 8px;
    border-radius: 10px;
    background: rgba(196, 69, 54, 0.12);
    color: var(--color-primary);
    letter-spacing: 0.5px;
  }
}

.ai-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.ai-tip {
  margin-top: 10px;
  font-size: 12px;
  color: var(--color-text-muted);
  letter-spacing: 0.3px;
}

.ai-result {
  margin-top: 14px;
  border: 1px solid var(--color-border-light);
  border-radius: 10px;
  background: #fff;
  overflow: hidden;

  .ai-result-head {
    padding: 8px 12px;
    font-size: 12px;
    font-weight: 600;
    color: var(--color-text);
    background: var(--color-bg-alt);
    border-bottom: 1px solid var(--color-border-light);
  }

  .ai-result-body {
    padding: 12px;
    max-height: 260px;
    overflow-y: auto;
    font-size: 13px;
    line-height: 1.7;
    color: #1f2937;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .ai-result-actions {
    display: flex;
    gap: 8px;
    padding: 10px 12px;
    border-top: 1px solid var(--color-border-light);
  }
}

.image-upload-area {
  :deep(.el-upload-list--picture-card) {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
  }

  :deep(.el-upload--picture-card) {
    width: 120px;
    height: 120px;
    border-radius: 8px;
    background: var(--color-bg-alt);
    border: 1px dashed var(--color-border);
  }

  .upload-tip {
    margin-top: 12px;
    font-size: 12px;
    color: var(--color-text-muted);
  }
}

.video-upload-area {
  .video-upload-box {
    width: 100%;
    height: 200px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 12px;
    background: var(--color-bg-alt);
    border: 2px dashed var(--color-border);
    border-radius: 12px;
    cursor: pointer;
    transition: all 0.2s var(--ease);

    &:hover {
      border-color: var(--color-primary);
      background: rgba(196, 69, 54, 0.06);
    }

    .upload-icon {
      font-size: 48px;
      color: var(--color-text-muted);
    }

    span {
      font-size: 16px;
      color: var(--color-text);
    }

    .upload-tip {
      font-size: 12px;
      color: var(--color-text-muted);
    }
  }

  .video-preview {
    position: relative;

    .preview-video {
      width: 100%;
      max-height: 300px;
      border-radius: 12px;
    }

    .remove-btn {
      position: absolute;
      top: 12px;
      right: 12px;
    }
  }
}

.cover-upload-area {
  .cover-upload-box {
    width: 160px;
    height: 120px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    background: var(--color-bg-alt);
    border: 2px dashed var(--color-border);
    border-radius: 8px;
    cursor: pointer;

    .el-icon {
      font-size: 24px;
      color: var(--color-text-muted);
    }

    span {
      font-size: 12px;
      color: var(--color-text-muted);
    }
  }

  .cover-preview {
    width: 160px;
    height: 120px;
    border-radius: 8px;
    overflow: hidden;
    position: relative;

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    .replace-icon {
      position: absolute;
      bottom: 8px;
      right: 8px;
      font-size: 16px;
      color: #fff;
      background: rgba(0, 0, 0, 0.5);
      padding: 4px;
      border-radius: 4px;
    }
  }

  .upload-tip {
    margin-top: 8px;
    font-size: 12px;
    color: var(--color-text-muted);
  }
}

.video-upload-area .is-loading {
  animation: xb-spin 1s linear infinite;
}
@keyframes xb-spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.tag-input-wrap {
  position: relative;
  width: 100%;
}

.tag-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 8px;
}

.tag-chip {
  cursor: default;
}

.tag-suggestions {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  z-index: 10;
  background: #fff;
  border: 1px solid var(--color-border-light);
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  max-height: 360px;
  overflow-y: auto;
  margin-top: 4px;
}

.suggestion-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.15s;

  &:hover {
    background: rgba(196, 69, 54, 0.06);
  }

  .dot {
    width: 12px;
    height: 12px;
    border-radius: 50%;
    display: inline-block;
    border: 1px solid rgba(255, 255, 255, 0.3);
  }
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 24px;
  padding-top: 24px;
  border-top: 1px dashed var(--color-border);
}

.draft-tip {
  margin-top: 12px;
  text-align: right;
  font-size: 12px;
  color: var(--color-text-muted);
  letter-spacing: 0.3px;

  .draft-clear {
    margin-left: 10px;
    color: var(--color-danger);
    cursor: pointer;
    &:hover {
      text-decoration: underline;
    }
  }
}

@media (max-width: 720px) {
  .main-wrap {
    padding: 0 16px;
  }

  .editor-card {
    padding: 24px 20px;
  }

  .type-selector {
    flex-direction: column;
    gap: 8px;
  }

  .type-option {
    padding: 12px;
  }
}
</style>