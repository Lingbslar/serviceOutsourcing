package com.ruoyi.system.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.system.service.ILlmPromptOptimizationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Prompt 优化与评测接口
 * 提供 LLM Prompt 的自动优化和多轮评测功能。
 */
@RestController
@RequestMapping("/llm/prompt/optimization")
public class LlmPromptOptimizationController {
    // 假设 RuoYi 的 Controller 需要继承 BaseController，这里省略具体继承，仅保留核心逻辑。

    @Autowired
    private ILlmPromptOptimizationService llmPromptOptimizationService;

    /**
     * 定义用于接收 JSON 请求体的内部类
     * 对应JSON格式：{"questionId": 123, "initialPrompt": "你的初始指令"}
     */
    private static class PromptOptimizationRequest implements Serializable {
        private Long questionId;
        private String initialPrompt;

        // Getters and Setters
        public Long getQuestionId() { return questionId; }
        public void setQuestionId(Long questionId) { this.questionId = questionId; }
        public String getInitialPrompt() { return initialPrompt; }
        public void setInitialPrompt(String initialPrompt) { this.initialPrompt = initialPrompt; }
    }

    /**
     * 对指定评测问题启动 Prompt 优化流程
     * URL: /llm/prompt/optimization/optimize
     * 方法: POST
     *
     * @param request 包含 questionId 和 initialPrompt 的请求体
     * @return 优化结果，返回标准的 RuoYi JSON 结构
     */
    @PostMapping("/optimize")
    public Map<String, Object> optimizePrompt(@RequestBody PromptOptimizationRequest request) {
        // 使用 Map 来模拟 RuoYi 的 AjaxResult 结构
        Map<String, Object> response = new HashMap<>();

        if (request.getQuestionId() == null || request.getInitialPrompt() == null || request.getInitialPrompt().isEmpty()) {
            response.put("code", 500);
            response.put("msg", "请求参数 questionId 和 initialPrompt 不能为空");
            return response;
        }

        try {
            // 调用业务服务进行 Prompt 优化和多轮评测
            Map<String, Object> result = llmPromptOptimizationService.optimizePrompt(
                    request.getQuestionId(),
                    request.getInitialPrompt()
            );

            // 成功响应
            response.put("code", 200);
            response.put("msg", "Prompt 优化评测流程启动成功并完成。");
            response.put("data", result);

        } catch (IllegalArgumentException e) {
            // 处理参数相关的业务异常，如问题 ID 不存在
            response.put("code", 500);
            response.put("msg", "业务参数错误: " + e.getMessage());
        } catch (Exception e) {
            // 处理其他系统或服务调用异常
            response.put("code", 500);
            response.put("msg", "Prompt 优化过程中发生系统错误: " + e.getMessage());
            e.printStackTrace();
        }

        return response;
    }
}
