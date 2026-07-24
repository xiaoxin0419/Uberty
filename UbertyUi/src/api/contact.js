import request from '@/utils/request'

export const getEmailApi = () => {
  return request.get('/api/contact/email')
}