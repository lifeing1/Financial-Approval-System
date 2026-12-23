<template>
  <div class="business-trip-apply">
    <page-header eyebrow="出差管理" title="发起出差申请" subtitle="填写出差信息与费用明细，提交后进入审批流程" />
    <n-card title="申请信息">
      <n-form
        ref="formRef"
        :model="formData"
        :rules="rules"
        label-placement="left"
        label-width="120px"
      >
        <n-grid :cols="2" :x-gap="24">
          <n-gi>
            <n-form-item label="出差事由" path="reason">
              <n-input
                v-model:value="formData.reason"
                placeholder="请输入出差事由"
                maxlength="200"
                show-count
              />
            </n-form-item>
          </n-gi>
          
          <n-gi>
            <n-form-item label="交通方式" path="transportModes">
              <n-checkbox-group v-model:value="formData.transportModes">
                <n-space>
                  <n-checkbox value="飞机" label="飞机" />
                  <n-checkbox value="高铁" label="高铁" />
                  <n-checkbox value="火车" label="火车" />
                  <n-checkbox value="汽车" label="汽车" />
                  <n-checkbox value="其他" label="其他" />
                </n-space>
              </n-checkbox-group>
            </n-form-item>
          </n-gi>
          
          <n-gi>
            <n-form-item label="出发地" path="startPlace">
              <n-input v-model:value="formData.startPlace" placeholder="请输入出发地" />
            </n-form-item>
          </n-gi>
          
          <n-gi>
            <n-form-item label="目的地" path="destination">
              <n-input v-model:value="formData.destination" placeholder="请输入目的地" />
            </n-form-item>
          </n-gi>
          
          <n-gi>
            <n-form-item label="开始日期" path="startDate">
              <n-date-picker
                v-model:value="formData.startDate"
                type="date"
                value-format="yyyy-MM-dd"
                placeholder="请选择开始日期"
                style="width: 100%"
                clearable
                @update:value="handleStartDateChange"
              />
            </n-form-item>
          </n-gi>
          
          <n-gi>
            <n-form-item label="结束日期" path="endDate">
              <n-date-picker
                v-model:value="formData.endDate"
                type="date"
                value-format="yyyy-MM-dd"
                placeholder="请选择结束日期"
                style="width: 100%"
                clearable
                @update:value="handleEndDateChange"
              />
            </n-form-item>
          </n-gi>
        </n-grid>
        
        <n-divider>费用明细</n-divider>
        
        <n-dynamic-input
          v-model:value="formData.expenses"
          :on-create="onCreateExpense"
        >
          <template #default="{ value, index }">
            <div class="expense-item">
              <n-grid :cols="3" :x-gap="12">
                <n-gi>
                  <n-select
                    v-model:value="value.expenseType"
                    :options="expenseTypeOptions"
                    placeholder="费用类型"
                  />
                </n-gi>
                <n-gi>
                  <n-input-number
                    v-model:value="value.amount"
                    placeholder="金额"
                    :precision="2"
                    :min="0"
                    style="width: 100%"
                  >
                    <template #suffix>
                      <span style="color: #999;">元</span>
                    </template>
                  </n-input-number>
                </n-gi>
                <n-gi>
                  <n-input
                    v-model:value="value.remark"
                    placeholder="备注说明"
                  />
                </n-gi>
              </n-grid>
              
              <!-- 文件上传区域 -->
              <div class="upload-section">
                <div class="upload-label">
                  <n-icon :component="AttachIcon" :size="16" style="margin-right: 4px;" />
                  附件上传
                </div>
                <n-upload
                  :custom-request="(options) => handleCustomUpload(options, index)"
                  :show-file-list="false"
                  accept=".jpg,.jpeg,.png,.pdf"
                  @before-upload="handleBeforeUpload"
                >
                  <n-upload-dragger class="upload-dragger">
                    <div class="upload-content">
                      <n-icon :component="CloudUploadIcon" :size="32" class="upload-icon" />
                      <div class="upload-text">
                        <p class="upload-hint">点击或拖拽文件到此区域上传</p>
                        <p class="upload-desc">支持 JPG、PNG、PDF 格式，单个文件不超过 10MB，最多 3 个文件</p>
                      </div>
                    </div>
                  </n-upload-dragger>
                </n-upload>
                
                <!-- 已上传文件列表 -->
                <div v-if="value.attachments && value.attachments.length > 0" class="file-list">
                  <div
                    v-for="(fileObj, idx) in value.attachments"
                    :key="idx"
                    class="file-item"
                  >
                    <!-- 文件预览（图片） -->
                    <div v-if="isImage(fileObj.name || fileObj.fileName)" class="file-preview">
                      <img :src="getFilePreviewUrl(fileObj.file || fileObj.filePath)" :alt="fileObj.name || fileObj.fileName" />
                    </div>
                    <!-- PDF图标 -->
                    <div v-else class="file-preview pdf-icon">
                      <n-icon :component="DocumentIcon" :size="32" />
                    </div>
                    
                    <div class="file-info">
                      <span class="file-name">{{ fileObj.name || fileObj.fileName }}</span>
                      <span class="file-size">{{ formatFileSize(fileObj.size || fileObj.fileSize) }}</span>
                    </div>
                    
                    <div class="file-actions">
                      <n-button
                        text
                        type="primary"
                        size="small"
                        @click="previewFile(fileObj)"
                        class="file-preview-btn"
                      >
                        <template #icon>
                          <n-icon :component="EyeIcon" :size="16" />
                        </template>
                        预览
                      </n-button>
                      <n-button
                        text
                        type="error"
                        size="small"
                        @click="confirmDelete(index, idx)"
                        class="file-delete"
                      >
                        <template #icon>
                          <n-icon :component="DeleteIcon" :size="16" />
                        </template>
                        删除
                      </n-button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </template>
        </n-dynamic-input>
        
        <n-form-item label="合计金额" label-width="120px">
          <n-input-number
            :value="totalAmount"
            readonly
            :precision="2"
            style="width: 200px"
          >
            <template #suffix>元</template>
          </n-input-number>
        </n-form-item>
        
        <n-form-item label="备注">
          <n-input
            v-model:value="formData.remark"
            type="textarea"
            placeholder="请输入备注"
            :rows="3"
            maxlength="500"
            show-count
          />
        </n-form-item>
        
        <n-form-item>
          <n-space>
            <n-button type="primary" :disabled="busy" @click="handleSubmit">
              提交审批
            </n-button>
            <n-button :disabled="busy" @click="persist(false)">
              保存草稿
            </n-button>
            <n-button :disabled="busy" @click="handleExit">
              退出
            </n-button>
          </n-space>
        </n-form-item>
      </n-form>
    </n-card>
    
    <!-- 图片预览弹窗 -->
    <n-modal
      v-model:show="showPreview"
      preset="card"
      :title="previewFileInfo?.name || previewFileInfo?.fileName || '文件预览'"
      style="width: 80%; max-width: 1000px;"
    >
      <div v-if="previewType === 'image' && previewFileInfo" style="text-align: center;">
        <img
          :src="getFilePreviewUrl(previewFileInfo.file || previewFileInfo.filePath)"
          :alt="previewFileInfo.name || previewFileInfo.fileName"
          style="max-width: 100%; max-height: 70vh; object-fit: contain;"
        />
      </div>
      <div v-else-if="previewType === 'pdf' && previewFileInfo" style="text-align: center; padding: 40px 20px;">
        <div style="max-width: 500px; margin: 0 auto; padding: 30px; background: #f8f9fa; border-radius: 12px; box-shadow: 0 4px 12px rgba(0,0,0,0.1);">
          <div style="margin-bottom: 25px;">
            <n-icon :component="DocumentIcon" :size="64" color="#d03050" />
          </div>
          
          <h3 style="margin: 0 0 15px 0; color: #333; font-size: 20px;">PDF文档</h3>
          
          <div style="text-align: left; background: white; padding: 15px; border-radius: 8px; margin-bottom: 25px;">
            <p style="margin: 8px 0; display: flex; justify-content: space-between;">
              <span style="color: #666;">文件名:</span>
              <span style="color: #333; font-weight: 500;">{{ previewFileInfo.name || previewFileInfo.fileName || '未命名.pdf' }}</span>
            </p>
            <p v-if="previewFileInfo.size || previewFileInfo.fileSize" style="margin: 8px 0; display: flex; justify-content: space-between;">
              <span style="color: #666;">文件大小:</span>
              <span style="color: #333; font-weight: 500;">{{ formatFileSize(previewFileInfo.size || previewFileInfo.fileSize) }}</span>
            </p>
          </div>
          
          <div style="display: flex; flex-direction: column; gap: 12px; margin-bottom: 20px;">
            <n-button 
              type="primary" 
              size="large" 
              @click="handlePdfAction('download')"
              style="justify-content: center;"
            >
              <template #icon>
                <n-icon :component="DownloadIcon" />
              </template>
              下载PDF文件
            </n-button>
            
            <n-button 
              size="large" 
              @click="handlePdfAction('open')"
              style="justify-content: center;"
            >
              <template #icon>
                <n-icon :component="OpenIcon" />
              </template>
              在新窗口中打开
            </n-button>
          </div>
          
          <p style="margin: 0; font-size: 13px; color: #888; line-height: 1.5;">
            由于系统安全设置，PDF文件无法在此处直接预览。<br>
            您可以通过以上方式查看文件内容。
          </p>
        </div>
      </div>
      <template #footer>
        <div style="text-align: right;">
          <n-button @click="closePreview">关闭</n-button>
        </div>
      </template>
    </n-modal>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { 
  NCard,
  NForm,
  NFormItem,
  NGrid,
  NGi,
  NInput,
  NCheckboxGroup,
  NCheckbox,
  NSpace,
  NDatePicker,
  NDivider,
  NDynamicInput,
  NSelect,
  NInputNumber,
  NButton,
  NUpload,
  NUploadDragger,
  NIcon,
  NModal,
  NImage,
  useMessage, 
  useDialog 
} from 'naive-ui'
import { 
  CloudUploadOutline as CloudUploadIcon,
  DocumentAttachOutline as AttachIcon,
  DocumentOutline as FileIcon,
  DocumentTextOutline as DocumentIcon,
  EyeOutline as EyeIcon,
  TrashOutline as DeleteIcon,
  DownloadOutline as DownloadIcon,
  OpenOutline as OpenIcon
} from '@vicons/ionicons5'
import { saveDraft, submitApply, getDetail } from '@/api/businessTrip'
import { uploadToOss } from '@/api/file'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const message = useMessage()
const dialog = useDialog()
const userStore = useUserStore()

const formRef = ref(null)
const draftId = ref(null)

// 文件预览相关
const showPreview = ref(false)
const previewFileInfo = ref(null)
const previewType = ref('') // 'image' or 'pdf'

const formData = reactive({
  reason: '',
  startPlace: '',
  destination: '',
  startDate: null,
  endDate: null,
  transportModes: [],
  expenses: [],
  remark: ''
})

const rules = {
  reason: {
    required: true,
    message: '请输入出差事由',
    trigger: 'blur'
  },
  startPlace: {
    required: true,
    message: '请输入出发地',
    trigger: 'blur'
  },
  destination: {
    required: true,
    message: '请输入目的地',
    trigger: 'blur'
  },
  startDate: [
    {
      required: true,
      message: '请选择开始日期',
      trigger: ['blur', 'change'],
      validator: (rule, value) => {
        if (!value || value === '') {
          return new Error('请选择开始日期')
        }
        if (formData.endDate && value > formData.endDate) {
          return new Error('开始日期不能晚于结束日期')
        }
        return true
      }
    }
  ],
  endDate: [
    {
      required: true,
      message: '请选择结束日期',
      trigger: ['blur', 'change'],
      validator: (rule, value) => {
        if (!value || value === '') {
          return new Error('请选择结束日期')
        }
        if (formData.startDate && value < formData.startDate) {
          return new Error('结束日期不能早于开始日期')
        }
        return true
      }
    }
  ]
}

const expenseTypeOptions = [
  { label: '交通费', value: '交通费' },
  { label: '住宿费', value: '住宿费' },
  { label: '补贴费', value: '补贴费' },
  { label: '其他费用', value: '其他费用' }
]

const onCreateExpense = () => ({
  expenseType: '',
  amount: 0,
  remark: '',
  attachments: []  // 存储文件对象 { name, size, file }
})

const totalAmount = computed(() => {
  return formData.expenses.reduce((sum, item) => sum + (item.amount || 0), 0)
})

// 自定义文件上传（本地暂存）
const handleCustomUpload = ({ file, onFinish, onError }, index) => {
  try {
    // 检查文件数量限制
    if (formData.expenses[index].attachments.length >= 3) {
      message.error('最多只能上传3个文件')
      onError()
      return
    }
    
    // 本地暂存文件对象
    const fileObj = {
      name: file.file.name,
      size: file.file.size,
      file: file.file  // 保存原始File对象
    }
    
    if (!formData.expenses[index].attachments) {
      formData.expenses[index].attachments = []
    }
    
    formData.expenses[index].attachments.push(fileObj)
    message.success(`文件 ${fileObj.name} 已添加，将在提交时上传`)
    onFinish()
  } catch (error) {
    console.error('文件添加失败:', error)
    message.error('文件添加失败')
    onError()
  }
}

// 文件上传前验证
const handleBeforeUpload = (data) => {
  const file = data.file.file
  const fileSize = file.size / 1024 / 1024 // MB
  
  if (fileSize > 10) {
    message.error('文件大小不能超过10MB')
    return false
  }
  
  const allowedTypes = ['image/jpeg', 'image/jpg', 'image/png', 'application/pdf']
  if (!allowedTypes.includes(file.type)) {
    message.error('只允许上传图片（jpg/jpeg/png）或PDF文件')
    return false
  }
  
  return true
}

// 移除附件（本地删除）
const removeAttachment = (expenseIndex, attachmentIndex) => {
  const [removed] = formData.expenses[expenseIndex].attachments.splice(attachmentIndex, 1)
  if (previewUrls.has(removed.file)) {
    URL.revokeObjectURL(previewUrls.get(removed.file))
    previewUrls.delete(removed.file)
  }
  message.success('文件已移除')
}

// 确认删除附件
const confirmDelete = (expenseIndex, attachmentIndex) => {
  const fileObj = formData.expenses[expenseIndex].attachments[attachmentIndex]
  dialog.warning({
    title: '删除确认',
    content: `确定要删除文件 "${fileObj.name}" 吗？`,
    positiveText: '确定删除',
    negativeText: '取消',
    onPositiveClick: () => {
      removeAttachment(expenseIndex, attachmentIndex)
    }
  })
}

// 格式化文件大小
const formatFileSize = (bytes) => {
  if (!bytes || bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return Math.round(bytes / Math.pow(k, i) * 100) / 100 + ' ' + sizes[i]
}

// 判断是否为图片文件
const isImage = (filename) => {
  // 添加安全检查，防止filename为undefined
  if (!filename) return false;
  const ext = filename.toLowerCase().split('.').pop()
  return ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp'].includes(ext)
}

const previewUrls = new Map()
const getFilePreviewUrl = file => {
  if (typeof file === 'string') return file
  if (!previewUrls.has(file)) previewUrls.set(file, URL.createObjectURL(file))
  return previewUrls.get(file)
}
onUnmounted(() => {
  previewUrls.forEach(url => URL.revokeObjectURL(url))
  previewUrls.clear()
})

// 判断浏览器是否支持PDF预览
const canPreviewPdf = computed(() => {
  // 简单检测，大多数现代浏览器都支持PDF预览
  return true;
})

// 预览文件
const previewFile = (fileObj) => {
  previewFileInfo.value = fileObj
  
  // 获取文件名和文件对象
  const fileName = fileObj.name || fileObj.fileName;
  const file = fileObj.file || fileObj.filePath;
  
  if (isImage(fileName)) {
    previewType.value = 'image'
    showPreview.value = true
  } else if (fileName && fileName.toLowerCase().endsWith('.pdf')) {
    // PDF文件也在模态框中预览
    previewType.value = 'pdf'
    showPreview.value = true
  }
}

// 关闭预览
const closePreview = () => {
  showPreview.value = false
  previewFileInfo.value = null
  previewType.value = ''
}

// 处理PDF操作（下载或打开）
const handlePdfAction = (action) => {
  if (!previewFileInfo.value) return;
  
  const fileObj = previewFileInfo.value;
  const file = fileObj.file || fileObj.filePath;
  const fileName = fileObj.name || fileObj.fileName || 'document.pdf';
  
  if (action === 'download') {
    // 下载文件
    if (typeof file === 'string') {
      // 如果是URL，使用fetch下载以避免直接跳转
      fetch(file)
        .then(response => response.blob())
        .then(blob => {
          const url = window.URL.createObjectURL(blob);
          const link = document.createElement('a');
          link.href = url;
          link.download = fileName;
          document.body.appendChild(link);
          link.click();
          document.body.removeChild(link);
          window.URL.revokeObjectURL(url);
        })
        .catch(err => {
          console.error('下载失败:', err);
          // 备用方案：直接跳转
          const link = document.createElement('a');
          link.href = file;
          link.download = fileName;
          link.target = '_blank';
          document.body.appendChild(link);
          link.click();
          document.body.removeChild(link);
        });
    } else {
      // 如果是File对象
      const url = window.URL.createObjectURL(file);
      const link = document.createElement('a');
      link.href = url;
      link.download = fileName;
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      window.URL.revokeObjectURL(url);
    }
  } else if (action === 'open') {
    // 在新窗口打开
    if (typeof file === 'string') {
      window.open(file, '_blank');
    } else {
      const url = window.URL.createObjectURL(file);
      window.open(url, '_blank');
      // 延迟释放URL
      setTimeout(() => {
        window.URL.revokeObjectURL(url);
      }, 1000);
    }
  }
}

// 文件下载函数（保留向后兼容）
const downloadFile = (fileObj) => {
  const file = fileObj.file || fileObj.filePath;
  const fileName = fileObj.name || fileObj.fileName;
  
  if (typeof file === 'string') {
    const link = document.createElement('a');
    link.href = file;
    link.download = fileName || 'file.pdf';
    link.target = '_blank';
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  } else {
    const url = URL.createObjectURL(file);
    const link = document.createElement('a');
    link.href = url;
    link.download = fileName || file.name || 'file.pdf';
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
  }
}

// 处理开始日期变化
const handleStartDateChange = (value) => {
  if (value && formData.endDate) {
    const startDate = new Date(value)
    const endDate = new Date(formData.endDate)
    if (startDate > endDate) {
      message.warning('开始日期不能晚于结束日期')
      formData.startDate = null
    }
  }
}

// 处理结束日期变化
const handleEndDateChange = (value) => {
  if (value && formData.startDate) {
    const startDate = new Date(formData.startDate)
    const endDate = new Date(value)
    if (endDate < startDate) {
      message.warning('结束日期不能早于开始日期，请重新选择')
      formData.endDate = null
    }
  }
}

// 格式化日期为 yyyy-MM-dd
const formatDate = (timestamp) => {
  if (!timestamp) return null
  const date = new Date(timestamp)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const buildPayload = async () => {
  const expenses = []
  for (const expense of formData.expenses) {
    const attachments = []
    for (const file of expense.attachments || []) {
      if (file.file instanceof File && !file.uploadedUrl) {
        file.uploadedUrl = (await uploadToOss(file.file)).data
      }
      const url = file.uploadedUrl || file.filePath
      if (!url) {
        message.error('附件上传失败，请重新选择文件')
        throw new Error('附件地址为空')
      }
      attachments.push({ fileName: file.name, url })
    }
    expenses.push({ expenseType: expense.expenseType, amount: expense.amount, remark: expense.remark, attachments })
  }
  return {
    ...formData, id: draftId.value, expenses,
    startDate: formatDate(formData.startDate), endDate: formatDate(formData.endDate),
    transportModes: formData.transportModes.join(',')
  }
}

const busy = ref(false)
const persist = async (submit) => {
  if (busy.value) return
  busy.value = true
  const notice = message.loading(submit ? '正在提交…' : '正在保存草稿…', { duration: 0 })
  try {
    if (formData.expenses.some(item => !item.expenseType || item.amount == null)) {
      message.warning('请填写每一项费用的类型和金额')
      return false
    }
    const payload = await buildPayload()
    if (submit) await submitApply(payload)
    else draftId.value = (await saveDraft(payload)).data
    message.success(submit ? '提交成功' : '草稿已保存')
    await router.push('/business-trip/my')
  } catch (error) {
    console.error('保存申请失败', error)
    return false
  } finally {
    notice.destroy()
    busy.value = false
  }
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return message.warning('请完善表单信息')
  }
  dialog.warning({
    title: '提交确认',
    content: '确定要提交审批吗？提交后不可修改。',
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: () => persist(true)
  })
}

const handleExit = () => {
  // 确认是否退出
  dialog.warning({
    title: '确认退出',
    content: '确定要退出编辑页面吗？未保存的数据将会丢失。',
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: () => {
      // 返回我的申请列表
      router.push('/business-trip/my')
    }
  })
}

onMounted(async () => {
  // 检查是否有ID参数，如果有则加载草稿数据
  const id = route.query.id
  if (id) {
    try {
      const res = await getDetail(id)
      const data = res.data
      if (data.status !== 0) throw new Error("仅草稿可以编辑")
      
      // 填充表单数据
      formData.reason = data.reason
      formData.startPlace = data.startPlace
      formData.destination = data.destination
      formData.startDate = data.startDate ? new Date(data.startDate + 'T00:00:00').getTime() : null
      formData.endDate = data.endDate ? new Date(data.endDate + 'T00:00:00').getTime() : null
      // 修复：将逗号分隔的字符串转换为数组
      formData.transportModes = data.transportModes ? data.transportModes.split(',') : []
      // 修复：正确处理费用明细数据，确保附件字段兼容后端返回的数据结构
      formData.expenses = (data.expenses || []).map(expense => ({
        ...expense,
        // 确保attachments字段存在，并且适配后端返回的数据结构
        attachments: (expense.attachments || []).map(attachment => ({
          // 从后端返回的数据适配为前端使用的字段
          name: attachment.fileName,
          size: attachment.fileSize,
          file: attachment.filePath, // 后端返回的是文件路径
          ...attachment // 保留其他可能的字段
        }))
      }))
      formData.remark = data.remark
      
      // 设置草稿ID
      draftId.value = data.id
    } catch (error) {
      router.replace('/business-trip/my')
      console.error('加载草稿失败：', error)
      message.error('加载草稿失败：' + (error.message || '请稍后重试'))
    }
  }
})
</script>

<style scoped>
.business-trip-apply {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
}

.expense-item {
  width: 100%;
  padding: 16px;
  background: #fafafa;
  border-radius: 8px;
  margin-bottom: 8px;
}

.upload-section {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px dashed #e0e0e6;
}

.upload-label {
  display: flex;
  align-items: center;
  font-size: 14px;
  font-weight: 500;
  color: #333;
  margin-bottom: 12px;
}

.upload-dragger {
  width: 100%;
  border-radius: 6px;
  border: 1px dashed #d9d9d9;
  background: #fff;
  transition: all 0.3s;
  cursor: pointer;
}

.upload-dragger:hover {
  border-color: #18a058;
  background: #f0f9ff;
}

.upload-content {
  padding: 24px 16px;
  display: flex;
  align-items: center;
  gap: 16px;
}

.upload-icon {
  color: #18a058;
  flex-shrink: 0;
}

.upload-text {
  text-align: left;
  flex: 1;
}

.upload-hint {
  margin: 0 0 4px 0;
  font-size: 14px;
  color: #333;
  font-weight: 500;
}

.upload-desc {
  margin: 0;
  font-size: 12px;
  color: #999;
  line-height: 1.5;
}

.file-list {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.file-item {
  display: flex;
  align-items: center;
  padding: 12px;
  background: #fff;
  border: 1px solid #e0e0e6;
  border-radius: 6px;
  transition: all 0.3s;
  gap: 12px;
}

.file-item:hover {
  border-color: #18a058;
  box-shadow: 0 2px 8px rgba(24, 160, 88, 0.1);
}

.file-preview {
  width: 60px;
  height: 60px;
  border-radius: 4px;
  overflow: hidden;
  flex-shrink: 0;
  background: #f5f5f5;
  display: flex;
  align-items: center;
  justify-content: center;
}

.file-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.file-preview.pdf-icon {
  color: #d03050;
}

.file-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.file-icon {
  color: #18a058;
  margin-right: 8px;
  flex-shrink: 0;
}

.file-name {
  font-size: 14px;
  color: #333;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-actions {
  display: flex;
  gap: 20px;
  margin-left: auto;
  flex-shrink: 0;
}

.file-preview-btn {
  color: #18a058;
}

.file-preview-btn:hover {
  background-color: rgba(24, 160, 88, 0.1);
}

.file-delete {
  flex-shrink: 0;
}
</style>
