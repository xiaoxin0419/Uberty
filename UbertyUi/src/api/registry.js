import request from '@/utils/request'

export function getTaxonomyApi() {
  return request.get('/api/registry/taxonomy')
}
