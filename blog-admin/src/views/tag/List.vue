<template>
  <div class="page">
    <div class="page-card">
      <div class="page-toolbar">
        <div class="left">
          <el-input
            v-model="keyword"
            placeholder="搜索标签"
            style="width: 240px"
            clearable
            :prefix-icon="Search"
            @input="noop"
          />
        </div>
        <div class="right">
          <el-button type="primary" :icon="Plus" @click="openDialog()">新建标签</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="filteredList" border stripe>
        <el-table-column type="index" label="#" width="60" />
        <el-table-column label="颜色" width="80" align="center">
          <template #default="{ row }">
            <div class="color-dot" :style="{ background: row.color || '#909399' }" />
          </template>
        </el-table-column>
        <el-table-column prop="name" label="名称" min-width="160" />
        <el-table-column prop="description" label="描述" min-width="220">
          <template #default="{ row }">
            <span class="text-ellipsis">{{ row.description || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="articleCount" label="文章数" width="100" align="center" />
        <el-table-column prop="createTime" label="创建时间" width="170">
          <template #default="{ row }">
            {{ formatDate(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" :icon="Delete" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无标签" />
        </template>
      </el-table>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑标签' : '新建标签'"
      width="480px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="标签名称" maxlength="32" />
        </el-form-item>
        <el-form-item label="颜色" prop="color">
          <el-color-picker v-model="form.color" />
          <el-input
            v-model="form.color"
            placeholder="#409eff"
            style="width: 140px; margin-left: 12px"
          />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="可选" />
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
import { listTags, createTag, updateTag, deleteTag } from '@/api/tag'
import { formatDate } from '@/utils/format'

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const keyword = ref('')
const dialogVisible = ref(false)
const formRef = ref(null)

const form = reactive({
  id: null,
  name: '',
  color: '#409eff',
  description: ''
})

const rules = {
  name: [{ required: true, message: '请输入标签名', trigger: 'blur' }]
}

const filteredList = computed(() => {
  if (!keyword.value) return list.value
  return list.value.filter((c) => c.name?.includes(keyword.value))
})

function noop() { /* computed */ }
function resetForm() {
  Object.assign(form, { id: null, name: '', color: '#409eff', description: '' })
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
      await updateTag(form.id, payload)
      ElMessage.success('更新成功')
    } else {
      await createTag(payload)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    loadList()
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除标签「${row.name}」？`, '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteTag(row.id)
    ElMessage.success('删除成功')
    loadList()
  } catch (e) { /* ignore */ }
}

async function loadList() {
  loading.value = true
  try {
    const res = await listTags()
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
.color-dot {
  width: 24px;
  height: 24px;
  border-radius: 4px;
  border: 1px solid #e2e8f0;
  display: inline-block;
}
</style>
