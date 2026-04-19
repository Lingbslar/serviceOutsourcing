package com.ruoyi.system.service;

import com.ruoyi.system.domain.LlmEvaluationQuestion;
import com.ruoyi.system.domain.LlmEvaluationResponse;
import com.fasterxml.jackson.core.JsonProcessingException;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;

/**
 * 大模型评测业务服务接口
 * 提供了 LLM 回答生成和标准评测方法的调用。
 */
public interface ILlmEvaluationService {

    LlmEvaluationResponse evaluateQuestion(Long questionId) throws Exception;

    /**
     * 重载版本的评测方法，支持动态传入模型配置参数。
     */
    LlmEvaluationResponse evaluateQuestion(Long questionId, String model, String baseUrl, String apiKey) throws Exception;

    /**
     * 调用DeepSeek进行BLEU评测。
     *
     * @param question       评测问题对象 (包含标准答案)
     * @param llmShortAnswer LLM生成的短答案
     * @param llmLongAnswer  LLM生成的长答案
     * @return DeepSeek返回的BLEU评测结果JSON字符串
     */
    String evaluateWithBleu(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer) throws IOException;
    String evaluateWithBleu(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer, String model, String baseUrl, String apiKey) throws IOException;

    /**
     * 调用DeepSeek进行ROUGE评测。
     *
     * @param question       评测问题对象 (包含标准答案)
     * @param llmShortAnswer LLM生成的短答案
     * @param llmLongAnswer  LLM生成的长答案
     * @return DeepSeek返回的ROUGE评测结果JSON字符串
     */
    String evaluateWithRouge(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer) throws IOException;
    String evaluateWithRouge(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer, String model, String baseUrl, String apiKey) throws IOException;

    /**
     * 调用DeepSeek进行CharF评测。
     *
     * @param question       评测问题对象 (包含标准答案)
     * @param llmShortAnswer LLM生成的短答案
     * @param llmLongAnswer  LLM生成的长答案
     * @return DeepSeek返回的CharF评测结果JSON字符串
     */
    String evaluateWithCharF(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer) throws IOException;
    String evaluateWithCharF(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer, String model, String baseUrl, String apiKey) throws IOException;

    /**
     * 调用DeepSeek进行BERTScore多维度评测 (主要针对长回答)。
     *
     * @param question      评测问题对象 (包含标准答案和问题内容)
     * @param llmLongAnswer LLM生成的长答案
     * @return DeepSeek返回的BERTScore评测结果JSON字符串
     */
    String evaluateWithBertScore(LlmEvaluationQuestion question, String llmLongAnswer) throws IOException;
    String evaluateWithBertScore(LlmEvaluationQuestion question, String llmLongAnswer, String model, String baseUrl, String apiKey) throws IOException;

    /**
     * 辅助方法：从DeepSeek返回的JSON字符串中解析出“得分”。
     *
     * @param jsonString DeepSeek返回的JSON字符串
     * @return BigDecimal 分数，如果解析失败或缺失返回null
     */
    BigDecimal parseScoreFromJson(String jsonString);

    /**
     * 辅助方法：保存评测记录到数据库。
     *
     * @param question          评测问题
     * @param response          LLM的回答和Prompt
     * @param evaluationResults 评测结果JSON Map
     * @param finalScore        最终平均分数
     */
    void saveEvaluationRecord(LlmEvaluationQuestion question, LlmEvaluationResponse response, Map<String, String> evaluationResults, BigDecimal finalScore, String model);
}