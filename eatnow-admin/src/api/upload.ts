import { request } from '@/utils/request'

export const uploadApi = {
  /** 上传图片，返回相对地址 { url: '/upload/202608/xxx.png' } */
  upload: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return request<{ url: string }>({
      url: '/upload/image',
      method: 'post',
      data: formData,
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}
