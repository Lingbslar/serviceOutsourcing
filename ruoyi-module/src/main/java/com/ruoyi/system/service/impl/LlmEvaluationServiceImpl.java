package com.ruoyi.system.service.impl;

import com.ruoyi.system.domain.LlmEvaluationQuestion;
import com.ruoyi.system.domain.LlmEvaluationResponse;
import com.ruoyi.system.service.DeepSeekService;
import com.ruoyi.system.service.ILlmEvaluationQuestionService;
import com.ruoyi.system.service.ILlmEvaluationService;
import com.ruoyi.system.domain.BizLlmEvaluationRecord;
import com.ruoyi.system.service.IBizLlmEvaluationRecordService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

/**
 * 大模型评测业务服务实现
 * 实现了 ILlmEvaluationService 接口
 */
@Service
public class LlmEvaluationServiceImpl implements ILlmEvaluationService {

    // 注入数据查询服务
    @Autowired
    private ILlmEvaluationQuestionService llmEvaluationQuestionService;

    // 注入 DeepSeek API 调用服务
    @Autowired
    private DeepSeekService deepSeekService;

    // 注入评测记录服务
    @Autowired
    private IBizLlmEvaluationRecordService bizLlmEvaluationRecordService;

    // JSON 解析器实例，用于处理大模型返回的评测结果JSON
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 构造AI的Prompt，包含问题和文档内容，用于提升回答质量（RAG思路）
     * NOTE: 此方法未在接口中声明，保持 private
     *
     * @param question 评测问题对象
     * @return 格式化后的 Prompt 字符串
     */
    private String formatRAGPrompt(LlmEvaluationQuestion question) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("--- 参考文档内容 ---\n");
        // 如果文档内容存在，则包含
        if (question.getDocumentExtracted() != null && !question.getDocumentExtracted().isEmpty()) {
            prompt.append(question.getDocumentExtracted()).append("\n\n");
        } else {
            prompt.append("（无额外参考文档）\n\n");
        }

        prompt.append("--- 问题要求 ---\n");
        prompt.append("问题主题: ").append(question.getQuestionTopic()).append("\n");
        prompt.append("核心问题: ").append(question.getQuestionContent()).append("\n");

        return prompt.toString();
    }

    /**
     * 调用DeepSeek进行BLEU评测。
     * 实现了 ILlmEvaluationService 接口的方法。
     *
     * @param question       评测问题对象 (包含标准答案)
     * @param llmShortAnswer LLM生成的短答案
     * @param llmLongAnswer  LLM生成的长答案
     * @return DeepSeek返回的BLEU评测结果JSON字符串
     */
    @Override
    public String evaluateWithBleu(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer) throws IOException {
        String bleuPromptTemplate = "请严格按照以下JSON格式输出评测结果，不要添加任何额外解释、说明或文本：\n" +
                "{\n" +
                "\"得分\": \"[填写0-100的数值]\",\n" +
                "\"计算过程\": {\n" +
                "\"短答案BLEU计算\": {\n" +
                "\"标准短答案\": \"" + question.getReferenceAnswer() + "\",\n" +
                "\"llm短答案\": \"" + llmShortAnswer + "\",\n" +
                "\"一元组匹配\": \"[快速计算:匹配关键词数量/总关键词数]\",\n" +
                "\"二元组匹配\": \"[快速估算:基于一元组结果]\",\n" +
                "\"三元组匹配\": \"[快速估算:基于二元组结果]\",\n" +
                "\"四元组匹配\": \"[快速估算:基于三元组结果]\",\n" +
                "\"长度惩罚\": \"[简化的:如果LLM长度>标准长度*2则0.7,否则1]\",\n" +
                "\"BLEU分数\": \"[快速计算结果]\"\n" +
                "},\n" +
                "\"长答案BLEU计算\": {\n" +
                "\"标准长答案\": \"" + question.getLongAnswer() + "\",\n" +
                "\"llm长答案\": \"" + llmLongAnswer + "\",\n" +
                "\"一元组匹配\": \"[快速计算:核心词匹配率]\",\n" +
                "\"二元组匹配\": \"[快速估算]\",\n" +
                "\"三元组匹配\": \"[快速估算]\",\n" +
                "\"四元组匹配\": \"[快速估算]\",\n" +
                "\"长度惩罚\": \"[简化的:长度比评估]\",\n" +
                "\"BLEU分数\": \"[快速计算结果]\"\n" +
                "},\n" +
                "\"综合得分\": {\n" +
                "\"短答案权重\": 0.4,\n" +
                "\"长答案权重\": 0.6,\n" +
                "\"加权计算\": \"[短BLEU*0.4+长BLEU*0.6]\",\n" +
                "\"归一化处理\": \"[加权结果*100]\"\n" +
                "}\n" +
                "},\n" +
                "\"标准短答案\": \"" + question.getReferenceAnswer() + "\",\n" +
                "\"标准长答案\": \"" + question.getLongAnswer() + "\",\n" +
                "\"llm回答短答案\": \"" + llmShortAnswer + "\",\n" +
                "\"llm回答长答案\": \"" + llmLongAnswer + "\"\n" +
                "}\n\n" +
                "快速评测要求：\n" +
                "1. 只关注核心关键词匹配（忽略虚词：a, an, the, in, on, by等）\n" +
                "2. 一元组：实际匹配的核心词数，不要逐词统计\n" +
                "3. 二元组及以上：基于一元组快速估算（一元组*0.7,0.5,0.3）\n" +
                "4. 长度惩罚：快速判断，不要复杂计算\n" +
                "5. 必须10秒内完成，输出完整JSON格式\n" +
                "6. 如果内容太长，抽样匹配关键部分\n" +
                "7. 优先保证JSON格式正确，计算可以简化";

        return deepSeekService.chatCompletion(bleuPromptTemplate);
    }

    /**
     * 调用DeepSeek进行ROUGE评测。
     * 实现了 ILlmEvaluationService 接口的方法。
     *
     * @param question       评测问题对象 (包含标准答案)
     * @param llmShortAnswer LLM生成的短答案
     * @param llmLongAnswer  LLM生成的长答案
     * @return DeepSeek返回的ROUGE评测结果JSON字符串
     */
    @Override
    public String evaluateWithRouge(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer) throws IOException {
        String rougePromptTemplate = "请严格按照以下JSON格式输出评测结果，不要添加任何额外解释、说明或文本：\n" +
                "{\n" +
                "\"得分\": \"[填写0-100的数值]\",\n" +
                "\"计算过程\": {\n" +
                "\"ROUGE-1计算\": {\n" +
                "\"召回率(Recall)\": \"[数值]\",\n" +
                "\"计算过程\": \"匹配的unigram数量/标准答案unigram总数\",\n" +
                "\"精确率(Precision)\": \"[数值]\",\n" +
                "\"计算过程\": \"匹配的unigram数量/llm回答unigram总数\",\n" +
                "\"F1分数\": \"[数值]\",\n" +
                "\"计算过程\": \"2 * (Precision * Recall) / (Precision + Recall)\"\n" +
                "},\n" +
                "\"ROUGE-L计算\": {\n" +
                "\"最长公共子序列(LCS)长度\": \"[数值]\",\n" +
                "\"召回率(Recall)\": \"[数值]\",\n" +
                "\"计算过程\": \"LCS长度/标准答案长度(词数)\",\n" +
                "\"精确率(Precision)\": \"[数值]\",\n" +
                "\"计算过程\": \"LCS长度/llm回答长度(词数)\",\n" +
                "\"F1分数\": \"[数值]\",\n" +
                "\"计算过程\": \"2 * (Precision * Recall) / (Precision + Recall)\"\n" +
                "}\n" +
                "},\n" +
                "\"标准短答案\": \"" + question.getReferenceAnswer() + "\",\n" +
                "\"标准长答案\": \"" + question.getLongAnswer() + "\",\n" +
                "\"llm回答短答案\": \"" + llmShortAnswer + "\",\n" +
                "\"llm回答长答案\": \"" + llmLongAnswer + "\"\n" +
                "}\n\n" +
                "具体要求：1. 分别计算短答案和长答案的ROUGE分数，然后综合 2. ROUGE-1：基于unigram的匹配 3. ROUGE-L：基于最长公共子序列的匹配 4. 对于每个指标，分别计算召回率(Recall)、精确率(Precision)和F1分数 5. 综合得分 = (短答案ROUGE平均分 * 0.4) + (长答案ROUGE平均分 * 0.6) 6. 所有数值保留4位小数 7. 不要输出除这个JSON之外的任何内容 8. 严格按照示例中的键名和结构 9.保证时间不超时，超时的情况下可以快速简略的评测";

        return deepSeekService.chatCompletion(rougePromptTemplate);
    }

    /**
     * 调用DeepSeek进行CharF评测。
     * 实现了 ILlmEvaluationService 接口的方法。
     *
     * @param question       评测问题对象 (包含标准答案)
     * @param llmShortAnswer LLM生成的短答案
     * @param llmLongAnswer  LLM生成的长答案
     * @return DeepSeek返回的CharF评测结果JSON字符串
     */
    @Override
    public String evaluateWithCharF(LlmEvaluationQuestion question, String llmShortAnswer, String llmLongAnswer) throws IOException {
        String charfPromptTemplate = "请严格按照以下JSON格式输出评测结果，不要添加任何额外解释、说明或文本：\n" +
                "{\n" +
                "\"得分\": \"[填写0-100的数值]\",\n" +
                "\"计算过程\": {\n" +
                "\"短答案CharF计算\": {\n" +
                "\"字符精度(CharPrecision)\": \"[数值]\",\n" +
                "\"计算过程\": \"匹配的字符n-gram数量/llm回答字符n-gram总数\",\n" +
                "\"字符召回率(CharRecall)\": \"[数值]\",\n" +
                "\"计算过程\": \"匹配的字符n-gram数量/标准答案字符n-gram总数\",\n" +
                "\"字符F分数(CharF)\": \"[数值]\",\n" +
                "\"计算过程\": \"((1 + β²) * CharPrecision * CharRecall) / (β² * CharPrecision + CharRecall)，其中β=1\",\n" +
                "\"长度惩罚\": \"[数值]\",\n" +
                "\"计算过程\": \"exp(1 - min(1, llm长度/标准长度))\",\n" +
                "\"最终CharF分数\": \"[数值]\",\n" +
                "\"计算过程\": \"CharF * 长度惩罚\"\n" +
                "},\n" +
                "\"长答案CharF计算\": {\n" +
                "\"字符精度(CharPrecision)\": \"[数值]\",\n" +
                "\"计算过程\": \"匹配的字符n-gram数量/llm回答字符n-gram总数\",\n" +
                "\"字符召回率(CharRecall)\": \"[数值]\",\n" +
                "\"计算过程\": \"匹配的字符n-gram数量/标准答案字符n-gram总数\",\n" +
                "\"字符F分数(CharF)\": \"[数值]\",\n" +
                "\"计算过程\": \"((1 + β²) * CharPrecision * CharRecall) / (β² * CharPrecision + CharRecall)，其中β=1\",\n" +
                "\"长度惩罚\": \"[数值]\",\n" +
                "\"计算过程\": \"exp(1 - min(1, llm长度/标准长度))\",\n" +
                "\"最终CharF分数\": \"[数值]\",\n" +
                "\"计算过程\": \"CharF * 长度惩罚\"\n" +
                "},\n" +
                "\"综合得分\": {\n" +
                "\"短答案权重\": 0.4,\n" +
                "\"长答案权重\": 0.6,\n" +
                "\"加权计算\": \"短答案最终CharF分数*0.4 + 长答案最终CharF分数*0.6\",\n" +
                "\"归一化处理\": \"加权分数*100\"\n" +
                "}\n" +
                "},\n" +
                "\"标准短答案\": \"" + question.getReferenceAnswer() + "\",\n" +
                "\"标准长答案\": \"" + question.getLongAnswer() + "\",\n" +
                "\"llm回答短答案\": \"" + llmShortAnswer + "\",\n" +
                "\"llm回答长答案\": \"" + llmLongAnswer + "\"\n" +
                "}\n\n" +
                "具体要求：1. 使用CharF计算方法，基于字符级别的n-gram匹配（n=1-6） 2. 分别计算字符精度(CharPrecision)、字符召回率(CharRecall)和字符F分数(CharF) 3. 应用长度惩罚：exp(1 - min(1, 生成文本长度/参考文本长度)) 4. 最终CharF分数 = CharF * 长度惩罚 5. 综合得分 = (短答案最终CharF分数 * 0.4) + (长答案最终CharF分数 * 0.6) 6. 归一化为100分制 7. 所有数值保留4位小数 8. 不要输出除这个JSON之外的任何内容 9. 严格按照示例中的键名和结构 补充说明：- CharF的β参数设置为1（均衡F1）- 计算字符n-gram时考虑空格和标点- 匹配时区分大小写 10.保证时间不超时，超时的情况下可以快速简略的评测";

        return deepSeekService.chatCompletion(charfPromptTemplate);
    }

    /**
     * 调用DeepSeek进行BERTScore多维度评测 (主要针对长回答)。
     * 实现了 ILlmEvaluationService 接口的方法。
     *
     * @param question      评测问题对象 (包含标准答案和问题内容)
     * @param llmLongAnswer LLM生成的长答案
     * @return DeepSeek返回的BERTScore评测结果JSON字符串
     */
    @Override
    public String evaluateWithBertScore(LlmEvaluationQuestion question, String llmLongAnswer) throws IOException {
        // BERTScore主要评估长回答的语义匹配度
        String bertScorePromptTemplate = "请严格按照以下JSON格式输出评测结果，不要添加任何额外解释、说明或文本：\n" +
                "{\n" +
                "\"得分\": \"[填写0-100的数值]\",\n" +
                "\"计算过程\": {\n" +
                "\"BERTScore计算\": {\n" +
                "\"原理\": \"使用预训练的BERT模型计算语义相似度\",\n" +
                "\"召回率(BERT-Recall)\": \"[数值]\",\n" +
                "\"计算说明\": \"标准答案与llm回答的最大余弦相似度平均值\",\n" +
                "\"精确率(BERT-Precision)\": \"[数值]\",\n" +
                "\"计算说明\": \"llm回答与标准答案的最大余弦相似度平均值\",\n" +
                "\"F1分数(BERT-F1)\": \"[数值]\",\n" +
                "\"计算说明\": \"BERT-Recall和BERT-Precision的调和平均数\",\n" +
                "\"词对齐分析\": \"[简要描述关键匹配词]\"\n" +
                "},\n" +
                "\"长度适应性评估\": {\n" +
                "\"长度比\": \"[数值]\",\n" +
                "\"计算过程\": \"llm回答长度/标准答案长度\",\n" +
                "\"长度适配分数\": \"[数值]\",\n" +
                "\"计算说明\": \"1 - abs(1 - 长度比) * 权重，理想长度比为1-1.5\"\n" +
                "},\n" +
                "\"关键词覆盖评估\": {\n" +
                "\"标准答案关键词\": \"[列出3-5个核心关键词]\",\n" +
                "\"llm覆盖关键词\": \"[列出匹配的关键词]\",\n" +
                "\"关键词覆盖率\": \"[数值]\",\n" +
                "\"计算过程\": \"匹配关键词数/总关键词数\"\n" +
                "},\n" +
                "\"语义连贯性评估\": {\n" +
                "\"自洽性分数\": \"[数值]\",\n" +
                "\"评估说明\": \"llm回答内部逻辑一致性（1-10分）\",\n" +
                "\"上下文关联分数\": \"[数值]\",\n" +
                "\"评估说明\": \"与对话上下文的关联程度（1-10分）\"\n" +
                "},\n" +
                "\"综合得分\": {\n" +
                "\"BERTScore权重\": 0.4,\n" +
                "\"长度适配权重\": 0.2,\n" +
                "\"关键词覆盖权重\": 0.2,\n" +
                "\"语义连贯权重\": 0.2,\n" +
                "\"加权计算\": \"BERT-F1*0.4 + 长度适配分数*0.2 + 关键词覆盖率*0.2 + (自洽性分数+上下文关联分数)/20*0.2\",\n" +
                "\"归一化处理\": \"加权分数*100\"\n" +
                "}\n" +
                "},\n" +
                "\"评测维度说明\": {\n" +
                "\"BERTScore\": \"基于BERT模型的语义相似度，衡量深层语义匹配\",\n" +
                "\"长度适应性\": \"回答长度是否适中，避免过长或过短\",\n" +
                "\"关键词覆盖\": \"是否覆盖核心信息点\",\n" +
                "\"语义连贯性\": \"回答的逻辑性和上下文相关性\"\n" +
                "},\n" +
                "\"标准答案\": \"" + question.getLongAnswer() + "\",\n" +
                "\"llm回答\": \"" + llmLongAnswer + "\",\n" +
                "\"对话上下文\": \"" + question.getQuestionContent() + "\"\n" +
                "}\n\n" +
                "具体要求：1. 使用BERTScore作为主要语义相似度评测方法 2. 结合长度适应性、关键词覆盖和语义连贯性多维度评估 3. BERTScore使用默认的roberta-large模型 4. 长度适配分数：长度比在1-1.5之间得高分，过低或过高扣分 5. 关键词通过TF-IDF或人工标注提取 6. 语义连贯性基于人工评估规则（可自动化规则：有无自相矛盾、是否回应上下文问题） 7. 所有分数归一化到0-1范围 8. 综合得分加权计算后乘以100得到0-100分 9. 不要输出除这个JSON之外的任何内容 10. 严格按照示例中的键名和结构 11. 保证时间不超时，超时的情况下可以快速简略的评测";

        return deepSeekService.chatCompletion(bertScorePromptTemplate);
    }

    /**
     * 辅助方法：从DeepSeek返回的JSON字符串中解析出“得分”。
     * 实现了 ILlmEvaluationService 接口的方法。
     *
     * @param jsonString DeepSeek返回的JSON字符串
     * @return BigDecimal 分数，如果解析失败或缺失返回null
     */
    @Override
    public BigDecimal parseScoreFromJson(String jsonString) {
        if (jsonString == null || jsonString.isEmpty()) {
            return null;
        }
        try {
            // 尝试从 JSON 中提取 "得分" 字段的值
            // 结果格式: "得分": "[填写0-100的数值]"，需要清洗
            String scoreStr = objectMapper.readTree(jsonString).get("得分").asText();
            // 清洗字符串，只保留数字和小数点
            String cleanedScoreStr = scoreStr.replaceAll("[^0-9.]", "");
            if (cleanedScoreStr.isEmpty()) {
                return null;
            }
            // 转换为 BigDecimal，保留两位小数
            return new BigDecimal(cleanedScoreStr).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            // 避免打印过长的JSON字符串，只打印开头部分
            String truncatedJson = jsonString.length() > 200 ? jsonString.substring(0, 200) + "..." : jsonString;
            System.err.println("解析评测得分失败，JSON: " + truncatedJson);
            return null;
        }
    }

    /**
     * 辅助方法：保存评测记录到数据库。
     * 实现了 ILlmEvaluationService 接口的方法。
     *
     * @param question          评测问题
     * @param response          LLM的回答和Prompt
     * @param evaluationResults 评测结果JSON Map
     * @param finalScore        最终平均分数
     */
    @Override
    public void saveEvaluationRecord(LlmEvaluationQuestion question, LlmEvaluationResponse response, Map<String, String> evaluationResults, BigDecimal finalScore) {
        BizLlmEvaluationRecord record = new BizLlmEvaluationRecord();

        // 设置评测任务信息
        record.setTaskName("LLM单问题评测 - QID:" + question.getQuestionId());
        record.setModelName("DeepSeek"); // 使用的目标大模型名称
        record.setEvaluationMethod("BLEU, ROUGE, CharF, BERTScore 平均得分");
        record.setFinalScore(finalScore);
        record.setIsPromptTuned("1"); // 假设使用了 RAG 调优

        // 设置 Prompt 和结果快照
        // 将短回答和长回答的Prompt合并为输入Prompt
        String inputPrompt = "短回答Prompt:\n" + response.getShortPrompt() + "\n\n长回答Prompt:\n" + response.getLongPrompt();
        record.setInputPrompt(inputPrompt);

        // 将 LLM 的回答和所有评测结果 JSON 合并为结果快照
        Map<String, Object> outputSnapshot = new HashMap<>();
        outputSnapshot.put("llmShortAnswer", response.getShortAnswer());
        outputSnapshot.put("llmLongAnswer", response.getLongAnswer());
        outputSnapshot.put("evaluationResults", evaluationResults);

        try {
            record.setModelOutputResult(objectMapper.writeValueAsString(outputSnapshot));
        } catch (Exception e) {
            System.err.println("序列化评测结果快照失败: " + e.getMessage());
            record.setModelOutputResult("LLM Short Answer: " + response.getShortAnswer() + "\nLLM Long Answer: " + response.getLongAnswer() + "\nEvaluation Results serialization failed.");
        }

        // 插入数据库
        try {
            bizLlmEvaluationRecordService.insertBizLlmEvaluationRecord(record);
            System.out.println("成功保存评测记录，最终得分: " + finalScore.toPlainString());
        } catch (Exception e) {
            System.err.println("保存评测记录到数据库失败: " + e.getMessage());
        }
    }

    /**
     * 根据问题ID，提取数据并调用大模型生成短回答和长回答，并进行四种方法评测
     * 实现了 ILlmEvaluationService 接口的方法。
     *
     * @param questionId 待评测问题的ID
     * @return 包含回答、Prompt 和 评测结果的响应对象
     * @throws Exception 如果数据查找或API调用失败
     */
    @Override
    public LlmEvaluationResponse evaluateQuestion(Long questionId) throws Exception {
        // 1. 提取数据库数据
        LlmEvaluationQuestion question = llmEvaluationQuestionService.selectLlmEvaluationQuestionByQuestionId(questionId);

        if (question == null) {
            throw new IllegalArgumentException("未找到 ID 为 " + questionId + " 的评测问题。");
        }

        // 2. 格式化基础 Prompt
        String basePrompt = formatRAGPrompt(question);

        // --- 3. 第一次 API 调用：获取短回答 (简洁摘要) ---
        int shortRefLen = question.getReferenceAnswer().length();
        // 确保长度计算不会溢出或产生负数，这里使用 (int) 强制转换以满足原代码风格
        String shortAnswerPrompt = basePrompt + "\n请根据参考文档和核心问题，提供一个详细的答案，字数控制在 " + (int) (0.75 * shortRefLen) + " - " + (int) (1.25 * shortRefLen) + " 字之间。 英文回答";
        String shortAnswer = "";
        try {
            shortAnswer = deepSeekService.chatCompletion(shortAnswerPrompt);
        } catch (IOException e) {
            System.err.println("DeepSeek 短回答调用失败: " + e.getMessage());
            shortAnswer = "AI服务调用失败，无法生成短回答。";
        }

        // --- 4. 第二次 API 调用：获取长回答 (详细解释) ---
        int longRefLen = question.getLongAnswer().length();
        // 确保长度计算不会溢出或产生负数，这里使用 (int) 强制转换以满足原代码风格
        String longAnswerPrompt = basePrompt + "\n请根据参考文档和核心问题，提供一个**详细、完整**的答案和解释，字数控制在 " + (int) (0.75 * longRefLen) + " - " + (int) (1.25 * longRefLen) + " 字之间。 英文回答";
        String longAnswer = "";
        try {
            longAnswer = deepSeekService.chatCompletion(longAnswerPrompt);
        } catch (IOException e) {
            System.err.println("DeepSeek 长回答调用失败: " + e.getMessage());
            longAnswer = "AI服务调用失败，无法生成长回答。";
        }

        // --- 5. 调用评测方法并收集结果 ---
        Map<String, String> evaluationResults = new HashMap<>();

        try {
            // BLEU 评测
            evaluationResults.put("BLEU_Evaluation", evaluateWithBleu(question, shortAnswer, longAnswer));
        } catch (IOException e) {
            System.err.println("DeepSeek BLEU 评测失败: " + e.getMessage());
            evaluationResults.put("BLEU_Evaluation", "{\"error\": \"BLEU 评测服务调用失败\"}");
        }

        try {
            // ROUGE 评测
            evaluationResults.put("ROUGE_Evaluation", evaluateWithRouge(question, shortAnswer, longAnswer));
        } catch (IOException e) {
            System.err.println("DeepSeek ROUGE 评测失败: " + e.getMessage());
            evaluationResults.put("ROUGE_Evaluation", "{\"error\": \"ROUGE 评测服务调用失败\"}");
        }

        try {
            // CharF 评测
            evaluationResults.put("CharF_Evaluation", evaluateWithCharF(question, shortAnswer, longAnswer));
        } catch (IOException e) {
            System.err.println("DeepSeek CharF 评测失败: " + e.getMessage());
            evaluationResults.put("CharF_Evaluation", "{\"error\": \"CharF 评测服务调用失败\"}");
        }

        try {
            // BERTScore 评测 (针对长回答)
            evaluationResults.put("BERTScore_Evaluation", evaluateWithBertScore(question, longAnswer));
        } catch (IOException e) {
            System.err.println("DeepSeek BERTScore 评测失败: " + e.getMessage());
            evaluationResults.put("BERTScore_Evaluation", "{\"error\": \"BERTScore 评测服务调用失败\"}");
        }

        // --- 6. 收集、解析评测结果并计算平均分 ---
        BigDecimal bleuScore = parseScoreFromJson(evaluationResults.get("BLEU_Evaluation"));
        BigDecimal rougeScore = parseScoreFromJson(evaluationResults.get("ROUGE_Evaluation"));
        BigDecimal charfScore = parseScoreFromJson(evaluationResults.get("CharF_Evaluation"));
        BigDecimal bertScore = parseScoreFromJson(evaluationResults.get("BERTScore_Evaluation"));

        // 计算平均分
        BigDecimal totalScore = BigDecimal.ZERO;
        int validCount = 0;

        // 收集有效的得分
        if (bleuScore != null) {
            totalScore = totalScore.add(bleuScore);
            validCount++;
        }
        if (rougeScore != null) {
            totalScore = totalScore.add(rougeScore);
            validCount++;
        }
        if (charfScore != null) {
            totalScore = totalScore.add(charfScore);
            validCount++;
        }
        if (bertScore != null) {
            totalScore = totalScore.add(bertScore);
            validCount++;
        }

        BigDecimal finalAverageScore = BigDecimal.ZERO;
        if (validCount > 0) {
            // 计算平均分并保留两位小数，使用四舍五入
            finalAverageScore = totalScore.divide(new BigDecimal(validCount), 2, RoundingMode.HALF_UP);
        } else {
            System.err.println("所有评测方法均失败，无法计算平均分。最终平均分设为 0。");
        }


        // 7. 封装最终结果返回
        LlmEvaluationResponse response = new LlmEvaluationResponse();
        response.setShortAnswer(shortAnswer);
        response.setLongAnswer(longAnswer);

        // 返回发送给 API 的完整 Prompt 内容
        response.setShortPrompt(shortAnswerPrompt);
        response.setLongPrompt(longAnswerPrompt);

        // 设置评测结果
        response.setEvaluationResults(evaluationResults);

        // 设置最终平均得分
        response.setFinalAverageScore(finalAverageScore);

        // 8. 保存评测记录到数据库
        saveEvaluationRecord(question, response, evaluationResults, finalAverageScore);

        return response;
    }
}