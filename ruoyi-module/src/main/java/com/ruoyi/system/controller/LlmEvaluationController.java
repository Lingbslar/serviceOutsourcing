package com.ruoyi.system.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.domain.LlmEvaluationResponse;
import com.ruoyi.system.service.ILlmEvaluationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

// 导入权限和日志注解
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;

/**
 * 大模型评测控制器
 * 负责处理前端请求，触发AI对特定问题的回答生成流程。
 */
@RestController
@RequestMapping("/system/llm/evaluation")
@Tag(name = "大模型评测", description = "大模型评测相关接口，支持 AI 回答生成")
// 1. 模块访问权限控制：用户需要 'system:llm:evaluation:list' 权限才能访问此模块的接口
@PreAuthorize("@ss.hasPermi('system:llm:evaluation:list')")
public class LlmEvaluationController extends BaseController {

    @Autowired
    private ILlmEvaluationService llmEvaluationService;

    /**
     * 接口路径: /system/llm/evaluation/generateAnswer
     * 功能: 根据问题ID，提取文档和问题内容，调用大模型生成短回答和长回答。
     *
     * @param questionId 待评测问题的ID
     * @return 包含AI生成的短回答、长回答以及用于生成回答的Prompt内容的AjaxResult
     */
    // 2. 接口操作权限控制：用户需要 'system:llm:evaluation:generateAnswer' 权限才能执行此操作
    @PreAuthorize("@ss.hasPermi('system:llm:evaluation:generateAnswer')")
    // 3. 操作日志记录：记录用户执行 AI 评测生成操作
    @Log(title = "AI评测生成", businessType = BusinessType.OTHER)
    @GetMapping("/generateAnswer")
    @Operation(summary = "根据问题ID生成AI回答", description = "提取文档和问题内容，调用大模型生成短回答和长回答")
    public AjaxResult generateAnswer(
            @Parameter(description = "待评测问题的ID", required = true) @RequestParam Long questionId,
            @Parameter(description = "模型名称") @RequestParam(required = false) String model,
            @Parameter(description = "API基础地址") @RequestParam(required = false) String baseUrl,
            @Parameter(description = "API密钥") @RequestParam(required = false) String apiKey) {
        try {
            LlmEvaluationResponse response = llmEvaluationService.evaluateQuestion(questionId, model, baseUrl, apiKey);

            // 2. 成功返回，数据部分包含 LlmEvaluationResponse 对象
            // 前端接收到后，可以通过 data.shortAnswer, data.longAnswer, data.shortPrompt 和 data.longPrompt 获取对应结果
            return AjaxResult.success("AI回答生成成功，Prompt已包含在响应中", response);

        } catch (IllegalArgumentException e) {
            // 处理业务异常（例如：未找到问题ID）
            logger.error("评测问题数据错误: {}", e.getMessage());
            return AjaxResult.error(e.getMessage());
        } catch (Exception e) {
            // 处理系统或API调用异常
            logger.error("AI回答生成失败，系统异常: {}", e.getMessage());
            return AjaxResult.error("AI服务处理异常，请联系管理员。");
        }
    }
}