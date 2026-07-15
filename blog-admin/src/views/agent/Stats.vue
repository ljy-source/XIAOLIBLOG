<template>
  <div class="page agent-stats">
    <div class="page-head">
      <div>
        <h2 class="title">AI 调用统计</h2>
        <p class="subtitle">观测 AI 写作助手与站点对话的使用情况（数据来自 Redis 实时计数）</p>
      </div>
      <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
    </div>

    <el-row :gutter="16" class="stat-row">
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <el-card shadow="hover" class="metric">
          <div class="metric-label">累计调用</div>
          <div class="metric-value">{{ stats.total }}</div>
          <div class="metric-sub">次</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <el-card shadow="hover" class="metric">
          <div class="metric-label">今日调用</div>
          <div class="metric-value accent">{{ stats.today }}</div>
          <div class="metric-sub">次</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <el-card shadow="hover" class="metric">
          <div class="metric-label">演示模式(mock)</div>
          <div class="metric-value mock">{{ stats.mockCount }}</div>
          <div class="metric-sub">次</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <el-card shadow="hover" class="metric">
          <div class="metric-label">真实模型</div>
          <div class="metric-value real">{{ stats.realCount }}</div>
          <div class="metric-sub">次</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="14">
        <ChartCard title="近 7 天调用趋势" :option="trendOption" height="340px" />
      </el-col>
      <el-col :xs="24" :lg="10">
        <el-card shadow="hover" class="cap-card">
          <h3 class="cap-title">各能力调用分布</h3>
          <el-empty v-if="capList.length === 0" description="暂无调用记录" :image-size="80" />
          <div v-for="cap in capList" :key="cap.key" class="cap-item">
            <div class="cap-name">{{ capLabel(cap.key) }}</div>
            <div class="cap-bar-track">
              <div class="cap-bar-fill" :style="{ width: percent(cap.value) + '%' }"></div>
            </div>
            <div class="cap-num">{{ cap.value }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-alert
      class="hint"
      type="info"
      :closable="false"
      show-icon
      title="说明"
      description="统计为轻量级 Redis 计数，不落库；mock 表示本地演示模式（未接入真实大模型）。接真实模型（blog.agent.mock=false + 配置 API Key）后，真实模型计数会相应增长。"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import ChartCard from '@/components/ChartCard.vue'
import { getAgentStats } from '@/api/agent'

const loading = ref(false)
const stats = reactive({
  total: 0,
  today: 0,
  mockCount: 0,
  realCount: 0,
  byCapability: {},
  trend: []
})

const CAP_LABELS = {
  summary: '生成摘要',
  tags: '建议标签',
  polish: '全文润色',
  translate: '翻译正文',
  chat: '站点对话'
}

const capList = computed(() => {
  const map = stats.byCapability || {}
  return Object.keys(map).map((k) => ({ key: k, value: map[k] }))
})

const maxCap = computed(() => {
  const vals = capList.value.map((c) => c.value)
  return vals.length ? Math.max(...vals) : 0
})

function percent(v) {
  if (!maxCap.value) return 0
  return Math.round((v / maxCap.value) * 100)
}

function capLabel(k) {
  return CAP_LABELS[k] || k
}

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 44, right: 20, top: 24, bottom: 30 },
  xAxis: {
    type: 'category',
    data: (stats.trend || []).map((d) => (d.date || '').slice(5))
  },
  yAxis: { type: 'value', minInterval: 1 },
  series: [
    {
      name: '调用次数',
      type: 'bar',
      data: (stats.trend || []).map((d) => d.count),
      itemStyle: { color: '#409eff', borderRadius: [4, 4, 0, 0] },
      barWidth: '46%'
    }
  ]
}))

async function load() {
  loading.value = true
  try {
    const res = await getAgentStats()
    const data = res?.data ?? res
    Object.assign(stats, {
      total: data?.total || 0,
      today: data?.today || 0,
      mockCount: data?.mockCount || 0,
      realCount: data?.realCount || 0,
      byCapability: data?.byCapability || {},
      trend: data?.trend || []
    })
  } catch (e) {
    // 错误由 axios 拦截器统一提示
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style lang="scss" scoped>
@use '@/styles/variables.scss' as *;

.page.agent-stats {
  padding: 20px;
}
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  .title {
    margin: 0;
    font-size: 20px;
  }
  .subtitle {
    margin: 4px 0 0;
    color: $text-secondary;
    font-size: 13px;
  }
}
.stat-row {
  margin-bottom: 16px;
}
.metric {
  text-align: center;
  .metric-label {
    color: $text-secondary;
    font-size: 13px;
  }
  .metric-value {
    font-size: 30px;
    font-weight: 700;
    margin: 6px 0 2px;
    color: $text-primary;
    &.accent {
      color: #409eff;
    }
    &.mock {
      color: #e6a23c;
    }
    &.real {
      color: #67c23a;
    }
  }
  .metric-sub {
    color: $text-secondary;
    font-size: 12px;
  }
}
.chart-row {
  margin-bottom: 16px;
}
.cap-card {
  .cap-title {
    margin: 0 0 14px;
    font-size: 15px;
  }
  .cap-item {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 12px;
  }
  .cap-name {
    width: 80px;
    font-size: 13px;
    color: $text-primary;
    flex-shrink: 0;
  }
  .cap-bar-track {
    flex: 1;
    height: 10px;
    background: rgba(64, 158, 255, 0.12);
    border-radius: 6px;
    overflow: hidden;
  }
  .cap-bar-fill {
    height: 100%;
    background: linear-gradient(90deg, #409eff, #36cfc9);
    border-radius: 6px;
    transition: width 0.4s ease;
  }
  .cap-num {
    width: 40px;
    text-align: right;
    font-size: 13px;
    font-weight: 600;
    color: $text-primary;
  }
}
.hint {
  margin-top: 4px;
}
</style>
