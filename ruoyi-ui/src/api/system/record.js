import request from '@/utils/request'

// 查询大模型能力评测记录列表
// 对应后端：GET /system/record/list
export function listRecord(query) {
  return request({
    url: '/system/record/list',
    method: 'get',
    params: query
  })
}

// 查询大模型能力评测记录详细
// 对应后端：GET /system/record/{recordId}
export function getRecord(recordId) {
  return request({
    url: '/system/record/' + recordId,
    method: 'get'
  })
}

// 新增大模型能力评测记录
// 对应后端：POST /system/record
export function addRecord(data) {
  return request({
    url: '/system/record',
    method: 'post',
    data: data
  })
}

// 修改大模型能力评测记录
// 对应后端：PUT /system/record
export function updateRecord(data) {
  return request({
    url: '/system/record',
    method: 'put',
    data: data
  })
}

// 删除大模型能力评测记录
// 对应后端：DELETE /system/record/{recordIds}
export function delRecord(recordIds) {
  // 注意：批量删除通常接收以逗号分隔的ID字符串
  return request({
    url: '/system/record/' + recordIds,
    method: 'delete'
  })
}

// 【新增】导出大模型能力评测记录列表
// 对应后端：POST /system/record/export
export function exportRecord(query) {
  return request({
    url: '/system/record/export',
    method: 'post',
    params: query,
    // 关键：设置响应类型为 blob，用于接收文件流
    responseType: 'blob'
  })
}