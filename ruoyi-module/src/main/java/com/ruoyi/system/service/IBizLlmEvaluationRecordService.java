package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.BizLlmEvaluationRecord;

/**
 * 大模型能力评测记录Service接口
 * 
 * @author ruoyi
 * @date 2025-10-05
 */
public interface IBizLlmEvaluationRecordService 
{
    /**
     * 查询大模型能力评测记录
     * 
     * @param recordId 大模型能力评测记录主键
     * @return 大模型能力评测记录
     */
    public BizLlmEvaluationRecord selectBizLlmEvaluationRecordByRecordId(Long recordId);

    /**
     * 查询大模型能力评测记录列表
     * 
     * @param bizLlmEvaluationRecord 大模型能力评测记录
     * @return 大模型能力评测记录集合
     */
    public List<BizLlmEvaluationRecord> selectBizLlmEvaluationRecordList(BizLlmEvaluationRecord bizLlmEvaluationRecord);

    /**
     * 新增大模型能力评测记录
     * 
     * @param bizLlmEvaluationRecord 大模型能力评测记录
     * @return 结果
     */
    public int insertBizLlmEvaluationRecord(BizLlmEvaluationRecord bizLlmEvaluationRecord);

    /**
     * 修改大模型能力评测记录
     * 
     * @param bizLlmEvaluationRecord 大模型能力评测记录
     * @return 结果
     */
    public int updateBizLlmEvaluationRecord(BizLlmEvaluationRecord bizLlmEvaluationRecord);

    /**
     * 批量删除大模型能力评测记录
     * 
     * @param recordIds 需要删除的大模型能力评测记录主键集合
     * @return 结果
     */
    public int deleteBizLlmEvaluationRecordByRecordIds(Long[] recordIds);

    /**
     * 删除大模型能力评测记录信息
     * 
     * @param recordId 大模型能力评测记录主键
     * @return 结果
     */
    public int deleteBizLlmEvaluationRecordByRecordId(Long recordId);
}
