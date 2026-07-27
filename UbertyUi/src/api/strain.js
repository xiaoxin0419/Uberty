import request from '@/utils/request'

export const queryPageApi = (params) => {
  return request.get('/api/strain/page', { params })
}

export const importExcelApi = (file) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/strain/imports', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
