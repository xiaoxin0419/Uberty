import request from '@/utils/request'

export const getStatisticsApi = () => {
  return request.get('/api/statistics')
}