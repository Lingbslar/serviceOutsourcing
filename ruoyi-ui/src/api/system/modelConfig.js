import request from '@/utils/request'

/**
 * 查询大模型接口配置列表（API Key 已脱敏，用于管理页面展示）
 */
export function listModelConfig(query) {
  return request({
    url: '/system/modelConfig/list',
    method: 'get',
    params: query
  })
}

/**
 * 查询大模型接口配置列表（API Key 明文，用于评测/对话时选择模型节点）
 */
export function listModelConfigDecrypted(query) {
  return request({
    url: '/system/modelConfig/listDecrypted',
    method: 'get',
    params: query
  })
}

/**
 * 查询大模型接口配置详细
 */
export function getModelConfig(configId) {
  return request({
    url: '/system/modelConfig/' + configId,
    method: 'get'
  })
}

/**
 * 新增大模型接口配置
 */
export function addModelConfig(data) {
  return request({
    url: '/system/modelConfig',
    method: 'post',
    data: data
  })
}

/**
 * 修改大模型接口配置
 */
export function updateModelConfig(data) {
  return request({
    url: '/system/modelConfig',
    method: 'put',
    data: data
  })
}

/**
 * 删除大模型接口配置
 */
export function delModelConfig(configId) {
  return request({
    url: '/system/modelConfig/' + configId,
    method: 'delete'
  })
}
