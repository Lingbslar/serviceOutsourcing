package com.ruoyi.system.service;

import com.ruoyi.system.domain.LlmEvaluationResponse;

/**
 * 大模型评测业务服务接口
 */
public interface ILlmEvaluationService {

    /**
     * 根据问题ID，提取数据并调用大模型生成短回答和长回答
     *
     * @param questionId 待评测问题的ID
     * @return 包含AI生成的短回答和长回答的对象
     * @throws Exception 如果数据提取或API调用失败
     */
    LlmEvaluationResponse evaluateQuestion(Long questionId) throws Exception;
}