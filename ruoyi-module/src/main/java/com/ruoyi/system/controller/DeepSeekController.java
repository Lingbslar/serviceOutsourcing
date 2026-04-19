package com.ruoyi.system.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.DeepSeekService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import okhttp3.Call;
import okhttp3.Response;
import com.ruoyi.common.annotation.Log; // 导入日志注解
import com.ruoyi.common.enums.BusinessType; // 导入业务类型枚举
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/system/deepseek")
@Tag(name = "DeepSeek AI对话", description = "提供基于 DeepSeek 的单次、多轮及流式对话功能")
// 整个模块的访问权限，通常用于模块展示或基础功能访问
@PreAuthorize("@ss.hasPermi('system:deepseek:list')")
public class DeepSeekController extends BaseController {

    @Autowired
    private DeepSeekService deepSeekService;

    /**
     * 单次对话接口
     */
    @PreAuthorize("@ss.hasPermi('system:deepseek:chat')") // 授予单次聊天的权限
    @Log(title = "DeepSeek AI对话", businessType = BusinessType.OTHER) // 记录非CRUD操作日志
    @PostMapping("/chat")
    @Operation(summary = "单次对话接口", description = "向大模型发送单条消息并获取即时响应")
    public AjaxResult chat(@Parameter(description = "对话消息内容", required = true) @RequestParam String message, 
                           @Parameter(description = "模型名称") @RequestParam(required = false) String model,
                           @Parameter(description = "API基础地址") @RequestParam(required = false) String baseUrl,
                           @Parameter(description = "API密钥") @RequestParam(required = false) String apiKey) {
        try {
            String response = deepSeekService.chatCompletion(message, model, baseUrl, apiKey);
            return AjaxResult.success("操作成功", response);
        } catch (IOException e) {
            logger.error("DeepSeek API调用失败", e);
            return AjaxResult.error("AI服务调用失败: " + e.getMessage());
        }
    }

    /**
     * 多轮对话接口
     */
    @PreAuthorize("@ss.hasPermi('system:deepseek:multichat')") // 授予多轮聊天的权限
    @Log(title = "DeepSeek AI多轮对话", businessType = BusinessType.OTHER)
    @PostMapping("/multiChat")
    @Operation(summary = "多轮对话接口", description = "带历史记录的对话接口，维持对话上下文")
    public AjaxResult multiChat(@RequestBody MultiChatRequest request) {
        try {
            String response = deepSeekService.chatCompletion(request.getMessage(), request.getHistory(), request.getModel(), request.getBaseUrl(), request.getApiKey());
            return AjaxResult.success("操作成功", response);
        } catch (IOException e) {
            logger.error("DeepSeek API调用失败", e);
            return AjaxResult.error("AI服务调用失败: " + e.getMessage());
        }
    }

    /**
     * 流式对话接口（SSE）
     * 注：流式接口不记录操作日志，因为涉及到长时间连接和大量数据传输，通常只做权限控制。
     */
    // @PreAuthorize("@ss.hasPermi('system:deepseek:stream')") // 暂时注释权限校验以排除权限配置干扰
    @RequestMapping(value = "/streamChat", method = {RequestMethod.GET, RequestMethod.POST}, produces = "text/event-stream;charset=UTF-8")
    @Operation(summary = "流式对话接口 (SSE)", description = "以 Server-Sent Events 方式返回大模型生成的文本流")
    public SseEmitter streamChat(@RequestBody(required = false) MultiChatRequest postRequest,
                                 @Parameter(description = "对话消息内容") @RequestParam(required = false) String message, 
                                 @Parameter(description = "JSON格式的历史记录") @RequestParam(required = false) String historyJson,
                                 @Parameter(description = "模型名称") @RequestParam(required = false) String model,
                                 @Parameter(description = "API基础地址") @RequestParam(required = false) String baseUrl,
                                 @Parameter(description = "API密钥") @RequestParam(required = false) String apiKey) {
        
        System.out.println(">>> 收到流式对话请求: message=" + (postRequest != null ? postRequest.getMessage() : message));
        
        String finalMessage = message;
        List<Map<String, String>> history = null;
        String finalModel = model;
        String finalBaseUrl = baseUrl;
        String finalApiKey = apiKey;

        // 如果是 POST 请求，从 RequestBody 获取参数
        if (postRequest != null) {
            finalMessage = postRequest.getMessage();
            history = postRequest.getHistory();
            finalModel = postRequest.getModel();
            finalBaseUrl = postRequest.getBaseUrl();
            finalApiKey = postRequest.getApiKey();
        } else if (historyJson != null && !historyJson.trim().isEmpty()) {
            // 如果是 GET 请求并带了 historyJson
            try {
                history = com.alibaba.fastjson2.JSON.parseObject(historyJson, new com.alibaba.fastjson2.TypeReference<List<Map<String, String>>>(){});
            } catch (Exception e) {
                logger.error("解析历史记录失败", e);
            }
        }
        
        // 设置更长的超时时间 (10分钟) 以防大模型生成缓慢
        SseEmitter emitter = new SseEmitter(600000L);

        deepSeekService.streamChatCompletion(finalMessage, history, finalModel, finalBaseUrl, finalApiKey, new okhttp3.Callback() {
            @Override
            public void onResponse(Call call, Response okhttpResponse) throws IOException {
                if (okhttpResponse.isSuccessful()) {
                    java.io.BufferedReader reader = new java.io.BufferedReader(
                            new java.io.InputStreamReader(okhttpResponse.body().byteStream()));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.startsWith("data: ")) {
                            String data = line.substring(6);
                            if (!"[DONE]".equals(data)) {
                                try {
                                    emitter.send(data);
                                } catch (IOException e) {
                                    emitter.completeWithError(e);
                                    return;
                                }
                            }
                        }
                    }
                    try {
                        emitter.send("[DONE]");
                    } catch (IOException e) {
                        // ignore
                    }
                    emitter.complete();
                } else {
                    emitter.completeWithError(new RuntimeException("API Response not successful: " + okhttpResponse.code()));
                }
            }

            @Override
            public void onFailure(Call call, IOException e) {
                logger.error("流式请求失败", e);
                try {
                    emitter.send(SseEmitter.event().data("{\"error\": \"" + e.getMessage() + "\"}"));
                } catch (IOException ioException) {
                    // ignore
                }
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    // 请求参数类
    @Schema(description = "多轮对话请求实体")
    public static class MultiChatRequest implements Serializable { // 建议实现 Serializable
        @Schema(description = "当前发送的消息内容", required = true)
        private String message;
        @Schema(description = "历史对话上下文")
        private List<Map<String, String>> history;
        @Schema(description = "指定使用的模型名称")
        private String model;
        @Schema(description = "覆盖默认的API基础地址")
        private String baseUrl;
        @Schema(description = "覆盖默认的API密钥")
        private String apiKey;

        // getter and setter
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public List<Map<String, String>> getHistory() { return history; }
        public void setHistory(List<Map<String, String>> history) { this.history = history; }

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    }
}