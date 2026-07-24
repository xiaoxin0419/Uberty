import request from '@/utils/request'

export function getTaxonomyApi() {
  return request({
    url: '/api/registry/taxonomy',
    method: 'get'
  })
}

export function getCellFeaturesApi() {
  return request({
    url: '/api/registry/cell-features',
    method: 'get'
  })
}

export function getAdditionalChartsApi() {
  return request({
    url: '/api/registry/additional-charts',
    method: 'get'
  })
}
