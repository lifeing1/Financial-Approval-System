<template>
  <div class="statistics">
    <page-header eyebrow="数据统计" title="备用金统计" subtitle="查看备用金申请与批准金额的部门、月份分布">
      <export-button report="petty-cash" name="备用金统计" :params="dateParams(dateRange)" />
    </page-header>

    <n-card title="统计概览">
      <n-space vertical :size="18">
        <n-date-picker
          v-model:value="dateRange"
          type="daterange"
          clearable
          @update:value="loadData"
        />

      <n-grid :cols="2" :x-gap="18" :y-gap="18" responsive="screen" :item-responsive="true">
        <n-gi span="xs:2 s:2 m:1 l:1">
          <n-card title="按部门统计" size="small" class="chart-card">
            <div ref="deptChartRef" class="chart-box"></div>
          </n-card>
        </n-gi>
        <n-gi span="xs:2 s:2 m:1 l:1">
          <n-card title="按月份统计" size="small" class="chart-card">
            <div ref="monthChartRef" class="chart-box"></div>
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
import { getCashStatistics, dateParams } from '@/api/statistics'

const dateRange = ref(null)
const deptChartRef = ref(null)
const monthChartRef = ref(null)

let deptChart = null
let monthChart = null

const axisBase = {
  axisLine: { show: false },
  axisTick: { show: false },
  axisLabel: { color: '#94a3b8', fontSize: 11 }
}
const gridBase = { left: 8, right: 14, top: 34, bottom: 6, containLabel: true }
const tooltipBase = {
  backgroundColor: 'rgba(15, 23, 42, 0.92)',
  borderWidth: 0,
  textStyle: { color: '#fff', fontSize: 12 },
  extraCssText: 'border-radius: 8px; box-shadow: 0 8px 24px rgba(15,23,42,.18);'
}
const legendBase = {
  top: 0,
  right: 0,
  icon: 'roundRect',
  itemWidth: 12,
  itemHeight: 6,
  itemGap: 16,
  textStyle: { color: '#64748b', fontSize: 11 }
}

const initCharts = () => {
  return nextTick(() => {
    if (deptChartRef.value) {
      deptChart = echarts.init(deptChartRef.value)
      deptChart.setOption({
        color: ['#4F46E5', '#10B981'],
        tooltip: { ...tooltipBase, trigger: 'axis', axisPointer: { type: 'shadow' } },
        legend: { ...legendBase, data: ['申请金额', '已批准金额'] },
        grid: gridBase,
        xAxis: { type: 'category', data: [], ...axisBase },
        yAxis: { type: 'value', ...axisBase, splitLine: { lineStyle: { color: '#EEF2F6', type: 'dashed' } } },
        series: [
          {
            name: '申请金额', type: 'bar', barMaxWidth: 26,
            itemStyle: {
              borderRadius: [6, 6, 0, 0],
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: '#818cf8' }, { offset: 1, color: '#4f46e5' }
              ])
            },
            data: []
          },
          {
            name: '已批准金额', type: 'bar', barMaxWidth: 26,
            itemStyle: {
              borderRadius: [6, 6, 0, 0],
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: '#6ee7b7' }, { offset: 1, color: '#10b981' }
              ])
            },
            data: []
          }
        ]
      })
    }

    if (monthChartRef.value) {
      monthChart = echarts.init(monthChartRef.value)
      monthChart.setOption({
        color: ['#4F46E5', '#10B981'],
        tooltip: { ...tooltipBase, trigger: 'axis' },
        legend: { ...legendBase, data: ['申请金额', '已批准金额'] },
        grid: gridBase,
        xAxis: { type: 'category', boundaryGap: false, data: [], ...axisBase },
        yAxis: { type: 'value', ...axisBase, splitLine: { lineStyle: { color: '#EEF2F6', type: 'dashed' } } },
        series: [
          {
            name: '申请金额', type: 'line', smooth: true, symbolSize: 7, lineStyle: { width: 3 },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(79, 70, 229, 0.22)' },
                { offset: 1, color: 'rgba(79, 70, 229, 0.01)' }
              ])
            },
            data: []
          },
          {
            name: '已批准金额', type: 'line', smooth: true, symbolSize: 7, lineStyle: { width: 3 },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(16, 185, 129, 0.18)' },
                { offset: 1, color: 'rgba(16, 185, 129, 0.01)' }
              ])
            },
            data: []
          }
        ]
      })
    }
  })
}

let latest = 0
const loadData = async () => {
  const id = ++latest
  try {
    const params = dateParams(dateRange.value)
    const res = await getCashStatistics(params)
    if (id !== latest) return
    const data = res.data

    if (deptChart && data.deptStats) {
      deptChart.setOption({
        xAxis: { data: data.deptStats.map(item => item.deptName) },
        series: [
          { data: data.deptStats.map(item => item.applyAmount) },
          { data: data.deptStats.map(item => item.approvedAmount) }
        ]
      })
    }
    if (monthChart && data.monthStats) {
      monthChart.setOption({
        xAxis: { data: data.monthStats.map(item => item.month) },
        series: [
          { data: data.monthStats.map(item => item.applyAmount) },
          { data: data.monthStats.map(item => item.approvedAmount) }
        ]
      })
    }
  } catch (error) {
    console.error('加载统计数据失败：', error)
  }
}

onMounted(async () => {
  await initCharts()
  loadData()
  charts = [deptChart, monthChart].filter(Boolean)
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
