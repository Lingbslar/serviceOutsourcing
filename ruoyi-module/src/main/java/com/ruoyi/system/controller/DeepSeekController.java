package com.ruoyi.system.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.DeepSeekService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import okhttp3.Call;
import okhttp3.Response;

import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/deepseek")
public class DeepSeekController extends BaseController {

    @Autowired
    private DeepSeekService deepSeekService;

    /**
     * 单次对话接口
     */
    @PostMapping("/chat")
    public AjaxResult chat(@RequestParam String message) {
        try {
            String response = deepSeekService.chatCompletion(message);
            return AjaxResult.success("操作成功", response);
        } catch (IOException e) {
            logger.error("DeepSeek API调用失败", e);
            return AjaxResult.error("AI服务调用失败: " + e.getMessage());
        }
    }

    /**
     * 多轮对话接口
     */
    @PostMapping("/multiChat")
    public AjaxResult multiChat(@RequestBody MultiChatRequest request) {
        try {
            String response = deepSeekService.chatCompletion(request.getMessage(), request.getHistory());
            return AjaxResult.success("操作成功", response);
        } catch (IOException e) {
            logger.error("DeepSeek API调用失败", e);
            return AjaxResult.error("AI服务调用失败: " + e.getMessage());
        }
    }

    /**
     * 流式对话接口（SSE）
     */
    @GetMapping(value = "/streamChat", produces = "text/event-stream;charset=UTF-8")
    public void streamChat(@RequestParam String message,
                           HttpServletResponse response) throws IOException {

        response.setContentType("text/event-stream");
        response.setCharacterEncoding("UTF-8");

        PrintWriter writer = response.getWriter();

        deepSeekService.streamChatCompletion(message, null, new okhttp3.Callback() {
            @Override
            public void onResponse(Call call, Response okhttpResponse) throws IOException {
                if (okhttpResponse.isSuccessful()) {
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(okhttpResponse.body().byteStream()));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.startsWith("data: ")) {
                            String data = line.substring(6);
                            if (!"[DONE]".equals(data)) {
                                writer.write("data: " + data + "\n\n");
                                writer.flush();
                            }
                        }
                    }
                    writer.write("data: [DONE]\n\n");
                    writer.flush();
                }
                writer.close();
            }

            @Override
            public void onFailure(Call call, IOException e) {
                logger.error("流式请求失败", e);
                writer.write("data: {\"error\": \"" + e.getMessage() + "\"}\n\n");
                writer.flush();
                writer.close();
            }
        });
    }

    // 请求参数类
    public static class MultiChatRequest {
        private String message;
        private List<Map<String, String>> history;

        // getter and setter
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public List<Map<String, String>> getHistory() { return history; }
        public void setHistory(List<Map<String, String>> history) { this.history = history; }
    }
}