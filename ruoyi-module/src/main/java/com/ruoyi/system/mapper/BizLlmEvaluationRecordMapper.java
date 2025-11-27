package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.BizLlmEvaluationRecord;

/**
 * 大模型能力评测记录Mapper接口
 * 
 * @author ruoyi
 * @date 2025-10-05
 */
public interface BizLlmEvaluationRecordMapper 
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
     * 删除大模型能力评测记录
     * 
     * @param recordId 大模型能力评测记录主键
     * @return 结果
     */
    public int deleteBizLlmEvaluationRecordByRecordId(Long recordId);

    /**
     * 批量删除大模型能力评测记录
     * 
     * @param recordIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteBizLlmEvaluationRecordByRecordIds(Long[] recordIds);
}
