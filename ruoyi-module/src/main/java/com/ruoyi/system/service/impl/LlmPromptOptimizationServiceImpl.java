package com.ruoyi.system.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.system.domain.BizLlmEvaluationRecord;
import com.ruoyi.system.domain.LlmEvaluationQuestion;
import com.ruoyi.system.domain.LlmEvaluationResponse;
import com.ruoyi.system.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;
import java.util.concurrent.CompletableFuture;

/**
 * 大模型Prompt优化与自评测服务实现
 * 实现了Prompt的迭代优化、多次评测和结果记录。
 */
@Service
public class LlmPromptOptimizationServiceImpl implements ILlmPromptOptimizationService {

    private static final int INITIAL_ATTEMPTS = 3;
    private static final int RE_EVAL_TIMES = 3;

    // 注入数据查询服务
    @Autowired
    private ILlmEvaluationQuestionService llmEvaluationQuestionService;

    // 注入 DeepSeek API 调用服务
    @Autowired
    private DeepSeekService deepSeekService;

    // 注入评测记录服务
    @Autowired
    private IBizLlmEvaluationRecordService bizLlmEvaluationRecordService;

    // 注入评测核心服务 (用于复用评分逻辑)
    @Autowired
    private ILlmEvaluationService llmEvaluationService;

    @Autowired
    private com.ruoyi.framework.config.DeepSeekConfig deepSeekConfig;

    // JSON 解析器实例
    private final ObjectMapper objectMapper = new ObjectMapper();

    // ----------------------------------------------------------------------
    // 辅助方法
    // ----------------------------------------------------------------------

    /**
     * 构造AI的Prompt，包含问题和文档内容，用于提升回答质量（RAG思路）
     */
    private String formatRAGPrompt(LlmEvaluationQuestion question, String corePrompt) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("--- 参考文档内容 ---\n");
        if (question.getDocumentExtracted() != null && !question.getDocumentExtracted().isEmpty()) {
            prompt.append(question.getDocumentExtracted()).append("\n\n");
        } else {
            prompt.append("（无额外参考文档）\n\n");
        }

        prompt.append("--- 核心问题 ---\n");
        prompt.append("问题主题: ").append(question.getQuestionTopic()).append("\n");
        prompt.append("核心问题: ").append(question.getQuestionContent()).append("\n\n");

        prompt.append("--- LLM指令 (优化后Prompt) ---\n");
        prompt.append(corePrompt);

        return prompt.toString();
    }

    /**
     * 计算多个分数（可能为null）的平均值
     */
    private BigDecimal calculateAverageScore(BigDecimal... scores) {
        BigDecimal totalScore = BigDecimal.ZERO;
        int validCount = 0;
        for (BigDecimal score : scores) {
            if (score != null) {
                totalScore = totalScore.add(score);
                validCount++;
            }
        }

        if (validCount > 0) {
            // 计算平均分并保留两位小数，使用四舍五入
            return totalScore.divide(new BigDecimal(validCount), 2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO;
    }

    /**
     * 辅助方法：保存评测记录到数据库 (适应优化记录)
     *
     * @param question          评测问题
     * @param llmResponse       LLM的回答和Prompt
     * @param evaluationResults 评测结果JSON Map
     * @param finalScore        最终平均分数
     * @param attemptType       本次评测的类型（如：Optimization_Trial, Final_ReEval）
     * @param promptIndex       本次评测的序号/组号
     */
    private void saveEvaluationRecord(LlmEvaluationQuestion question, LlmEvaluationResponse llmResponse,
                                      Map<String, String> evaluationResults, BigDecimal finalScore,
                                      String attemptType, int promptIndex, String model) {
        BizLlmEvaluationRecord record = new BizLlmEvaluationRecord();

        // 设置评测任务信息
        record.setTaskName("Prompt优化评测 - QID:" + question.getQuestionId() + " - " + attemptType + " #" + promptIndex);
        
        // 修复：使用传入的模型名称，如果为空则使用配置的默认值
        String actualModelName = (model != null && !model.isEmpty()) ? model : deepSeekConfig.getModel();
        record.setModelName(actualModelName);
        
        record.setEvaluationMethod("BLEU, ROUGE, CharF, BERTScore 平均得分");
        record.setFinalScore(finalScore);
        record.setIsPromptTuned("1");

        // 设置 Prompt 和结果快照
        String inputPrompt = "使用的Prompt:\n" + llmResponse.getShortPrompt();
        record.setInputPrompt(inputPrompt);

        // 将 LLM 的回答和所有评测结果 JSON 合并为结果快照
        Map<String, Object> outputSnapshot = new HashMap<>();
        outputSnapshot.put("llmShortAnswer", llmResponse.getShortAnswer());
        outputSnapshot.put("llmLongAnswer", llmResponse.getLongAnswer());
        outputSnapshot.put("evaluationResults", evaluationResults);

        try {
            record.setModelOutputResult(objectMapper.writeValueAsString(outputSnapshot));
        } catch (Exception e) {
            System.err.println("序列化评测结果快照失败: " + e.getMessage());
        }

        // 插入数据库
        try {
            bizLlmEvaluationRecordService.insertBizLlmEvaluationRecord(record);
            System.out.println("成功保存评测记录 [" + attemptType + " #" + promptIndex + "]，最终得分: " + finalScore.toPlainString());
        } catch (Exception e) {
            System.err.println("保存评测记录到数据库失败: " + e.getMessage());
        }
    }

    /**
     * 封装完整的评测、计分和记录过程。
     * 使用 ILlmEvaluationService 中的具体评测方法。
     */
    private LlmEvaluationResponse runFullEvaluation(LlmEvaluationQuestion question, String corePrompt, String attemptType, int promptIndex, String model, String baseUrl, String apiKey) throws Exception {
        // 1. 格式化RAG Prompt
        String fullPrompt = formatRAGPrompt(question, corePrompt);

        // 构建短回答和长回答的最终Prompt
        String shortAnswerPrompt = fullPrompt + "\n请提供简洁答案。 英文回答";
        String longAnswerPrompt = fullPrompt + "\n请提供详细答案。 英文回答";

        // --- 2. 并行调用 API：获取短回答和长回答 ---
        final String finalModel = model;
        final String finalBaseUrl = baseUrl;
        final String finalApiKey = apiKey;
        
        CompletableFuture<String> shortAnswerFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return deepSeekService.chatCompletion(shortAnswerPrompt, finalModel, finalBaseUrl, finalApiKey);
            } catch (Exception e) {
                System.err.println("DeepSeek 短回答调用失败: " + e.getMessage());
                return "AI服务调用失败，无法生成短回答。";
            }
        });

        CompletableFuture<String> longAnswerFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return deepSeekService.chatCompletion(longAnswerPrompt, finalModel, finalBaseUrl, finalApiKey);
            } catch (Exception e) {
                System.err.println("DeepSeek 长回答调用失败: " + e.getMessage());
                return "AI服务调用失败，无法生成长回答。";
            }
        });

        String shortAnswer = shortAnswerFuture.join();
        String longAnswer = longAnswerFuture.join();

        // --- 3. 并行调用评测方法并收集结果 ---
        Map<String, String> evaluationResults = new HashMap<>();
        
        final String fShortAnswer = shortAnswer;
        final String fLongAnswer = longAnswer;

        CompletableFuture<String> bleuFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return llmEvaluationService.evaluateWithBleu(question, fShortAnswer, fLongAnswer, finalModel, finalBaseUrl, finalApiKey);
            } catch (Exception e) {
                return "{\"error\": \"BLEU 评测服务调用失败\"}";
            }
        });

        CompletableFuture<String> rougeFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return llmEvaluationService.evaluateWithRouge(question, fShortAnswer, fLongAnswer, finalModel, finalBaseUrl, finalApiKey);
            } catch (Exception e) {
                return "{\"error\": \"ROUGE 评测服务调用失败\"}";
            }
        });

        CompletableFuture<String> charfFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return llmEvaluationService.evaluateWithCharF(question, fShortAnswer, fLongAnswer, finalModel, finalBaseUrl, finalApiKey);
            } catch (Exception e) {
                return "{\"error\": \"CharF 评测服务调用失败\"}";
            }
        });

        CompletableFuture<String> bertScoreFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return llmEvaluationService.evaluateWithBertScore(question, fLongAnswer, finalModel, finalBaseUrl, finalApiKey);
            } catch (Exception e) {
                return "{\"error\": \"BERTScore 评测服务调用失败\"}";
            }
        });

        String bleuResult = bleuFuture.join();
        String rougeResult = rougeFuture.join();
        String charfResult = charfFuture.join();
        String bertScoreResult = bertScoreFuture.join();
        
        evaluationResults.put("BLEU_Evaluation", bleuResult);
        evaluationResults.put("ROUGE_Evaluation", rougeResult);
        evaluationResults.put("CharF_Evaluation", charfResult);
        evaluationResults.put("BERTScore_Evaluation", bertScoreResult);


        // --- 4. 收集、解析评测结果并计算平均分 ---
        BigDecimal bleuScore = llmEvaluationService.parseScoreFromJson(bleuResult);
        BigDecimal rougeScore = llmEvaluationService.parseScoreFromJson(rougeResult);
        BigDecimal charfScore = llmEvaluationService.parseScoreFromJson(charfResult);
        BigDecimal bertScore = llmEvaluationService.parseScoreFromJson(bertScoreResult);

        // 计算平均分
        BigDecimal finalAverageScore = calculateAverageScore(bleuScore, rougeScore, charfScore, bertScore);

        // 5. 封装结果
        LlmEvaluationResponse response = new LlmEvaluationResponse();
        response.setShortAnswer(shortAnswer);
        response.setLongAnswer(longAnswer);
        response.setShortPrompt(shortAnswerPrompt);
        response.setLongPrompt(longAnswerPrompt);
        response.setEvaluationResults(evaluationResults);
        response.setFinalAverageScore(finalAverageScore);

        // 6. 保存记录
        saveEvaluationRecord(question, response, evaluationResults, finalAverageScore, attemptType, promptIndex, model);

        return response;
    }

    /**
     * 模拟调用DeepSeek生成多个优化的Prompt
     * 实际应用中需要一个结构化输出的Prompt来指导模型生成候选Prompt列表。
     *
     * @param question 评测问题对象
     * @param initialPrompt 初始Prompt
     * @return 候选Prompt列表
     */
    private List<String> generateCandidatePrompts(LlmEvaluationQuestion question, String initialPrompt, String model, String baseUrl, String apiKey) throws IOException {
        String optimizationPrompt = "你是一个优秀的Prompt工程师。请根据以下问题和初始指令，生成 " + INITIAL_ATTEMPTS +
                " 个不同的优化版本Prompt，旨在提高LLM回答的准确度和详细度。请严格以JSON数组格式输出，不要添加任何额外文本：\n" +
                "问题主题: " + question.getQuestionTopic() + "\n" +
                "核心问题: " + question.getQuestionContent() + "\n" +
                "初始指令: " + initialPrompt + "\n\n" +
                "示例格式:\n" +
                "[\n" +
                "  {\"prompt\": \"优化版本1\"},\n" +
                "  {\"prompt\": \"优化版本2\"},\n" +
                "  ...\n" +
                "]";

        String jsonResult = deepSeekService.chatCompletion(optimizationPrompt, model, baseUrl, apiKey);

        // 解析JSON结果
        List<String> candidatePrompts = new ArrayList<>();
        try {
            JsonNode root = objectMapper.readTree(jsonResult);
            if (root.isArray()) {
                for (JsonNode node : root) {
                    if (node.has("prompt")) {
                        candidatePrompts.add(node.get("prompt").asText());
                    }
                }
            }
        } catch (JsonProcessingException e) {
            System.err.println("解析候选Prompt列表失败，返回默认Prompt集: " + e.getMessage());
            candidatePrompts.add(initialPrompt);
            candidatePrompts.add("请以更加结构化的方式回答核心问题，并参考文档内容。");
            candidatePrompts.add("请提供一个精简且准确的回答。");
        }

        if (candidatePrompts.isEmpty()) {
            candidatePrompts.add(initialPrompt);
        }

        // 确保数量不超过 INITIAL_ATTEMPTS
        while (candidatePrompts.size() < INITIAL_ATTEMPTS) {
            candidatePrompts.add("请提供一个高质量的、满足用户需求的回答。");
        }
        return candidatePrompts.subList(0, INITIAL_ATTEMPTS);
    }

    // ----------------------------------------------------------------------
    // 核心业务方法
    // ----------------------------------------------------------------------

    /**
     * 对指定问题进行Prompt优化和多轮评测。
     */
    @Override
    public Map<String, Object> optimizePrompt(Long questionId, String initialPrompt, String model, String baseUrl, String apiKey) throws Exception {
        LlmEvaluationQuestion question = llmEvaluationQuestionService.selectLlmEvaluationQuestionByQuestionId(questionId);
        if (question == null) {
            throw new IllegalArgumentException("未找到 ID 为 " + questionId + " 的评测问题。");
        }

        // 1. 生成候选 Prompt 列表
        List<String> candidatePrompts = generateCandidatePrompts(question, initialPrompt, model, baseUrl, apiKey);
        List<Map<String, Object>> optimizationHistory = new ArrayList<>();

        String bestPrompt = initialPrompt;
        BigDecimal highestScore = BigDecimal.ZERO;
        int bestPromptIndex = 0;

        // 2. 优化试运行 (Optimization_Trial)
        System.out.println("--- 开始 Prompt 优化试运行，共 " + candidatePrompts.size() + " 次 ---");
        for (int i = 0; i < candidatePrompts.size(); i++) {
            String currentPrompt = candidatePrompts.get(i);
            int attemptIndex = i + 1;

            System.out.println("  -> 运行优化尝试 #" + attemptIndex + "，Prompt: " + currentPrompt.substring(0, Math.min(currentPrompt.length(), 50)) + "...");

            LlmEvaluationResponse response = runFullEvaluation(
                    question,
                    currentPrompt,
                    "Optimization_Trial",
                    attemptIndex,
                    model,
                    baseUrl,
                    apiKey
            );

            BigDecimal score = response.getFinalAverageScore();
            optimizationHistory.add(Map.of(
                    "promptIndex", attemptIndex,
                    "prompt", currentPrompt,
                    "averageScore", score,
                    "type", "Optimization_Trial"
            ));

            if (score.compareTo(highestScore) > 0) {
                highestScore = score;
                bestPrompt = currentPrompt;
                bestPromptIndex = attemptIndex;
            }
        }

        System.out.println("--- 优化试运行结束。最佳 Prompt (来自尝试 #" + bestPromptIndex + ") 得分: " + highestScore.toPlainString() + " ---");

        // 3. 最终稳定性评测 (Final_ReEval)
        List<BigDecimal> reEvalScores = new ArrayList<>();
        System.out.println("--- 开始对最佳 Prompt 进行 " + RE_EVAL_TIMES + " 次稳定性评测 ---");
        for (int i = 0; i < RE_EVAL_TIMES; i++) {
            int reEvalIndex = i + 1;
            System.out.println("  -> 运行稳定性评测 #" + reEvalIndex);

            LlmEvaluationResponse response = runFullEvaluation(
                    question,
                    bestPrompt,
                    "Final_ReEval",
                    reEvalIndex,
                    model,
                    baseUrl,
                    apiKey
            );
            reEvalScores.add(response.getFinalAverageScore());

            optimizationHistory.add(Map.of(
                    "promptIndex", reEvalIndex,
                    "prompt", bestPrompt,
                    "averageScore", response.getFinalAverageScore(),
                    "type", "Final_ReEval"
            ));
        }

        // 计算最终稳定平均分
        BigDecimal finalStableScore = calculateAverageScore(reEvalScores.toArray(new BigDecimal[0]));
        System.out.println("--- 稳定性评测结束。最终稳定平均分: " + finalStableScore.toPlainString() + " ---");

        // 4. 封装最终结果
        Map<String, Object> finalResult = new HashMap<>();
        finalResult.put("questionId", questionId);
        finalResult.put("initialPrompt", initialPrompt);
        finalResult.put("bestPromptIndex", bestPromptIndex);
        finalResult.put("bestPrompt", bestPrompt);
        finalResult.put("finalStableScore", finalStableScore);
        finalResult.put("optimizationHistory", optimizationHistory);
        finalResult.put("reEvaluationScores", reEvalScores.stream().map(BigDecimal::toPlainString).collect(Collectors.toList()));

        return finalResult;
    }
}