<template>
  <div class="login-page">
    <!-- 左侧品牌展示 -->
    <div class="login-visual">
      <div class="visual-glow visual-glow--one"></div>
      <div class="visual-glow visual-glow--two"></div>
      <div class="visual-grid"></div>

      <div class="visual-brand">
        <div class="visual-brand__mark">
          <n-icon :component="SparklesOutline" :size="24" />
        </div>
        <div>
          <div class="visual-brand__name">AO 审批系统</div>
          <div class="visual-brand__sub">APPROVAL SYSTEM</div>
        </div>
      </div>

      <div class="visual-content">
        <div class="visual-badge">
          <n-icon :component="SparklesOutline" :size="14" />
          智能协同 · 高效审批
        </div>
        <h1>让每一次审批<br />都清晰高效</h1>
        <p>统一处理出差、备用金与流程审批，<br />随时随地掌握工作进展。</p>

        <div class="visual-features">
          <div class="visual-feature">
            <span class="visual-feature__icon"><n-icon :component="CheckmarkCircleOutline" :size="17" /></span>
            <span>待办事项一目了然，审批不再遗漏</span>
          </div>
          <div class="visual-feature">
            <span class="visual-feature__icon"><n-icon :component="SpeedometerOutline" :size="17" /></span>
            <span>流程全程可追踪，进度实时可见</span>
          </div>
          <div class="visual-feature">
            <span class="visual-feature__icon"><n-icon :component="LayersOutline" :size="17" /></span>
            <span>数据统计可视化，辅助管理决策</span>
          </div>
        </div>
      </div>

      <div class="visual-footer">© 2026 AO 审批系统 · 企业内部工作台</div>
    </div>

    <!-- 右侧登录表单 -->
    <div class="login-panel">
      <div class="login-panel__inner">
        <div class="login-heading">
          <div class="login-heading__mark">
            <n-icon :component="SparklesOutline" :size="20" />
          </div>
          <h2>欢迎回来</h2>
          <p>登录您的账号，继续处理审批工作</p>
        </div>

        <n-form ref="formRef" :model="formData" :rules="rules" size="large" class="login-form">
          <n-form-item path="username" label="用户名">
            <n-input
              v-model:value="formData.username"
              placeholder="请输入用户名"
              @keyup.enter="handleLogin"
            >
              <template #prefix>
                <n-icon :component="PersonOutline" />
              </template>
            </n-input>
          </n-form-item>

          <n-form-item path="password" label="密码">
            <n-input
              v-model:value="formData.password"
              type="password"
              show-password-on="click"
              placeholder="请输入密码"
              @keyup.enter="handleLogin"
            >
              <template #prefix>
                <n-icon :component="LockClosedOutline" />
              </template>
            </n-input>
          </n-form-item>

          <div class="login-options">
            <n-checkbox v-model:checked="formData.rememberMe">记住我（七天内免登录）</n-checkbox>
          </div>

          <n-button
            class="login-submit"
            type="primary"
            block
            :loading="loading"
            @click="handleLogin"
          >
            登录系统
          </n-button>
        </n-form>

        <div v-if="demoAccounts.length" class="demo-section">
          <div class="demo-section__title"><span></span>演示账号 · 点击快速填入<span></span></div>
          <div class="demo-grid">
            <button
              v-for="account in demoAccounts"
              :key="account.username"
              class="demo-item"
              :class="{ 'demo-item--active': formData.username === account.username }"
              type="button"
              @click="fillDemo(account)"
            >
              <span class="demo-item__avatar" :style="{ background: account.color }">
                <n-icon :component="PersonOutline" :size="15" />
              </span>
              <span class="demo-item__text">
                <strong>{{ account.label }}</strong>
                <small>{{ account.username }} / {{ account.password }}</small>
              </span>
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import {
  NForm,
  NFormItem,
  NInput,
  NButton,
  NCheckbox,
  NIcon,
  useMessage
} from 'naive-ui'
import {
  PersonOutline,
  LockClosedOutline,
  SparklesOutline,
  CheckmarkCircleOutline,
  SpeedometerOutline,
  LayersOutline
} from '@vicons/ionicons5'
import { login, getUserInfo, getUserMenus } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const message = useMessage()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)

const formData = reactive({
  username: '',
  password: '',
  rememberMe: false
})

const rules = {
  username: {
    required: true,
    message: '请输入用户名',
    trigger: 'blur'
  },
  password: {
    required: true,
    message: '请输入密码',
    trigger: 'blur'
  }
}

const demoAccounts = import.meta.env.DEV ? [
  { label: '超级管理员', username: 'admin', password: '123456', color: '#4f46e5' },
  { label: '部门负责人', username: 'tech_mgr', password: '123456', color: '#0ea5e9' },
  { label: '普通员工', username: 'wangwu', password: '123456', color: '#10b981' }
] : []

const fillDemo = (account) => {
  formData.username = account.username
  formData.password = account.password
}

const handleLogin = async () => {
  if (loading.value) return

  try {
    if (formRef.value) {
      await formRef.value.validate((errors) => {
        if (errors) return
      })
    }

    loading.value = true

    const loginRes = await login(formData)
    if (!loginRes || !loginRes.data || !loginRes.data.token) {
      message.error('登录失败，请重试')
      return
    }

    userStore.setToken(loginRes.data.token, formData.rememberMe)

    const userInfoRes = await getUserInfo()
    userStore.setUserInfo(userInfoRes.data)

    const menusRes = await getUserMenus()
    userStore.setMenus(menusRes.data)

    message.success('登录成功')
    router.push('/')
  } catch (error) {
    console.error('登录失败：', error)
    if (error.response) {
      message.error(error.response.data?.message || '登录失败')
    } else if (error.message) {
      message.error(error.message)
    } else {
      message.error('登录失败，请检查用户名密码')
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  min-height: 100vh;
  background: #fff;
}

/* ---------- 左侧品牌区 ---------- */
.login-visual {
  position: relative;
  flex: 1.05;
  min-width: 0;
  overflow: hidden;
  padding: 38px 52px;
  display: flex;
  flex-direction: column;
  color: #fff;
  background: linear-gradient(145deg, #1e1b4b 0%, #3730a3 48%, #4f46e5 100%);
}

.visual-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(2px);
  pointer-events: none;
}
.visual-glow--one {
  width: 460px;
  height: 460px;
  top: -160px;
  right: -140px;
  background: radial-gradient(circle, rgba(129, 140, 248, 0.55) 0%, rgba(129, 140, 248, 0) 70%);
}
.visual-glow--two {
  width: 520px;
  height: 520px;
  bottom: -240px;
  left: -180px;
  background: radial-gradient(circle, rgba(56, 189, 248, 0.28) 0%, rgba(56, 189, 248, 0) 70%);
}
.visual-grid {
  position: absolute;
  inset: 0;
  opacity: 0.16;
  background-image: linear-gradient(rgba(255, 255, 255, 0.18) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.18) 1px, transparent 1px);
  background-size: 56px 56px;
  mask-image: linear-gradient(180deg, rgba(0, 0, 0, 0.8), transparent 85%);
  -webkit-mask-image: linear-gradient(180deg, rgba(0, 0, 0, 0.8), transparent 85%);
}

.visual-brand {
  position: relative;
  display: flex;
  align-items: center;
  gap: 13px;
}
.visual-brand__mark {
  width: 44px;
  height: 44px;
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.15);
  border: 1px solid rgba(255, 255, 255, 0.25);
  display: flex;
  align-items: center;
  justify-content: center;
  backdrop-filter: blur(8px);
}
.visual-brand__name {
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 0.02em;
}
.visual-brand__sub {
  margin-top: 2px;
  font-size: 9px;
  letter-spacing: 0.2em;
  color: rgba(255, 255, 255, 0.5);
  font-weight: 600;
}

.visual-content {
  position: relative;
  margin: auto 0;
  max-width: 440px;
}
.visual-badge {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 7px 14px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.18);
  font-size: 12px;
  color: #e0e7ff;
  letter-spacing: 0.03em;
}
.visual-content h1 {
  margin: 24px 0 16px;
  font-size: clamp(32px, 3.4vw, 46px);
  line-height: 1.3;
  font-weight: 700;
  letter-spacing: -0.03em;
}
.visual-content > p {
  font-size: 14px;
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.68);
}
.visual-features {
  margin-top: 38px;
  display: grid;
  gap: 16px;
}
.visual-feature {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.86);
}
.visual-feature__icon {
  width: 30px;
  height: 30px;
  flex: 0 0 30px;
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.13);
  color: #c7d2fe;
}
.visual-footer {
  position: relative;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.4);
}

/* ---------- 右侧表单区 ---------- */
.login-panel {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 32px;
  background: #fff;
}
.login-panel__inner {
  width: 100%;
  max-width: 396px;
}
.login-heading {
  margin-bottom: 30px;
}
.login-heading__mark {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  background: linear-gradient(135deg, #6366f1, #4338ca);
  box-shadow: 0 8px 20px rgba(79, 70, 229, 0.28);
  margin-bottom: 20px;
}
.login-heading h2 {
  font-size: 27px;
  font-weight: 700;
  color: var(--text-1);
  letter-spacing: -0.02em;
}
.login-heading p {
  margin-top: 7px;
  font-size: 13px;
  color: var(--text-3);
}

.login-form :deep(.n-form-item-label__text) {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-2);
}
.login-form :deep(.n-form-item) {
  margin-bottom: 20px;
}
.login-form :deep(.n-input) {
  height: 44px;
  background: #f8fafc;
}
.login-form :deep(.n-input:hover),
.login-form :deep(.n-input--focus) {
  background: #fff;
}
.login-options {
  display: flex;
  justify-content: space-between;
  margin: 2px 0 22px;
  font-size: 13px;
  color: var(--text-3);
}
.login-submit {
  height: 46px;
  font-size: 15px;
  font-weight: 600 !important;
  letter-spacing: 0.03em;
  background: linear-gradient(135deg, #6366f1 0%, #4338ca 100%) !important;
  box-shadow: 0 8px 22px rgba(79, 70, 229, 0.28) !important;
}

.demo-section {
  margin-top: 34px;
}
.demo-section__title {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 11px;
  color: var(--text-4);
  letter-spacing: 0.05em;
  margin-bottom: 14px;
}
.demo-section__title span {
  flex: 1;
  height: 1px;
  background: var(--border-light);
}
.demo-grid {
  display: grid;
  gap: 9px;
}
.demo-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 10px 12px;
  border: 1px solid var(--border-light);
  border-radius: 10px;
  background: #fbfcfe;
  cursor: pointer;
  text-align: left;
  transition: all 0.18s ease;
}
.demo-item:hover,
.demo-item--active {
  border-color: #c7d2fe;
  background: var(--brand-soft);
  transform: translateY(-1px);
}
.demo-item__avatar {
  width: 28px;
  height: 28px;
  flex: 0 0 28px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}
.demo-item__text {
  display: flex;
  flex-direction: column;
  gap: 1px;
}
.demo-item__text strong {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-1);
}
.demo-item__text small {
  font-size: 11px;
  color: var(--text-4);
}

@media (max-width: 700px) {
  .login-visual {
    display: none;
  }
  .login-panel {
    min-height: 100vh;
  }
}
</style>
