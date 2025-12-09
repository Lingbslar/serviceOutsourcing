package com.ruoyi.system.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.framework.config.DeepSeekConfig;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit; // 导入 TimeUnit

@Service
public class DeepSeekService {

    @Autowired
    private DeepSeekConfig deepSeekConfig;

    // 原始注入的 OkHttpClient 保持不变
    @Autowired
    private OkHttpClient okHttpClient;

    // **【修改部分 1】：创建并配置一个新的 OkHttpClient 实例，超时为 1 分钟**
    private final OkHttpClient customOkHttpClient;

    public DeepSeekService() {
        // 创建一个单独配置的 OkHttpClient 实例
        this.customOkHttpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.MINUTES)
                .readTimeout(30, TimeUnit.MINUTES)
                .writeTimeout(30, TimeUnit.MINUTES)
                .callTimeout(30, TimeUnit.MINUTES)
                // 使用默认或注入的 OkHttpClient 的连接池、Dispatcher等，确保资源共享（如果可能）
                // 简洁起见，这里只设置超时，使用独立的实例
                .build();
    }

    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");

    /**
     * 构建 DeepSeek API 消息列表的通用方法 (仅支持纯文本)
     * ... (buildMessages 方法内容不变)
     */
    private List<Map<String, String>> buildMessages(String message, List<Map<String, String>> history) {
        List<Map<String, String>> messages = new ArrayList<>();

        // 添加系统消息（可选）
        Map<String, String> systemMessage = new HashMap<>();
        systemMessage.put("role", "system");
        systemMessage.put("content", "你是一个有帮助的助手。");
        messages.add(systemMessage);

        // 添加历史消息
        if (history != null && !history.isEmpty()) {
            messages.addAll(history);
        }

        // 添加当前用户消息
        Map<String, String> userMessage = new HashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", message);
        messages.add(userMessage);

        return messages;
    }

    /**
     * 调用DeepSeek API进行对话
     */
    public String chatCompletion(String message) throws IOException {
        return chatCompletion(message, null);
    }

    /**
     * 带对话历史的聊天
     */
    public String chatCompletion(String message, List<Map<String, String>> history) throws IOException {

        List<Map<String, String>> messages = buildMessages(message, history);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", deepSeekConfig.getModel());
        requestBody.put("messages", messages);
        requestBody.put("stream", false);
        requestBody.put("max_tokens", 2000);
        requestBody.put("temperature", 0.7);

        String jsonBody = JSON.toJSONString(requestBody);
        RequestBody body = RequestBody.create(JSON_MEDIA_TYPE, jsonBody);

        Request request = new Request.Builder()
                .url(deepSeekConfig.getBaseUrl() + "/chat/completions")
                .header("Authorization", "Bearer " + deepSeekConfig.getKey())
                .header("Content-Type", "application/json")
                .post(body)
                .build();

        // **【修改部分 2】：使用 customOkHttpClient 执行调用**
        try (Response response = customOkHttpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Unexpected code " + response + ", body: " + response.body().string());
            }

            String responseBody = response.body().string();
            JSONObject jsonResponse = JSON.parseObject(responseBody);

            return jsonResponse.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");
        }
    }

    /**
     * 流式对话（适用于WebSocket或SSE）
     */
    public void streamChatCompletion(String message,
                                     List<Map<String, String>> history,
                                     Callback callback) {

        List<Map<String, String>> messages = buildMessages(message, history);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", deepSeekConfig.getModel());
        requestBody.put("stream", true);
        requestBody.put("messages", messages);

        String jsonBody = JSON.toJSONString(requestBody);
        RequestBody body = RequestBody.create(JSON_MEDIA_TYPE, jsonBody);

        Request request = new Request.Builder()
                .url(deepSeekConfig.getBaseUrl() + "/chat/completions")
                .header("Authorization", "Bearer " + deepSeekConfig.getKey())
                .post(body)
                .build();

        // **【修改部分 3】：使用 customOkHttpClient 执行流式调用**
        customOkHttpClient.newCall(request).enqueue(callback);
    }
}