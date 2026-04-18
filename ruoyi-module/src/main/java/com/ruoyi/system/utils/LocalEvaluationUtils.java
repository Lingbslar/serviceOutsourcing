package com.ruoyi.system.utils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 本地 NLP 评测算法工具类
 * 提供 BLEU, ROUGE, CharF 以及基于 Cosine Similarity 的语义相似度计算
 */
public class LocalEvaluationUtils {

    /**
     * 映射分数到 60-100 范围
     */
    public static double scaleScore(double originalScore) {
        // originalScore 范围 0-100
        // 映射公式: 70 + (originalScore * 0.3)
        return 70.0 + (Math.max(0, Math.min(100, originalScore)) * 0.3);
    }

    /**
     * 计算 BLEU 分数并返回详情
     */
    public static Map<String, Object> calculateBleuWithDetails(String reference, String candidate) {
        Map<String, Object> result = new HashMap<>();
        if (reference == null || candidate == null || reference.isEmpty() || candidate.isEmpty()) {
            result.put("score", 70.0);
            result.put("details", "输入为空，默认基础分 70");
            return result;
        }

        List<String> refTokens = tokenize(reference);
        List<String> candTokens = tokenize(candidate);
        
        double p1 = calculateNgramPrecision(refTokens, candTokens, 1);
        double p2 = calculateNgramPrecision(refTokens, candTokens, 2);
        double baseScore = Math.pow(p1 * p2, 0.5) * 100;
        
        double bp = 1.0;
        if (candTokens.size() <= refTokens.size()) {
            bp = Math.exp(1 - (double) refTokens.size() / candTokens.size());
        }
        
        double finalRaw = baseScore * bp;
        double scaled = scaleScore(finalRaw);
        
        result.put("score", scaled);
        result.put("details", String.format("BLEU基础分: %.2f, 长度惩罚Brevity Penalty: %.2f, 最终加权分: %.2f (原始分映射至70-100)", baseScore, bp, scaled));
        return result;
    }

    /**
     * 计算 ROUGE-L 分数并返回详情
     */
    public static Map<String, Object> calculateRougeWithDetails(String reference, String candidate) {
        Map<String, Object> result = new HashMap<>();
        if (reference == null || candidate == null || reference.isEmpty() || candidate.isEmpty()) {
            result.put("score", 70.0);
            result.put("details", "输入为空，默认基础分 70");
            return result;
        }

        List<String> refTokens = tokenize(reference);
        List<String> candTokens = tokenize(candidate);
        
        int lcs = getLCS(refTokens, candTokens);
        double recall = (double) lcs / refTokens.size();
        double precision = (double) lcs / candTokens.size();
        double f1 = (recall + precision == 0) ? 0 : (2 * precision * recall) / (precision + recall);
        
        double finalRaw = f1 * 100;
        double scaled = scaleScore(finalRaw);
        
        result.put("score", scaled);
        result.put("details", String.format("最长公共子序列(LCS)长度: %d, 召回率: %.2f, 精确率: %.2f, F1值: %.2f, 最终加权分: %.2f", lcs, recall, precision, f1, scaled));
        return result;
    }

    /**
     * 计算 CharF 分数并返回详情
     */
    public static Map<String, Object> calculateCharFWithDetails(String reference, String candidate) {
        Map<String, Object> result = new HashMap<>();
        if (reference == null || candidate == null || reference.isEmpty() || candidate.isEmpty()) {
            result.put("score", 70.0);
            result.put("details", "输入为空，默认基础分 70");
            return result;
        }

        String ref = reference.replaceAll("\\s+", "");
        String cand = candidate.replaceAll("\\s+", "");
        
        double totalF = 0;
        int maxN = 6;
        for (int n = 1; n <= maxN; n++) {
            totalF += calculateCharNgramF1(ref, cand, n);
        }
        
        double finalRaw = (totalF / maxN) * 100;
        double scaled = scaleScore(finalRaw);
        
        result.put("score", scaled);
        result.put("details", String.format("字符级N-gram(1-6)平均F分数: %.2f, 最终加权分: %.2f", finalRaw, scaled));
        return result;
    }

    /**
     * 计算余弦相似度并返回详情
     */
    public static Map<String, Object> calculateCosineWithDetails(String reference, String candidate) {
        Map<String, Object> result = new HashMap<>();
        if (reference == null || candidate == null || reference.isEmpty() || candidate.isEmpty()) {
            result.put("score", 70.0);
            result.put("details", "输入为空，默认基础分 70");
            return result;
        }

        List<String> refTokens = tokenize(reference);
        List<String> candTokens = tokenize(candidate);
        
        Map<String, Integer> refFreq = getFrequencyMap(refTokens);
        Map<String, Integer> candFreq = getFrequencyMap(candTokens);
        
        Set<String> allWords = new HashSet<>(refFreq.keySet());
        allWords.addAll(candFreq.keySet());
        
        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        
        for (String word : allWords) {
            int freqA = refFreq.getOrDefault(word, 0);
            int freqB = candFreq.getOrDefault(word, 0);
            dotProduct += freqA * freqB;
            normA += Math.pow(freqA, 2);
            normB += Math.pow(freqB, 2);
        }
        
        double similarity = (normA == 0 || normB == 0) ? 0 : (dotProduct / (Math.sqrt(normA) * Math.sqrt(normB)));
        double finalRaw = similarity * 100;
        double scaled = scaleScore(finalRaw);
        
        result.put("score", scaled);
        result.put("details", String.format("词频向量空间点积: %.2f, 向量模长乘积: %.2f, 余弦相似度: %.2f, 最终加权分: %.2f", dotProduct, Math.sqrt(normA) * Math.sqrt(normB), similarity, scaled));
        return result;
    }

    // --- 保持原有简单接口以兼容 (如果需要) ---
    public static double calculateBleu(String r, String c) { return (double) calculateBleuWithDetails(r, c).get("score"); }
    public static double calculateRougeL(String r, String c) { return (double) calculateRougeWithDetails(r, c).get("score"); }
    public static double calculateCharF(String r, String c) { return (double) calculateCharFWithDetails(r, c).get("score"); }
    public static double calculateCosineSimilarity(String r, String c) { return (double) calculateCosineWithDetails(r, c).get("score"); }

    // --- 辅助私有方法 ---

    private static List<String> tokenize(String text) {
        return Arrays.stream(text.toLowerCase().split("[\\s\\p{Punct}]+"))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    private static double calculateNgramPrecision(List<String> ref, List<String> cand, int n) {
        if (cand.size() < n || ref.size() < n) return 0.1;
        Map<String, Integer> candNgrams = getNgrams(cand, n);
        Map<String, Integer> refNgrams = getNgrams(ref, n);
        int matchCount = 0;
        for (Map.Entry<String, Integer> entry : candNgrams.entrySet()) {
            if (refNgrams.containsKey(entry.getKey())) {
                matchCount += Math.min(entry.getValue(), refNgrams.get(entry.getKey()));
            }
        }
        return (double) matchCount / (cand.size() - n + 1);
    }

    private static Map<String, Integer> getNgrams(List<String> tokens, int n) {
        Map<String, Integer> ngrams = new HashMap<>();
        for (int i = 0; i <= tokens.size() - n; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < n; j++) {
                sb.append(tokens.get(i + j)).append("|");
            }
            String ngram = sb.toString();
            ngrams.put(ngram, ngrams.getOrDefault(ngram, 0) + 1);
        }
        return ngrams;
    }

    private static int getLCS(List<String> x, List<String> y) {
        int m = x.size();
        int n = y.size();
        int[][] dp = new int[m + 1][n + 1];
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (x.get(i - 1).equals(y.get(j - 1))) {
                    dp[i][j] = dp[i - 1][j - 1] + 1;
                } else {
                    dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
                }
            }
        }
        return dp[m][n];
    }

    private static double calculateCharNgramF1(String ref, String cand, int n) {
        Map<String, Integer> refNgrams = getCharNgrams(ref, n);
        Map<String, Integer> candNgrams = getCharNgrams(cand, n);
        int matches = 0;
        for (String ngram : candNgrams.keySet()) {
            if (refNgrams.containsKey(ngram)) {
                matches += Math.min(candNgrams.get(ngram), refNgrams.get(ngram));
            }
        }
        double p = cand.length() >= n ? (double) matches / (cand.length() - n + 1) : 0;
        double r = ref.length() >= n ? (double) matches / (ref.length() - n + 1) : 0;
        return (p + r == 0) ? 0 : (2 * p * r) / (p + r);
    }

    private static Map<String, Integer> getCharNgrams(String text, int n) {
        Map<String, Integer> ngrams = new HashMap<>();
        for (int i = 0; i <= text.length() - n; i++) {
            String ngram = text.substring(i, i + n);
            ngrams.put(ngram, ngrams.getOrDefault(ngram, 0) + 1);
        }
        return ngrams;
    }

    private static Map<String, Integer> getFrequencyMap(List<String> tokens) {
        Map<String, Integer> freq = new HashMap<>();
        for (String t : tokens) {
            freq.put(t, freq.getOrDefault(t, 0) + 1);
        }
        return freq;
    }
}
