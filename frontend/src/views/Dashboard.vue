<template>
  <div class="dashboard page-shell">
    <n-spin :show="loading">
      <!-- 欢迎区 -->
      <div class="welcome">
        <div class="welcome__text">
          <div class="welcome__eyebrow">
            <n-icon :component="SparklesOutline" :size="13" />
            工作台
          </div>
          <h1>{{ greeting }}，{{ userStore.userInfo?.realName || '同事' }}</h1>
          <p>今天有 <strong>{{ statistics.todo }}</strong> 项待办等待处理，保持高效，从现在开始。</p>
        </div>
        <div class="welcome__actions">
          <n-button type="primary" size="large" @click="router.push('/business-trip/apply')">
            <template #icon><n-icon :component="AddOutline" /></template>
            新建出差申请
          </n-button>
          <n-button size="large" @click="router.push('/petty-cash/apply')">
            <template #icon><n-icon :component="CashOutline" /></template>
            备用金申请
          </n-button>
        </div>
      </div>

      <!-- 统计卡片 -->
      <n-grid :cols="4" :x-gap="18" :y-gap="18" class="stat-grid" responsive="screen" :item-responsive="true">
        <n-gi v-for="card in statCards" :key="card.key" span="xs:2 s:2 m:2 l:1">
          <div class="stat-card" :style="{ '--accent': card.color, '--accent-soft': card.soft }">
            <div class="stat-card__top">
              <span class="stat-card__icon"><n-icon :component="card.icon" :size="21" /></span>
              <span class="stat-card__trend">{{ card.trend }}</span>
            </div>
            <div class="stat-card__value">
              {{ statistics[card.key] }}<small>{{ card.unit }}</small>
            </div>
            <div class="stat-card__label">{{ card.label }}</div>
          </div>
        </n-gi>
      </n-grid>

      <!-- 列表区 -->
      <n-grid :cols="2" :x-gap="18" :y-gap="18" class="list-grid" responsive="screen" :item-responsive="true">
        <n-gi span="xs:2 s:2 m:2 l:1">
          <n-card class="list-card" :segmented="{ content: true }">
            <template #header>
              <div class="card-title">
                <span class="card-title__icon card-title__icon--indigo"><n-icon :component="TimeOutline" :size="17" /></span>
                <span>我的待办</span>
                <span class="card-title__count">{{ todoList.length }}</span>
              </div>
            </template>
            <template #header-extra>
              <n-button text type="primary" size="small" @click="router.push('/business-trip/todo')">
                查看全部 <n-icon :component="ArrowForwardOutline" :size="14" style="vertical-align: -2px" />
              </n-button>
            </template>
            <n-empty v-if="todoList.length === 0" description="暂无待办事项" style="padding: 26px 0" />
            <div v-else class="activity-list">
              <div v-for="item in todoList" :key="item.id" class="activity-item">
                <span class="activity-item__icon" :class="item.id.startsWith('trip-') ? 'is-trip' : 'is-cash'">
                  <n-icon :component="item.id.startsWith('trip-') ? AirplaneOutline : CashOutline" :size="17" />
                </span>
                <div class="activity-item__body">
                  <div class="activity-item__title">{{ item.title }}</div>
                  <div class="activity-item__desc">{{ item.description }}</div>
                </div>
                <div class="activity-item__meta">
                  <n-tag :type="item.type" size="small" :bordered="false">{{ item.status }}</n-tag>
                  <span>{{ item.createTime }}</span>
                </div>
              </div>
            </div>
          </n-card>
        </n-gi>

        <n-gi span="xs:2 s:2 m:2 l:1">
          <n-card class="list-card" :segmented="{ content: true }">
            <template #header>
              <div class="card-title">
                <span class="card-title__icon card-title__icon--emerald"><n-icon :component="DocumentTextOutline" :size="17" /></span>
                <span>最近申请</span>
                <span class="card-title__count">{{ applyList.length }}</span>
              </div>
            </template>
            <template #header-extra>
              <n-button text type="primary" size="small" @click="router.push('/business-trip/my')">
                查看全部 <n-icon :component="ArrowForwardOutline" :size="14" style="vertical-align: -2px" />
              </n-button>
            </template>
            <n-empty v-if="applyList.length === 0" description="暂无申请记录" style="padding: 26px 0" />
            <div v-else class="activity-list">
              <div v-for="item in applyList" :key="item.id" class="activity-item">
                <span class="activity-item__icon" :class="item.id.startsWith('trip-') ? 'is-trip' : 'is-cash'">
                  <n-icon :component="item.id.startsWith('trip-') ? AirplaneOutline : CashOutline" :size="17" />
                </span>
                <div class="activity-item__body">
                  <div class="activity-item__title">{{ item.title }}</div>
                  <div class="activity-item__desc">{{ item.description }}</div>
                </div>
                <div class="activity-item__meta">
                  <n-tag :type="getStatusTag(item.status).type" size="small" :bordered="false">{{ getStatusTag(item.status).label }}</n-tag>
                  <span>{{ item.createTime }}</span>
                </div>
              </div>
            </div>
          </n-card>
        </n-gi>
      </n-grid>
    </n-spin>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useMessage } from 'naive-ui'
import {
  NGrid,
  NGi,
  NCard,
  NButton,
  NSpin,
  NTag,
  NEmpty,
  NIcon
} from 'naive-ui'
import {
  SparklesOutline,
  AddOutline,
  CashOutline,
  AirplaneOutline,
  TimeOutline,
  DocumentTextOutline,
  ArrowForwardOutline,
  CheckmarkCircleOutline,
  TrendingUpOutline
} from '@vicons/ionicons5'
import { getMyList as getMyBusinessTrip, getTodoList as getTodoBusinessTrip, getDoneList as getDoneBusinessTrip } from '@/api/businessTrip'
import { getMyList as getMyPettyCash, getTodoList as getTodoPettyCash, getDoneList as getDonePettyCash } from '@/api/pettyCash'

const router = useRouter()
const userStore = useUserStore()
const message = useMessage()

// 统计数据
const statistics = ref({
  todo: 0,
  done: 0,
  myApply: 0,
  monthTrip: 0
})

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 12) return '早上好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const statCards = [
  { key: 'todo', label: '待办事项', unit: '件', icon: TimeOutline, color: '#4f46e5', soft: '#eef2ff', trend: '需处理' },
  { key: 'done', label: '已办事项', unit: '件', icon: CheckmarkCircleOutline, color: '#10b981', soft: '#ecfdf5', trend: '已完成' },
  { key: 'myApply', label: '我的申请', unit: '件', icon: DocumentTextOutline, color: '#f59e0b', soft: '#fffbeb', trend: '全部' },
  { key: 'monthTrip', label: '本月出差', unit: '次', icon: TrendingUpOutline, color: '#0ea5e9', soft: '#f0f9ff', trend: '本月' }
]

// 获取状态标签
const getStatusTag = (status) => {
  const map = {
    0: { type: 'default', label: '草稿' },
    1: { type: 'info', label: '审批中' },
    2: { type: 'success', label: '已通过' },
    3: { type: 'error', label: '已驳回' }
  }
  return map[status] || { type: 'default', label: '未知' }
}

// 待办列表
const todoList = ref([])

// 申请列表
const applyList = ref([])

// 加载状态
const loading = ref(false)

// 获取状态标签类型
const getStatusType = (status) => {
  const statusMap = {
    '草稿': 'default',
    '待审批': 'warning',
    '审批中': 'info',
    '已通过': 'success',
    '已驳回': 'error',
    '已完成': 'success'
  }
  return statusMap[status] || 'default'
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

// 加载数据
const loadData = async () => {
  try {
    loading.value = true

    const [tripTodo, cashTodo, tripDone, cashDone, tripMy, cashMy] = await Promise.all([
      getTodoBusinessTrip({ current: 1, size: 10 }),
      getTodoPettyCash({ current: 1, size: 10 }),
      getDoneBusinessTrip({ current: 1, size: 10 }),
      getDonePettyCash({ current: 1, size: 10 }),
      getMyBusinessTrip({ current: 1, size: 10 }),
      getMyPettyCash({ current: 1, size: 10 })
    ])

    const todoTotal = (tripTodo.data?.total || 0) + (cashTodo.data?.total || 0)
    const doneTotal = (tripDone.data?.total || 0) + (cashDone.data?.total || 0)
    const myApplyTotal = (tripMy.data?.total || 0) + (cashMy.data?.total || 0)

    const currentMonth = new Date().getMonth()
    const currentYear = new Date().getFullYear()
    const monthTripCount = (tripMy.data?.records || []).filter(item => {
      const createDate = new Date(item.createTime)
      return createDate.getMonth() === currentMonth &&
             createDate.getFullYear() === currentYear &&
             item.status !== '草稿' && item.status !== '已驳回'
    }).length

    statistics.value = {
      todo: todoTotal,
      done: doneTotal,
      myApply: myApplyTotal,
      monthTrip: monthTripCount
    }

    const todoTrips = (tripTodo.data?.records || []).slice(0, 3).map(item => ({
      id: `trip-${item.id}`,
      title: `${item.applicantName || ''}的出差申请`,
      description: `${item.destination || ''} - ${item.startDate || ''} 至 ${item.endDate || ''}`,
      status: item.status || '待审批',
      type: getStatusType(item.status),
      createTime: formatDate(item.createTime)
    }))

    const todoCash = (cashTodo.data?.records || []).slice(0, 3).map(item => ({
      id: `cash-${item.id}`,
      title: `${item.applicantName || ''}的备用金申请`,
      description: `申请金额：${item.amount || 0}元`,
      status: item.status || '待审批',
      type: getStatusType(item.status),
      createTime: formatDate(item.createTime)
    }))

    todoList.value = [...todoTrips, ...todoCash]
      .sort((a, b) => new Date(b.createTime) - new Date(a.createTime))
      .slice(0, 5)

    const myTrips = (tripMy.data?.records || []).slice(0, 3).map(item => ({
      id: `trip-${item.id}`,
      title: '我的出差申请',
      description: `${item.destination || ''} - ${item.startDate || ''} 至 ${item.endDate || ''}`,
      status: item.status || '草稿',
      type: getStatusType(item.status),
      createTime: formatDate(item.createTime)
    }))

    const myCash = (cashMy.data?.records || []).slice(0, 3).map(item => ({
      id: `cash-${item.id}`,
      title: '我的备用金申请',
      description: `申请金额：${item.amount || 0}元`,
      status: item.status || '草稿',
      type: getStatusType(item.status),
      createTime: formatDate(item.createTime)
    }))

    applyList.value = [...myTrips, ...myCash]
      .sort((a, b) => new Date(b.createTime) - new Date(a.createTime))
      .slice(0, 5)

  } catch (error) {
    console.error('加载数据失败:', error)
    message.error('加载数据失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.dashboard {
  padding: 0;
}

/* 欢迎区 */
.welcome {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
  margin-bottom: 26px;
}
.welcome__eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.1em;
  color: var(--brand);
  background: var(--brand-soft);
  padding: 5px 11px;
  border-radius: 20px;
}
.welcome h1 {
  margin: 13px 0 7px;
  font-size: 26px;
  font-weight: 700;
  color: var(--text-1);
  letter-spacing: -0.02em;
}
.welcome p {
  font-size: 13px;
  color: var(--text-3);
}
.welcome p strong {
  color: var(--brand);
  font-weight: 700;
}
.welcome__actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

/* 统计卡 */
.stat-grid {
  margin-bottom: 18px;
}
.stat-card {
  position: relative;
  overflow: hidden;
  height: 148px;
  padding: 20px 22px;
  border-radius: 14px;
  border: 1px solid var(--border-light);
  background: #fff;
  box-shadow: var(--shadow-sm);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}
.stat-card::after {
  content: '';
  position: absolute;
  top: -36px;
  right: -32px;
  width: 110px;
  height: 110px;
  border-radius: 50%;
  background: var(--accent-soft);
  opacity: 0.7;
}
.stat-card:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow);
}
.stat-card__top {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stat-card__icon {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  background: var(--accent);
  box-shadow: 0 6px 14px color-mix(in srgb, var(--accent) 30%, transparent);
}
.stat-card__trend {
  font-size: 11px;
  color: var(--text-4);
  background: var(--bg-soft);
  padding: 4px 9px;
  border-radius: 12px;
}
.stat-card__value {
  position: relative;
  z-index: 1;
  margin-top: 16px;
  font-size: 31px;
  line-height: 1;
  font-weight: 700;
  color: var(--text-1);
  letter-spacing: -0.03em;
}
.stat-card__value small {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-3);
  margin-left: 4px;
}
.stat-card__label {
  position: relative;
  z-index: 1;
  margin-top: 7px;
  font-size: 12px;
  color: var(--text-3);
}

/* 列表卡 */
.list-card {
  min-height: 340px;
}
.card-title {
  display: flex;
  align-items: center;
  gap: 9px;
  white-space: nowrap;
}
.card-title__icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.card-title__icon--indigo {
  color: #4f46e5;
  background: #eef2ff;
}
.card-title__icon--emerald {
  color: #059669;
  background: #ecfdf5;
}
.card-title__count {
  font-size: 11px;
  font-weight: 600;
  color: var(--text-3);
  background: var(--bg-soft);
  padding: 2px 8px;
  border-radius: 10px;
}
.activity-list {
  display: grid;
}
.activity-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 0;
  border-bottom: 1px solid var(--border-light);
}
.activity-item:last-child {
  border-bottom: none;
}
.activity-item__icon {
  width: 36px;
  height: 36px;
  flex: 0 0 36px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.activity-item__icon.is-trip {
  color: #4f46e5;
  background: #eef2ff;
}
.activity-item__icon.is-cash {
  color: #059669;
  background: #ecfdf5;
}
.activity-item__body {
  flex: 1;
  min-width: 0;
}
.activity-item__title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.activity-item__desc {
  margin-top: 3px;
  font-size: 11px;
  color: var(--text-4);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.activity-item__meta {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 5px;
  flex-shrink: 0;
}
.activity-item__meta span {
  font-size: 10px;
  color: var(--text-4);
}
</style>
