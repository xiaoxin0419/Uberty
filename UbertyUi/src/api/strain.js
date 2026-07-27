import request from '@/utils/request'

export const queryPageApi = (params) => {
  return request.get('/api/strain/page', { params })
}
