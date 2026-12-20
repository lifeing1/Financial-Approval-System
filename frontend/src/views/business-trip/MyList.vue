<template>
  <div class="my-list">
    <page-header eyebrow="出差管理" title="我的申请" subtitle="管理您的出差申请与审批进度">
      <n-button type="primary" @click="router.push('/business-trip/apply')">新建申请</n-button>
    </page-header>
    <n-card title="申请列表">
      
      <n-space vertical :size="16">
        <n-space>
          <n-select
            v-model:value="statusFilter"
            :options="statusOptions"
            placeholder="状态筛选"
            style="width: 150px"
            clearable
            @update:value="loadData"
          />
        </n-space>
        
        <n-data-table
          :columns="columns"
          :data="tableData"
          :pagination="pagination"
          :loading="loading"
          @update:page="handlePageChange"
        />
      </n-space>
    </n-card>
    
    <!-- 详情弹窗 -->
    <n-modal
      v-model:show="showDetailModal"
      preset="card"
      title="出差申请详情"
      style="width: 800px"
      :bordered="false"
    >
      <n-spin :show="detailLoading">
        <n-descriptions v-if="detailData" :column="2" bordered>
          <n-descriptions-item label="申请编号">
            {{ detailData.applyNo }}
          </n-descriptions-item>
          <n-descriptions-item label="申请状态">
            <n-button 
              v-if="detailData.status !== 0" 
              text 
              type="primary" 
              @click="showApprovalHistory(detailData.id)"
            >
              <n-tag :type="getStatusTag(detailData.status).type">
                {{ getStatusTag(detailData.status).label }}
              </n-tag>
            </n-button>
            <n-tag v-else :type="getStatusTag(detailData.status).type">
              {{ getStatusTag(detailData.status).label }}
            </n-tag>
          </n-descriptions-item>
          <n-descriptions-item label="出差事由" :span="2">
            {{ detailData.reason }}
          </n-descriptions-item>
          <n-descriptions-item label="出发地">
            {{ detailData.startPlace }}
          </n-descriptions-item>
          <n-descriptions-item label="目的地">
            {{ detailData.destination }}
          </n-descriptions-item>
          <n-descriptions-item label="开始日期">
            {{ detailData.startDate }}
          </n-descriptions-item>
          <n-descriptions-item label="结束日期">
            {{ detailData.endDate }}
          </n-descriptions-item>
          <n-descriptions-item label="交通方式" :span="2">
            {{ detailData.transportModes }}
          </n-descriptions-item>
          <n-descriptions-item label="总费用" :span="2">
            <span style="color: #18a058; font-weight: 600;">¥{{ detailData.totalAmount || 0 }}</span>
          </n-descriptions-item>
          <n-descriptions-item v-if="detailData.remark" label="备注" :span="2">
            {{ detailData.remark }}
          </n-descriptions-item>
          <n-descriptions-item label="申请时间" :span="2">
            {{ formatDateTime(detailData.createTime) }}
          </n-descriptions-item>
        </n-descriptions>
        
        <!-- 费用明细 -->
        <n-divider v-if="detailData?.expenses?.length > 0">费用明细</n-divider>
        <div v-if="detailData?.expenses?.length > 0" style="margin-top: 16px;">
          <n-card
            v-for="(expense, index) in detailData.expenses"
            :key="index"
            size="small"
            style="margin-bottom: 12px;"
          >
            <n-descriptions :column="3" size="small">
              <n-descriptions-item label="费用类型">
                {{ expense.expenseType }}
              </n-descriptions-item>
              <n-descriptions-item label="金额">
                <span style="color: #18a058; font-weight: 600;">¥{{ expense.amount }}</span>
              </n-descriptions-item>
              <n-descriptions-item label="备注">
                {{ expense.remark || '-' }}
              </n-descriptions-item>
            </n-descriptions>
            
            <!-- 附件列表 -->
            <div v-if="expense.attachments?.length > 0" style="margin-top: 12px;">
              <div style="font-size: 12px; color: #666; margin-bottom: 8px;">附件：</div>
              <n-space>
                <n-button
                  v-for="(att, attIdx) in expense.attachments"
                  :key="attIdx"
                  text
                  type="primary"
                  size="small"
                  @click="previewAttachment(att)"
                >
                  <template #icon>
                    <n-icon :component="AttachIcon" />
                  </template>
                  {{ att.fileName }}
                </n-button>
              </n-space>
            </div>
          </n-card>
        </div>
      </n-spin>
      
      <template #footer>
        <n-space justify="end">
          <n-button @click="showDetailModal = false">关闭</n-button>
        </n-space>
      </template>
    </n-modal>
    
    <!-- 审批流程弹窗 -->
    <n-modal
      v-model:show="showApprovalHistoryModal"
      preset="card"
      title="审批流程"
      style="width: 760px; max-width: 94vw"
      :bordered="false"
    >
      <n-spin :show="approvalHistoryLoading">
        <div v-if="progress && progress.businessId" class="progress-panel">
          <div class="progress-summary">
            <div class="progress-summary__head">
              <div>
                <div class="progress-summary__label">申请编号</div>
                <div class="progress-summary__value">{{ progress.applyNo || '-' }}</div>
              </div>
              <n-tag :type="getStatusTag(progress.status).type" :bordered="false" size="large">
                {{ progress.statusText || '未知' }}
              </n-tag>
            </div>
            <div class="progress-summary__route">
              {{ progress.processName || '审批流程' }}
              <n-icon :component="ArrowForwardOutline" :size="13" />
              共 {{ progress.nodes ? progress.nodes.length : 0 }} 个审批节点
            </div>
          </div>

          <div v-if="progress.status === 1 && progress.currentNodeName" class="current-holder">
            <div class="current-holder__pulse"></div>
            <div class="current-holder__icon"><n-icon :component="PersonOutline" :size="19" /></div>
            <div class="current-holder__body">
              <div class="current-holder__title">当前节点：{{ progress.currentNodeName }}</div>
              <div class="current-holder__desc">
                正在等待 <strong>{{ progress.currentAssigneeName || '待分配' }}</strong> 处理
                <span v-if="progress.currentTaskCreateTime"> · {{ formatDateTime(progress.currentTaskCreateTime) }} 到达</span>
              </div>
            </div>
            <n-tag type="info" size="small" :bordered="false">进行中</n-tag>
          </div>

          <div v-else-if="progress.status === 2" class="result-banner result-banner--success">
            <n-icon :component="CheckmarkCircleOutline" :size="18" /> 审批已全部通过，流程结束
          </div>
          <div v-else-if="progress.status === 3" class="result-banner result-banner--error">
            <n-icon :component="CloseCircleOutline" :size="18" /> 审批已被驳回，流程结束
          </div>
          <div v-else-if="progress.draft" class="result-banner result-banner--draft">
            <n-icon :component="TimeOutline" :size="18" /> 草稿尚未提交，提交后开始审批
          </div>

          <div class="progress-section-title">审批轨迹</div>
          <div v-if="progress.nodes && progress.nodes.length" class="flow-list">
            <div
              v-for="(node, index) in progress.nodes"
              :key="node.nodeKey || index"
              class="flow-node"
              :class="'flow-node--' + node.state"
            >
              <div class="flow-node__rail">
                <div class="flow-node__dot">
                  <n-icon v-if="node.state === 'done'" :component="CheckmarkCircleOutline" :size="16" />
                  <n-icon v-else-if="node.state === 'rejected'" :component="CloseCircleOutline" :size="16" />
                  <n-icon v-else-if="node.state === 'current'" :component="TimeOutline" :size="16" />
                  <span v-else class="flow-node__dot-plain"></span>
                </div>
                <div v-if="index < progress.nodes.length - 1" class="flow-node__line"></div>
              </div>
              <div class="flow-node__content">
                <div class="flow-node__head">
                  <span class="flow-node__name">{{ node.nodeName }}</span>
                  <n-tag :type="nodeStateTag(node.state).type" size="small" :bordered="false">
                    {{ nodeStateTag(node.state).label }}
                  </n-tag>
                </div>
                <div class="flow-node__meta">
                  <template v-if="node.state === 'done' || node.state === 'rejected'">
                    <span>{{ node.assigneeName || '未知审批人' }}</span>
                    <span v-if="node.endTime"> · {{ formatDateTime(node.endTime) }}</span>
                  </template>
                  <template v-else-if="node.state === 'current'">
                    <span>待 {{ node.assigneeName || '待分配' }} 审批</span>
                    <span v-if="node.startTime"> · {{ formatDateTime(node.startTime) }} 到达</span>
                  </template>
                  <span v-else-if="node.state === 'skipped'">该分支未经过</span>
                  <span v-else>等待流转</span>
                </div>
                <div v-if="node.opinion" class="flow-node__opinion">
                  <span class="flow-node__opinion-label">审批意见</span>{{ node.opinion }}
                </div>
              </div>
            </div>
          </div>
          <n-empty v-else description="暂无流程节点" />
        </div>
        <n-empty v-else description="暂无审批流程" />
      </n-spin>

      <template #footer>
        <n-space justify="end">
          <n-button @click="showApprovalHistoryModal = false">关闭</n-button>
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
import { ref, h, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { 
  NCard,
  NButton,
  NSpace,
  NSelect,
  NDataTable,
  NTag,
  NModal,
  NDescriptions,
  NDescriptionsItem,
  NDivider,
  NSpin,
  NIcon,
  NImage,
  NEmpty,
  NTimeline,
  NTimelineItem,
  NText,
  NSteps,
  NStep,
  useMessage
} from 'naive-ui'
import {
  AttachOutline as AttachIcon,
  ArrowForwardOutline,
  PersonOutline,
  CheckmarkCircleOutline,
  CloseCircleOutline,
  TimeOutline
} from '@vicons/ionicons5'
import { getMyList, getDetail } from '@/api/businessTrip'
import { getWorkflowProgress } from '@/api/workflow'

const router = useRouter()
const message = useMessage()

const loading = ref(false)
const tableData = ref([])
const statusFilter = ref(null)
const showDetailModal = ref(false)
const detailLoading = ref(false)
const detailData = ref(null)
const showPreviewModal = ref(false)
const previewFile = ref({ fileName: '', filePath: '' })

// 审批流程相关
const showApprovalHistoryModal = ref(false)
const approvalHistoryLoading = ref(false)
const progress = ref(null)

const pagination = ref({
  page: 1,
  pageSize: 10,
  itemCount: 0,
  showSizePicker: true,
  pageSizes: [10, 20, 50]
})

// 格式化日期
const formatDate = (date) => {
  if (!date) return '-'
  return date
}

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

const statusOptions = [
  { label: '草稿', value: 0 },
  { label: '审批中', value: 1 },
  { label: '已通过', value: 2 },
  { label: '已驳回', value: 3 }
]

const getStatusTag = (status) => {
  const map = {
    0: { type: 'default', label: '草稿' },
    1: { type: 'info', label: '审批中' },
    2: { type: 'success', label: '已通过' },
    3: { type: 'error', label: '已驳回' }
  }
  return map[status] || { type: 'default', label: '未知' }
}

// 节点状态映射
const nodeStateTag = (state) => {
  const map = {
    done: { type: 'success', label: '已通过' },
    current: { type: 'info', label: '审批中' },
    rejected: { type: 'error', label: '已驳回' },
    skipped: { type: 'default', label: '未经过' },
    pending: { type: 'default', label: '待审批' }
  }
  return map[state] || { type: 'default', label: '待审批' }
}

const columns = [
  {
    title: '申请编号',
    key: 'applyNo',
    width: 180
  },
  {
    title: '出差事由',
    key: 'reason',
    width: 120,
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
    title: '出差时间',
    key: 'tripDate',
    width: 220,
    render: (row) => `${formatDate(row.startDate)} ~ ${formatDate(row.endDate)}`
  },
  {
    title: '总费用',
    key: 'totalAmount',
    width: 120,
    render: (row) => `¥${row.totalAmount || 0}`
  },
  {
    title: '状态',
    key: 'status',
    width: 100,
    render: (row) => {
      // 对于非草稿状态，显示为可点击的按钮
      if (row.status !== 0) {
        return h(NButton, {
          text: true,
          type: 'primary',
          onClick: () => showApprovalHistory(row.id)
        }, {
          default: () => h(NTag, { type: getStatusTag(row.status).type }, { 
            default: () => getStatusTag(row.status).label 
          })
        })
      } else {
        // 草稿状态显示为普通标签
        const tag = getStatusTag(row.status)
        return h(NTag, { type: tag.type }, { default: () => tag.label })
      }
    }
  },
  {
    title: '申请时间',
    key: 'applyDate',
    width: 180,
    render: (row) => formatDateTime(row.createTime)
  },
  {
    title: '操作',
    key: 'actions',
    width: 150,
    render: (row) => {
      return h(NSpace, {}, {
        default: () => [
          h(NButton, {
            size: 'small',
            onClick: () => handleView(row.id)
          }, { default: () => '查看' }),
          row.status === 0 && h(NButton, {
            size: 'small',
            type: 'primary',
            onClick: () => handleEdit(row.id)
          }, { default: () => '编辑' })
        ]
      })
    }
  }
]

const loadData = async () => {
  try {
    loading.value = true
    const params = {
      current: pagination.value.page,
      size: pagination.value.pageSize,
      status: statusFilter.value
    }
    
    const res = await getMyList(params)
    tableData.value = res.data.records
    pagination.value.itemCount = res.data.total
  } catch (error) {
    console.error('加载数据失败：', error)
  } finally {
    loading.value = false
  }
}

const handlePageChange = (page) => {
  pagination.value.page = page
  loadData()
}

const handleView = async (id) => {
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

// 显示审批流程
const showApprovalHistory = async (id) => {
  try {
    showApprovalHistoryModal.value = true
    approvalHistoryLoading.value = true
    progress.value = null

    const res = await getWorkflowProgress(id, 'business_trip')
    progress.value = res.data
  } catch (error) {
    console.error('获取审批流程失败：', error)
    message.error('获取审批流程失败')
  } finally {
    approvalHistoryLoading.value = false
  }
}

const handleEdit = (id) => {
  // 跳转到申请页面，带上ID进行编辑
  router.push({ path: '/business-trip/apply', query: { id } })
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

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.my-list {
  max-width: 1400px;
}

.progress-panel {
  padding: 4px 0;
}
.progress-summary {
  padding: 16px 18px;
  border-radius: 12px;
  background: var(--bg-soft);
  border: 1px solid var(--border-light);
}
.progress-summary__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.progress-summary__label {
  font-size: 11px;
  color: var(--text-4);
  margin-bottom: 4px;
}
.progress-summary__value {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-1);
}
.progress-summary__route {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px dashed var(--border);
  font-size: 12px;
  color: var(--text-3);
}
.current-holder {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 16px;
  padding: 14px 16px;
  border-radius: 12px;
  background: var(--info-soft);
  border: 1px solid #bfdbfe;
  overflow: hidden;
}
.current-holder__pulse {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 3px;
  background: #3b82f6;
  animation: pulse 1.8s ease-in-out infinite;
}
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.25; }
}
.current-holder__icon {
  width: 36px;
  height: 36px;
  flex: 0 0 36px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
  color: #2563eb;
}
.current-holder__body {
  flex: 1;
  min-width: 0;
}
.current-holder__title {
  font-size: 13px;
  font-weight: 700;
  color: #1e3a8a;
}
.current-holder__desc {
  margin-top: 3px;
  font-size: 12px;
  color: #475569;
}
.current-holder__desc strong {
  color: #1d4ed8;
  font-weight: 700;
}
.result-banner {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 16px;
  padding: 12px 16px;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 500;
}
.result-banner--success {
  background: var(--success-soft);
  color: #047857;
  border: 1px solid #a7f3d0;
}
.result-banner--error {
  background: var(--danger-soft);
  color: #b91c1c;
  border: 1px solid #fecaca;
}
.result-banner--draft {
  background: var(--warning-soft);
  color: #b45309;
  border: 1px solid #fde68a;
}
.progress-section-title {
  margin: 24px 0 14px;
  font-size: 13px;
  font-weight: 700;
  color: var(--text-1);
}
.flow-list {
  padding-left: 4px;
}
.flow-node {
  display: flex;
  gap: 14px;
}
.flow-node__rail {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex: 0 0 24px;
}
.flow-node__dot {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #e2e8f0;
  color: #94a3b8;
  flex: 0 0 24px;
}
.flow-node--done .flow-node__dot {
  background: #d1fae5;
  color: #10b981;
}
.flow-node--current .flow-node__dot {
  background: #dbeafe;
  color: #3b82f6;
  box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.12);
}
.flow-node--rejected .flow-node__dot {
  background: #fee2e2;
  color: #ef4444;
}
.flow-node__dot-plain {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #cbd5e1;
}
.flow-node__line {
  flex: 1;
  width: 2px;
  min-height: 28px;
  background: var(--border-light);
  margin: 4px 0;
}
.flow-node__content {
  flex: 1;
  min-width: 0;
  padding-bottom: 22px;
}
.flow-node__head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 2px;
}
.flow-node__name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-1);
}
.flow-node__meta {
  margin-top: 5px;
  font-size: 12px;
  color: var(--text-3);
}
.flow-node__opinion {
  margin-top: 10px;
  padding: 9px 12px;
  border-radius: 8px;
  background: var(--bg-soft);
  font-size: 12px;
  color: var(--text-2);
  line-height: 1.6;
}
.flow-node__opinion-label {
  display: inline-block;
  margin-right: 8px;
  font-weight: 600;
  color: var(--text-3);
}
</style>