package com.ruoyi.system.service.impl;

import java.util.List;

import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.BizFileInfoMapper;
import com.ruoyi.system.domain.BizFileInfo;
import com.ruoyi.system.service.IBizFileInfoService;
import org.springframework.transaction.annotation.Transactional;


/**
 * MinIO 文件元数据信息Service业务层处理
 * 
 * @author ruoyi
 * @date 2025-10-03
 */
@Service
public class BizFileInfoServiceImpl implements IBizFileInfoService 
{
    @Autowired
    private BizFileInfoMapper bizFileInfoMapper;


    /**
     * 查询MinIO 文件元数据信息
     * 
     * @param fileId MinIO 文件元数据信息主键
     * @return MinIO 文件元数据信息
     */
    @Override
    public BizFileInfo selectBizFileInfoByFileId(Long fileId)
    {
        return bizFileInfoMapper.selectBizFileInfoByFileId(fileId);
    }

    /**
     * 查询MinIO 文件元数据信息列表
     * 
     * @param bizFileInfo MinIO 文件元数据信息
     * @return MinIO 文件元数据信息
     */
    @Override
    @DataScope(deptAlias = "f", userAlias = "f")
    public List<BizFileInfo> selectBizFileInfoList(BizFileInfo bizFileInfo)
    {
        return bizFileInfoMapper.selectBizFileInfoList(bizFileInfo);
    }

    /**
     * 新增MinIO 文件元数据信息
     * 
     * @param bizFileInfo MinIO 文件元数据信息
     * @return 结果
     */
    @Override
    public int insertBizFileInfo(BizFileInfo bizFileInfo)
    {
        bizFileInfo.setCreateTime(DateUtils.getNowDate());
        return bizFileInfoMapper.insertBizFileInfo(bizFileInfo);
    }

    /**
     * 批量删除MinIO 文件元数据信息
     * 
     * @param fileIds 需要删除的MinIO 文件元数据信息主键
     * @return 结果
     */
    @Override
    @Transactional
    public int softDeleteBizFileInfoByFileIds(Long[] fileIds) {
        int rows = 0;
        String updateBy = SecurityUtils.getUsername();

        for (Long fileId : fileIds) {
            // 1. 查找原始数据
            BizFileInfo original = bizFileInfoMapper.selectBizFileInfoByFileId(fileId);

            if (original == null || "2".equals(original.getDelFlag())) {
                // 文件不存在或已删除，跳过
                continue;
            }

            // 3. 执行软删除 (仅更新 del_flag)
            BizFileInfo updateInfo = new BizFileInfo();
            updateInfo.setFileId(fileId);
            updateInfo.setDelFlag("2"); // 标记为删除
            updateInfo.setUpdateBy(updateBy);

            rows += bizFileInfoMapper.updateBizFileInfo(updateInfo);
        }
        return rows;
    }


    /**
     * =======================================================
     * 备注修改操作实现
     * =======================================================
     */
    @Override
    public int updateBizFileRemark(BizFileInfo info) {
        // 1. 查找原始数据进行权限校验
        BizFileInfo original = bizFileInfoMapper.selectBizFileInfoByFileId(info.getFileId());

        // 3. 严格构造更新实体：只包含 fileId, remark 和更新人/时间
        BizFileInfo update = new BizFileInfo();
        update.setFileId(info.getFileId());
        // 严格只取备注字段
        update.setRemark(info.getRemark());
        update.setUpdateBy(SecurityUtils.getUsername());

        // 4. 执行更新
        return bizFileInfoMapper.updateBizFileInfo(update);
    }

}
