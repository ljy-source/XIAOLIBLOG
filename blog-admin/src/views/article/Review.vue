<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title">文章审核</h2>
      <span class="page-subtitle">审核通过后将发布，驳回后退回草稿</span>
    </div>
    <div class="page-card">
      <div class="page-toolbar">
        <div class="left">
          <el-input
            v-model="query.keyword"
            placeholder="搜索文章标题"
            style="width: 240px"
            clearable
            :prefix-icon="Search"
            @keyup.enter="loadData(1)"
          />
          <el-select
            v-model="query.status"
            placeholder="状态"
            clearable
            style="width: 140px"
            @change="loadData(1)"
          >
            <el-option label="待审核" :value="3" />
            <el-option label="已发布" :value="1" />
            <el-option label="草稿(已驳回)" :value="0" />
            <el-option label="已下架" :value="2" />
          </el-select>
          <el-button :icon="Search" type="primary" @click="loadData(1)">搜索</el-button>
          <el-button :icon="RefreshLeft" @click="resetQuery">重置</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="title" label="标题" min-width="240">
          <template #default="{ row }">
            <span class="text-ellipsis">{{ row.title || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="authorName" label="作者" width="120">
          <template #default="{ row }">
            {{ row.authorName || row.nickname || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="categoryName" label="分类" width="120">
          <template #default="{ row }">
            {{ row.categoryName || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusOf(row.status).type" size="small">
              {{ statusOf(row.status).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="提交时间" width="170">
          <template #default="{ row }">
            {{ formatDate(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 3"
              link
              type="success"
              @click="onApprove(row)"
            >
              通过
            </el-button>
            <el-button
              v-if="row.status === 3"
              link
              type="warning"
              @click="onReject(row)"
            >
              驳回
            </el-button>
            <el-button
              v-if="row.status === 1"
              link
              type="danger"
              @click="onOffline(row)"
            >
              下架
            </el-button>
            <el-button link type="danger" :icon="Delete" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无待审核文章" />
        </template>
      </el-table>

      <div class="page-pagination">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          background
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadData(1)"
          @current-change="loadData()"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, RefreshLeft, Delete } from '@element-plus/icons-vue'
import { listArticles, approveArticle, rejectArticle, updateArticleStatus, deleteArticle } from '@/api/article'
import { formatDate, articleStatusText } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  status: 3  // 默认只看待审核
})

const statusOf = (s) => articleStatusText(s)

async function loadData(page) {
  if (typeof page === 'number') query.pageNum = page
  loading.value = true
  try {
    const params = { ...query }
    Object.keys(params).forEach((k) => {
      if (params[k] === '' || params[k] === undefined || params[k] === null) delete params[k]
    })
    const res = await listArticles(params)
    list.value = res?.list || []
    total.value = res?.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  Object.assign(query, { pageNum: 1, pageSize: 10, keyword: '', status: 3 })
  loadData(1)
}

async function onApprove(row) {
  try {
    await approveArticle(row.id)
    ElMessage.success('审核通过，文章已发布')
    loadData()
  } catch (e) { /* ignore */ }
}

async function onReject(row) {
  try {
    await rejectArticle(row.id)
    ElMessage.success('已驳回，文章退回草稿')
    loadData()
  } catch (e) { /* ignore */ }
}

async function onOffline(row) {
  try {
    await updateArticleStatus(row.id, 2)
    ElMessage.success('文章已下架')
    loadData()
  } catch (e) { /* ignore */ }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm('确定删除该文章？', '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteArticle(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) { /* ignore */ }
}

onMounted(() => loadData(1))
</script>

<style lang="scss" scoped>
.page-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 16px;
  .page-title {
    font-size: 20px;
    font-weight: 600;
    color: var(--el-text-color-primary);
    margin: 0;
  }
  .page-subtitle {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }
}
.text-ellipsis {
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  line-height: 1.5;
}
</style>
