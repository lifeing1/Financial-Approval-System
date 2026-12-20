<template>
  <div class="efficiency">
    <page-header eyebrow="数据统计" title="审批效率" subtitle="审批时效分析功能正在建设中" />

    <n-card class="coming-card">
      <div class="coming">
        <div class="coming__icon">
          <n-icon :component="RocketOutline" :size="40" />
        </div>
        <h2>审批效率统计，即将上线</h2>
        <p>正在接入审批时长、平均处理时间与节点效率等分析指标，<br />上线后可在此查看完整的效率报告。</p>
        <div class="coming__tags">
          <span>审批时长</span>
          <span>节点效率</span>
          <span>趋势分析</span>
        </div>
      </div>
    </n-card>
  </div>
</template>

<script setup>
import { NCard, NIcon } from 'naive-ui'
import { RocketOutline } from '@vicons/ionicons5'
</script>

<style scoped>
.coming-card {
  min-height: 420px;
}
.coming {
  min-height: 360px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
}
.coming__icon {
  width: 88px;
  height: 88px;
  border-radius: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  background: linear-gradient(135deg, #818cf8 0%, #4f46e5 100%);
  box-shadow: 0 16px 36px rgba(79, 70, 229, 0.26);
  margin-bottom: 24px;
}
.coming h2 {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-1);
  margin-bottom: 10px;
}
.coming p {
  font-size: 13px;
  line-height: 1.9;
  color: var(--text-3);
}
.coming__tags {
  display: flex;
  gap: 10px;
  margin-top: 24px;
  flex-wrap: wrap;
  justify-content: center;
}
.coming__tags span {
  padding: 6px 14px;
  border-radius: 20px;
  background: var(--brand-soft);
  color: var(--brand);
  font-size: 12px;
  font-weight: 500;
}
</style>
