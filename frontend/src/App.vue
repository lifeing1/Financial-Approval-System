<template>
  <n-config-provider :theme-overrides="themeOverrides" :locale="zhCN" :date-locale="dateZhCN">
    <n-message-provider>
      <n-dialog-provider>
        <n-notification-provider>
          <Content />
        </n-notification-provider>
      </n-dialog-provider>
    </n-message-provider>
  </n-config-provider>
</template>

<script setup>
import { NConfigProvider, NMessageProvider, NDialogProvider, NNotificationProvider, useMessage, zhCN, dateZhCN } from 'naive-ui'
import { defineComponent, h } from 'vue'
import { RouterView } from 'vue-router'

// 创建一个包装组件来提供全局 message
const Content = defineComponent({
  setup() {
    window.$message = useMessage()
    return () => h(RouterView)
  }
})

// 全局主题 —— 现代靛蓝设计系统
const themeOverrides = {
  common: {
    primaryColor: '#4F46E5',
    primaryColorHover: '#6366F1',
    primaryColorPressed: '#4338CA',
    primaryColorSuppl: '#818CF8',
    infoColor: '#3B82F6',
    infoColorHover: '#60A5FA',
    infoColorPressed: '#2563EB',
    successColor: '#10B981',
    successColorHover: '#34D399',
    successColorPressed: '#059669',
    warningColor: '#F59E0B',
    warningColorHover: '#FBBF24',
    warningColorPressed: '#D97706',
    errorColor: '#EF4444',
    errorColorHover: '#F87171',
    errorColorPressed: '#DC2626',
    borderRadius: '8px',
    borderRadiusSmall: '6px',
    fontSize: '14px',
    fontFamily: "Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Microsoft YaHei', sans-serif",
    textColorBase: '#334155',
    textColor1: '#0F172A',
    textColor2: '#334155',
    textColor3: '#64748B',
    textColor4: '#94A3B8',
    borderColor: '#E2E8F0',
    dividerColor: '#EEF2F6',
    bodyColor: '#F4F6FB',
    cardColor: '#FFFFFF',
    modalColor: '#FFFFFF',
    popoverColor: '#FFFFFF',
    tableColor: '#FFFFFF',
    tableHeaderColor: '#F8FAFC',
    inputColor: '#FFFFFF',
    actionColor: '#F8FAFC',
    hoverColor: '#F1F5F9'
  },
  Button: {
    textColorPrimary: '#FFFFFF',
    textColorInfo: '#FFFFFF',
    textColorSuccess: '#FFFFFF',
    textColorWarning: '#FFFFFF',
    textColorError: '#FFFFFF',
    fontWeight: '500',
    heightSmall: '30px',
    heightMedium: '36px',
    heightLarge: '42px'
  },
  Card: {
    borderRadius: '12px',
    padding: '20px'
  },
  Input: {
    borderRadius: '8px',
    heightMedium: '38px'
  },
  DataTable: {
    thColor: '#F8FAFC',
    thTextColor: '#64748B',
    tdColorHover: '#F8FAFF',
    borderColor: '#EEF2F6'
  },
  Tag: {
    borderRadius: '6px'
  },
  Menu: {
    itemHeight: '42px'
  },
  Message: {
    borderRadius: '10px',
    boxShadow: '0 12px 32px rgba(15, 23, 42, 0.12)'
  }
}
</script>
