<template>
  <div class="page">
    <div class="page-card">
      <div class="page-toolbar">
        <div class="left">
          <el-input
            v-model="keyword"
            placeholder="搜索友链"
            style="width: 240px"
            clearable
            :prefix-icon="Search"
          />
        </div>
        <div class="right">
          <el-button type="primary" :icon="Plus" @click="openDialog()">新增友链</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="filteredList" border stripe>
        <el-table-column type="index" label="#" width="60" />
        <el-table-column label="Logo" width="80" align="center">
          <template #default="{ row }">
            <el-avatar :size="36" :src="row.logo" shape="square">
              <span>{{ row.name?.slice(0, 1) }}</span>
            </el-avatar>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="名称" min-width="160" />
        <el-table-column prop="url" label="链接" min-width="240">
          <template #default="{ row }">
            <a :href="row.url" target="_blank" class="text-ellipsis" style="display: inline-block; max-width: 360px;">
              {{ row.url }}
            </a>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="200">
          <template #default="{ row }">
            <span class="text-ellipsis">{{ row.description || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="80" align="center" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" :icon="Delete" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无友链" />
        </template>
      </el-table>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑友链' : '新增友链'"
      width="520px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="友链名称" maxlength="64" />
        </el-form-item>
        <el-form-item label="链接" prop="url">
          <el-input v-model="form.url" placeholder="https://" />
        </el-form-item>
        <el-form-item label="Logo">
          <el-upload
            class="logo-uploader"
            :action="uploadUrl"
            :headers="uploadHeaders"
            name="file"
            :show-file-list="false"
            :on-success="onUploadSuccess"
            :on-error="onUploadError"
            accept="image/*"
          >
            <div v-if="form.logo" class="logo-preview">
              <img :src="form.logo" />
              <span class="mask">点击更换</span>
            </div>
            <div v-else class="logo-empty">
              <el-icon><Plus /></el-icon>
              <span>上传 Logo</span>
            </div>
          </el-upload>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Edit, Delete, Search } from '@element-plus/icons-vue'
import { listFriendLinks, createFriendLink, updateFriendLink, deleteFriendLink } from '@/api/site'
import { getToken } from '@/utils/auth'

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const keyword = ref('')
const dialogVisible = ref(false)
const formRef = ref(null)

const form = reactive({
  id: null,
  name: '',
  url: '',
  logo: '',
  description: '',
  sort: 0
})

const rules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  url: [
    { required: true, message: '请输入链接', trigger: 'blur' },
    { type: 'url', message: '请输入合法的 URL', trigger: 'blur' }
  ]
}

const filteredList = computed(() => {
  if (!keyword.value) return list.value
  const k = keyword.value.toLowerCase()
  return list.value.filter(
    (c) => c.name?.toLowerCase().includes(k) || c.url?.toLowerCase().includes(k)
  )
})

const uploadUrl = '/api/v1/upload/image'
const uploadHeaders = computed(() => ({ Authorization: 'Bearer ' + getToken() }))

function onUploadSuccess(res) {
  if (res?.code === 200) {
    form.logo = res.data?.url
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(res?.message || '上传失败')
  }
}
function onUploadError() {
  ElMessage.error('上传失败')
}

function resetForm() {
  Object.assign(form, { id: null, name: '', url: '', logo: '', description: '', sort: 0 })
}
function openDialog(row) {
  resetForm()
  if (row) Object.assign(form, row)
  dialogVisible.value = true
}

async function onSubmit() {
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    const payload = { ...form }
    if (form.id) {
      await updateFriendLink(form.id, payload)
      ElMessage.success('更新成功')
    } else {
      await createFriendLink(payload)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    loadList()
  } catch (e) { /* ignore */ } finally {
    saving.value = false
  }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除友链「${row.name}」？`, '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteFriendLink(row.id)
    ElMessage.success('删除成功')
    loadList()
  } catch (e) { /* ignore */ }
}

async function loadList() {
  loading.value = true
  try {
    const res = await listFriendLinks()
    list.value = res || []
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

onMounted(loadList)
</script>

<style lang="scss" scoped>
.logo-uploader {
  :deep(.el-upload) {
    border: 1px dashed #cbd5e1;
    border-radius: 6px;
    cursor: pointer;
    overflow: hidden;
    width: 120px;
    height: 120px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    &:hover {
      border-color: #409eff;
    }
  }
  .logo-empty {
    color: #64748b;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    font-size: 12px;
  }
  .logo-preview {
    position: relative;
    width: 120px;
    height: 120px;
    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
    .mask {
      position: absolute;
      inset: 0;
      background: rgba(15, 23, 42, 0.5);
      color: #fff;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 12px;
      opacity: 0;
      transition: opacity 0.15s;
    }
    &:hover .mask {
      opacity: 1;
    }
  }
}
</style>
