<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { createActivityChartOption } from '../utils/dashboardCharts'

const props = defineProps({
  dashboard: {
    type: Object,
    required: true,
  },
})

const activityChartRef = ref(null)
let activityChart = null
let echartsModulePromise = null

const hasWeeklyActivity = computed(() => Boolean(props.dashboard.weeklyActivity?.length))

function formatDate(date) {
  return date ? date.slice(5).replace('-', '/') : '--'
}

async function loadECharts() {
  if (!echartsModulePromise) {
    echartsModulePromise = Promise.all([
      import('echarts/core'),
      import('echarts/charts'),
      import('echarts/components'),
      import('echarts/renderers'),
    ]).then(([core, charts, components, renderers]) => {
      core.use([
        charts.LineChart,
        components.GridComponent,
        components.TooltipComponent,
        renderers.CanvasRenderer,
      ])
      return core
    })
  }
  return echartsModulePromise
}

async function renderActivityChart() {
  if (!activityChartRef.value || !hasWeeklyActivity.value) {
    if (activityChart) {
      activityChart.dispose()
      activityChart = null
    }
    return
  }

  const echarts = await loadECharts()

  if (!activityChart) {
    activityChart = echarts.init(activityChartRef.value)
  }

  const option = createActivityChartOption(props.dashboard.weeklyActivity)
  // Minimalist overrides for Linear/Notion style
  option.backgroundColor = 'transparent'
  option.grid = { top: 10, right: 10, bottom: 20, left: 24, containLabel: false }
  option.xAxis.axisLine = { show: false }
  option.xAxis.axisTick = { show: false }
  option.xAxis.axisLabel.color = '#A3A3A1'
  option.yAxis.splitLine = { lineStyle: { type: 'solid', color: '#ECECE9' } }
  option.yAxis.axisLabel.color = '#A3A3A1'
  option.series[0].lineStyle = { width: 2, color: '#1F1F1E' }
  option.series[0].itemStyle = { color: '#1F1F1E' }
  option.series[0].areaStyle = {
    color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
      { offset: 0, color: 'rgba(31, 31, 30, 0.15)' },
      { offset: 1, color: 'rgba(31, 31, 30, 0)' }
    ])
  }

  activityChart.setOption(option, true)
  activityChart.resize()
}

function handleResize() {
  activityChart?.resize()
}

watch(() => props.dashboard.weeklyActivity, renderActivityChart, { deep: true })

onMounted(() => {
  renderActivityChart()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  activityChart?.dispose()
  activityChart = null
})
</script>

<template>
  <section class="dashboard-grid">
    
    <!-- 头部标题 -->
    <div style="grid-column: 1 / -1; margin-bottom: 0.5rem; display: flex; flex-direction: column; gap: 0.25rem;">
      <h1 class="text-h1">主页</h1>
      <p class="text-muted">研究动态、文献库概览与近期活动。</p>
    </div>

    <!-- 顶栏：统计指引标 (跨 4 列 x 3 = 12列) -->
    <article class="bento-card" style="grid-column: span 3;">
      <div class="stat-header">项目总量</div>
      <div class="stat-value">{{ dashboard.projectCount || 0 }}</div>
    </article>
    <article class="bento-card" style="grid-column: span 3;">
      <div class="stat-header">文献库文献</div>
      <div class="stat-value">{{ dashboard.paperCount || 0 }}</div>
    </article>
    <article class="bento-card" style="grid-column: span 3;">
      <div class="stat-header">成员</div>
      <div class="stat-value">{{ dashboard.memberCount || 0 }}</div>
    </article>
    <article class="bento-card" style="grid-column: span 3;">
      <div class="stat-header">讨论批注</div>
      <div class="stat-value">{{ dashboard.commentCount + dashboard.questionCount || 0 }}</div>
    </article>

    <!-- 中部左侧：最近文献列表 (占 5 列) -->
    <article class="bento-card" style="grid-column: span 5; min-height: 380px; display: flex; flex-direction: column;">
      <div class="bento-title">最新文献</div>
      
      <ul v-if="dashboard.recentPapers?.length" class="paper-list">
        <li v-for="paper in dashboard.recentPapers" :key="paper.id" class="paper-item">
          <div style="width: 24px; height: 32px; border: 1px solid var(--nui-border); border-radius: 3px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; background: var(--nui-bg-subtle);">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="color: var(--nui-text-muted)"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path><polyline points="14 2 14 8 20 8"></polyline><line x1="16" y1="13" x2="8" y2="13"></line><line x1="16" y1="17" x2="8" y2="17"></line><polyline points="10 9 9 9 8 9"></polyline></svg>
          </div>
          <div style="flex: 1; min-width: 0;">
            <div class="paper-title">{{ paper.title }}</div>
            <div class="paper-meta">{{ paper.category || '未分类' }} · {{ paper.originalFilename || '未知文件' }}</div>
          </div>
        </li>
      </ul>
      <div v-else class="empty-state">
        <p>暂无近期文献。</p>
      </div>
    </article>

    <!-- 中部右侧：动态趋势图 (占 7 列) -->
    <article class="bento-card" style="grid-column: span 7; min-height: 380px; display: flex; flex-direction: column;">
      <div class="bento-title">7天动态趋势</div>
      <div v-if="hasWeeklyActivity" style="flex: 1; display: flex; flex-direction: column; position: relative;">
        <div ref="activityChartRef" style="flex: 1; width: 100%;"></div>
      </div>
      <div v-else class="empty-state">
        <p>暂无活动记录。</p>
      </div>
    </article>

    <!-- 底部全宽：关键词图谱/云 (跨 12 列) -->
    <article class="bento-card" style="grid-column: 1 / -1;">
      <div class="bento-title">知识谱系关键词</div>
      <div v-if="dashboard.keywordCloud?.length" class="keyword-cloud">
        <span
          v-for="item in dashboard.keywordCloud"
          :key="item.term"
          class="keyword-tag"
        >
          {{ item.term }}
        </span>
      </div>
      <p v-else class="empty-state" style="justify-content: flex-start; margin: 0; padding: 1rem 0;">智能助手暂未提取到足够关键词。</p>
    </article>

  </section>
</template>

<style scoped>
.dashboard-grid {
  display: grid;
  grid-template-columns: repeat(12, 1fr);
  gap: 1rem;
  max-width: 72rem;
  margin: 0 auto;
  width: 100%;
}

.bento-card {
  background: var(--nui-panel);
  border: 1px solid var(--nui-border);
  border-radius: var(--nui-radius-lg);
  padding: 1.5rem;
  box-shadow: none; /* pure flat style */
}

.stat-header {
  font-size: 0.75rem;
  font-weight: 500;
  color: var(--nui-text-muted);
  text-transform: uppercase;
  letter-spacing: 0.05em;
  margin-bottom: 0.5rem;
}
.stat-value {
  font-size: 1.75rem;
  font-weight: 600;
  color: var(--nui-text-base);
  letter-spacing: -0.025em;
  line-height: 1;
}

.bento-title {
  font-size: 0.9375rem;
  font-weight: 600;
  color: var(--nui-text-base);
  margin-bottom: 1.25rem;
  display: flex;
  align-items: center;
}

.paper-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
}
.paper-item {
  display: flex;
  align-items: center;
  gap: 1rem;
  padding: 0.875rem 0;
  border-bottom: 1px solid var(--nui-border);
}
.paper-item:last-child {
  border-bottom: none;
}
.paper-title {
  font-size: 0.875rem;
  font-weight: 500;
  color: var(--nui-text-base);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-bottom: 0.125rem;
}
.paper-meta {
  font-size: 0.75rem;
  color: var(--nui-text-muted);
}

.empty-state {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.875rem;
  color: var(--nui-text-light);
}

.keyword-cloud {
  display: flex;
  flex-wrap: wrap;
  gap: 0.6rem;
  align-items: center;
  margin-top: 0.5rem;
}
.keyword-tag {
  display: inline-flex;
  padding: 0.25rem 0.625rem;
  font-size: 0.8125rem;
  background: var(--nui-bg-subtle);
  color: var(--nui-text-base);
  border-radius: 4px;
  border: 1px solid var(--nui-border);
  transition: border-color 0.15s;
}
.keyword-tag:hover {
  border-color: var(--nui-text-muted);
}

@media (max-width: 1024px) {
  .bento-card {
    grid-column: span 12 !important;
  }
}
</style>
