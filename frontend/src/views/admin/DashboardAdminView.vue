<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import {
  fetchAdminStatsOverview,
  fetchAdminStatsTrends,
  fetchTaxonomyHeat,
  type AdminStatsOverview,
  type AdminStatsTrends,
  type TaxonomyHeatItem,
} from '@/api/adminStats'

const router = useRouter()
const loading = ref(false)
const overview = ref<AdminStatsOverview | null>(null)
const heatList = ref<TaxonomyHeatItem[]>([])
const trends = ref<AdminStatsTrends | null>(null)

const trendChartRef = ref<HTMLDivElement | null>(null)
let trendChart: echarts.ECharts | null = null

const shortcuts = [
  {
    title: '审核管理',
    desc: '处理待审核发布',
    path: '/admin/reviews',
    type: 'warning' as const,
    badgeKey: 'pendingReviewCount' as const,
  },
  {
    title: '发布监管',
    desc: '查看与强制下架',
    path: '/admin/listings',
    type: 'danger' as const,
  },
  {
    title: '用户管理',
    desc: '账号与头像',
    path: '/admin/users',
    type: 'primary' as const,
  },
  {
    title: '分类管理',
    desc: '维护物品分类',
    path: '/admin/taxonomies',
    type: 'success' as const,
  },
  {
    title: '前台首页',
    desc: '返回用户端',
    path: '/',
    type: 'info' as const,
  },
]

function formatAxisDate(date: string) {
  const parts = date.split('-')
  if (parts.length >= 3) {
    return `${parts[1]}-${parts[2]}`
  }
  return date
}

function buildTrendChartOption(data: AdminStatsTrends): echarts.EChartsOption {
  const dates = data.listingCreated.map((p) => formatAxisDate(p.date))
  return {
    tooltip: {
      trigger: 'axis',
    },
    legend: {
      data: ['新增发布', '活跃用户', '新增申请'],
      bottom: 0,
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '14%',
      top: '10%',
      containLabel: true,
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: dates,
      axisLabel: {
        color: '#606266',
      },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: {
        color: '#606266',
      },
      splitLine: {
        lineStyle: { type: 'dashed', color: '#ebeef5' },
      },
    },
    series: [
      {
        name: '新增发布',
        type: 'line',
        smooth: false,
        symbol: 'circle',
        symbolSize: 6,
        data: data.listingCreated.map((p) => p.count),
        itemStyle: { color: '#409eff' },
      },
      {
        name: '活跃用户',
        type: 'line',
        smooth: false,
        symbol: 'circle',
        symbolSize: 6,
        data: data.activeUsers.map((p) => p.count),
        itemStyle: { color: '#67c23a' },
      },
      {
        name: '新增申请',
        type: 'line',
        smooth: false,
        symbol: 'circle',
        symbolSize: 6,
        data: data.applications.map((p) => p.count),
        itemStyle: { color: '#e6a23c' },
      },
    ],
  }
}

function initTrendChart() {
  if (!trendChartRef.value) return
  if (trendChart) {
    trendChart.dispose()
  }
  trendChart = echarts.init(trendChartRef.value)
}

function renderTrendChart() {
  if (!trendChartRef.value || !trends.value) return
  if (!trendChart) {
    initTrendChart()
  }
  trendChart?.setOption(buildTrendChartOption(trends.value), true)
  trendChart?.resize()
}

function handleResize() {
  trendChart?.resize()
}

async function loadData() {
  loading.value = true
  try {
    const [overviewRes, heatRes, trendsRes] = await Promise.all([
      fetchAdminStatsOverview(),
      fetchTaxonomyHeat(10),
      fetchAdminStatsTrends(7),
    ])
    if (overviewRes.code === 200) {
      overview.value = overviewRes.data ?? null
    }
    if (heatRes.code === 200) {
      heatList.value = heatRes.data ?? []
    }
    if (trendsRes.code === 200) {
      trends.value = trendsRes.data ?? null
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载统计数据失败')
  } finally {
    loading.value = false
    await nextTick()
    renderTrendChart()
  }
}

function badgeCount(key?: 'pendingReviewCount') {
  if (!overview.value || !key) return 0
  return overview.value[key] ?? 0
}

function maxHeatCount() {
  if (heatList.value.length === 0) return 1
  return Math.max(...heatList.value.map((h) => h.listingCount), 1)
}

watch(trends, async () => {
  await nextTick()
  renderTrendChart()
})

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  trendChart = null
})
</script>

<template>
  <div v-loading="loading" class="dashboard">
    <div class="page-head">
      <h2>数据仪表盘</h2>
      <el-button @click="loadData">刷新</el-button>
    </div>

    <el-row v-if="overview" :gutter="16" class="stat-row">
      <el-col :xs="12" :sm="8" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">注册用户</div>
          <div class="stat-value">{{ overview.totalUsers }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="8" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">发布总数</div>
          <div class="stat-value">{{ overview.totalListings }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="8" :md="6">
        <el-card shadow="hover" class="stat-card warn">
          <div class="stat-label">待审核工单</div>
          <div class="stat-value">{{ overview.pendingReviewCount }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="8" :md="6">
        <el-card shadow="hover" class="stat-card ok">
          <div class="stat-label">成功分享</div>
          <div class="stat-value">{{ overview.completedShareCount }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="8" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">申请总数</div>
          <div class="stat-value">{{ overview.totalParticipations }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="8" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">待处理申请</div>
          <div class="stat-value">{{ overview.pendingParticipationCount }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="8" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">近7日活跃</div>
          <div class="stat-value">{{ overview.activeUsersLast7Days }}</div>
        </el-card>
      </el-col>
    </el-row>

    <h3 class="section-title">快捷入口</h3>
    <el-row :gutter="16" class="shortcut-row">
      <el-col v-for="item in shortcuts" :key="item.path" :xs="12" :sm="8" :md="6" :lg="4">
        <el-card shadow="hover" class="shortcut-card" @click="router.push(item.path)">
          <div class="shortcut-head">
            <span class="shortcut-title">{{ item.title }}</span>
            <el-badge
              v-if="item.badgeKey && badgeCount(item.badgeKey) > 0"
              :value="badgeCount(item.badgeKey)"
              type="danger"
            />
          </div>
          <p class="shortcut-desc">{{ item.desc }}</p>
          <el-button :type="item.type" link>进入</el-button>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :xs="24" :lg="12">
        <el-card shadow="never">
          <template #header>分类热度 Top10</template>
          <el-table :data="heatList" stripe size="small" empty-text="暂无数据">
            <el-table-column prop="taxonomyName" label="分类" />
            <el-table-column prop="listingCount" label="已通过发布" width="110" align="center" />
            <el-table-column label="占比" width="160">
              <template #default="{ row }">
                <el-progress
                  :percentage="Math.round((row.listingCount / maxHeatCount()) * 100)"
                  :stroke-width="10"
                  :show-text="false"
                />
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="12">
        <el-card shadow="never">
          <template #header>近7日趋势</template>
          <div v-show="trends" ref="trendChartRef" class="trend-chart" />
          <el-empty v-if="!trends && !loading" description="暂无趋势数据" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.dashboard {
  min-height: 400px;
}
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}
.page-head h2 {
  margin: 0;
  font-size: 20px;
}
.stat-row {
  margin-bottom: 24px;
}
.stat-card {
  margin-bottom: 16px;
  text-align: center;
}
.stat-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 8px;
}
.stat-value {
  font-size: 28px;
  font-weight: 600;
  color: #303133;
}
.stat-card.warn .stat-value {
  color: #e6a23c;
}
.stat-card.ok .stat-value {
  color: #67c23a;
}
.section-title {
  margin: 8px 0 16px;
  font-size: 16px;
  font-weight: 600;
}
.shortcut-row {
  margin-bottom: 24px;
}
.shortcut-card {
  margin-bottom: 16px;
  cursor: pointer;
  transition: transform 0.15s;
}
.shortcut-card:hover {
  transform: translateY(-2px);
}
.shortcut-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.shortcut-title {
  font-weight: 600;
  font-size: 15px;
}
.shortcut-desc {
  margin: 0 0 8px;
  font-size: 13px;
  color: #909399;
}
.trend-chart {
  width: 100%;
  height: 320px;
}
</style>
