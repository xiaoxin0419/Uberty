import request from '@/utils/request'

export const advancedSearchApi = (query) => request.post('/api/strain/advanced', query)

export const queryPageApi = (params) => {
  return request.get('/api/strain/page', { params })
}

/** Fuzzy search by internal number, external strain number, or scientific name. */
export const searchStrainsApi = (keyword, pageSize = 8) => {
  return queryPageApi({ keyword, page: 1, pageSize })
}

/** Bidirectional source options and unique-strain completion. */
export const isolationSourceOptionsApi = (params = {}) =>
  request.get('/api/strain/isolation-sources', { params })
