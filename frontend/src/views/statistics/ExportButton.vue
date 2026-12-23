<template>
  <n-button :loading="busy" @click="download">导出 Excel</n-button>
</template>

<script setup>
import { ref } from 'vue'
import { NButton } from 'naive-ui'
import { exportStatistics } from '@/api/statistics'

const props = defineProps({
  report: { type: String, required: true },
  name: { type: String, required: true },
  params: { type: Object, required: true }
})
const busy = ref(false)
async function download() {
  if (busy.value) return
  busy.value = true
  try {
    const blob = await exportStatistics(props.report, props.params)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = props.name + '-' + new Date().toLocaleDateString('sv-SE') + '.xlsx'
    link.click()
    setTimeout(() => URL.revokeObjectURL(url), 1000)
  } catch (error) {
    console.error('导出失败', error)
  } finally {
    busy.value = false
  }
}
</script>
