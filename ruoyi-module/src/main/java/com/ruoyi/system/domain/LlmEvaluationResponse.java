package com.ruoyi.system.domain;

import java.io.Serializable;
import java.math.BigDecimal; // 引入 BigDecimal
import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 大模型评测响应 DTO
 * 包含AI生成的短回答、长回答，以及生成这些回答所使用的完整 Prompt 和 评测结果。
 */
@Schema(description = "大模型评测响应 DTO")
public class LlmEvaluationResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 短回答内容 */
    @Schema(description = "短回答内容")
    private String shortAnswer;

    /** 长回答内容 */
    @Schema(description = "长回答内容")
    private String longAnswer;

    /** 生成短回答时使用的完整 Prompt */
    @Schema(description = "生成短回答时使用的完整 Prompt")
    private String shortPrompt;

    /** 生成长回答时使用的完整 Prompt */
    @Schema(description = "生成长回答时使用的完整 Prompt")
    private String longPrompt;

    /** 评测结果集合，Key为评测方法名 (如: BLEU, ROUGE)，Value为LLM返回的JSON字符串 */
    @Schema(description = "评测结果集合 (Key:方法名, Value:JSON字符串)")
    private Map<String, String> evaluationResults;

    /** 最终平均评测得分 (BLEU, ROUGE, CharF, BERTScore的平均值) */
    @Schema(description = "最终平均评测得分")
    private BigDecimal finalAverageScore;

    // 默认构造函数
    public LlmEvaluationResponse() {
    }

    // 构造函数
    public LlmEvaluationResponse(String shortAnswer, String longAnswer) {
        this.shortAnswer = shortAnswer;
        this.longAnswer = longAnswer;
    }

    // Getters and Setters

    public String getShortAnswer() {
        return shortAnswer;
    }

    public void setShortAnswer(String shortAnswer) {
        this.shortAnswer = shortAnswer;
    }

    public String getLongAnswer() {
        return longAnswer;
    }

    public void setLongAnswer(String longAnswer) {
        this.longAnswer = longAnswer;
    }

    public String getShortPrompt() {
        return shortPrompt;
    }

    public void setShortPrompt(String shortPrompt) {
        this.shortPrompt = shortPrompt;
    }

    public String getLongPrompt() {
        return longPrompt;
    }

    public void setLongPrompt(String longPrompt) {
        this.longPrompt = longPrompt;
    }

    public Map<String, String> getEvaluationResults() {
        return evaluationResults;
    }

    public void setEvaluationResults(Map<String, String> evaluationResults) {
        this.evaluationResults = evaluationResults;
    }

    // 新增 finalAverageScore 的 Getter 和 Setter
    public BigDecimal getFinalAverageScore() {
        return finalAverageScore;
    }

    public void setFinalAverageScore(BigDecimal finalAverageScore) {
        this.finalAverageScore = finalAverageScore;
    }
}