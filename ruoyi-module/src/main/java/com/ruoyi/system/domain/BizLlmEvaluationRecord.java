package com.ruoyi.system.domain;

import java.math.BigDecimal;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 大模型能力评测记录对象 biz_llm_evaluation_record
 * 
 * @author ruoyi
 * @date 2025-10-05
 */
@Schema(description = "大模型能力评测记录对象")
public class BizLlmEvaluationRecord extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 评测记录ID */
    @Schema(description = "评测记录ID")
    private Long recordId;

    /** 评测任务名称 */
    @Excel(name = "评测任务名称")
    @Schema(description = "评测任务名称")
    private String taskName;

    /** 使用的目标大模型名称 */
    @Excel(name = "使用的目标大模型名称")
    @Schema(description = "使用的目标大模型名称")
    private String modelName;

    /** 评测标准/方法 */
    @Excel(name = "评测标准/方法")
    @Schema(description = "评测标准/方法")
    private String evaluationMethod;

    /** 最终评测分数  */
    @Excel(name = "最终评测分数 ")
    @Schema(description = "最终评测分数")
    private BigDecimal finalScore;

    /** 是否使用 Prompt 调优 (0=否, 1=是) */
    @Excel(name = "是否使用 Prompt 调优 (0=否, 1=是)")
    @Schema(description = "是否使用 Prompt 调优 (0=否, 1=是)")
    private String isPromptTuned;

    /** 评测数据集文件ID  */
    @Excel(name = "评测数据集文件ID ")
    @Schema(description = "评测数据集文件ID")
    private Long datasetFileId;

    /** 本次评测使用的 Prompt 内容 */
    @Schema(description = "本次评测使用的 Prompt 内容")
    private String inputPrompt;

    /** 大模型返回的结果内容快照 */
    @Schema(description = "大模型返回的结果内容快照")
    private String modelOutputResult;

    /** 评测人部门ID (用于数据权限控制) */
    @Excel(name = "评测人部门ID (用于数据权限控制)")
    @Schema(description = "评测人部门ID (用于数据权限控制)")
    private Long deptId;

    /** 删除标志 (0正常) */
    @Schema(description = "删除标志 (0正常)")
    private String delFlag;

    public void setRecordId(Long recordId) 
    {
        this.recordId = recordId;
    }

    public Long getRecordId() 
    {
        return recordId;
    }

    public void setTaskName(String taskName) 
    {
        this.taskName = taskName;
    }

    public String getTaskName() 
    {
        return taskName;
    }

    public void setModelName(String modelName) 
    {
        this.modelName = modelName;
    }

    public String getModelName() 
    {
        return modelName;
    }

    public void setEvaluationMethod(String evaluationMethod) 
    {
        this.evaluationMethod = evaluationMethod;
    }

    public String getEvaluationMethod() 
    {
        return evaluationMethod;
    }

    public void setFinalScore(BigDecimal finalScore) 
    {
        this.finalScore = finalScore;
    }

    public BigDecimal getFinalScore() 
    {
        return finalScore;
    }

    public void setIsPromptTuned(String isPromptTuned) 
    {
        this.isPromptTuned = isPromptTuned;
    }

    public String getIsPromptTuned() 
    {
        return isPromptTuned;
    }

    public void setDatasetFileId(Long datasetFileId) 
    {
        this.datasetFileId = datasetFileId;
    }

    public Long getDatasetFileId() 
    {
        return datasetFileId;
    }

    public void setInputPrompt(String inputPrompt) 
    {
        this.inputPrompt = inputPrompt;
    }

    public String getInputPrompt() 
    {
        return inputPrompt;
    }

    public void setModelOutputResult(String modelOutputResult) 
    {
        this.modelOutputResult = modelOutputResult;
    }

    public String getModelOutputResult() 
    {
        return modelOutputResult;
    }

    public void setDeptId(Long deptId) 
    {
        this.deptId = deptId;
    }

    public Long getDeptId() 
    {
        return deptId;
    }

    public void setDelFlag(String delFlag) 
    {
        this.delFlag = delFlag;
    }

    public String getDelFlag() 
    {
        return delFlag;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("recordId", getRecordId())
            .append("taskName", getTaskName())
            .append("modelName", getModelName())
            .append("evaluationMethod", getEvaluationMethod())
            .append("finalScore", getFinalScore())
            .append("isPromptTuned", getIsPromptTuned())
            .append("datasetFileId", getDatasetFileId())
            .append("inputPrompt", getInputPrompt())
            .append("modelOutputResult", getModelOutputResult())
            .append("deptId", getDeptId())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("remark", getRemark())
            .append("delFlag", getDelFlag())
            .toString();
    }
}
