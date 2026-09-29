import request from '@/utils/request'

export const getEnvironmentCatalogApi = () => request.get('/api/statistics/environment')

export const getStatisticsApi = () => {
  return request.get('/api/statistics')
}
