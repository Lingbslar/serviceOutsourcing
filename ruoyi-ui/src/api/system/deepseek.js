import request from '@/utils/request'

// 1. 单次对话接口
export function singleChat(message, model, baseUrl, apiKey) {
  return request({
    url: '/system/deepseek/chat',
    method: 'post',
    params: { message: message, model: model, baseUrl: baseUrl, apiKey: apiKey }
  })
}

// 2. 多轮对话接口
export function multiChat(data) {
  return request({
    url: '/system/deepseek/multiChat',
    method: 'post',
    data: data
  })
}

// 3. 流式对话接口
// 注意：流式对话主要通过 SSE 实现，此 API 仅作为备用
export function streamChat(message, model, baseUrl, apiKey) {
  return request({
    url: '/system/deepseek/streamChat',
    method: 'get',
    params: { message: message, model: model, baseUrl: baseUrl, apiKey: apiKey }
  })
}
