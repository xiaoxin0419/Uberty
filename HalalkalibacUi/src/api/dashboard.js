import request from '@/utils/request'

export function getDashboardApi() {
  return request({
    url: '/api/dashboard',
    method: 'get'
  })
}
