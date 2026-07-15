<template>
  <div class="page">
    <div class="page-card">
      <div class="page-toolbar">
        <div class="left">
          <el-input
            v-model="query.keyword"
            placeholder="搜索标题 / 摘要"
            style="width: 240px"
            clearable
            :prefix-icon="Search"
            @keyup.enter="loadData(1)"
          />
          <el-select
            v-model="query.categoryId"
            placeholder="分类"
            clearable
            style="width: 160px"
            @change="loadData(1)"
          >
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
          <el-select
            v-model="query.tagId"
            placeholder="标签"
            clearable
            style="width: 160px"
            @change="loadData(1)"
          >
            <el-option v-for="t in tags" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
          <el-select
            v-model="query.status"
            placeholder="状态"
            clearable
            style="width: 120px"
            @change="loadData(1)"
          >
            <el-option label="草稿" :value="0" />
            <el-option label="已发布" :value="1" />
            <el-option label="已下架" :value="2" />
          </el-select>
          <el-button :icon="Search" type="primary" @click="loadData(1)">搜索</el-button>
          <el-button :icon="RefreshLeft" @click="resetQuery">重置</el-button>
        </div>
        <div class="right">
          <el-button type="primary" :icon="Plus" @click="$router.push('/article/create')">
            写新文章
          </el-button>
        </div>
      </div>

      <el-table
        v-loading="loading"
        :data="list"
        stripe
        border
        style="width: 100%"
        :default-sort="{ prop: 'createTime', order: 'descending' }"
      >
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="title" label="标题" min-width="220">
          <template #default="{ row }">
            <span class="text-ellipsis title-cell">{{ row.title }}</span>
            <el-tag v-if="row.isTop === 1" type="danger" size="small" effect="dark" class="ml-1">置顶</el-tag>
            <el-tag v-if="row.isFeatured === 1" type="warning" size="small" effect="dark" class="ml-1">精华</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="categoryName" label="分类" width="120" />
        <el-table-column label="标签" width="180">
          <template #default="{ row }">
            <el-tag
              v-for="t in row.tags"
              :key="t.id"
              :color="t.color"
              size="small"
              effect="dark"
              class="mr-1 mb-1"
            >
              {{ t.name }}
            </el-tag>
            <span v-if="!row.tags || !row.tags.length" class="text-secondary">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="authorName" label="作者" width="100" />
        <el-table-column prop="viewCount" label="浏览" width="80" align="center" />
        <el-table-column prop="likeCount" label="点赞" width="80" align="center" />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusOf(row.status).type" size="small">
              {{ statusOf(row.status).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170">
          <template #default="{ row }">
            {{ formatDate(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit" @click="goEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="togglePublish(row)">
              {{ row.status === 1 ? '下架' : '发布' }}
            </el-button>
            <el-dropdown trigger="click" @command="(c) => onMore(c, row)">
              <el-button link type="primary">
                更多<el-icon class="el-icon--right"><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item :command="row.isTop === 1 ? 'unsetTop' : 'setTop'">
                    {{ row.isTop === 1 ? '取消置顶' : '设为置顶' }}
                  </el-dropdown-item>
                  <el-dropdown-item :command="row.isFeatured === 1 ? 'unsetFeatured' : 'setFeatured'">
                    {{ row.isFeatured === 1 ? '取消精华' : '设为精华' }}
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" divided>
                    <span style="color: #f56c6c">删除</span>
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无文章" />
        </template>
      </el-table>

      <div class="page-pagination">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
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
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search,
  RefreshLeft,
  Plus,
  Edit,
  ArrowDown
} from '@element-plus/icons-vue'
import { listArticles, updateArticleStatus, updateArticleFlags, deleteArticle } from '@/api/article'
import { listCategories } from '@/api/category'
import { listTags } from '@/api/tag'
import { formatDate, articleStatusText } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const categories = ref([])
const tags = ref([])

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  categoryId: undefined,
  tagId: undefined,
  status: undefined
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
  Object.assign(query, {
    pageNum: 1,
    pageSize: 10,
    keyword: '',
    categoryId: undefined,
    tagId: undefined,
    status: undefined
  })
  loadData(1)
}

function goEdit(row) {
  router.push(`/article/edit/${row.id}`)
}

async function togglePublish(row) {
  const next = row.status === 1 ? 2 : 1
  try {
    await ElMessageBox.confirm(
      `确定${next === 1 ? '发布' : '下架'}《${row.title}》？`,
      '提示',
      { type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await updateArticleStatus(row.id, next)
    ElMessage.success('操作成功')
    loadData()
  } catch (e) {
    /* ignore */
  }
}

async function onMore(cmd, row) {
  if (cmd === 'setTop' || cmd === 'unsetTop') {
    try {
      await updateArticleFlags(row.id, { isTop: cmd === 'setTop' ? 1 : 0, isFeatured: row.isFeatured ? 1 : 0 })
      ElMessage.success('操作成功')
      loadData()
    } catch (e) { /* ignore */ }
  } else if (cmd === 'setFeatured' || cmd === 'unsetFeatured') {
    try {
      await updateArticleFlags(row.id, { isTop: row.isTop ? 1 : 0, isFeatured: cmd === 'setFeatured' ? 1 : 0 })
      ElMessage.success('操作成功')
      loadData()
    } catch (e) { /* ignore */ }
  } else if (cmd === 'delete') {
    try {
      await ElMessageBox.confirm(`确定删除《${row.title}》？此操作不可恢复`, '提示', { type: 'warning' })
    } catch (e) {
      return
    }
    try {
      await deleteArticle(row.id)
      ElMessage.success('删除成功')
      loadData()
    } catch (e) { /* ignore */ }
  }
}

async function loadFilters() {
  try {
    const [cats, ts] = await Promise.all([listCategories(), listTags()])
    categories.value = cats || []
    tags.value = ts || []
  } catch (e) {
    categories.value = []
    tags.value = []
  }
}

onMounted(() => {
  loadFilters()
  loadData(1)
})
</script>

<style lang="scss" scoped>
.title-cell {
  max-width: 280px;
  font-weight: 500;
  color: #0f172a;
}
.ml-1 {
  margin-left: 6px;
}
.mr-1 {
  margin-right: 4px;
}
.mb-1 {
  margin-bottom: 4px;
}
.text-secondary {
  color: #94a3b8;
}
</style>
