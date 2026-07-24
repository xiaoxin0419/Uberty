import request from '@/utils/request'

export const getTeamListApi = () => {
  return request.get('/api/team/list')
}

export const getTeamMemberApi = (id) => {
  return request.get(`/api/team/${id}`)
}
