<template>
  <div class="page article-editor">
    <div class="page-card">
      <div class="editor-header">
        <h2 class="title">{{ isEdit ? '编辑文章' : '写新文章' }}</h2>
        <div>
          <el-button @click="$router.back()">返回</el-button>
          <el-button type="primary" :loading="saving" @click="onSubmit('draft')">保存为草稿</el-button>
          <el-button type="success" :loading="saving" @click="onSubmit('publish')">发布</el-button>
        </div>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" v-loading="loading">
        <el-form-item label="文章标题" prop="title">
          <el-input v-model="form.title" placeholder="给文章起一个吸引人的标题" maxlength="120" show-word-limit />
        </el-form-item>

        <el-form-item label="文章摘要" prop="summary">
          <el-input
            v-model="form.summary"
            type="textarea"
            :rows="2"
            placeholder="一句话概括文章内容，将显示在列表和分享卡片中"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :xs="24" :md="8">
            <el-form-item label="分类" prop="categoryId">
              <el-select v-model="form.categoryId" placeholder="选择分类" style="width: 100%">
                <el-option
                  v-for="c in categories"
                  :key="c.id"
                  :label="c.name"
                  :value="c.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="标签" prop="tagIds">
              <el-select
                v-model="form.tagIds"
                multiple
                collapse-tags
                collapse-tags-tooltip
                placeholder="选择标签"
                style="width: 100%"
              >
                <el-option v-for="t in tags" :key="t.id" :label="t.name" :value="t.id">
                  <span style="float: left">{{ t.name }}</span>
                  <span
                    style="float: right; width: 12px; height: 12px; border-radius: 2px; margin-top: 7px"
                    :style="{ background: t.color }"
                  />
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="封面图">
              <el-upload
                class="cover-uploader"
                :action="uploadUrl"
                :headers="uploadHeaders"
                name="file"
                :show-file-list="false"
                :on-success="onUploadSuccess"
                :on-error="onUploadError"
                :before-upload="beforeUpload"
                accept="image/*"
              >
                <div v-if="form.coverImage" class="cover-preview">
                  <img :src="form.coverImage" />
                  <div class="cover-mask">
                    <el-icon><Edit /></el-icon>
                    <span>更换</span>
                  </div>
                </div>
                <div v-else class="cover-empty">
                  <el-icon><Plus /></el-icon>
                  <span>点击上传</span>
                </div>
              </el-upload>
              <div v-if="form.coverImage" class="cover-clear">
                <el-button link size="small" type="danger" @click="form.coverImage = ''">清除封面</el-button>
              </div>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :xs="12" :sm="6">
            <el-form-item label="发布状态">
              <el-radio-group v-model="form.status">
                <el-radio :value="0">草稿</el-radio>
                <el-radio :value="1">发布</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :xs="12" :sm="6">
            <el-form-item label="置顶">
              <el-switch v-model="form.isTop" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :xs="12" :sm="6">
            <el-form-item label="精华">
              <el-switch v-model="form.isFeatured" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="正文" prop="content">
          <div class="md-wrap">
            <MarkdownEditor v-model="form.content" :placeholder="'开始书写你的内容...'" />
          </div>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Edit } from '@element-plus/icons-vue'
import MarkdownEditor from '@/components/MarkdownEditor.vue'
import { getArticle, createArticle, updateArticle } from '@/api/article'
import { listCategories } from '@/api/category'
import { listTags } from '@/api/tag'
import { getToken } from '@/utils/auth'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => !!route.params.id)
const formRef = ref(null)
const loading = ref(false)
const saving = ref(false)
const categories = ref([])
const tags = ref([])

const form = reactive({
  id: null,
  title: '',
  summary: '',
  content: '',
  categoryId: null,
  tagIds: [],
  coverImage: '',
  status: 0,
  isTop: 0,
  isFeatured: 0
})

const rules = {
  title: [{ required: true, message: '请输入文章标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入文章内容', trigger: 'blur' }]
}

const uploadUrl = '/api/v1/upload/image'
const uploadHeaders = computed(() => ({ Authorization: 'Bearer ' + getToken() }))

function beforeUpload(file) {
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 5MB')
    return false
  }
  return true
}

function onUploadSuccess(res) {
  if (res?.code === 200) {
    form.coverImage = res.data?.url
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(res?.message || '上传失败')
  }
}

function onUploadError() {
  ElMessage.error('上传失败')
}

async function loadOptions() {
  try {
    const [cats, ts] = await Promise.all([listCategories(), listTags()])
    categories.value = cats || []
    tags.value = ts || []
  } catch (e) {
    categories.value = []
    tags.value = []
  }
}

async function loadArticle() {
  if (!isEdit.value) return
  loading.value = true
  try {
    const res = await getArticle(route.params.id)
    if (res) {
      Object.assign(form, {
        id: res.id,
        title: res.title || '',
        summary: res.summary || '',
        content: res.content || '',
        categoryId: res.categoryId || null,
        tagIds: (res.tags || []).map((t) => t.id),
        coverImage: res.coverImage || '',
        status: res.status ?? 0,
        isTop: res.isTop ? 1 : 0,
        isFeatured: res.isFeatured ? 1 : 0
      })
    }
  } catch (e) {
    /* ignore */
  } finally {
    loading.value = false
  }
}

async function onSubmit(mode) {
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  if (mode === 'publish') form.status = 1
  else form.status = 0
  saving.value = true
  try {
    const payload = {
      title: form.title,
      summary: form.summary,
      content: form.content,
      categoryId: form.categoryId,
      tagIds: form.tagIds,
      coverImage: form.coverImage,
      status: form.status,
      isTop: form.isTop,
      isFeatured: form.isFeatured
    }
    if (isEdit.value) {
      await updateArticle(form.id, payload)
      ElMessage.success('更新成功')
    } else {
      const res = await createArticle(payload)
      ElMessage.success('保存成功')
      if (res?.id) {
        router.replace(`/article/edit/${res.id}`)
      }
    }
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await loadOptions()
  await loadArticle()
})
</script>

<style lang="scss" scoped>
.article-editor {
  .editor-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 16px;
    .title {
      margin: 0;
      font-size: 18px;
      color: #0f172a;
    }
  }
  .md-wrap {
    width: 100%;
    height: 560px;
  }
  :deep(.el-form-item) {
    margin-bottom: 18px;
  }
  .cover-uploader {
    display: inline-block;
    .cover-preview {
      position: relative;
      width: 200px;
      height: 120px;
      border-radius: 6px;
      overflow: hidden;
      border: 1px solid #e2e8f0;
      cursor: pointer;
      img {
        width: 100%;
        height: 100%;
        object-fit: cover;
      }
      .cover-mask {
        position: absolute;
        inset: 0;
        background: rgba(15, 23, 42, 0.5);
        color: #fff;
        display: flex;
        align-items: center;
        justify-content: center;
        gap: 4px;
        opacity: 0;
        transition: opacity 0.15s;
      }
      &:hover .cover-mask {
        opacity: 1;
      }
    }
    .cover-empty {
      width: 200px;
      height: 120px;
      border: 1px dashed #cbd5e1;
      border-radius: 6px;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 4px;
      color: #64748b;
      cursor: pointer;
      &:hover {
        border-color: #409eff;
        color: #409eff;
      }
    }
  }
  .cover-clear {
    margin-top: 4px;
  }
}
</style>
