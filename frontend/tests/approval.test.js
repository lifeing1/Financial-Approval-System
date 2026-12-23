import test from 'node:test'
import assert from 'node:assert/strict'
import { aggregate, duration } from '../src/views/statistics/efficiency.js'
import { design } from '../src/views/workflow/design.js'
import { usePagedList } from '../src/composables/usePagedList.js'

test('效率统计按处理次数加权，空日期不计入', () => {
  const stats = aggregate([
    { completed: 1, durationMs: 120000, withinDay: 1, rejected: 1 },
    { completed: 3, durationMs: 600000, withinDay: 3, rejected: 0 }
  ], () => '全部')
  assert.equal(duration(stats[0].average), '3 分钟')
  assert.equal(stats[0].rate, '100.0%')
  assert.equal(stats[0].rejected, 1)
  assert.deepEqual(aggregate([], () => '全部'), [])
})

test('备用金模板严格超过阈值才进入终审，每个节点都有驳回路径', () => {
  const { nodes, bpmnXml } = design('petty_cash', false, 3000)
  assert.equal(nodes.length, 3)
  assert.match(bpmnXml, /amount > 3000\.00/)
  assert.match(bpmnXml, /amount <= 3000\.00/)
  assert.equal(bpmnXml.match(/targetRef="rejectedEnd"/g).length, 3)
  assert.throws(() => design('petty_cash', false, -1))
})

test('出差默认包含人事审批，全部申请进入终审', () => {
  const { nodes, bpmnXml } = design('business_trip', true, null)
  assert.equal(nodes[1].nodeKey, 'hrManagerApproval')
  assert.equal(nodes.length, 4)
  assert.doesNotMatch(bpmnXml, /amount/)
})

test('晚到的旧响应不能覆盖新一页', async () => {
  const callbacks = []
  const list = usePagedList(() => new Promise(resolve => callbacks.push(resolve)))
  const first = list.loadData()
  const second = list.handlePageChange(2)
  callbacks[1]({ data: { records: [2], total: 15 } })
  await second
  callbacks[0]({ data: { records: [1], total: 15 } })
  await first
  assert.deepEqual(list.tableData.value, [2])
  assert.equal(list.loading.value, false)
})

test('处理最后一项后回到有效页，调整页长回到首页', async () => {
  const list = usePagedList(async ({ current, size }) => ({ data: { total: 20, records: [current, size] } }))
  await list.handlePageChange(3)
  assert.deepEqual(list.tableData.value, [2, 10])
  await list.handleSizeChange(50)
  assert.deepEqual(list.tableData.value, [1, 50])
})
