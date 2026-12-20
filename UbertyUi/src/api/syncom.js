import request from '@/utils/request'

/** 级联元数据：返回 { provinces: [], crops: [{cropName, salinityThresholdRaw,...}] } */
export const fetchSyncomMetaApi = () => request.get('/syncom/meta')

/** 执行 SynCom 推荐 */
export const recommendSyncomApi = (data) => request.post('/syncom/recommend', data)
