package com.ruoyi.system.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * MinIO 文件元数据信息对象 biz_file_info
 * 
 * @author ruoyi
 * @date 2025-10-03
 */
@Schema(description = "MinIO 文件元数据信息对象")
public class BizFileInfo extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 文件ID */
    @Schema(description = "文件ID")
    private Long fileId;

    /** MinIO 存储路径（UUID.EXT） */
    @Schema(description = "MinIO 存储路径（UUID.EXT）")
    private String objectName;

    /** 文件原始名称（用户上传时的文件名） */
    @Excel(name = "文件原始名称", readConverterExp = "用户上传时的文件名")
    @Schema(description = "文件原始名称（用户上传时的文件名）")
    private String originalName;

    /** MinIO 存储桶名称 */
    @Schema(description = "MinIO 存储桶名称")
    private String bucketName;

    /** 文件大小（字节） */
    @Excel(name = "文件大小", readConverterExp = "字节")
    @Schema(description = "文件大小（字节）")
    private Long fileSize;

    /** 文件 MIME 类型 */
    @Excel(name = "文件 MIME 类型")
    @Schema(description = "文件 MIME 类型")
    private String contentType;

    /** 上传人部门ID */
    @Excel(name = "上传人部门ID")
    @Schema(description = "上传人部门ID")
    private Long deptId;

    /** 删除标志 (0正常 2删除) */
    @Schema(description = "删除标志 (0正常 2删除)")
    private String delFlag;

    /**此处我们假设一个临时的筛选字段 fileTypeFilter*/
    private String fileTypeFilter;


    /**上传部门筛选 (已在 bizFileInfo 实体中包含 deptId，但为适应前端查询，可以添加一个部门ID数组)*/
    @Schema(description = "上传部门筛选ID数组")
    private Long[] deptIds;

    public void setFileId(Long fileId) 
    {
        this.fileId = fileId;
    }

    public Long getFileId() 
    {
        return fileId;
    }

    public void setObjectName(String objectName) 
    {
        this.objectName = objectName;
    }

    public String getObjectName() 
    {
        return objectName;
    }

    public void setOriginalName(String originalName) 
    {
        this.originalName = originalName;
    }

    public String getOriginalName() 
    {
        return originalName;
    }

    public void setBucketName(String bucketName) 
    {
        this.bucketName = bucketName;
    }

    public String getBucketName() 
    {
        return bucketName;
    }

    public void setFileSize(Long fileSize) 
    {
        this.fileSize = fileSize;
    }

    public Long getFileSize() 
    {
        return fileSize;
    }

    public void setContentType(String contentType) 
    {
        this.contentType = contentType;
    }

    public String getContentType() 
    {
        return contentType;
    }

    public void setDeptId(Long deptId) 
    {
        this.deptId = deptId;
    }

    public Long getDeptId() 
    {
        return deptId;
    }

    public void setDelFlag(String delFlag) 
    {
        this.delFlag = delFlag;
    }

    public String getDelFlag() 
    {
        return delFlag;
    }



    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("fileId", getFileId())
            .append("objectName", getObjectName())
            .append("originalName", getOriginalName())
            .append("bucketName", getBucketName())
            .append("fileSize", getFileSize())
            .append("contentType", getContentType())
            .append("deptId", getDeptId())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .append("delFlag", getDelFlag())
            .toString();
    }
}
