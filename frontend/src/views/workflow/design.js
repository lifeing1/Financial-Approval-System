const roles = {
  deptManager: '部门经理',
  hrManager: '人事经理',
  financeManager: '财务经理',
  generalManager: '总经理'
}

export function design(category, includeHR, threshold) {
  const trip = category === 'business_trip'
  const processKey = trip ? 'businessTripProcess' : 'pettyCashProcess'
  const processName = trip ? '出差审批流程' : '备用金审批流程'
  if (threshold !== null && (!Number.isFinite(threshold) || threshold < 0 || threshold > 99999999.99)) {
    throw new Error('请填写有效的加签金额')
  }
  const order = ['deptManager', ...(includeHR ? ['hrManager'] : []), 'financeManager', 'generalManager']
  const nodes = order.map((role, i) => ({
    nodeKey: role + 'Approval', nodeName: roles[role] + '审批', nodeOrder: i + 1,
    nodeType: 'user_task', assigneeType: i === 0 ? 'dept_leader' : 'role',
    assigneeConfig: JSON.stringify({ variable: role }), allowReject: 1
  }))
  let seq = 0
  function flow(source, target, condition) {
    const body = condition ? '<conditionExpression xsi:type="tFormalExpression"><![CDATA[${' + condition + '}]]></conditionExpression>' : ''
    return `<sequenceFlow id="flow${++seq}" sourceRef="${source}" targetRef="${target}">${body}</sequenceFlow>`
  }
  const parts = [
    '<startEvent id="start"/>', '<endEvent id="approvedEnd" name="通过"/>',
    '<endEvent id="rejectedEnd" name="驳回"/>', flow('start', nodes[0].nodeKey)
  ]
  nodes.forEach(({ nodeKey, nodeName }, i) => {
    const gate = 'decision' + i
    const next = nodes[i + 1]?.nodeKey ?? 'approvedEnd'
    const assignee = '${' + order[i] + '}'
    parts.push(`<userTask id="${nodeKey}" name="${nodeName}" flowable:assignee="${assignee}"/>`,
      `<exclusiveGateway id="${gate}"/>`, flow(nodeKey, gate), flow(gate, 'rejectedEnd', '!approved'))
    if (order[i] === 'financeManager' && threshold !== null) {
      parts.push(flow(gate, next, 'approved && amount > ' + threshold.toFixed(2)),
        flow(gate, 'approvedEnd', 'approved && amount <= ' + threshold.toFixed(2)))
    } else {
      parts.push(flow(gate, next, 'approved'))
    }
  })
  const bpmnXml = `<?xml version="1.0" encoding="UTF-8"?>
<definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
 xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:flowable="http://flowable.org/bpmn"
 targetNamespace="http://www.approval.com/bpmn">
 <process id="${processKey}" name="${processName}" isExecutable="true">
  ${parts.join('\n  ')}
 </process>
</definitions>`
  const description = threshold === null ? '总经理审批全部申请' : '金额超过 ' + threshold + ' 元时由总经理终审'
  return { category, processKey, processName, description, nodes, bpmnXml }
}
