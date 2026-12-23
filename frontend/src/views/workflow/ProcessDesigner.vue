<template>
  <n-modal preset="card" title="设计审批流程" style="width: min(620px, 94vw)" :mask-closable="false">
    <n-alert type="info">从系统模板创建新版本。发布后，新申请将使用下方规则，已发起的申请保留原流程。</n-alert>
    <n-form label-placement="left" :label-width="112" style="margin-top: 22px">
      <n-form-item label="业务模板">
        <n-radio-group v-model:value="category" @update:value="reset">
          <n-radio value="business_trip">出差申请</n-radio>
          <n-radio value="petty_cash">备用金申请</n-radio>
        </n-radio-group>
      </n-form-item>
      <n-form-item label="人事经理审批"><n-switch v-model:value="hr" /></n-form-item>
      <n-form-item label="总经理终审">
        <n-radio-group v-model:value="conditional">
          <n-radio :value="false">全部申请</n-radio>
          <n-radio :value="true">超过指定金额</n-radio>
        </n-radio-group>
      </n-form-item>
      <n-form-item v-if="conditional" label="金额（元）">
        <n-input-number v-model:value="limit" :min="0" :max="99999999.99" :precision="2" />
      </n-form-item>
    </n-form>
    <div class="preview">
      <strong>审批顺序</strong>
      <p>部门经理 → {{ hr ? '人事经理 → ' : '' }}财务经理 → 总经理</p>
      <small>{{ conditional ? '金额不超过 ' + (limit ?? '…') + ' 元时，财务通过即结束。' : '' }}任一节点驳回即结束。</small>
    </div>
    <template #footer>
      <n-space justify="end">
        <n-button :disabled="publishing" @click="$emit('update:show', false)">取消</n-button>
        <n-button type="primary" :loading="publishing" :disabled="conditional && limit == null" @click="confirm">
          发布新版本
        </n-button>
      </n-space>
    </template>
  </n-modal>
</template>

<script setup>
import { ref } from 'vue'
import { NAlert, NButton, NForm, NFormItem, NInputNumber, NModal, NRadio, NRadioGroup, NSpace, NSwitch, useDialog, useMessage } from 'naive-ui'
import { deployProcessByDesign } from '@/api/workflow'
import { design } from './design'

const emit = defineEmits(['update:show', 'published'])
const dialog = useDialog()
const message = useMessage()
const category = ref('business_trip')
const hr = ref(true)
const conditional = ref(false)
const limit = ref(3000)
const publishing = ref(false)
function reset(value) {
  hr.value = value === 'business_trip'
  conditional.value = !hr.value
  limit.value = 3000
}
function confirm() {
  const spec = design(category.value, hr.value, conditional.value ? limit.value : null)
  dialog.warning({
    title: '确认发布' + spec.processName + '？',
    content: spec.nodes.map(n => n.nodeName).join(' → ') + '。' + spec.description + '。发布后立即生效。',
    positiveText: '确认发布',
    negativeText: '返回修改',
    async onPositiveClick() {
      if (publishing.value) return false
      publishing.value = true
      try {
        await deployProcessByDesign(spec)
        message.success('新版本已发布')
        emit('published', spec.category)
        emit('update:show', false)
      } catch {
        return false
      } finally {
        publishing.value = false
      }
    }
  })
}
</script>

<style scoped>
.preview { padding: 16px; border-radius: 10px; background: var(--brand-soft); }
.preview p { margin: 8px 0; color: var(--brand-pressed); font-weight: 600; }
.preview small { color: var(--text-3); }
</style>
