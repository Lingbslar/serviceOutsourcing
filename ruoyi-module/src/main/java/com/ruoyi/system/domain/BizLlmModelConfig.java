package com.ruoyi.system.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 大模型接口配置对象 biz_llm_model_config
 *
 * @author ruoyi
 * @date 2026-04-19
 */
@Schema(description = "大模型接口配置对象")
public class BizLlmModelConfig extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 配置主键ID */
    @Schema(description = "配置主键ID")
    private Long configId;

    /** 配置名称 */
    @Excel(name = "配置名称")
    @Schema(description = "配置名称 (如: 阿里Qwen-Plus)")
    private String configName;

    /** 模型名称 */
    @Excel(name = "模型名称")
    @Schema(description = "模型名称 (如: qwen-plus)")
    private String modelName;

    /** API基础地址 */
    @Excel(name = "API基础地址")
    @Schema(description = "API基础地址")
    private String baseUrl;

    /** API Key (数据库中加密存储) */
    @Schema(description = "API Key (数据库中加密存储)")
    private String apiKey;

    /** 是否默认 (Y是 N否) */
    @Excel(name = "是否默认", readConverterExp = "Y=是,N=否")
    @Schema(description = "是否默认 (Y是 N否)")
    private String isDefault;

    /** 状态 (0正常 1停用) */
    @Excel(name = "状态", readConverterExp = "0=正常,1=停用")
    @Schema(description = "状态 (0正常 1停用)")
    private String status;

    /** 删除标志 (0正常 2删除) */
    @Schema(description = "删除标志 (0正常 2删除)")
    private String delFlag;

    public void setConfigId(Long configId)
    {
        this.configId = configId;
    }

    public Long getConfigId()
    {
        return configId;
    }

    public void setConfigName(String configName)
    {
        this.configName = configName;
    }

    public String getConfigName()
    {
        return configName;
    }

    public void setModelName(String modelName)
    {
        this.modelName = modelName;
    }

    public String getModelName()
    {
        return modelName;
    }

    public void setBaseUrl(String baseUrl)
    {
        this.baseUrl = baseUrl;
    }

    public String getBaseUrl()
    {
        return baseUrl;
    }

    public void setApiKey(String apiKey)
    {
        this.apiKey = apiKey;
    }

    public String getApiKey()
    {
        return apiKey;
    }

    public void setIsDefault(String isDefault)
    {
        this.isDefault = isDefault;
    }

    public String getIsDefault()
    {
        return isDefault;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getStatus()
    {
        return status;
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
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("configId", getConfigId())
            .append("configName", getConfigName())
            .append("modelName", getModelName())
            .append("baseUrl", getBaseUrl())
            .append("apiKey", "******") // 不打印真实 API Key
            .append("isDefault", getIsDefault())
            .append("status", getStatus())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
