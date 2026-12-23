<template>
  <div class="page-shell">
    <page-header eyebrow="数据统计" title="审批效率" subtitle="按节点完成日期统计，从任务创建到处理完成，包含非工作时间">
      <n-select v-model:value="type" :options="types" style="width: 140px" />
      <n-select v-model:value="days" :options="periods" style="width: 130px" />
      <export-button report="efficiency" name="审批效率" :params="{ days, type }" />
    </page-header>
    <n-spin :show="loading">
      <n-card v-if="!summary">
        <n-empty :description="failed ? '统计加载失败' : loading ? '正在汇总' : '所选范围内暂无已处理的审批节点'">
          <template v-if="failed" #extra><n-button @click="load">重试</n-button></template>
        </n-empty>
      </n-card>
      <template v-else>
        <div class="metrics">
          <n-card v-for="[label, value] in metrics" :key="label" size="small">
            {{ label }}<strong>{{ value }}</strong>
          </n-card>
        </div>
        <n-card title="各节点处理时长">
          <n-data-table :columns="columns" :data="nodes" :scroll-x="660" :bordered="false" />
        </n-card>
        <n-card title="每日处理趋势" style="margin-top: 16px">
          <div ref="chartEl" style="height: 260px"></div>
        </n-card>
      </template>
    </n-spin>
  </div>
</template>

<script setup>
import ExportButton from './ExportButton.vue'
import { computed, ref, watch, watchEffect } from 'vue'
import { NButton, NCard, NDataTable, NEmpty, NSelect, NSpin } from 'naive-ui'
import * as echarts from 'echarts'
import { getEfficiency } from '@/api/statistics'
import { aggregate, duration } from './efficiency'

const types = [
  { label: '全部业务', value: 'all' },
  { label: '出差申请', value: 'business_trip' },
  { label: '备用金', value: 'petty_cash' }
]
const periods = [7, 30, 90, 365].map(value => ({ value, label: '近 ' + value + ' 天' }))
const type = ref('all')
const days = ref(30)
const rows = ref([])
const failed = ref(false)
const loading = ref(false)
const chartEl = ref(null)
let latest = 0
async function load() {
  const id = ++latest
  loading.value = true
  failed.value = false
  try {
    const { data } = await getEfficiency(days.value)
    if (id === latest) rows.value = data
  } catch {
    if (id === latest) {
      rows.value = []
      failed.value = true
    }
  } finally {
    if (id === latest) loading.value = false
  }
}
watch(days, load, { immediate: true })

const selected = computed(() => rows.value.filter(r => type.value === 'all' || type.value === r.businessType))
const summary = computed(() => aggregate(selected.value, () => 'all')[0])
const metrics = computed(() => [
  ['已处理节点', summary.value.completed],
  ['平均处理时长', duration(summary.value.average)],
  ['24 小时内完成', summary.value.rate],
  ['驳回次数', summary.value.rejected]
])
const nodes = computed(() => aggregate(selected.value, r =>
  (r.businessType === 'business_trip' ? '出差' : '备用金') + ' · ' + r.nodeName
).sort((a, b) => b.average - a.average))
const columns = [
  { title: '审批节点', key: 'name' },
  { title: '处理次数', key: 'completed', width: 100 },
  { title: '平均时长', key: 'average', width: 130, render: row => duration(row.average) },
  { title: '24 小时内完成', key: 'rate', width: 135 },
  { title: '驳回次数', key: 'rejected', width: 100 }
]

watchEffect(cleanup => {
  if (!chartEl.value) return
  const daily = new Map(aggregate(selected.value, r => r.day).map(row => [row.name, row]))
  const dates = Array.from({ length: days.value }, (_, i) => {
    const date = new Date()
    date.setDate(date.getDate() - days.value + i + 1)
    return date.toLocaleDateString('sv-SE')
  })
  const chart = echarts.init(chartEl.value)
  chart.setOption({
    color: ['#6366f1', '#059669'],
    tooltip: { trigger: 'axis' },
    legend: { top: 0 },
    grid: { top: 50, bottom: 12, left: 10, right: 10, containLabel: true },
    xAxis: { type: 'category', data: dates, axisLabel: { formatter: d => d.slice(5) } },
    yAxis: [{ type: 'value', minInterval: 1 }, { type: 'value', splitLine: { show: false } }],
    series: [
      { type: 'bar', name: '处理次数', barMaxWidth: 28, data: dates.map(d => daily.get(d)?.completed ?? 0) },
      { type: 'line', name: '平均时长（小时）', yAxisIndex: 1,
        data: dates.map(d => daily.has(d) ? +(daily.get(d).average / 3600000).toFixed(2) : null) }
    ]
  })
  const observer = new ResizeObserver(() => chart.resize())
  observer.observe(chartEl.value)
  cleanup(() => { observer.disconnect(); chart.dispose() })
}, { flush: 'post' })
</script>

<style scoped>
.metrics { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 16px; margin-bottom: 16px; }
.metrics strong { display: block; margin-top: 8px; font-size: 24px; color: var(--brand-pressed); }
</style>
