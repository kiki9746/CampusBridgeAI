import request from '@/utils/request'

/** 真实二进制上传：FormData，后端落盘并返回可访问 URL */
export function uploadFile(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/files/upload', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function getMyFiles() {
  return request.get('/files/my')
}
