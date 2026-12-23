<template>
  <n-layout has-sider style="height: 100vh">
    <!-- 侧边栏 -->
    <n-layout-sider
      class="sidebar"
      bordered
      show-trigger
      collapse-mode="width"
      :collapsed-width="72"
      :width="248"
      :collapsed="collapsed"
      :native-scrollbar="false"
      @collapse="collapsed = true"
      @expand="collapsed = false"
    >
      <div class="brand" :class="{ 'brand--collapsed': collapsed }">
        <div class="brand__mark">
          <n-icon :component="SparklesOutline" :size="22" />
        </div>
        <div v-if="!collapsed" class="brand__text">
          <div class="brand__name">AO 审批系统</div>
          <div class="brand__sub">APPROVAL SYSTEM</div>
        </div>
      </div>

      <div v-if="!collapsed" class="menu-caption">工作空间</div>
      <n-menu
        class="side-menu"
        :collapsed="collapsed"
        :collapsed-width="72"
        :collapsed-icon-size="22"
        :options="menuOptions"
        :value="activeKey"
        :theme="darkTheme"
        :theme-overrides="menuThemeOverrides"
        @update:value="handleMenuSelect"
      />

      <div v-if="!collapsed" class="sidebar-footer">
        <span class="sidebar-footer__dot"></span>
        系统运行正常 · v1.0
      </div>
    </n-layout-sider>

    <!-- 主内容区 -->
    <n-layout class="main-pane">
      <!-- 顶部栏 -->
      <n-layout-header class="topbar" bordered>
        <div class="topbar__left">
          <n-breadcrumb separator="/">
            <n-breadcrumb-item>
              <n-icon :component="HomeOutline" :size="15" style="vertical-align: -2px; margin-right: 5px" />
              首页
            </n-breadcrumb-item>
            <n-breadcrumb-item>{{ currentRoute }}</n-breadcrumb-item>
          </n-breadcrumb>
        </div>

        <div class="topbar__right">
          <div class="today-chip">{{ today }}</div>
          <n-divider vertical />
          <n-dropdown trigger="click" :options="pendingOptions" @select="key => router.push(key)" @update:show="open => open && refreshPending()">
              <button class="icon-btn" aria-label="查看待办审批">
                <n-icon :component="NotificationsOutline" :size="20" />
                <span v-if="pending && pending.trip + pending.cash > 0" class="icon-btn__dot"></span>
              </button>
          </n-dropdown>
          <n-dropdown trigger="click" :options="userOptions" @select="handleUserAction">
            <div class="user-chip">
              <div class="user-chip__avatar">
                <n-icon :component="PersonCircleOutline" :size="26" />
              </div>
              <div class="user-chip__info">
                <div class="user-chip__name">{{ userStore.userInfo?.realName || '用户' }}</div>
                <div class="user-chip__role">{{ userStore.userInfo?.roles?.join(' · ') || '审批系统' }}</div>
              </div>
              <n-icon :component="ChevronForwardOutline" :size="14" class="user-chip__arrow" />
            </div>
          </n-dropdown>
        </div>
      </n-layout-header>

      <!-- 内容区 -->
      <n-layout-content
        class="content"
        content-style="padding: 26px 30px 34px; min-height: calc(100vh - 68px);"
        :native-scrollbar="false"
      >
        <router-view />
      </n-layout-content>
    </n-layout>
  </n-layout>
</template>

<script setup>
import { ref, computed, h, onMounted, onUnmounted } from 'vue'
import { getPendingCounts } from '@/api/workflow'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import {
  NLayout,
  NLayoutSider,
  NLayoutHeader,
  NLayoutContent,
  NMenu,
  NBreadcrumb,
  NBreadcrumbItem,
  NDivider,
  NDropdown,
  NIcon,
  darkTheme,
  useDialog,
  useMessage
} from 'naive-ui'
import {
  PersonCircleOutline,
  LogOutOutline,
  HomeOutline,
  AirplaneOutline,
  CashOutline,
  GitNetworkOutline,
  BarChartOutline,
  PersonOutline,
  NotificationsOutline,
  ChevronForwardOutline,
  SparklesOutline
} from '@vicons/ionicons5'
import { logout, getUserMenus } from '@/api/auth'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const dialog = useDialog()
const message = useMessage()

const collapsed = ref(window.innerWidth < 900)
const activeKey = computed(() => route.path)

const currentRoute = computed(() => route.meta.title || '工作台')
const today = computed(() =>
  new Date().toLocaleDateString('zh-CN', { month: 'long', day: 'numeric', weekday: 'long' })
)

// 暗色侧边菜单配色
const menuThemeOverrides = {
  common: {
    primaryColor: '#818CF8',
    primaryColorHover: '#A5B4FC',
    primaryColorPressed: '#6366F1',
    primaryColorSuppl: '#818CF8',
    borderRadius: '10px'
  },
  itemColor: '#111827',
  itemColorHover: '#1E293B',
  itemColorActive: '#312E81',
  itemTextColor: '#CBD5E1',
  itemTextColorHover: '#FFFFFF',
  itemTextColorActive: '#FFFFFF',
  itemIconColor: '#94A3B8',
  itemIconColorHover: '#E2E8F0',
  itemIconColorActive: '#A5B4FC',
  itemBorderRadius: '10px',
  itemHeight: '44px',
  itemTextColorChildActive: '#a5b4fc',
  arrowColor: '#94a3b8'
}

// 图标映射
const iconMap = {
  'home': HomeOutline,
  'airplane': AirplaneOutline,
  'cash': CashOutline,
  'git-network': GitNetworkOutline,
  'bar-chart': BarChartOutline,
  'person': PersonOutline
}

// 菜单选项
const menuOptions = ref([])

// 从后端菜单数据构建前端菜单选项
const buildMenuOptions = (menus) => {
  if (!menus || menus.length === 0) return []

  return menus.map(menu => {
    let menuKey = menu.path || menu.menuCode || `menu_${menu.id}`
    if (!menuKey || menuKey === 'null') {
      menuKey = `menu_${menu.id}`
    }

    const option = {
      label: menu.menuName,
      key: menuKey,
      icon: menu.icon ? () => h(iconMap[menu.icon] || HomeOutline) : undefined
    }

    if (menu.children && menu.children.length > 0) {
      option.children = buildMenuOptions(menu.children)
    }

    return option
  })
}

// 加载用户菜单
const loadMenus = async () => {
  try {
    if (userStore.menus && userStore.menus.length > 0) {
      menuOptions.value = buildMenuOptions(userStore.menus)
      return
    }

    const res = await getUserMenus()
    if (res.data) {
      userStore.setMenus(res.data)
      menuOptions.value = buildMenuOptions(res.data)
    }
  } catch (error) {
    console.error('加载菜单失败：', error)
    message.error('加载菜单失败')
  }
}

const pending = ref(null)
const pendingOptions = computed(() => [
  { key: '/business-trip/todo', label: '出差待办　' + (pending.value?.trip ?? '—') },
  { key: '/petty-cash/todo', label: '备用金待办　' + (pending.value?.cash ?? '—') }
])
let pendingRequest = 0
const refreshPending = async () => {
  if (document.hidden) return
  const id = ++pendingRequest
  try {
    const { data } = await getPendingCounts()
    if (id === pendingRequest) pending.value = data
  } catch {
    if (id === pendingRequest) pending.value = null
  }
}

onMounted(() => {
  loadMenus()
  refreshPending()
  window.addEventListener('approval-updated', refreshPending)
  document.addEventListener('visibilitychange', refreshPending)
})
onUnmounted(() => {
  window.removeEventListener('approval-updated', refreshPending)
  document.removeEventListener('visibilitychange', refreshPending)
})

// 用户下拉菜单
const userOptions = [
  {
    label: '个人中心',
    key: 'profile',
    icon: () => h(PersonOutline)
  },
  {
    label: '退出登录',
    key: 'logout',
    icon: () => h(LogOutOutline)
  }
]

const handleMenuSelect = (key) => {

  if (!key || key === 'null') {
    console.error('Invalid menu key:', key)
    return
  }

  if (key === 'logout') {
    dialog.warning({
      title: '退出登录',
      content: '确定要退出登录吗？',
      positiveText: '确定',
      negativeText: '取消',
      onPositiveClick: async () => {
        try {
          await logout()
          userStore.logout()
          message.success('已退出登录')
          router.push('/login')
        } catch (error) {
          console.error('退出登录失败：', error)
        }
      }
    })
    return
  }

  if (key === 'profile') {
    router.push('/profile')
    return
  }

  try {
    const resolvedRoute = router.resolve(key)
    if (resolvedRoute.matched.length > 0) {
      router.push(key).catch(err => {
        console.error('Navigation error:', err)
        message.error('页面跳转失败')
      })
    } else {
      console.error('No matching route found for key:', key)
      message.error('找不到对应的页面')
    }
  } catch (err) {
    console.error('Route resolution error:', err)
    message.error('页面跳转失败')
  }
}

const handleUserAction = async (key) => {
  handleMenuSelect(key)
}
</script>

<style scoped>
.sidebar {
  background: linear-gradient(180deg, #111827 0%, #0f172a 55%, #141b34 100%) !important;
  border-right: 1px solid rgba(255, 255, 255, 0.06) !important;
}

.brand {
  height: 82px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 20px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.07);
  overflow: hidden;
  white-space: nowrap;
}

.brand__mark {
  flex: 0 0 40px;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  background: linear-gradient(135deg, #6366f1 0%, #4338ca 100%);
  box-shadow: 0 6px 18px rgba(99, 102, 241, 0.4);
}

.brand--collapsed {
  padding: 0 16px;
}

.brand__name {
  font-size: 16px;
  font-weight: 700;
  color: #f8fafc;
  letter-spacing: 0.02em;
}

.brand__sub {
  margin-top: 2px;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: #94a3b8;
  font-weight: 600;
}

.menu-caption {
  padding: 20px 24px 6px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.14em;
  color: #94a3b8;
  text-transform: uppercase;
}

.side-menu {
  padding: 4px 12px;
  background: transparent !important;
}

.sidebar-footer {
  position: absolute;
  bottom: 18px;
  left: 24px;
  right: 24px;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11px;
  color: #94a3b8;
  white-space: nowrap;
}

.sidebar-footer__dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.15);
}

.main-pane {
  background: var(--bg-page);
}

.topbar {
  height: 68px;
  padding: 0 30px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(255, 255, 255, 0.92) !important;
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--border-light) !important;
}

.topbar__left {
  display: flex;
  align-items: center;
}

.topbar__right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.today-chip {
  font-size: 12px;
  color: var(--text-3);
  padding: 6px 12px;
  background: var(--bg-soft);
  border: 1px solid var(--border-light);
  border-radius: 20px;
}

.icon-btn {
  position: relative;
  width: 36px;
  height: 36px;
  border: none;
  border-radius: 10px;
  background: transparent;
  color: var(--text-3);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s ease;
}

.icon-btn:hover {
  background: var(--brand-soft);
  color: var(--brand);
}

.icon-btn__dot {
  position: absolute;
  top: 7px;
  right: 8px;
  width: 7px;
  height: 7px;
  background: #ef4444;
  border-radius: 50%;
  border: 1.5px solid #fff;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 5px 10px 5px 6px;
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.2s ease;
}

.user-chip:hover {
  background: var(--bg-soft);
}

.user-chip__avatar {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--brand);
  background: var(--brand-soft);
}

.user-chip__name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-1);
  line-height: 1.3;
}

.user-chip__role {
  font-size: 11px;
  color: var(--text-4);
  line-height: 1.3;
}

.user-chip__arrow {
  color: var(--text-4);
  transform: rotate(90deg);
}

.content {
  background: var(--bg-page);
}

@media (max-width: 768px) {
  .today-chip,
  .user-chip__info,
  .topbar__left :deep(.n-breadcrumb-item:first-child) {
    display: none;
  }
  .topbar {
    padding: 0 18px;
  }
}
</style>
