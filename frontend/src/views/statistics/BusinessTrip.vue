<template>
  <div class="statistics">
    <page-header eyebrow="数据统计" title="出差统计" subtitle="按部门、月份与申请人查看出差申请趋势">
      <export-button report="business-trip" name="出差统计" :params="dateParams(dateRange)" />
    </page-header>

    <n-card title="统计概览">
      <n-space vertical :size="18">
        <n-date-picker
          v-model:value="dateRange"
          type="daterange"
          clearable
          @update:value="loadData"
        />

      <n-grid :cols="3" :x-gap="18" :y-gap="18" responsive="screen" :item-responsive="true">
        <n-gi span="xs:3 s:3 m:1 l:1">
          <n-card title="按部门统计" size="small" class="chart-card">
            <div ref="deptChartRef" class="chart-box"></div>
          </n-card>
        </n-gi>
        <n-gi span="xs:3 s:3 m:1 l:1">
          <n-card title="按月份统计" size="small" class="chart-card">
            <div ref="monthChartRef" class="chart-box"></div>
          </n-card>
        </n-gi>
        <n-gi span="xs:3 s:3 m:1 l:1">
          <n-card title="按申请人统计" size="small" class="chart-card">
            <div ref="userChartRef" class="chart-box"></div>
          </n-card>
        </n-gi>
      </n-grid>
      </n-space>
    </n-card>
  </div>
</template>

<script setup>
import ExportButton from './ExportButton.vue'
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { NCard, NDatePicker, NGrid, NGi, NSpace } from 'naive-ui'
import * as echarts from 'echarts'
import { getTripStatistics, dateParams } from '@/api/statistics'

const dateRange = ref(null)
const deptChartRef = ref(null)
const monthChartRef = ref(null)
const userChartRef = ref(null)

let deptChart = null
let monthChart = null
let userChart = null

const axisBase = {
  axisLine: { show: false },
  axisTick: { show: false },
  axisLabel: { color: '#94a3b8', fontSize: 11 }
}
const gridBase = { left: 8, right: 14, top: 30, bottom: 6, containLabel: true }
const tooltipBase = {
  backgroundColor: 'rgba(15, 23, 42, 0.92)',
  borderWidth: 0,
  textStyle: { color: '#fff', fontSize: 12 },
  extraCssText: 'border-radius: 8px; box-shadow: 0 8px 24px rgba(15,23,42,.18);'
}
const brandGradient = new echarts.graphic.LinearGradient(0, 0, 0, 1, [
  { offset: 0, color: '#818cf8' },
  { offset: 1, color: '#4f46e5' }
])

const initCharts = () => {
  return nextTick(() => {
    if (deptChartRef.value) {
      deptChart = echarts.init(deptChartRef.value)
      deptChart.setOption({
        color: ['#4F46E5'],
        tooltip: { ...tooltipBase, trigger: 'axis', axisPointer: { type: 'shadow' } },
        grid: gridBase,
        xAxis: { type: 'category', data: [], ...axisBase },
        yAxis: { type: 'value', ...axisBase, splitLine: { lineStyle: { color: '#EEF2F6', type: 'dashed' } } },
        series: [{
          name: '出差次数',
          type: 'bar',
          barMaxWidth: 30,
          itemStyle: { borderRadius: [6, 6, 0, 0], color: brandGradient },
          data: []
        }]
      })
    }

    if (monthChartRef.value) {
      monthChart = echarts.init(monthChartRef.value)
      monthChart.setOption({
        color: ['#0EA5E9'],
        tooltip: { ...tooltipBase, trigger: 'axis' },
        grid: gridBase,
        xAxis: { type: 'category', boundaryGap: false, data: [], ...axisBase },
        yAxis: { type: 'value', ...axisBase, splitLine: { lineStyle: { color: '#EEF2F6', type: 'dashed' } } },
        series: [{
          name: '出差费用',
          type: 'line',
          smooth: true,
          symbolSize: 7,
          lineStyle: { width: 3 },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(14, 165, 233, 0.28)' },
              { offset: 1, color: 'rgba(14, 165, 233, 0.01)' }
            ])
          },
          data: []
        }]
      })
    }

    if (userChartRef.value) {
      userChart = echarts.init(userChartRef.value)
      userChart.setOption({
        tooltip: { ...tooltipBase, trigger: 'item', formatter: '{b}: {c} 次 ({d}%)' },
        legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#64748b', fontSize: 11 } },
        color: ['#4F46E5', '#0EA5E9', '#10B981', '#F59E0B', '#EC4899', '#8B5CF6'],
        series: [{
          name: '出差次数',
          type: 'pie',
          radius: ['42%', '68%'],
          center: ['50%', '46%'],
          itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
          label: { color: '#64748b', fontSize: 11, formatter: '{b}\n{c}' },
          data: []
        }]
      })
    }
  })
}

let latest = 0
const loadData = async () => {
  const id = ++latest
  try {
    const params = dateParams(dateRange.value)
    const res = await getTripStatistics(params)
    if (id !== latest) return
    const data = res.data

    if (deptChart && data.deptStats) {
      deptChart.setOption({
        xAxis: { data: data.deptStats.map(item => item.deptName) },
        series: [{ data: data.deptStats.map(item => item.count) }]
      })
    }
    if (monthChart && data.monthStats) {
      monthChart.setOption({
        xAxis: { data: data.monthStats.map(item => item.month) },
        series: [{ data: data.monthStats.map(item => item.totalAmount) }]
      })
    }
    if (userChart && data.userStats) {
      userChart.setOption({
        series: [{
          data: data.userStats.map(item => ({ name: item.userName, value: item.count }))
        }]
      })
    }
  } catch (error) {
    console.error('加载统计数据失败：', error)
  }
}

onMounted(async () => {
  await initCharts()
  loadData()
  charts = [deptChart, monthChart, userChart].filter(Boolean)
  for (const chart of charts) observer.observe(chart.getDom())
})

let charts = []
const observer = new ResizeObserver(() => charts.forEach(chart => chart.resize()))
onUnmounted(() => {
  latest++
  observer.disconnect()
  charts.forEach(chart => chart.dispose())
})
</script>

<style scoped>
.statistics :deep(.n-card__header) {
  flex-wrap: wrap;
  gap: 12px;
}
.chart-card {
  border: 1px solid var(--border-light);
}
.chart-box {
  height: 300px;
}
</style>
