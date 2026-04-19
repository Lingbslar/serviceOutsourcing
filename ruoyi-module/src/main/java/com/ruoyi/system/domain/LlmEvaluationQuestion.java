package com.ruoyi.system.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 问题信息对象 llm_evaluation_question
 * 
 * @author ruoyi
 * @date 2025-12-04
 */
@Schema(description = "问题信息对象")
public class LlmEvaluationQuestion extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 问题ID（自增主键） */
    @Schema(description = "问题ID（自增主键）")
    private Long questionId;

    /** 问题主题 */
    @Excel(name = "问题主题")
    @Schema(description = "问题主题")
    private String questionTopic;

    /** 问题内容 */
    @Excel(name = "问题内容")
    @Schema(description = "问题内容")
    private String questionContent;

    /** 参考答案 */
    @Excel(name = "参考答案")
    @Schema(description = "参考答案")
    private String referenceAnswer;

    /** 详细答案 */
    @Excel(name = "详细答案")
    @Schema(description = "详细答案")
    private String longAnswer;

    /** 提取的文档内容 */
    @Excel(name = "提取的文档内容")
    @Schema(description = "提取的文档内容")
    private String documentExtracted;

    public void setQuestionId(Long questionId) 
    {
        this.questionId = questionId;
    }

    public Long getQuestionId() 
    {
        return questionId;
    }

    public void setQuestionTopic(String questionTopic) 
    {
        this.questionTopic = questionTopic;
    }

    public String getQuestionTopic() 
    {
        return questionTopic;
    }

    public void setQuestionContent(String questionContent) 
    {
        this.questionContent = questionContent;
    }

    public String getQuestionContent() 
    {
        return questionContent;
    }

    public void setReferenceAnswer(String referenceAnswer) 
    {
        this.referenceAnswer = referenceAnswer;
    }

    public String getReferenceAnswer() 
    {
        return referenceAnswer;
    }

    public void setLongAnswer(String longAnswer) 
    {
        this.longAnswer = longAnswer;
    }

    public String getLongAnswer() 
    {
        return longAnswer;
    }

    public void setDocumentExtracted(String documentExtracted) 
    {
        this.documentExtracted = documentExtracted;
    }

    public String getDocumentExtracted() 
    {
        return documentExtracted;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("questionId", getQuestionId())
            .append("questionTopic", getQuestionTopic())
            .append("questionContent", getQuestionContent())
            .append("referenceAnswer", getReferenceAnswer())
            .append("longAnswer", getLongAnswer())
            .append("documentExtracted", getDocumentExtracted())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
