import request from '@/utils/request'

export const advancedSearchApi = (query) => request.post('/api/strain/advanced', query)

export const queryPageApi = (params) => {
  return request.get('/api/strain/page', { params })
}

/** Bidirectional source options and unique-strain completion. */
export const isolationSourceOptionsApi = (params = {}) =>
  request.get('/api/strain/isolation-sources', { params })

export const exportStrainsApi = (params = {}) =>
  request.get('/api/strain/export', { params, responseType: 'blob' })
