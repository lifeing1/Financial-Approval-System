import request from './request'

/**
 * 统计分析相关接口
 */

// 出差统计
export function getTripStatistics(params) {
  return request({
    url: '/statistics/business-trip',
    method: 'get',
    params
  })
}

// 备用金统计
export function getCashStatistics(params) {
  return request({
    url: '/statistics/petty-cash',
    method: 'get',
    params
  })
}

export const getMonthlyTrips = () => request.get('/statistics/monthly-trips')
export const getEfficiency = days => request.get('/statistics/efficiency', { params: { days } })

export const exportStatistics = (report, params) =>
  request.get(`/statistics/${report}/export`, { params, responseType: 'blob' })

export function dateParams(range) {
  if (!range?.length) return {}
  const [startDate, endDate] = range.map(time => new Date(time).toLocaleDateString('sv-SE'))
  return { startDate, endDate }
}
