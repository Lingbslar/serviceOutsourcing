package com.ruoyi.system.service.impl;

import com.ruoyi.system.domain.LlmEvaluationQuestion;
import com.ruoyi.system.domain.LlmEvaluationResponse;
import com.ruoyi.system.service.DeepSeekService;
import com.ruoyi.system.service.ILlmEvaluationQuestionService;
import com.ruoyi.system.service.ILlmEvaluationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;

/**
 * 大模型评测业务服务实现
 */
@Service
public class LlmEvaluationServiceImpl implements ILlmEvaluationService {

    // 注入数据查询服务 (这里假设注入了一个ILlmEvaluationQuestionService的实现)
    @Autowired
    private ILlmEvaluationQuestionService llmEvaluationQuestionService;

    // 注入 DeepSeek API 调用服务
    @Autowired
    private DeepSeekService deepSeekService;

    /**
     * 构造AI的Prompt，包含问题和文档内容，用于提升回答质量（RAG思路）
     * @param question 评测问题对象
     * @return 格式化后的 Prompt 字符串
     */
    private String formatRAGPrompt(LlmEvaluationQuestion question) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("--- 参考文档内容 ---\n");
        // 如果文档内容存在，则包含
        if (question.getDocumentExtracted() != null && !question.getDocumentExtracted().isEmpty()) {
            prompt.append(question.getDocumentExtracted()).append("\n\n");
        } else {
            prompt.append("（无额外参考文档）\n\n");
        }

        prompt.append("--- 问题要求 ---\n");
        prompt.append("问题主题: ").append(question.getQuestionTopic()).append("\n");
        prompt.append("核心问题: ").append(question.getQuestionContent()).append("\n");

        return prompt.toString();
    }


    /**
     * 根据问题ID，提取数据并调用大模型生成短回答和长回答
     * @param questionId 待评测问题的ID
     * @return 包含回答和Prompt的响应对象
     * @throws Exception 如果数据查找或API调用失败
     */
    @Override
    public LlmEvaluationResponse evaluateQuestion(Long questionId) throws Exception {
        // 1. 提取数据库数据
        LlmEvaluationQuestion question = llmEvaluationQuestionService.selectLlmEvaluationQuestionByQuestionId(questionId);

        if (question == null) {
            throw new IllegalArgumentException("未找到 ID 为 " + questionId + " 的评测问题。");
        }

        // 2. 格式化基础 Prompt
        String basePrompt = formatRAGPrompt(question);

        // 3. 第一次 API 调用：获取短回答 (简洁摘要)
        // 捕获发送的完整 Prompt
        String shortAnswerPrompt = basePrompt + "\n请根据参考文档和核心问题，提供一个**简洁、精炼**的答案，字数控制在 200 字以内。 英文回答";
        String shortAnswer = "";
        try {
            shortAnswer = deepSeekService.chatCompletion(shortAnswerPrompt);
        } catch (IOException e) {
            System.err.println("DeepSeek 短回答调用失败: " + e.getMessage());
            shortAnswer = "AI服务调用失败，无法生成短回答。";
        }

        // 4. 第二次 API 调用：获取长回答 (详细解释)
        // 捕获发送的完整 Prompt
        String longAnswerPrompt = basePrompt + "\n请根据参考文档和核心问题，提供一个**详细、完整**的答案和解释，长度在 300 字以上。 英文回答";
        String longAnswer = "";
        try {
            longAnswer = deepSeekService.chatCompletion(longAnswerPrompt);
        } catch (IOException e) {
            System.err.println("DeepSeek 长回答调用失败: " + e.getMessage());
            longAnswer = "AI服务调用失败，无法生成长回答。";
        }

        // 5. 封装结果返回，**关键：设置 Prompt 字段**
        LlmEvaluationResponse response = new LlmEvaluationResponse();
        response.setShortAnswer(shortAnswer);
        response.setLongAnswer(longAnswer);

        // 返回发送给 API 的完整 Prompt 内容，方便后续评测
        response.setShortPrompt(shortAnswerPrompt);
        response.setLongPrompt(longAnswerPrompt);

        return response;
    }
}