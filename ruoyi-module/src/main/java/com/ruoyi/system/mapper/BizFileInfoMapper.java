package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.BizFileInfo;

/**
 * MinIO 文件元数据信息Mapper接口
 * 
 * @author ruoyi
 * @date 2025-10-03
 */
public interface BizFileInfoMapper 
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
     * 修改MinIO 文件元数据信息
     * 
     * @param bizFileInfo MinIO 文件元数据信息
     * @return 结果
     */
    public int updateBizFileInfo(BizFileInfo bizFileInfo);

    /**
     * 删除MinIO 文件元数据信息
     * 
     * @param fileId MinIO 文件元数据信息主键
     * @return 结果
     */
    public int deleteBizFileInfoByFileId(Long fileId);

    /**
     * 批量删除MinIO 文件元数据信息
     * 
     * @param fileIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteBizFileInfoByFileIds(Long[] fileIds);
}
