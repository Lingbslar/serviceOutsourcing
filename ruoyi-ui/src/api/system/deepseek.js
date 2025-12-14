import request from '@/utils/request'

// 1. 单次对话接口
// 对应后端：POST /system/deepseek/chat?message=xxx
export function singleChat(message) {
  return request({
    url: '/system/deepseek/chat',
    method: 'post',
    // 【修改点】将 message 放在 params 中，对应后端 @RequestParam
    params: { message: message }
  })
}

// 2. 多轮对话接口 (保持不变)
// 对应后端：POST /system/deepseek/multiChat (JSON Body)
export function multiChat(data) {
  return request({
    url: '/system/deepseek/multiChat',
    method: 'post',
    data: data
  })
}

// 3. 流式对话接口 (保持不变)
// 实际调用在 Vue 组件中用 EventSource
export function streamChat(query) {
  return request({
    url: '/system/deepseek/multiChat',
    method: 'post',
    data: data
  })
}
