package com.ruoyi.system.domain;

import java.io.Serializable;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 大模型评测请求体 DTO
 * 用于接收前端通过 JSON POST 方式传递的参数。
 */
@Schema(description = "大模型评测请求体")
public class LlmEvaluationRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 问题ID */
    @Schema(description = "问题ID")
    private Long questionId;

    public Long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(Long questionId) {
        this.questionId = questionId;
    }

    @Override
    public String toString() {
        return "LlmEvaluationRequest{" +
                "questionId=" + questionId +
                '}';
    }
}