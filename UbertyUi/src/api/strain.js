import request from '@/utils/request'

export const queryPageApi = (params) => {
  return request.get('/api/strain/page', { params })
}

/** Fuzzy search by internal number, external strain number, or scientific name. */
export const searchStrainsApi = (keyword, pageSize = 8) => {
  return queryPageApi({ keyword, page: 1, pageSize })
}

/**
 * Fetch deduped isolation-source candidates for the cascade autocomplete.
 * @param {Object} params
 * @param {number[]|string} params.levels - which levels to query, e.g. [1] or '2'
 * @param {string} [params.level1] - parent value to constrain level 2/3 suggestions
 * @param {string} [params.level2] - parent value to constrain level 3 suggestions
 * @param {string} [params.keyword] - fuzzy match against the returned values
 */
export const isolationSourceSuggestionsApi = (params) => {
  const payload = { ...params }
  if (Array.isArray(payload.levels)) {
    payload.levels = payload.levels.join(',')
  }
  return request.get('/api/strain/isolation-sources', { params: payload })
}
