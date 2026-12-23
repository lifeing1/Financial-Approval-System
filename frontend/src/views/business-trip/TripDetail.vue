<template>
  <article class="trip">
    <div class="meta">
      <span>申请编号　{{ trip.applyNo }}</span>
      <span>申请时间　{{ createdAt }}</span>
    </div>

    <section class="itinerary" aria-label="出差行程">
      <div>
        <small>出发地</small>
        <strong>{{ trip.startPlace || '—' }}</strong>
        <time>{{ trip.startDate || '—' }}</time>
      </div>
      <div class="transport">
        {{ trip.transportModes?.replaceAll(',', '、') || '—' }}
        <div class="route-line" aria-hidden="true"></div>
      </div>
      <div>
        <small>目的地</small>
        <strong>{{ trip.destination || '—' }}</strong>
        <time>{{ trip.endDate || '—' }}</time>
      </div>
      <div class="total">
        <small>总费用</small>
        <strong>{{ money.format(trip.totalAmount ?? 0) }}</strong>
      </div>
    </section>

    <dl>
      <dt>出差事由</dt>
      <dd>{{ trip.reason || '—' }}</dd>
      <template v-if="trip.remark">
        <dt>备注</dt>
        <dd>{{ trip.remark }}</dd>
      </template>
    </dl>

    <table v-if="trip.expenses?.length">
      <caption>费用明细</caption>
      <thead>
        <tr>
          <th>费用类型</th>
          <th>备注及附件</th>
          <th>金额</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(expense, index) in trip.expenses" :key="expense.id ?? index">
          <td>{{ expense.expenseType }}</td>
          <td>
            {{ expense.remark || (expense.attachments?.length ? '' : '—') }}
            <button
              v-for="(file, i) in expense.attachments"
              :key="file.id ?? i"
              class="attachment"
              @click="$emit('preview', file)"
            >
              <n-icon :component="AttachOutline" :size="16" />
              <span>{{ file.fileName }}</span>
            </button>
          </td>
          <td>{{ money.format(expense.amount ?? 0) }}</td>
        </tr>
      </tbody>
    </table>
  </article>
</template>

<script setup>
import { NIcon } from 'naive-ui'
import { AttachOutline } from '@vicons/ionicons5'

defineProps({
  trip: { type: Object, required: true },
  createdAt: { type: String, required: true }
})
defineEmits(['preview'])

const money = new Intl.NumberFormat('zh-CN', { style: 'currency', currency: 'CNY' })
</script>

<style scoped>
.trip {
  overflow-wrap: anywhere;
  font-variant-numeric: tabular-nums;
  color: var(--text-2);
}
.meta {
  display: flex;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 4px 16px;
  margin-bottom: 14px;
  color: var(--text-3);
  font-size: 12px;
}
.itinerary {
  display: grid;
  grid-template-columns: 1fr 20% 1fr 30%;
  align-items: center;
  padding: 20px;
  border-radius: var(--radius);
  background: linear-gradient(110deg, var(--brand-soft), #f6f8ff);
  text-align: center;
}
small, time {
  display: block;
  font-size: 13px;
  color: #526080;
}
strong {
  display: block;
  margin: 3px 0;
  font-size: 22px;
  line-height: 1.4;
  color: var(--text-1);
}
.transport {
  color: var(--brand);
  font-size: 13px;
  padding-bottom: 14px;
}
.route-line {
  position: relative;
  border-top: 1px solid #818cf8;
  margin: 6px 6% 0;
}
.route-line::before, .route-line::after {
  content: '';
  position: absolute;
  width: 6px;
  height: 6px;
  top: -4px;
}
.route-line::before {
  left: 0;
  border-radius: 50%;
  background: var(--brand);
}
.route-line::after {
  right: 0;
  border-top: 1px solid var(--brand);
  border-right: 1px solid var(--brand);
  transform: rotate(45deg);
}
.total {
  border-left: 1px dashed #c7d2fe;
  padding-left: 12px;
}
.total strong {
  font-size: 26px;
  color: var(--brand-pressed);
}
dl {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 8px 20px;
  margin-top: 18px;
}
dt, td:nth-child(2) {
  color: var(--text-3);
}
dd, td:nth-child(2) {
  white-space: pre-line;
}
table {
  width: 100%;
  table-layout: fixed;
  border-spacing: 0;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  overflow: hidden;
  text-align: left;
}
caption {
  text-align: left;
  padding: 20px 0 10px;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-1);
}
th, td {
  padding: 10px 16px;
}
th {
  background: var(--bg-soft);
  font-weight: 500;
  font-size: 13px;
}
td {
  border-top: 1px solid var(--border-light);
}
th:first-child {
  width: 22%;
}
th:last-child, td:last-child {
  width: 25%;
  text-align: right;
  font-weight: 600;
}
.attachment {
  display: flex;
  align-items: center;
  gap: 4px;
  max-width: 100%;
  border: none;
  color: var(--brand);
  background: transparent;
  font: inherit;
  font-size: 13px;
  text-align: left;
  cursor: pointer;
}
.attachment:hover {
  text-decoration: underline;
}
@media (max-width: 640px) {
  .itinerary {
    grid-template-columns: 1fr 24% 1fr;
    padding: 14px 6px;
  }
  .total {
    grid-column: 1 / -1;
    display: flex;
    align-items: center;
    justify-content: space-between;
    border: none;
    border-top: 1px dashed #c7d2fe;
    margin: 12px 8px 0;
    padding: 8px 0 0;
  }
  strong, .total strong {
    font-size: 18px;
  }
  time {
    font-size: 11px;
  }
  th, td {
    padding: 8px 6px;
    font-size: 12px;
  }
  th:last-child {
    width: 32%;
  }
}
</style>
