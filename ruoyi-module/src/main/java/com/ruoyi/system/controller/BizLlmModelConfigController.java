package com.ruoyi.system.controller;

import java.util.List;
import javax.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.BizLlmModelConfig;
import com.ruoyi.system.service.IBizLlmModelConfigService;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 大模型接口配置Controller
 *
 * @author ruoyi
 * @date 2026-04-19
 */
@RestController
@RequestMapping("/system/modelConfig")
@Tag(name = "大模型接口配置", description = "管理 LLM API 节点、模型名称、API Key 等配置信息")
public class BizLlmModelConfigController extends BaseController
{
    @Autowired
    private IBizLlmModelConfigService bizLlmModelConfigService;

    /**
     * 查询大模型接口配置列表（API Key 已脱敏）
     */
    @PreAuthorize("@ss.hasPermi('system:modelConfig:list')")
    @GetMapping("/list")
    @Operation(summary = "查询配置列表", description = "获取所有大模型接口配置，API Key 已脱敏处理")
    public TableDataInfo list(BizLlmModelConfig bizLlmModelConfig)
    {
        startPage();
        List<BizLlmModelConfig> list = bizLlmModelConfigService.selectBizLlmModelConfigList(bizLlmModelConfig);
        return getDataTable(list);
    }

    /**
     * 查询大模型接口配置列表（API Key 明文，仅供内部 API 调用，如评测/对话选择模型时）
     * 权限要求更高，只有拥有 use 权限的用户才能获取真实 Key
     */
    @PreAuthorize("@ss.hasPermi('system:modelConfig:use')")
    @GetMapping("/listDecrypted")
    @Operation(summary = "查询配置列表(含明文Key)", description = "供评测/对话模块选择模型节点时使用，API Key 为明文")
    public AjaxResult listDecrypted(BizLlmModelConfig bizLlmModelConfig)
    {
        List<BizLlmModelConfig> list = bizLlmModelConfigService.selectBizLlmModelConfigListDecrypted(bizLlmModelConfig);
        return success(list);
    }

    /**
     * 获取大模型接口配置详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:modelConfig:query')")
    @GetMapping(value = "/{configId}")
    @Operation(summary = "获取配置详情", description = "根据配置ID查询详情，API Key 已解密")
    public AjaxResult getInfo(@PathVariable("configId") Long configId)
    {
        BizLlmModelConfig config = bizLlmModelConfigService.selectBizLlmModelConfigByConfigId(configId);
        // 返回给前端时脱敏
        if (config != null && config.getApiKey() != null)
        {
            String key = config.getApiKey();
            if (key.length() > 8)
            {
                config.setApiKey(key.substring(0, 4) + "******" + key.substring(key.length() - 4));
            }
            else
            {
                config.setApiKey("******");
            }
        }
        return success(config);
    }

    /**
     * 新增大模型接口配置
     */
    @PreAuthorize("@ss.hasPermi('system:modelConfig:add')")
    @Log(title = "大模型接口配置", businessType = BusinessType.INSERT)
    @PostMapping
    @Operation(summary = "新增配置", description = "添加新的大模型接口配置，API Key 将被加密存储")
    public AjaxResult add(@RequestBody BizLlmModelConfig bizLlmModelConfig)
    {
        return toAjax(bizLlmModelConfigService.insertBizLlmModelConfig(bizLlmModelConfig));
    }

    /**
     * 修改大模型接口配置
     */
    @PreAuthorize("@ss.hasPermi('system:modelConfig:edit')")
    @Log(title = "大模型接口配置", businessType = BusinessType.UPDATE)
    @PutMapping
    @Operation(summary = "修改配置", description = "更新大模型接口配置。若 API Key 未修改（传入掩码），则不更新该字段")
    public AjaxResult edit(@RequestBody BizLlmModelConfig bizLlmModelConfig)
    {
        return toAjax(bizLlmModelConfigService.updateBizLlmModelConfig(bizLlmModelConfig));
    }

    /**
     * 删除大模型接口配置
     */
    @PreAuthorize("@ss.hasPermi('system:modelConfig:remove')")
    @Log(title = "大模型接口配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{configIds}")
    @Operation(summary = "删除配置", description = "批量软删除大模型接口配置")
    public AjaxResult remove(@PathVariable Long[] configIds)
    {
        return toAjax(bizLlmModelConfigService.deleteBizLlmModelConfigByConfigIds(configIds));
    }
}
