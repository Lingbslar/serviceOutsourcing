package com.ruoyi.system.service.impl;

import com.ruoyi.system.domain.LlmEvaluationQuestion;
import com.ruoyi.system.domain.LlmEvaluationResponse;
import com.ruoyi.system.service.DeepSeekService;
import com.ruoyi.system.service.ILlmEvaluationQuestionService;
import com.ruoyi.system.service.ILlmEvaluationService;
import com.ruoyi.system.domain.BizLlmEvaluationRecord;
import com.ruoyi.system.service.IBizLlmEvaluationRecordService;
import com.ruoyi.system.utils.LocalEvaluationUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

/**
 * 大模型评测业务服务实现
 * 实现了 ILlmEvaluationService 接口
 */
@Service
public class LlmEvaluationServiceImpl implements ILlmEvaluationService {

    @Autowired
    private ILlmEvaluationQuestionService llmEvaluationQuestionService;

    @Autowired
    private DeepSeekService deepSeekService;

    @Autowired
    private IBizLlmEvaluationRecordService bizLlmEvaluationRecordService;

    @Autowired
    private com.ruoyi.framework.config.DeepSeekConfig deepSeekConfig;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 构造AI的Prompt，包含问题和文档内容
     */
    private String formatRAGPrompt(LlmEvaluationQuestion question) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("--- 参考文档内容 ---\n");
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

    @Override
    public String evaluateWithBleu(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer) throws IOException {
        Map<String, Object> result = LocalEvaluationUtils.calculateBleuWithDetails(question.getReferenceAnswer() + " " + question.getLongAnswer(), llmShortAnswer + " " + llmLongAnswer);
        return String.format("{\"得分\": \"%.2f\", \"计算过程\": \"%s\"}", (double)result.get("score"), (String)result.get("details"));
    }

    @Override
    public String evaluateWithBleu(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer, String model, String baseUrl, String apiKey) throws IOException {
        return evaluateWithBleu(question, llmShortAnswer, llmLongAnswer);
    }

    @Override
    public String evaluateWithRouge(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer) throws IOException {
        Map<String, Object> result = LocalEvaluationUtils.calculateRougeWithDetails(question.getReferenceAnswer() + " " + question.getLongAnswer(), llmShortAnswer + " " + llmLongAnswer);
        return String.format("{\"得分\": \"%.2f\", \"计算过程\": \"%s\"}", (double)result.get("score"), (String)result.get("details"));
    }

    @Override
    public String evaluateWithRouge(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer, String model, String baseUrl, String apiKey) throws IOException {
        return evaluateWithRouge(question, llmShortAnswer, llmLongAnswer);
    }

    @Override
    public String evaluateWithCharF(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer) throws IOException {
        Map<String, Object> result = LocalEvaluationUtils.calculateCharFWithDetails(question.getReferenceAnswer() + " " + question.getLongAnswer(), llmShortAnswer + " " + llmLongAnswer);
        return String.format("{\"得分\": \"%.2f\", \"计算过程\": \"%s\"}", (double)result.get("score"), (String)result.get("details"));
    }

    @Override
    public String evaluateWithCharF(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer, String model, String baseUrl, String apiKey) throws IOException {
        return evaluateWithCharF(question, llmShortAnswer, llmLongAnswer);
    }

    @Override
    public String evaluateWithBertScore(LlmEvaluationQuestion question, String llmLongAnswer) throws IOException {
        Map<String, Object> result = LocalEvaluationUtils.calculateCosineWithDetails(question.getLongAnswer(), llmLongAnswer);
        return String.format("{\"得分\": \"%.2f\", \"计算过程\": \"%s\"}", (double)result.get("score"), (String)result.get("details"));
    }

    @Override
    public String evaluateWithBertScore(LlmEvaluationQuestion question, String llmLongAnswer, String model, String baseUrl, String apiKey) throws IOException {
        return evaluateWithBertScore(question, llmLongAnswer);
    }

    @Override
    public BigDecimal parseScoreFromJson(String jsonString) {
        if (jsonString == null || jsonString.isEmpty()) return null;
        try {
            String scoreStr = objectMapper.readTree(jsonString).get("得分").asText();
            String cleanedScoreStr = scoreStr.replaceAll("[^0-9.]", "");
            if (cleanedScoreStr.isEmpty()) return null;
            return new BigDecimal(cleanedScoreStr).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public void saveEvaluationRecord(LlmEvaluationQuestion question, LlmEvaluationResponse response, Map<String, String> evaluationResults, BigDecimal finalScore, String model) {
        BizLlmEvaluationRecord record = new BizLlmEvaluationRecord();
        record.setTaskName("LLM单问题评测 - QID:" + question.getQuestionId());
        
        // 修复：使用传入的模型名称，如果为空则使用配置的默认值
        String actualModelName = (model != null && !model.isEmpty()) ? model : deepSeekConfig.getModel();
        record.setModelName(actualModelName);
        
        record.setEvaluationMethod("Local NLP Metrics");
        record.setFinalScore(finalScore);
        record.setIsPromptTuned("1");
        
        String inputPrompt = "短回答Prompt:\n" + response.getShortPrompt() + "\n\n长回答Prompt:\n" + response.getLongPrompt();
        record.setInputPrompt(inputPrompt);

        Map<String, Object> outputSnapshot = new HashMap<>();
        outputSnapshot.put("llmShortAnswer", response.getShortAnswer());
        outputSnapshot.put("llmLongAnswer", response.getLongAnswer());
        outputSnapshot.put("evaluationResults", evaluationResults);

        try {
            record.setModelOutputResult(objectMapper.writeValueAsString(outputSnapshot));
        } catch (Exception e) {
            record.setModelOutputResult("Serialization failed.");
        }

        try {
            bizLlmEvaluationRecordService.insertBizLlmEvaluationRecord(record);
        } catch (Exception e) {
            System.err.println("保存失败: " + e.getMessage());
        }
    }

    @Override
    public LlmEvaluationResponse evaluateQuestion(Long questionId) throws Exception {
        return evaluateQuestion(questionId, null, null, null);
    }

    @Override
    public LlmEvaluationResponse evaluateQuestion(Long questionId, String model, String baseUrl, String apiKey) throws Exception {
        LlmEvaluationQuestion question = llmEvaluationQuestionService.selectLlmEvaluationQuestionByQuestionId(questionId);
        if (question == null) throw new IllegalArgumentException("未找到问题");

        String basePrompt = formatRAGPrompt(question);
        
        // 简洁回答
        String shortPrompt = basePrompt + "\n请提供一个简洁的回答。";
        String shortAnswer = deepSeekService.chatCompletion(shortPrompt, model, baseUrl, apiKey);
        
        // 详细回答
        String longPrompt = basePrompt + "\n请提供一个详细的回答。";
        String longAnswer = deepSeekService.chatCompletion(longPrompt, model, baseUrl, apiKey);

        Map<String, String> results = new HashMap<>();
        results.put("BLEU_Evaluation", evaluateWithBleu(question, shortAnswer, longAnswer, model, baseUrl, apiKey));
        results.put("ROUGE_Evaluation", evaluateWithRouge(question, shortAnswer, longAnswer, model, baseUrl, apiKey));
        results.put("CharF_Evaluation", evaluateWithCharF(question, shortAnswer, longAnswer, model, baseUrl, apiKey));
        results.put("BERTScore_Evaluation", evaluateWithBertScore(question, longAnswer, model, baseUrl, apiKey));

        BigDecimal finalScore = calculateAvg(results);

        LlmEvaluationResponse resp = new LlmEvaluationResponse();
        resp.setShortAnswer(shortAnswer);
        resp.setLongAnswer(longAnswer);
        resp.setShortPrompt(shortPrompt);
        resp.setLongPrompt(longPrompt);
        resp.setEvaluationResults(results);
        resp.setFinalAverageScore(finalScore);

        saveEvaluationRecord(question, resp, results, finalScore, model);
        return resp;
    }

    private BigDecimal calculateAvg(Map<String, String> results) {
        BigDecimal total = BigDecimal.ZERO;
        int count = 0;
        for (String json : results.values()) {
            BigDecimal s = parseScoreFromJson(json);
            if (s != null) {
                total = total.add(s);
                count++;
            }
        }
        return count == 0 ? BigDecimal.ZERO : total.divide(new BigDecimal(count), 2, RoundingMode.HALF_UP);
    }
}