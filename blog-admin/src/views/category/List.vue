<template>
  <div class="page">
    <div class="page-card">
      <div class="page-toolbar">
        <div class="left">
          <el-input
            v-model="keyword"
            placeholder="搜索分类名"
            style="width: 240px"
            clearable
            :prefix-icon="Search"
            @input="filterList"
          />
        </div>
        <div class="right">
          <el-button type="primary" :icon="Plus" @click="openDialog()">新建分类</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="filteredList" border stripe>
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="name" label="名称" min-width="160" />
        <el-table-column prop="description" label="描述" min-width="200">
          <template #default="{ row }">
            <span class="text-ellipsis">{{ row.description || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="parentId" label="父分类" width="100">
          <template #default="{ row }">
            {{ row.parentId ? row.parentId : '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="80" align="center" />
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
          <el-empty description="暂无分类" />
        </template>
      </el-table>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑分类' : '新建分类'"
      width="500px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="分类名称" maxlength="32" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="可选" />
        </el-form-item>
        <el-form-item label="父分类">
          <el-select v-model="form.parentId" placeholder="不选则为顶级" clearable style="width: 100%">
            <el-option
              v-for="c in parentOptions"
              :key="c.id"
              :label="c.name"
              :value="c.id"
            />
          </el-select>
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
import { listCategories, createCategory, updateCategory, deleteCategory } from '@/api/category'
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
  description: '',
  parentId: null,
  sort: 0
})

const rules = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }]
}

const filteredList = computed(() => {
  if (!keyword.value) return list.value
  return list.value.filter((c) => c.name?.includes(keyword.value))
})

const parentOptions = computed(() =>
  list.value.filter((c) => c.id !== form.id)
)

function filterList() { /* computed */ }

function resetForm() {
  Object.assign(form, { id: null, name: '', description: '', parentId: null, sort: 0 })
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
      await updateCategory(form.id, payload)
      ElMessage.success('更新成功')
    } else {
      await createCategory(payload)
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
    await ElMessageBox.confirm(`确定删除分类「${row.name}」？`, '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteCategory(row.id)
    ElMessage.success('删除成功')
    loadList()
  } catch (e) { /* ignore */ }
}

async function loadList() {
  loading.value = true
  try {
    const res = await listCategories()
    list.value = res || []
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

onMounted(loadList)
</script>
