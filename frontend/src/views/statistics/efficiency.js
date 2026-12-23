export function aggregate(rows, key) {
  const groups = new Map()
  for (const row of rows) {
    const name = key(row)
    if (!groups.has(name)) {
      groups.set(name, { name, completed: 0, durationMs: 0, withinDay: 0, rejected: 0 })
    }
    const group = groups.get(name)
    for (const field of ['completed', 'durationMs', 'withinDay', 'rejected']) {
      group[field] += Number(row[field])
    }
  }
  return [...groups.values()].map(group => ({
    ...group,
    average: group.durationMs / group.completed,
    rate: (100 * group.withinDay / group.completed).toFixed(1) + '%'
  }))
}

export function duration(ms) {
  if (ms < 1000) return '不足 1 秒'
  if (ms < 60000) return Math.floor(ms / 1000) + ' 秒'
  if (ms < 3600000) return Math.floor(ms / 60000) + ' 分钟'
  return (ms / 3600000).toFixed(1) + ' 小时'
}
