import request from '@/utils/request'

/**
 * ## MinIO 底层文件操作 API 模块
 * * 对应后端路由：/minio1
 */

// 1. 文件上传
// 对应后端：POST /minio1/upload (使用 FormData)
export function minioUploadFile(file, customName) {
  const formData = new FormData();
  formData.append('file', file);
  if (customName) {
    formData.append('customName', customName);
  }
  return request({
    url: '/minio1/upload',
    method: 'post',
    data: formData,
    // 必须设置 Content-Type 为 undefined，让浏览器自动设置正确的 multipart/form-data
    headers: {
      'Content-Type': undefined
    }
  })
}

// 2. 文件下载
// 对应后端：POST /minio1/download (使用 JSON 参数)
export function minioDownloadFile(objectName) {
  return request({
    url: '/minio1/download',
    method: 'post',
    data: { objectName },
    responseType: 'blob'
  })
}

// 3. 获取文件列表
// 对应后端：GET /minio1/list
export function minioListObjects() {
  return request({
    url: '/minio1/list',
    method: 'get'
  })
}

// 4. 文件删除
// 对应后端：DELETE /minio1/remove?objectName=xxx
export function minioRemoveFile(objectName) {
  return request({
    url: '/minio1/remove',
    method: 'delete',
    params: { objectName }
  })
}

// 5. 文件替换
// 对应后端：PUT /minio1/replace?objectName=xxx (使用 FormData)
export function minioReplaceFile(objectName, newFile) {
  const formData = new FormData();
  formData.append('objectName', objectName);
  formData.append('newFile', newFile); // 注意：后端参数名为 newFile
  return request({
    url: '/minio1/replace',
    method: 'put',
    data: formData,
    // 必须设置 Content-Type 为 undefined
    headers: {
      'Content-Type': undefined
    }
  })
}
