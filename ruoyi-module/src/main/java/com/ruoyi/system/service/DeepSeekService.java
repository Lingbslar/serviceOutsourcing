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

    // 假设此 OkHttpClient 是通过配置类注入的，且已设置较长超时
    @Autowired
    private OkHttpClient okHttpClient;

    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");

    /**
     * 构建 DeepSeek API 消息列表的通用方法 (仅支持纯文本)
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
     * 调用DeepSeek API进行对话 (兼容旧代码)
     */
    public String chatCompletion(String message) throws IOException {
        return chatCompletion(message, null, null, null, null);
    }

    /**
     * 调用DeepSeek API进行对话 (兼容旧代码)
     */
    public String chatCompletion(String message, String model) throws IOException {
        return chatCompletion(message, null, model, null, null);
    }

    /**
     * 调用DeepSeek API进行对话 (单次/多轮)
     */
    public String chatCompletion(String message, String model, String baseUrl, String apiKey) throws IOException {
        return chatCompletion(message, null, model, baseUrl, apiKey);
    }

    /**
     * 带对话历史的聊天
     */
    public String chatCompletion(String message, List<Map<String, String>> history, String model, String baseUrl, String apiKey) throws IOException {

        List<Map<String, String>> messages = buildMessages(message, history);

        Map<String, Object> requestBody = new HashMap<>();
        String targetModel = (model == null || model.trim().isEmpty()) ? deepSeekConfig.getModel() : model;
        requestBody.put("model", targetModel);
        requestBody.put("messages", messages);
        requestBody.put("stream", false);
        requestBody.put("max_tokens", 5000);
        requestBody.put("temperature", 0.7);

        String jsonBody = JSON.toJSONString(requestBody);
        RequestBody body = RequestBody.create(JSON_MEDIA_TYPE, jsonBody);

        String targetBaseUrl = (baseUrl == null || baseUrl.trim().isEmpty()) ? deepSeekConfig.getBaseUrl() : baseUrl;
        String targetApiKey = (apiKey == null || apiKey.trim().isEmpty()) ? deepSeekConfig.getKey() : apiKey;

        Request request = new Request.Builder()
                .url(targetBaseUrl + "/chat/completions")
                .header("Authorization", "Bearer " + targetApiKey)
                .header("Content-Type", "application/json")
                .post(body)
                .build();

        // 使用注入的 okHttpClient 执行调用
        try (Response response = okHttpClient.newCall(request).execute()) {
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
     * 流式对话（适用于SSE）
     * 核心：直接使用注入的 okHttpClient 进行异步调用
     */
    public void streamChatCompletion(String message,
                                     List<Map<String, String>> history,
                                     String model,
                                     String baseUrl,
                                     String apiKey,
                                     Callback callback) {

        List<Map<String, String>> messages = buildMessages(message, history);

        Map<String, Object> requestBody = new HashMap<>();
        String targetModel = (model == null || model.trim().isEmpty()) ? deepSeekConfig.getModel() : model;
        requestBody.put("model", targetModel);
        requestBody.put("stream", true);
        requestBody.put("messages", messages);

        String jsonBody = JSON.toJSONString(requestBody);
        RequestBody body = RequestBody.create(JSON_MEDIA_TYPE, jsonBody);

        String targetBaseUrl = (baseUrl == null || baseUrl.trim().isEmpty()) ? deepSeekConfig.getBaseUrl() : baseUrl;
        String targetApiKey = (apiKey == null || apiKey.trim().isEmpty()) ? deepSeekConfig.getKey() : apiKey;

        Request request = new Request.Builder()
                .url(targetBaseUrl + "/chat/completions")
                .header("Authorization", "Bearer " + targetApiKey)
                .post(body)
                .build();

        // 使用注入的 okHttpClient 执行流式调用，并将回调函数传递给 Controller 处理响应
        okHttpClient.newCall(request).enqueue(callback);
    }
}