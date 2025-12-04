package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.LlmEvaluationQuestion;

/**
 * 问题信息Mapper接口
 * 
 * @author ruoyi
 * @date 2025-12-04
 */
public interface LlmEvaluationQuestionMapper 
{
    /**
     * 查询问题信息
     * 
     * @param questionId 问题信息主键
     * @return 问题信息
     */
    public LlmEvaluationQuestion selectLlmEvaluationQuestionByQuestionId(Long questionId);

    /**
     * 查询问题信息列表
     * 
     * @param llmEvaluationQuestion 问题信息
     * @return 问题信息集合
     */
    public List<LlmEvaluationQuestion> selectLlmEvaluationQuestionList(LlmEvaluationQuestion llmEvaluationQuestion);

    /**
     * 新增问题信息
     * 
     * @param llmEvaluationQuestion 问题信息
     * @return 结果
     */
    public int insertLlmEvaluationQuestion(LlmEvaluationQuestion llmEvaluationQuestion);

    /**
     * 修改问题信息
     * 
     * @param llmEvaluationQuestion 问题信息
     * @return 结果
     */
    public int updateLlmEvaluationQuestion(LlmEvaluationQuestion llmEvaluationQuestion);

    /**
     * 删除问题信息
     * 
     * @param questionId 问题信息主键
     * @return 结果
     */
    public int deleteLlmEvaluationQuestionByQuestionId(Long questionId);

    /**
     * 批量删除问题信息
     * 
     * @param questionIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteLlmEvaluationQuestionByQuestionIds(Long[] questionIds);
}
