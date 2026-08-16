import request from '@/utils/request'

/** 级联元数据：返回 { provinces: [], crops: [{cropName, salinityThresholdRaw,...}] } */
export const fetchSyncomMetaApi = () => request.get('/syncom/meta')

/** 根据省份模糊查询城市列表 */
export const fetchCitiesApi = (province) =>
  request.get('/syncom/cities', { params: { province } })

/** 根据省份+城市查询土壤类型及默认 pH 区间 */
export const fetchSoilTypesApi = (province, city) =>
  request.get('/syncom/soil-types', { params: { province, city } })

/** 隔离源级联字典：返回 { level1: [], level2: [], level3: [] } */
export const fetchIsolationSourcesApi = (params = {}) =>
  request.get('/syncom/isolation-sources', { params })

/** 执行 SynCom 推荐 */
export const recommendSyncomApi = (data) => request.post('/syncom/recommend', data)
