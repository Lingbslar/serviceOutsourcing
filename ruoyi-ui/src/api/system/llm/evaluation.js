import request from '@/utils/request'

// 假设问题列表接口复用 system/question 模块的列表接口
// 如果您在后端为评测窗口单独创建了列表接口，请修改此处的URL
const questionUrl = '/system/question'
const evaluationUrl = '/system/llm/evaluation'

/**
 * 查询问题信息列表（用于评测窗口）
 * @param queryParams
 */
export function listQuestionForEvaluation(queryParams) {
  return request({
    url: questionUrl + '/list',
    method: 'get',
    params: queryParams
  })
}

/**
 * 根据问题ID调用大模型生成答案并进行自动评测
 * @param params {questionId, model, baseUrl, apiKey}
 */
export function generateAnswerAndEvaluate(params) {
  return request({
    url: evaluationUrl + '/generateAnswer',
    method: 'get',
    params: params
  })
}

/**
 * 多轮对话（假设有一个通用的对话接口）
 * @param data {questionId, message, history}
 */
export function multiTurnChat(data) {
  // 【注意】这里假设您有一个通用的对话接口，例如 /system/deepseek/multiChat
  // 您需要根据实际的后端接口进行调整
  return request({
    url: '/system/deepseek/multiChat',
    method: 'post',
    data: data
  })
}
