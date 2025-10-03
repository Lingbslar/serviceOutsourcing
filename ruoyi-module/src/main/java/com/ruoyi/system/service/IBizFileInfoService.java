package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.BizFileInfo;

/**
 * MinIO 文件元数据信息Service接口
 * 
 * @author ruoyi
 * @date 2025-10-03
 */
public interface IBizFileInfoService 
{
    /**
     * 查询MinIO 文件元数据信息
     * 
     * @param fileId MinIO 文件元数据信息主键
     * @return MinIO 文件元数据信息
     */
    public BizFileInfo selectBizFileInfoByFileId(Long fileId);

    /**
     * 查询MinIO 文件元数据信息列表
     * 
     * @param bizFileInfo MinIO 文件元数据信息
     * @return MinIO 文件元数据信息集合
     */
    public List<BizFileInfo> selectBizFileInfoList(BizFileInfo bizFileInfo);

    /**
     * 新增MinIO 文件元数据信息
     * 
     * @param bizFileInfo MinIO 文件元数据信息
     * @return 结果
     */
    public int insertBizFileInfo(BizFileInfo bizFileInfo);

    /**
     * 【备注修改】只更新文件备注信息
     * @param bizFileInfo 包含文件ID和新备注信息的实体
     * @return 成功操作的记录数
     */
    int updateBizFileRemark(BizFileInfo bizFileInfo);

    /**
     * 批量删除MinIO 文件元数据信息
     * 
     * @param fileIds 需要删除的MinIO 文件元数据信息主键集合
     * @return 结果
     */
    int softDeleteBizFileInfoByFileIds(Long[] fileIds);

}
