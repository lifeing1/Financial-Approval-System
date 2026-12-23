<template>
  <div class="todo-list">
    <page-header eyebrow="出差管理" title="待办审批" subtitle="处理待您审批的出差申请" />
    <n-card title="审批列表">
      <n-data-table
        :columns="columns"
        :data="tableData"
        remote
        :scroll-x="1190"
        :pagination="pagination"
        @update:page-size="handleSizeChange"
        :loading="loading"
        @update:page="handlePageChange"
      />
    </n-card>
    
    <!-- 审批弹窗 -->
    <n-modal
      v-model:show="showApprovalModal"
      preset="card"
      title="审批"
      :mask-closable="!processing"
      :closable="!processing"
      :close-on-esc="!processing"
      style="width: min(600px, 94vw)"
    >
      <div v-if="currentRow" style="background: var(--bg-soft); padding: 14px; margin-bottom: 16px; overflow-wrap: anywhere">
        <strong>{{ currentRow.userName }} · {{ currentRow.applyNo }} · ¥{{ currentRow.totalAmount }}</strong>
        <p>{{ currentRow.reason }}</p>
      </div>
      <n-form>
        <n-form-item label="审批意见">
          <n-input
            v-model:value="approvalOpinion"
            type="textarea"
            placeholder="请输入审批意见，驳回时必填"
            :rows="4"
          />
        </n-form-item>
      </n-form>
      
      <template #footer>
        <n-space justify="end">
          <n-button :disabled="processing" @click="showApprovalModal = false">取消</n-button>
          <n-button type="error" :disabled="processing" @click="decide(false)">驳回</n-button>
          <n-button type="primary" :disabled="processing" @click="decide(true)">通过</n-button>
        </n-space>
      </template>
    </n-modal>
    
    <!-- 详情弹窗 -->
    <n-modal
      v-model:show="showDetailModal"
      preset="card"
      title="出差申请详情"
      style="width: min(800px, 94vw); max-height: 94dvh"
      :content-style="{ overflowY: 'auto', minHeight: 0 }"
      :bordered="false"
    >
      <n-spin :show="detailLoading">
        <template v-if="detailData">
          <n-space align="center" style="margin-bottom: 12px">
            <strong>{{ detailData.userName }} · {{ detailData.deptName }}</strong>
          </n-space>
          <trip-detail :trip="detailData" :created-at="formatDateTime(detailData.createTime)" @preview="previewAttachment" />
        </template>
      </n-spin>
      
      <template #footer>
        <n-space justify="end">
          <n-button @click="showDetailModal = false">关闭</n-button>
          <n-button v-if="detailData?.id === currentRow?.id && detailData" type="primary" @click="handleShowApproval(currentRow)">审批</n-button>
        </n-space>
      </template>
    </n-modal>
    
    <!-- 附件预览弹窗 -->
    <n-modal
      v-model:show="showPreviewModal"
      preset="card"
      :title="previewFile.fileName"
      style="width: 90%; max-width: 1200px;"
      :bordered="false"
    >
      <div style="max-height: 70vh; overflow: auto;">
        <!-- 图片预览 -->
        <n-image
          v-if="isImage(previewFile.fileName)"
          :src="previewFile.filePath"
          style="width: 100%;"
        />
        
        <!-- PDF预览 -->
        <iframe
          v-else-if="isPdf(previewFile.fileName)"
          :src="previewFile.filePath"
          style="width: 100%; height: 70vh; border: none;"
        />
        
        <!-- 其他文件类型提示下载 -->
        <n-empty v-else description="此文件类型不支持预览">
          <template #extra>
            <n-button size="small" @click="downloadFile(previewFile.filePath)">
              点击下载
            </n-button>
          </template>
        </n-empty>
      </div>
      
      <template #footer>
        <n-space justify="end">
          <n-button @click="downloadFile(previewFile.filePath)">下载</n-button>
          <n-button @click="showPreviewModal = false">关闭</n-button>
        </n-space>
      </template>
    </n-modal>
  </div>
</template>

<script setup>
import { usePagedList } from '@/composables/usePagedList'
import { ref, h, onMounted } from 'vue'
import { 
  NCard,
  NDataTable,
  NModal,
  NForm,
  NFormItem,
  NInput,
  NButton, 
  NTag, 
  NSpace,
  NSpin,
  NImage,
  NEmpty,
  useMessage 
} from 'naive-ui'
import TripDetail from './TripDetail.vue'
import { getTodoList, approve, reject, getDetail } from '@/api/businessTrip'

const message = useMessage()

const showApprovalModal = ref(false)
const approvalOpinion = ref('')
const currentRow = ref(null)
const showDetailModal = ref(false)
const detailLoading = ref(false)
const detailData = ref(null)
const showPreviewModal = ref(false)
const previewFile = ref({ fileName: '', filePath: '' })

const { loading, tableData, pagination, loadData, handlePageChange, handleSizeChange } =
  usePagedList(getTodoList)

// 格式化日期时间
const formatDateTime = (dateTime) => {
  // 如果没有值，返回默认值
  if (!dateTime) return '-'
  
  try {
    // 如果已经是格式化的字符串
    if (typeof dateTime === 'string') {
      // 检查是否是标准的日期时间格式
      if (dateTime.match(/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/)) {
        return dateTime
      }
      // 检查是否是ISO格式
      if (dateTime.includes('T')) {
        const date = new Date(dateTime)
        if (!isNaN(date.getTime())) {
          const year = date.getFullYear()
          const month = String(date.getMonth() + 1).padStart(2, '0')
          const day = String(date.getDate()).padStart(2, '0')
          const hours = String(date.getHours()).padStart(2, '0')
          const minutes = String(date.getMinutes()).padStart(2, '0')
          const seconds = String(date.getSeconds()).padStart(2, '0')
          return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
        }
      }
      // 其他字符串格式直接返回
      return dateTime
    }
    
    // 如果是数字（时间戳）
    if (typeof dateTime === 'number') {
      const date = new Date(dateTime)
      if (!isNaN(date.getTime())) {
        const year = date.getFullYear()
        const month = String(date.getMonth() + 1).padStart(2, '0')
        const day = String(date.getDate()).padStart(2, '0')
        const hours = String(date.getHours()).padStart(2, '0')
        const minutes = String(date.getMinutes()).padStart(2, '0')
        const seconds = String(date.getSeconds()).padStart(2, '0')
        return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
      }
    }
    
    // 如果是Date对象
    if (dateTime instanceof Date) {
      if (!isNaN(dateTime.getTime())) {
        const year = dateTime.getFullYear()
        const month = String(dateTime.getMonth() + 1).padStart(2, '0')
        const day = String(dateTime.getDate()).padStart(2, '0')
        const hours = String(dateTime.getHours()).padStart(2, '0')
        const minutes = String(dateTime.getMinutes()).padStart(2, '0')
        const seconds = String(dateTime.getSeconds()).padStart(2, '0')
        return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
      }
    }
    
    // 如果是对象（可能是LocalDateTime的序列化形式）
    if (typeof dateTime === 'object') {
      // 尝试从对象中提取日期信息
      if (dateTime.year && dateTime.month && dateTime.dayOfMonth) {
        // LocalDateTime序列化后的对象格式
        const year = dateTime.year
        const month = String(dateTime.monthValue || dateTime.month).padStart(2, '0')
        const day = String(dateTime.dayOfMonth).padStart(2, '0')
        const hours = String(dateTime.hour || 0).padStart(2, '0')
        const minutes = String(dateTime.minute || 0).padStart(2, '0')
        const seconds = String(dateTime.second || 0).padStart(2, '0')
        return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
      }
    }
    
    // 默认情况下返回原值
    return dateTime
  } catch (e) {
    // 如果有任何错误，返回原始值
    console.error('Error formatting datetime:', e)
    return dateTime
  }
}

const columns = [
  {
    title: '申请编号',
    key: 'applyNo',
    width: 226, ellipsis: { tooltip: true }
  },
  {
    title: '申请人',
    key: 'userName',
    width: 100
  },
  {
    title: '部门',
    key: 'deptName',
    width: 120
  },
  {
    title: '出差事由',
    key: 'reason',
    ellipsis: {
      tooltip: true
    }
  },
  {
    title: '目的地',
    key: 'destination',
    width: 120
  },
  {
    title: '预计费用',
    key: 'totalAmount',
    width: 120,
    render: (row) => `¥${row.totalAmount || 0}`
  },
  {
    title: '申请时间',
    key: 'createTime',
    width: 180,
    render: (row) => formatDateTime(row.createTime)
  },
  {
    title: '操作',
    key: 'actions',
    fixed: 'right',
    width: 180,
    render: (row) => {
      return h(NSpace, {}, {
        default: () => [
          h(NButton, {
            size: 'small',
            onClick: () => handleView(row)
          }, { default: () => '查看' }),
          h(NButton, {
            size: 'small',
            type: 'primary',
            onClick: () => handleShowApproval(row)
          }, { default: () => '审批' })
        ]
      })
    }
  }
]


const handleView = async (row) => {
  const id = row.id
  currentRow.value = row
  detailData.value = null
  try {
    showDetailModal.value = true
    detailLoading.value = true
    const res = await getDetail(id)
    detailData.value = res.data
  } catch (error) {
    console.error('获取详情失败：', error)
    message.error('获取详情失败')
    showDetailModal.value = false
  } finally {
    detailLoading.value = false
  }
}

// 判断是否为图片
const isImage = (fileName) => {
  if (!fileName) return false
  const ext = fileName.toLowerCase().split('.').pop()
  return ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp', 'svg'].includes(ext)
}

// 判断是否为PDF
const isPdf = (fileName) => {
  if (!fileName) return false
  return fileName.toLowerCase().endsWith('.pdf')
}

// 预览附件
const previewAttachment = (attachment) => {
  previewFile.value = {
    fileName: attachment.fileName,
    filePath: attachment.filePath
  }
  showPreviewModal.value = true
}

// 下载文件
const downloadFile = (url) => {
  const link = document.createElement('a')
  link.href = url
  link.download = ''
  link.target = '_blank'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
}

const handleShowApproval = (row) => {
  showDetailModal.value = false
  currentRow.value = row
  approvalOpinion.value = ''
  showApprovalModal.value = true
}

const processing = ref(false)
const decide = async (approved) => {
  if (processing.value) return
  const opinion = approvalOpinion.value?.trim()
  if (!approved && !opinion) return message.warning('请输入驳回原因')
  processing.value = true
  try {
    const action = approved ? approve : reject
    await action(currentRow.value.taskId, opinion)
    message.success(approved ? '审批成功' : '已驳回')
    showApprovalModal.value = false
    window.dispatchEvent(new Event('approval-updated'))
    await loadData()
  } catch (error) {
    console.error('处理审批失败', error)
  } finally {
    processing.value = false
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.todo-list {
  max-width: 1400px;
}
</style>
