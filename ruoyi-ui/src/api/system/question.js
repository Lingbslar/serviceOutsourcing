import request from '@/utils/request'

// 查询问题信息列表
// 对应后端：GET /system/question/list
export function listQuestion(query) {
  return request({
    url: '/system/question/list',
    method: 'get',
    params: query
  })
}

// 查询问题信息详细
// 对应后端：GET /system/question/{questionId}
export function getQuestion(questionId) {
  return request({
    url: '/system/question/' + questionId,
    method: 'get'
  })
}

// 新增问题信息
// 对应后端：POST /system/question
export function addQuestion(data) {
  return request({
    url: '/system/question',
    method: 'post',
    data: data // 使用 POST 方式携带 JSON 数据
  })
}

// 修改问题信息
// 对应后端：PUT /system/question
export function updateQuestion(data) {
  return request({
    url: '/system/question',
    method: 'put',
    data: data // 使用 PUT 方式携带 JSON 数据
  })
}

// 删除问题信息
// 对应后端：DELETE /system/question/{questionIds}
export function delQuestion(questionIds) {
  return request({
    url: '/system/question/' + questionIds,
    method: 'delete'
  })
}

// 【新增】导出问题信息列表
// 对应后端：POST /system/question/export
export function exportQuestion(query) {
  return request({
    url: '/system/question/export',
    method: 'post',
    params: query,
    // RuoYi 导出配置：设置响应类型为 blob，用于接收文件流
    responseType: 'blob'
  })
}