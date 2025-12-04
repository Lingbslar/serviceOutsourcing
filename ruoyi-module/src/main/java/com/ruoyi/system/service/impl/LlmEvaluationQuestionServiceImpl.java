package com.ruoyi.system.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.LlmEvaluationQuestionMapper;
import com.ruoyi.system.domain.LlmEvaluationQuestion;
import com.ruoyi.system.service.ILlmEvaluationQuestionService;

/**
 * 问题信息Service业务层处理
 * 
 * @author ruoyi
 * @date 2025-12-04
 */
@Service
public class LlmEvaluationQuestionServiceImpl implements ILlmEvaluationQuestionService 
{
    @Autowired
    private LlmEvaluationQuestionMapper llmEvaluationQuestionMapper;

    /**
     * 查询问题信息
     * 
     * @param questionId 问题信息主键
     * @return 问题信息
     */
    @Override
    public LlmEvaluationQuestion selectLlmEvaluationQuestionByQuestionId(Long questionId)
    {
        return llmEvaluationQuestionMapper.selectLlmEvaluationQuestionByQuestionId(questionId);
    }

    /**
     * 查询问题信息列表
     * 
     * @param llmEvaluationQuestion 问题信息
     * @return 问题信息
     */
    @Override
    public List<LlmEvaluationQuestion> selectLlmEvaluationQuestionList(LlmEvaluationQuestion llmEvaluationQuestion)
    {
        return llmEvaluationQuestionMapper.selectLlmEvaluationQuestionList(llmEvaluationQuestion);
    }

    /**
     * 新增问题信息
     * 
     * @param llmEvaluationQuestion 问题信息
     * @return 结果
     */
    @Override
    public int insertLlmEvaluationQuestion(LlmEvaluationQuestion llmEvaluationQuestion)
    {
        llmEvaluationQuestion.setCreateTime(DateUtils.getNowDate());
        return llmEvaluationQuestionMapper.insertLlmEvaluationQuestion(llmEvaluationQuestion);
    }

    /**
     * 修改问题信息
     * 
     * @param llmEvaluationQuestion 问题信息
     * @return 结果
     */
    @Override
    public int updateLlmEvaluationQuestion(LlmEvaluationQuestion llmEvaluationQuestion)
    {
        llmEvaluationQuestion.setUpdateTime(DateUtils.getNowDate());
        return llmEvaluationQuestionMapper.updateLlmEvaluationQuestion(llmEvaluationQuestion);
    }

    /**
     * 批量删除问题信息
     * 
     * @param questionIds 需要删除的问题信息主键
     * @return 结果
     */
    @Override
    public int deleteLlmEvaluationQuestionByQuestionIds(Long[] questionIds)
    {
        return llmEvaluationQuestionMapper.deleteLlmEvaluationQuestionByQuestionIds(questionIds);
    }

    /**
     * 删除问题信息信息
     * 
     * @param questionId 问题信息主键
     * @return 结果
     */
    @Override
    public int deleteLlmEvaluationQuestionByQuestionId(Long questionId)
    {
        return llmEvaluationQuestionMapper.deleteLlmEvaluationQuestionByQuestionId(questionId);
    }
}
