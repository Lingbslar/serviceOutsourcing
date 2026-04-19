package com.ruoyi.system.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.ILlmPromptOptimizationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;

// 导入权限和日志注解
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;

import java.io.Serializable;
import java.util.Map;

/**
 * Prompt 优化与评测接口
 * 提供 LLM Prompt 的自动优化和多轮评测功能。
 */
@RestController
@RequestMapping("/llm/prompt/optimization")
@Tag(name = "Prompt 优化与评测", description = "提供 LLM Prompt 的自动优化和多轮评测功能接口")
// 1. 继承 BaseController
// 2. 模块访问权限控制：用户需要 'system:llm:optimization:list' 权限才能访问此模块的接口
@PreAuthorize("@ss.hasPermi('system:llm:optimization:list')")
public class LlmPromptOptimizationController extends BaseController {

    @Autowired
    private ILlmPromptOptimizationService llmPromptOptimizationService;

    /**
     * 定义用于接收 JSON 请求体的内部类
     * 对应JSON格式：{"questionId": 123, "initialPrompt": "你的初始指令"}
     */
    @Schema(description = "Prompt 优化请求实体")
    private static class PromptOptimizationRequest implements Serializable {
        @Schema(description = "评测问题ID", required = true)
        private Long questionId;
        @Schema(description = "初始 Prompt", required = true)
        private String initialPrompt;
        @Schema(description = "模型名称")
        private String model;
        @Schema(description = "API 基础地址")
        private String baseUrl;
        @Schema(description = "API 密钥")
        private String apiKey;

        // Getters and Setters
        public Long getQuestionId() { return questionId; }
        public void setQuestionId(Long questionId) { this.questionId = questionId; }
        public String getInitialPrompt() { return initialPrompt; }
        public void setInitialPrompt(String initialPrompt) { this.initialPrompt = initialPrompt; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    }

    /**
     * 对指定评测问题启动 Prompt 优化流程
     * URL: /llm/prompt/optimization/optimize
     * 方法: POST
     *
     * @param request 包含 questionId 和 initialPrompt 的请求体
     * @return 优化结果，返回标准的 RuoYi JSON 结构
     */
    // 3. 接口操作权限控制：用户需要 'system:llm:optimization:optimize' 权限才能执行此操作
    @PreAuthorize("@ss.hasPermi('system:llm:optimization:optimize')")
    // 4. 操作日志记录：记录用户执行 Prompt 优化操作
    @Log(title = "Prompt自动优化", businessType = BusinessType.OTHER)
    @PostMapping("/optimize")
    @Operation(summary = "启动 Prompt 优化流程", description = "对指定评测问题进行多轮迭代优化，返回优化后的 Prompt 及历史得分")
    public AjaxResult optimizePrompt(@RequestBody PromptOptimizationRequest request) {
        // 使用 RuoYi 标准的 AjaxResult 作为返回类型

        if (request.getQuestionId() == null || request.getInitialPrompt() == null || request.getInitialPrompt().isEmpty()) {
            return AjaxResult.error("请求参数 questionId 和 initialPrompt 不能为空");
        }

        try {
            // 调用业务服务进行 Prompt 优化和多轮评测
            Map<String, Object> result = llmPromptOptimizationService.optimizePrompt(
                    request.getQuestionId(),
                    request.getInitialPrompt(),
                    request.getModel(),
                    request.getBaseUrl(),
                    request.getApiKey()
            );

            // 成功响应
            return AjaxResult.success("Prompt 优化评测流程启动成功并完成。", result);

        } catch (IllegalArgumentException e) {
            // 处理参数相关的业务异常，如问题 ID 不存在
            logger.error("Prompt 优化业务参数错误: {}", e.getMessage());
            return AjaxResult.error("业务参数错误: " + e.getMessage());
        } catch (Exception e) {
            // 处理其他系统或服务调用异常
            logger.error("Prompt 优化过程中发生系统错误: {}", e.getMessage());
            // 记录异常堆栈信息
            e.printStackTrace();
            return AjaxResult.error("Prompt 优化过程中发生系统错误，请联系管理员。");
        }
    }
}