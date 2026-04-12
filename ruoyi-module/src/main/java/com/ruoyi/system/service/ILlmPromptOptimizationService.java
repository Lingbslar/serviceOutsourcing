package com.ruoyi.system.service;


import java.util.Map;

/**
 * 大模型Prompt优化与自评测服务接口
 * 提供了Prompt的迭代优化、多次评测和结果记录。
 */
public interface ILlmPromptOptimizationService {

    /**
     * 对指定问题进行Prompt优化和多轮评测。
     * 1. 生成多个候选Prompt。
     * 2. 对每个Prompt进行初始评测（Optimization_Trial）。
     * 3. 选出最佳Prompt。
     * 4. 对最佳Prompt进行多次重复评测（Final_ReEval）以获取稳定分数。
     *
     * @param questionId 待评测问题的ID
     * @param initialPrompt 初始 Prompt模板
     * @return 包含优化历史和最终稳定得分的结果Map
     * @throws Exception 如果操作失败
     */
    Map<String, Object> optimizePrompt(Long questionId, String initialPrompt, String model, String baseUrl, String apiKey) throws Exception;
}