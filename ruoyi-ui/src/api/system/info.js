import request from '@/utils/request'

// 查询MinIO 文件元数据信息列表
export function listInfo(data) {
  return request({
    url: '/minio/list',
    method: 'post',
    data: data
  })
}

// 查询MinIO 文件元数据信息详细
export function getInfo(fileId) {
  return request({
    url: '/minio/info',
    method: 'post',
    data: { fileId }
  })
}

// 文件下裁 - 调用后端 /minio/download/{fileId}
export function downloadFileInfo(fileId) {
  return request({
    url: '/minio/download/' + fileId,
    method: 'get',
    responseType: 'blob'
  })
}

// 修改MinIO 文件元数据信息
export function updateInfo(data) {
  return request({
    url: '/minio/edit',
    method: 'post',
    data: data
  })
}

// 删除MinIO 文件元数据信息
export function delInfo(fileIds) {
  return request({
    url: '/minio/remove',
    method: 'post',
    data: Array.isArray(fileIds) ? fileIds : [fileIds]
  })
}
