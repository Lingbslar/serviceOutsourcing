package com.ruoyi.system.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.BizLlmEvaluationRecordMapper;
import com.ruoyi.system.domain.BizLlmEvaluationRecord;
import com.ruoyi.system.service.IBizLlmEvaluationRecordService;

/**
 * 大模型能力评测记录Service业务层处理
 * 
 * @author ruoyi
 * @date 2025-10-05
 */
@Service
public class BizLlmEvaluationRecordServiceImpl implements IBizLlmEvaluationRecordService 
{
    @Autowired
    private BizLlmEvaluationRecordMapper bizLlmEvaluationRecordMapper;

    /**
     * 查询大模型能力评测记录
     * 
     * @param recordId 大模型能力评测记录主键
     * @return 大模型能力评测记录
     */
    @Override
    public BizLlmEvaluationRecord selectBizLlmEvaluationRecordByRecordId(Long recordId)
    {
        return bizLlmEvaluationRecordMapper.selectBizLlmEvaluationRecordByRecordId(recordId);
    }

    /**
     * 查询大模型能力评测记录列表
     * 
     * @param bizLlmEvaluationRecord 大模型能力评测记录
     * @return 大模型能力评测记录
     */
    @Override
    public List<BizLlmEvaluationRecord> selectBizLlmEvaluationRecordList(BizLlmEvaluationRecord bizLlmEvaluationRecord)
    {
        return bizLlmEvaluationRecordMapper.selectBizLlmEvaluationRecordList(bizLlmEvaluationRecord);
    }

    /**
     * 新增大模型能力评测记录
     * 
     * @param bizLlmEvaluationRecord 大模型能力评测记录
     * @return 结果
     */
    @Override
    public int insertBizLlmEvaluationRecord(BizLlmEvaluationRecord bizLlmEvaluationRecord)
    {
        bizLlmEvaluationRecord.setCreateTime(DateUtils.getNowDate());
        return bizLlmEvaluationRecordMapper.insertBizLlmEvaluationRecord(bizLlmEvaluationRecord);
    }

    /**
     * 修改大模型能力评测记录
     * 
     * @param bizLlmEvaluationRecord 大模型能力评测记录
     * @return 结果
     */
    @Override
    public int updateBizLlmEvaluationRecord(BizLlmEvaluationRecord bizLlmEvaluationRecord)
    {
        return bizLlmEvaluationRecordMapper.updateBizLlmEvaluationRecord(bizLlmEvaluationRecord);
    }

    /**
     * 批量删除大模型能力评测记录
     * 
     * @param recordIds 需要删除的大模型能力评测记录主键
     * @return 结果
     */
    @Override
    public int deleteBizLlmEvaluationRecordByRecordIds(Long[] recordIds)
    {
        return bizLlmEvaluationRecordMapper.deleteBizLlmEvaluationRecordByRecordIds(recordIds);
    }

    /**
     * 删除大模型能力评测记录信息
     * 
     * @param recordId 大模型能力评测记录主键
     * @return 结果
     */
    @Override
    public int deleteBizLlmEvaluationRecordByRecordId(Long recordId)
    {
        return bizLlmEvaluationRecordMapper.deleteBizLlmEvaluationRecordByRecordId(recordId);
    }
}
