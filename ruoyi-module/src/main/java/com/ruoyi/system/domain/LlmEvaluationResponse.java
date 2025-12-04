package com.ruoyi.system.domain;

import java.io.Serializable;

/**
 * 大模型评测响应 DTO
 * 包含AI生成的短回答、长回答，以及生成这些回答所使用的完整 Prompt。
 */
public class LlmEvaluationResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 短回答内容 */
    private String shortAnswer;

    /** 长回答内容 */
    private String longAnswer;

    /** 生成短回答时使用的完整 Prompt */
    private String shortPrompt;

    /** 生成长回答时使用的完整 Prompt */
    private String longPrompt;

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
}