<template>
  <div class="page dashboard">
    <div class="welcome">
      <div>
        <h2 class="title">仪表盘</h2>
        <p class="subtitle">概览站点运营数据 · {{ greeting }}</p>
      </div>
      <el-button :icon="Refresh" @click="loadAll" :loading="loading">刷新</el-button>
    </div>

    <el-row :gutter="16" class="stat-row">
      <el-col v-for="card in cards" :key="card.key" :xs="12" :sm="12" :md="8" :lg="8" :xl="4">
        <div class="stat-card" :style="{ '--accent': card.color }">
          <div class="stat-icon" :style="{ background: card.bg }">
            <el-icon :size="22"><component :is="card.icon" /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ card.label }}</div>
            <div class="stat-value">{{ card.value }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="16">
        <ChartCard title="近 7 天内容趋势" :option="trendOption" height="340px" />
      </el-col>
      <el-col :xs="24" :lg="8">
        <ChartCard title="分类分布" :option="categoryOption" height="340px" />
      </el-col>
    </el-row>

    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="12">
        <ChartCard title="文章分类 TOP" :option="topCategoryOption" height="320px" />
      </el-col>
      <el-col :xs="24" :lg="12">
        <div class="page-card quick-card">
          <h3 class="quick-title">快捷入口</h3>
          <div class="quick-list">
            <div
              v-for="q in quickEntries"
              :key="q.path"
              class="quick-item"
              @click="$router.push(q.path)"
            >
              <el-icon :size="20" :color="q.color"><component :is="q.icon" /></el-icon>
              <span>{{ q.label }}</span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import {
  Document,
  EditPen,
  ChatDotRound,
  User,
  View,
  Folder,
  Refresh,
  Promotion,
  Star,
  Bell,
  Link
} from '@element-plus/icons-vue'
import ChartCard from '@/components/ChartCard.vue'
import { getDashboard, getTrend } from '@/api/dashboard'
import { listCategories } from '@/api/category'

const loading = ref(false)
const data = reactive({
  totalArticles: 0,
  publishedArticles: 0,
  draftArticles: 0,
  pendingArticles: 0,
  totalComments: 0,
  pendingComments: 0,
  totalUsers: 0,
  totalViews: 0,
  categoryDistribution: [],
  trend: []
})

const categoryMap = ref({})

const cards = computed(() => [
  {
    key: 'articles',
    label: '文章总数',
    value: data.totalArticles,
    icon: 'Document',
    color: '#409eff',
    bg: 'rgba(64,158,255,0.12)'
  },
  {
    key: 'published',
    label: '已发布',
    value: data.publishedArticles,
    icon: 'Promotion',
    color: '#67c23a',
    bg: 'rgba(103,194,58,0.12)'
  },
  {
    key: 'draft',
    label: '草稿',
    value: data.draftArticles,
    icon: 'EditPen',
    color: '#e6a23c',
    bg: 'rgba(230,162,60,0.12)'
  },
  {
    key: 'pendingArticles',
    label: '待审文章',
    value: data.pendingArticles,
    icon: 'Bell',
    color: '#f56c6c',
    bg: 'rgba(245,108,108,0.12)'
  },
  {
    key: 'comments',
    label: '评论数',
    value: data.totalComments,
    icon: 'ChatDotRound',
    color: '#a855f7',
    bg: 'rgba(168,85,247,0.12)'
  },
  {
    key: 'pending',
    label: '待审评论',
    value: data.pendingComments,
    icon: 'Bell',
    color: '#f56c6c',
    bg: 'rgba(245,108,108,0.12)'
  },
  {
    key: 'users',
    label: '用户数',
    value: data.totalUsers,
    icon: 'User',
    color: '#13c2c2',
    bg: 'rgba(19,194,194,0.12)'
  },
  {
    key: 'views',
    label: '总浏览量',
    value: data.totalViews,
    icon: 'View',
    color: '#f97316',
    bg: 'rgba(249,115,22,0.12)'
  }
])

const quickEntries = [
  { path: '/article/create', label: '写新文章', icon: 'EditPen', color: '#409eff' },
  { path: '/article/list', label: '文章列表', icon: 'Document', color: '#67c23a' },
  { path: '/article/review', label: '待审文章', icon: 'Bell', color: '#f56c6c' },
  { path: '/category', label: '分类管理', icon: 'Folder', color: '#e6a23c' },
  { path: '/tag', label: '标签管理', icon: 'Star', color: '#a855f7' },
  { path: '/comment/review', label: '评论审核', icon: 'ChatDotRound', color: '#13c2c2' },
  { path: '/user', label: '用户管理', icon: 'User', color: '#f56c6c' },
  { path: '/friend-link', label: '友链管理', icon: 'Link', color: '#f97316' }
]

const greeting = computed(() => {
  const h = dayjs().hour()
  if (h < 6) return '夜深了，注意休息'
  if (h < 9) return '早上好，开始新一天的工作吧'
  if (h < 12) return '上午好，状态满满'
  if (h < 14) return '中午好，记得午休'
  if (h < 18) return '下午好，继续加油'
  if (h < 22) return '晚上好，今天辛苦了'
  return '夜深了，注意休息'
})

const trendOption = computed(() => {
  const list = data.trend || []
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['新增文章', '新增评论'], right: 0, top: 0 },
    grid: { left: 30, right: 20, bottom: 30, top: 36, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: list.map((d) => dayjs(d.date).format('MM-DD'))
    },
    yAxis: { type: 'value' },
    series: [
      {
        name: '新增文章',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        lineStyle: { width: 2, color: '#409eff' },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(64,158,255,0.4)' },
              { offset: 1, color: 'rgba(64,158,255,0)' }
            ]
          }
        },
        data: list.map((d) => d.articles || 0)
      },
      {
        name: '新增评论',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        lineStyle: { width: 2, color: '#36cfc9' },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(54,207,201,0.4)' },
              { offset: 1, color: 'rgba(54,207,201,0)' }
            ]
          }
        },
        data: list.map((d) => d.comments || 0)
      }
    ]
  }
})

const categoryOption = computed(() => {
  const dist = data.categoryDistribution || []
  return {
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, type: 'scroll' },
    series: [
      {
        name: '分类分布',
        type: 'pie',
        radius: ['45%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
        label: { show: true, formatter: '{b}: {c}' },
        data: dist.map((c) => ({
          value: c.count,
          name: categoryMap.value[c.categoryId] || `分类#${c.categoryId}`
        }))
      }
    ]
  }
})

const topCategoryOption = computed(() => {
  const dist = (data.categoryDistribution || []).slice(0, 8)
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 80, right: 20, top: 20, bottom: 30, containLabel: true },
    xAxis: { type: 'value' },
    yAxis: {
      type: 'category',
      data: dist.map((c) => categoryMap.value[c.categoryId] || `分类#${c.categoryId}`).reverse()
    },
    series: [
      {
        type: 'bar',
        barWidth: 14,
        itemStyle: {
          borderRadius: [0, 6, 6, 0],
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 1,
            y2: 0,
            colorStops: [
              { offset: 0, color: '#36cfc9' },
              { offset: 1, color: '#409eff' }
            ]
          }
        },
        data: dist.map((c) => c.count).reverse()
      }
    ]
  }
})

async function loadAll() {
  loading.value = true
  try {
    const [dash, trend, cats] = await Promise.all([
      getDashboard(),
      getTrend(7),
      listCategories().catch(() => [])
    ])
    Object.assign(data, dash || {})
    if (Array.isArray(trend)) {
      data.trend = trend
    }
    if (Array.isArray(cats)) {
      const map = {}
      cats.forEach((c) => {
        map[c.id] = c.name
      })
      categoryMap.value = map
    }
  } catch (e) {
    /* ignore */
  } finally {
    loading.value = false
  }
}

onMounted(loadAll)
</script>

<style lang="scss" scoped>
@use '@/styles/variables.scss' as *;

.dashboard {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.welcome {
  background: #fff;
  border-radius: $card-radius;
  box-shadow: $card-shadow;
  padding: 18px 22px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  .title {
    margin: 0;
    font-size: 20px;
    color: $text-primary;
  }
  .subtitle {
    margin: 4px 0 0;
    color: $text-secondary;
    font-size: 13px;
  }
}
.stat-row {
  margin-bottom: 0 !important;
  .el-col {
    margin-bottom: 16px;
  }
}
.stat-card {
  --accent: #409eff;
  background: #fff;
  border-radius: $card-radius;
  box-shadow: $card-shadow;
  padding: 16px 18px;
  display: flex;
  align-items: center;
  gap: 14px;
  position: relative;
  overflow: hidden;
  border-left: 3px solid var(--accent);
  &:hover {
    box-shadow: $card-shadow-hover;
  }
  .stat-icon {
    width: 44px;
    height: 44px;
    border-radius: 10px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    color: var(--accent);
  }
  .stat-label {
    color: $text-secondary;
    font-size: 13px;
  }
  .stat-value {
    color: $text-primary;
    font-size: 22px;
    font-weight: 600;
    margin-top: 2px;
  }
}
.chart-row {
  .el-col {
    margin-bottom: 16px;
  }
}
.quick-card {
  height: 320px;
  display: flex;
  flex-direction: column;
  .quick-title {
    margin: 0 0 12px;
    font-size: 15px;
    color: $text-primary;
    font-weight: 600;
  }
  .quick-list {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 12px;
    flex: 1;
  }
  .quick-item {
    border: 1px solid #eef2f7;
    border-radius: 8px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    cursor: pointer;
    color: $text-regular;
    font-size: 13px;
    transition: all 0.15s;
    &:hover {
      border-color: $primary-color;
      background: rgba(64, 158, 255, 0.04);
      transform: translateY(-1px);
    }
  }
}
</style>
