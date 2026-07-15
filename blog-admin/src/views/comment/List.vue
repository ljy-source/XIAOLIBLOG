<template>
  <div class="page">
    <div class="page-card">
      <div class="page-toolbar">
        <div class="left">
          <el-input
            v-model="query.keyword"
            placeholder="搜索评论内容"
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
            <el-option label="待审核" :value="0" />
            <el-option label="已通过" :value="1" />
            <el-option label="已拒绝" :value="2" />
          </el-select>
          <el-button :icon="Search" type="primary" @click="loadData(1)">搜索</el-button>
          <el-button :icon="RefreshLeft" @click="resetQuery">重置</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column type="index" label="#" width="60" />
        <el-table-column label="内容" min-width="280">
          <template #default="{ row }">
            <div class="content-cell">
              <span class="text">{{ row.content || row.text }}</span>
              <el-tag v-if="row.parentId" size="small" type="info" class="ml-1">回复</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="articleTitle" label="所属文章" min-width="180">
          <template #default="{ row }">
            <span class="text-ellipsis">{{ row.articleTitle || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="username" label="用户" width="120">
          <template #default="{ row }">
            {{ row.nickname || row.username || row.userName || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusOf(row.status).type" size="small">
              {{ statusOf(row.status).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="时间" width="170">
          <template #default="{ row }">
            {{ formatDate(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status !== 1"
              link
              type="success"
              @click="onApprove(row)"
            >
              通过
            </el-button>
            <el-button
              v-if="row.status === 1"
              link
              type="warning"
              @click="onReject(row)"
            >
              拒绝
            </el-button>
            <el-button link type="danger" :icon="Delete" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无评论" />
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
import { pageComments, updateCommentStatus, deleteComment } from '@/api/comment'
import { formatDate, commentStatusText } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  status: undefined,
  articleId: undefined
})

const statusOf = (s) => commentStatusText(s)

async function loadData(page) {
  if (typeof page === 'number') query.pageNum = page
  loading.value = true
  try {
    const params = { ...query }
    Object.keys(params).forEach((k) => {
      if (params[k] === '' || params[k] === undefined || params[k] === null) delete params[k]
    })
    const res = await pageComments(params)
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
  Object.assign(query, { pageNum: 1, pageSize: 10, keyword: '', status: undefined })
  loadData(1)
}

async function onApprove(row) {
  try {
    await updateCommentStatus(row.id, 1)
    ElMessage.success('已通过')
    loadData()
  } catch (e) { /* ignore */ }
}

async function onReject(row) {
  try {
    await updateCommentStatus(row.id, 0)
    ElMessage.success('已退回待审核')
    loadData()
  } catch (e) { /* ignore */ }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm('确定删除该评论？', '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteComment(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) { /* ignore */ }
}

onMounted(() => loadData(1))
</script>

<style lang="scss" scoped>
.content-cell {
  display: flex;
  align-items: center;
  gap: 6px;
  .text {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    line-height: 1.5;
  }
}
.ml-1 {
  margin-left: 4px;
}
</style>
