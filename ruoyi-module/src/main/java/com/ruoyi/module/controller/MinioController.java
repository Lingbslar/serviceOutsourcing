package com.ruoyi.module.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.MinioTemplate;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;
import java.text.SimpleDateFormat;
import java.util.Date;
import com.ruoyi.system.domain.BizFileInfo;
import com.ruoyi.system.service.IBizFileInfoService;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * MinIO文件上传控制器
 */
@RestController
@RequestMapping("/minio1")
@Api(tags = "MinIO文件上传接口")
@PreAuthorize("@ss.hasPermi('module:minio:list')")
public class MinioController extends BaseController {

    @Autowired
    private MinioTemplate minioTemplate;

    @Autowired
    private IBizFileInfoService bizFileInfoService;

    @Value("${minio.url}")
    private String minioBaseUrl;

    @Value("${minio.bucketName}")
    private String minioBucketName;

    /**
     * MinIO文件上传接口
     */
    @PreAuthorize("@ss.hasPermi('module:minio:upload')")
    @Log(title = "文件上传", businessType = BusinessType.INSERT)
    @PostMapping("/upload")
    @ApiOperation(value = "文件上传", notes = "上传文件到MinIO，返回可直接访问的文件URL")
    public AjaxResult minioUploadFile(
            @ApiParam(name = "file", value = "待上传文件", required = true)
            @RequestParam("file") MultipartFile file,
            @ApiParam(name = "customName", value = "自定义文件名", required = false)
            @RequestParam(value = "customName", required = false) String customName) {
        try {
            if (file.isEmpty()) {
                return AjaxResult.error("上传失败：请选择待上传的文件");
            }

            String originalFileName = file.getOriginalFilename();
            if (StringUtils.isBlank(originalFileName)) {
                return AjaxResult.error("上传失败：文件名不能为空");
            }

            int dotIndex = originalFileName.lastIndexOf(".");
            if (dotIndex <= 0 || dotIndex >= originalFileName.length() - 1) {
                return AjaxResult.error("上传失败：文件名格式异常（需包含有效的扩展名，如.jpg、.docx）");
            }
            String fileExt = originalFileName.substring(dotIndex).toLowerCase();

            // 4. 【修改点】构建 MinIO 存储路径：使用通用且唯一的路径格式
            // 格式：{date}/business/{UUID}.{ext}，确保路径通用性
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd");
            String datePath = sdf.format(new Date());
            
            // 统一路径格式：[日期]/[自定义名或UUID].[ext]
            String fileNamePart;
            if (StringUtils.isNotBlank(customName)) {
                fileNamePart = customName;
            } else {
                fileNamePart = UUID.randomUUID().toString().replace("-", "");
            }
            String minioSavePath = datePath + "/" + fileNamePart + fileExt;

            // 5. 调用MinIO模板上传
            minioTemplate.putObject(minioSavePath, file);
            // 6. 保存到数据库同步记录
            BizFileInfo fileInfo = new BizFileInfo();
            fileInfo.setObjectName(minioSavePath);
            
            // 【优化】：确保 originalName 包含后缀名
            String finalNameWithExt = StringUtils.isNotBlank(customName) ? customName : originalFileName;
            if (!finalNameWithExt.toLowerCase().endsWith(fileExt.toLowerCase())) {
                finalNameWithExt += fileExt;
            }
            fileInfo.setOriginalName(finalNameWithExt);
            
            fileInfo.setBucketName(minioBucketName);
            fileInfo.setFileSize(file.getSize());
            fileInfo.setContentType(file.getContentType());
            fileInfo.setCreateBy(SecurityUtils.getUsername());
            fileInfo.setDeptId(SecurityUtils.getDeptId());
            
            try {
                bizFileInfoService.insertBizFileInfo(fileInfo);
                System.out.println(">>> [写入数据库成功] originalName = " + fileInfo.getOriginalName());
            } catch (Exception dbEx) {
                System.err.println(">>> [写入数据库失败] " + dbEx.getMessage());
            }

            // 7. 构建可直接访问的文件URL
            String fileAccessUrl = minioBaseUrl + "/" + minioBucketName + "/" + minioSavePath;

            // 8. 返回结果
            return AjaxResult.success()
                    .put("originalName", fileInfo.getOriginalName())
                    .put("minioSavePath", minioSavePath)
                    .put("accessUrl", fileAccessUrl);

        } catch (Exception e) {
            System.err.printf("文件上传失败：原文件名=%s，错误信息=%s%n",
                    file.getOriginalFilename(), e.getMessage());
            e.printStackTrace();
            return AjaxResult.error("文件上传失败：" + (e.getMessage().length() > 100 ? "服务器内部错误" : e.getMessage()));
        }
    }

    /**
     * MinIO文件下载接口
     */
    @PreAuthorize("@ss.hasPermi('module:minio:download')")
    @Log(title = "文件下载", businessType = BusinessType.OTHER)
    @PostMapping("/download")
    @ApiOperation(value = "下载文件内容", notes = "根据MinIO路径(objectName)下载文件内容")
    public void minioDownloadFile(
            @ApiParam(name = "objectName", value = "文件在MinIO中的路径", required = true)
            String objectName,
            HttpServletResponse response) {
        try {
            if (StringUtils.isEmpty(objectName)) {
                return;
            }

            // 获取纯文件名（去掉路径部分），防止浏览器下载失败
            String fileName = objectName;
            if (fileName.contains("/")) {
                fileName = fileName.substring(fileName.lastIndexOf("/") + 1);
            }

            // 从 Minio 下载
            java.io.InputStream in = minioTemplate.getMinioClient().getObject(
                    io.minio.GetObjectArgs.builder()
                            .bucket(minioBucketName)
                            .object(objectName)
                            .build()
            );

            // 设置响应头
            response.reset();
            response.setCharacterEncoding("UTF-8");
            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition", "attachment; filename=" + java.net.URLEncoder.encode(fileName, "UTF-8"));

            byte[] buffer = new byte[8192];
            int len;
            javax.servlet.ServletOutputStream out = response.getOutputStream();
            while ((len = in.read(buffer)) > 0) {
                out.write(buffer, 0, len);
            }
            out.flush();
            in.close();
            out.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    //----------------------------------------------------
    // 【新增】获取文件列表接口 (假设返回的 List<Map> 中包含 objectName)
    //----------------------------------------------------
    @PreAuthorize("@ss.hasPermi('module:minio:list')")
    @GetMapping("/list")
    @ApiOperation(value = "获取文件列表", notes = "从数据库获取文件记录，支持显示自定义原始名称")
    public AjaxResult minioListObjects() {
        try {
            // 改为从数据库查询，以便显示存放在 originalName 中的自定义文件名
            BizFileInfo query = new BizFileInfo();
            List<BizFileInfo> dbList = bizFileInfoService.selectBizFileInfoList(query);
            
            List<Map<String, Object>> resultList = new ArrayList<>();
            for (BizFileInfo item : dbList) {
                Map<String, Object> map = new HashMap<>();
                map.put("fileId", item.getFileId());
                map.put("objectName", item.getObjectName());
                map.put("originalName", item.getOriginalName());
                map.put("size", item.getFileSize());
                map.put("lastModified", item.getCreateTime()); // 使用创建时间作为显示时间
                
                // 动态构建访问 URL
                String accessUrl = minioBaseUrl + "/" + minioBucketName + "/" + item.getObjectName();
                map.put("accessUrl", accessUrl);
                
                resultList.add(map);
            }
            return AjaxResult.success(resultList);
        } catch (Exception e) {
            System.err.printf("获取文件列表失败，错误信息=%s%n", e.getMessage());
            e.printStackTrace();
            return AjaxResult.error("获取文件列表失败：" + (e.getMessage().length() > 100 ? "服务器内部错误" : e.getMessage()));
        }
    }

    //----------------------------------------------------
    // 【新增】文件删除接口
    //----------------------------------------------------
    @PreAuthorize("@ss.hasPermi('module:minio:remove')")
    @Log(title = "文件删除", businessType = BusinessType.DELETE)
    @DeleteMapping("/remove")
    @ApiOperation(value = "删除文件", notes = "根据MinIO路径(objectName)删除文件")
    public AjaxResult minioRemoveFile(
            @ApiParam(name = "objectName", value = "文件在MinIO中的路径", required = true)
            @RequestParam("objectName") String objectName) {
        try {
            // 1. 从 MinIO 删除
            boolean success = minioTemplate.removeObject(objectName);

            if (success) {
                // 2. 同步从数据库删除记录
                BizFileInfo query = new BizFileInfo();
                query.setObjectName(objectName);
                List<BizFileInfo> records = bizFileInfoService.selectBizFileInfoList(query);
                if (records != null && !records.isEmpty()) {
                    bizFileInfoService.softDeleteBizFileInfoByFileIds(new Long[] { records.get(0).getFileId() });
                }
                return AjaxResult.success("文件删除成功并已同步数据库！");
            } else {
                return AjaxResult.error("文件删除失败，请检查MinIO路径。");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return AjaxResult.error("文件删除失败：" + e.getMessage());
        }
    }

    //----------------------------------------------------
    // 【新增】文件替换/修改接口
    //----------------------------------------------------
    @PreAuthorize("@ss.hasPermi('module:minio:edit')")
    @Log(title = "文件替换", businessType = BusinessType.UPDATE)
    @PutMapping("/replace")
    @ApiOperation(value = "替换文件", notes = "使用新文件替换指定MinIO路径下的旧文件")
    public AjaxResult minioReplaceFile(
            @ApiParam(name = "objectName", value = "待替换文件的MinIO路径", required = true)
            @RequestParam("objectName") String objectName,
            @ApiParam(name = "newFile", value = "新的文件内容", required = true)
            @RequestParam("newFile") MultipartFile newFile) {

        if (newFile.isEmpty()) {
            return AjaxResult.error("替换文件不能为空");
        }

        try {

            boolean success = minioTemplate.replaceObject(objectName, newFile);

            if (success) {
                return AjaxResult.success("文件替换成功！MinIO路径：" + objectName);
            } else {
                return AjaxResult.error("文件替换失败，请检查MinIO连接。");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return AjaxResult.error("文件替换失败：" + e.getMessage());
        }
    }
}