package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.BizLlmModelConfig;

/**
 * 大模型接口配置Mapper接口
 *
 * @author ruoyi
 * @date 2026-04-19
 */
public interface BizLlmModelConfigMapper
{
    /**
     * 查询大模型接口配置
     *
     * @param configId 配置主键ID
     * @return 大模型接口配置
     */
    public BizLlmModelConfig selectBizLlmModelConfigByConfigId(Long configId);

    /**
     * 查询大模型接口配置列表
     *
     * @param bizLlmModelConfig 查询条件
     * @return 大模型接口配置集合
     */
    public List<BizLlmModelConfig> selectBizLlmModelConfigList(BizLlmModelConfig bizLlmModelConfig);

    /**
     * 新增大模型接口配置
     *
     * @param bizLlmModelConfig 大模型接口配置
     * @return 结果
     */
    public int insertBizLlmModelConfig(BizLlmModelConfig bizLlmModelConfig);

    /**
     * 修改大模型接口配置
     *
     * @param bizLlmModelConfig 大模型接口配置
     * @return 结果
     */
    public int updateBizLlmModelConfig(BizLlmModelConfig bizLlmModelConfig);

    /**
     * 删除大模型接口配置
     *
     * @param configId 配置主键ID
     * @return 结果
     */
    public int deleteBizLlmModelConfigByConfigId(Long configId);

    /**
     * 批量删除大模型接口配置
     *
     * @param configIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteBizLlmModelConfigByConfigIds(Long[] configIds);

    /**
     * 重置所有配置的默认状态为N
     *
     * @return 结果
     */
    public int resetAllDefault();
}
