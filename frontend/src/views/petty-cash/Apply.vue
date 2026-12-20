<template>
  <div class="petty-cash-apply">
    <page-header eyebrow="备用金管理" title="发起备用金申请" subtitle="填写申请事由与金额，提交后进入审批流程" />
    <n-card title="申请信息">
      <n-form
        ref="formRef"
        :model="formData"
        :rules="rules"
        label-placement="left"
        label-width="120px"
      >
        <n-grid :cols="2" :x-gap="24">
          <n-gi :span="2">
            <n-form-item label="申请事由" path="reason">
              <n-input
                v-model:value="formData.reason"
                placeholder="请输入申请事由"
                maxlength="200"
                show-count
              />
            </n-form-item>
          </n-gi>
          
          <n-gi>
            <n-form-item label="申请金额" path="amount">
              <n-input-number
                v-model:value="formData.amount"
                placeholder="请输入申请金额"
                :precision="2"
                :min="0"
                style="width: 100%"
              >
                <template #suffix>元</template>
              </n-input-number>
            </n-form-item>
          </n-gi>
          
<!--          <n-gi>-->
<!--            <n-form-item label="使用期限" path="usePeriod">-->
<!--              <n-input v-model:value="formData.usePeriod" placeholder="例如：3个月" />-->
<!--            </n-form-item>-->
<!--          </n-gi>-->
          
<!--          <n-gi :span="2">-->
<!--            <n-form-item label="还款计划" path="repaymentPlan">-->
<!--              <n-input-->
<!--                v-model:value="formData.repaymentPlan"-->
<!--                type="textarea"-->
<!--                placeholder="请输入还款计划"-->
<!--                :rows="3"-->
<!--                maxlength="500"-->
<!--                show-count-->
<!--              />-->
<!--            </n-form-item>-->
<!--          </n-gi>-->
          
          <n-gi :span="2">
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
          </n-gi>
        </n-grid>
        
        <n-form-item>
          <n-space>
            <n-button type="primary" @click="handleSubmit">
              提交审批
            </n-button>
            <n-button @click="handleSaveDraft">
              保存草稿
            </n-button>
            <n-button @click="handleExit">
              退出
            </n-button>
          </n-space>
        </n-form-item>
      </n-form>
    </n-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { 
  NCard,
  NForm,
  NFormItem,
  NGrid,
  NGi,
  NInput,
  NInputNumber,
  NSpace,
  NButton,
  useMessage, 
  useDialog 
} from 'naive-ui'
import { saveDraft, submitApply, getDetail } from '@/api/pettyCash'

const router = useRouter()
const route = useRoute()
const message = useMessage()
const dialog = useDialog()

const formRef = ref(null)
const draftId = ref(null)

const formData = reactive({
  reason: '',
  amount: null,
  usePeriod: '',
  repaymentPlan: '',
  remark: ''
})

const rules = {
  reason: {
    required: true,
    message: '请输入申请事由',
    trigger: 'blur'
  },
  amount: {
    required: true,
    type: 'number',
    message: '请输入申请金额',
    trigger: 'blur'
  }
}

onMounted(async () => {
  // 检查是否有ID参数，如果有则加载草稿数据
  const id = route.query.id
  if (id) {
    try {
      const res = await getDetail(id)
      const data = res.data
      
      // 填充表单数据
      formData.reason = data.reason
      formData.amount = data.amount
      formData.usePeriod = data.usePeriod
      formData.repaymentPlan = data.repaymentPlan
      formData.remark = data.remark
      
      // 设置草稿ID
      draftId.value = data.id
    } catch (error) {
      console.error('加载草稿失败：', error)
      message.error('加载草稿失败：' + (error.message || '请稍后重试'))
    }
  }
})

const handleSaveDraft = async () => {
  try {
    // 显示加载提示
    const loadingMsg = message.loading('正在保存草稿...', { duration: 0 });
    
    try {
      const data = {
        id: draftId.value,
        ...formData
      }
      
      const res = await saveDraft(data)
      draftId.value = res.data
      loadingMsg.destroy(); // 销毁加载提示
      message.success('保存成功')
      // 保存成功后返回我的申请列表
      router.push('/petty-cash/my')
    } catch (error) {
      loadingMsg.destroy(); // 销毁加载提示
      throw error;
    }
  } catch (error) {
    console.error('保存失败：', error)
    message.error('保存失败，请稍后重试')
  }
}

const handleSubmit = async () => {
  try {
    await formRef.value?.validate()
    
    dialog.warning({
      title: '提交确认',
      content: '确定要提交审批吗？提交后不可修改',
      positiveText: '确定',
      negativeText: '取消',
      onPositiveClick: async () => {
        try {
          // 先保存
          await handleSaveDraft()
          
          // 再提交
          if (draftId.value) {
            await submitApply(draftId.value)
            message.success('提交成功')
            router.push('/petty-cash/my')
          } else {
            message.error('保存失败，请重试')
          }
        } catch (error) {
          console.error('提交失败：', error)
          message.error('提交失败，请稍后重试')
        }
      }
    })
  } catch (error) {
    message.error('请完善表单信息')
  }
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
      router.push('/petty-cash/my')
    }
  })
}
</script>

<style scoped>
.petty-cash-apply {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
}
</style>
