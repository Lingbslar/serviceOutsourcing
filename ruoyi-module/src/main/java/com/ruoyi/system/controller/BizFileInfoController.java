package com.ruoyi.system.controller;

import java.util.List;
import javax.servlet.http.HttpServletResponse;

import com.ruoyi.common.utils.MinioTemplate;
import com.ruoyi.common.utils.SecurityUtils;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.BizFileInfo;
import com.ruoyi.system.service.IBizFileInfoService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;
import org.springframework.web.multipart.MultipartFile;

/**
 * MinIO 文件元数据信息Controller
 * 
 * @author ruoyi
 * @date 2025-10-03
 */
@RestController
@RequestMapping("/minio")
public class BizFileInfoController extends BaseController
{
    @Autowired
    private MinioTemplate minioTemplate;

    @Autowired
    private IBizFileInfoService bizFileInfoService;

    @Value("${minio.url}")
    private String minioBaseUrl;

    @Value("${minio.bucketName}")
    private String minioBucketName;




    @PreAuthorize("@ss.hasPermi('minio:file:list')") // 使用更合适的权限标识
    @PostMapping("/list") // 【核心修改点：改为 POST】
    @ApiOperation(value = "查询文件列表 (JSON)", notes = "支持按类型、时间、部门筛选，使用JSON请求体")
    public TableDataInfo list(@RequestBody BizFileInfo bizFileInfo) // 【核心修改点：添加 @RequestBody】
    {
        // 1. 开启分页：RuoYi的标准做法
        startPage();

        // 2. 查询列表：Service层应包含 @DataScope
        List<BizFileInfo> list = bizFileInfoService.selectBizFileInfoList(bizFileInfo);

        // 3. 返回分页结果
        return getDataTable(list);
    }

    /**
     * 导出MinIO 文件元数据信息列表
     * 适配 JSON 请求体，并继承数据权限。
     */
    @PreAuthorize("@ss.hasPermi('minio:file:export')") // 权限标识应改为更符合业务的 'minio:file:export'
    @Log(title = "MinIO 文件元数据信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    @ApiOperation(value = "导出文件列表", notes = "将列表查询结果导出为 Excel，请求体为JSON")
    public void export(HttpServletResponse response,
                       @RequestBody BizFileInfo bizFileInfo) // 【核心修改点】改为 @RequestBody 接收 JSON
    {
        // 1. 查询列表：该方法在 Service 层 (selectBizFileInfoList) 必须带有 @DataScope，
        // 以确保导出的数据只包含当前用户有权限（部门及下属）查看的文件。
        List<BizFileInfo> list = bizFileInfoService.selectBizFileInfoList(bizFileInfo);

        // 2. RuoYi 标准 Excel 导出流程
        ExcelUtil<BizFileInfo> util = new ExcelUtil<BizFileInfo>(BizFileInfo.class);
        // 注意：这里的 list 已经被 @DataScope 过滤过了。
        util.exportExcel(response, list, "MinIO 文件元数据信息数据");
    }
    /**
     * 获取MinIO 文件元数据信息详细信息，并生成预览URL (POST + JSON 模式)
     * 客户端通过 JSON 请求体传递 fileId。
     */
    @PreAuthorize("@ss.hasPermi('minio:file:query')") // 修正权限标识
    @PostMapping(value = "/info") // 【路径修改】避免与 /minio/{id} 冲突，使用 POST 不再是问题，但统一使用 POST /info 更规范
    @ApiOperation(value = "文件详情与预览 (JSON)", notes = "根据fileId返回文件元数据和预览URL，使用JSON请求体")
    public AjaxResult getInfoByJson(@RequestBody BizFileInfo bizFileInfo) // 【核心修改点】使用 @RequestBody 接收 JSON 实体
    {
        // 1. 获取 fileId 并进行校验
        Long fileId = bizFileInfo.getFileId();
        if (fileId == null) {
            return AjaxResult.error("请求体中必须包含文件ID (fileId)");
        }

        // 2. 查询元数据
        // 确保 selectBizFileInfoByFileId 方法也应用了数据权限校验，以防止越权查看。
        BizFileInfo fileInfo = bizFileInfoService.selectBizFileInfoByFileId(fileId);
        if (fileInfo == null) {
            // 返回404或无权限信息更安全
            return AjaxResult.error("文件元数据不存在或您无权查看");
        }

        // 3. 拼接直接访问 URL
        // URL格式: MinIO基础地址/桶名/存储路径
        String fileAccessUrl = minioBaseUrl + "/" + fileInfo.getBucketName() + "/" + fileInfo.getObjectName();

        // 4. 将 URL 添加到返回结果中
        AjaxResult result = AjaxResult.success(fileInfo);
        result.put("previewUrl", fileAccessUrl);

        return result;
    }
    /**
     * MinIO 文件上传接口 (同时保存元数据到 MySQL)
     * 用户只需提交文件和备注。
     * @param file 待上传文件
     * @param remark 备注信息
     */
    @PostMapping("/upload")
    @ApiOperation(value = "文件上传与元数据记录", notes = "上传文件到MinIO，自动记录权限信息到MySQL")
    public AjaxResult minioUploadFile(
            @ApiParam(name = "file", value = "待上传文件", required = true)
            @RequestParam("file") MultipartFile file,
            @ApiParam(name = "remark", value = "文件备注信息", required = false)
            @RequestParam(value = "remark", required = false) String remark) {
        try {
            // 1. 基础校验
            if (file.isEmpty()) {
                return AjaxResult.error("上传失败：请选择待上传的文件");
            }
            String originalFileName = file.getOriginalFilename();
            long fileSize = file.getSize();
            String contentType = file.getContentType();

            int dotIndex = originalFileName.lastIndexOf(".");
            if (dotIndex <= 0) {
                return AjaxResult.error("上传失败：文件名格式异常（需包含有效的扩展名）");
            }
            String fileExt = originalFileName.substring(dotIndex).toLowerCase();

            // 2. 【MinIO存储】构建按天划分的路径
            String minioSavePath = minioTemplate.generateObjectName(fileExt);

            // 3. 【MinIO存储】执行上传
            minioTemplate.putObject(minioSavePath, file);

            // 4. 【MySQL持久化】自动填充权限和元数据
            BizFileInfo fileInfo = new BizFileInfo();

            // 自动填充 MinIO 元数据
            fileInfo.setObjectName(minioSavePath);
            fileInfo.setOriginalName(originalFileName);
            fileInfo.setBucketName(minioBucketName);
            fileInfo.setFileSize(fileSize);
            fileInfo.setContentType(contentType);

            // 自动填充 RuoYi 权限和基础信息
            // 部门ID和创建人必须通过 RuoYi 的工具类获取
            fileInfo.setDeptId(SecurityUtils.getLoginUser().getUser().getDeptId());
            // 获取当前用户部门ID
            fileInfo.setCreateBy(SecurityUtils.getUsername());
            fileInfo.setRemark(remark);
            // 用户输入的备注
            fileInfo.setDelFlag("0");
            // 默认正常状态

            // 5. 【MySQL持久化】保存到数据库
            int rows = bizFileInfoService.insertBizFileInfo(fileInfo);
            if (rows <= 0) {
                // 如果数据库保存失败，应考虑回滚 MinIO 文件删除 (这里简化处理，只返回错误)
                // minioTemplate.removeObject(minioSavePath);
                return AjaxResult.error("文件已上传但元数据保存失败，请联系管理员。");
            }

            // 6. 返回结果
            String fileAccessUrl = minioBaseUrl + "/" + minioBucketName + "/" + minioSavePath;
            return AjaxResult.success("文件上传成功，元数据已记录")
                    .put("originalFileName", originalFileName)
                    .put("minioSavePath", minioSavePath)
                    .put("fileId", fileInfo.getFileId())
                    .put("accessUrl", fileAccessUrl);

        } catch (Exception e) {
            // ... (异常处理保持不变) ...
            e.printStackTrace();
            return AjaxResult.error("文件上传失败：" + (e.getMessage().length() > 100 ? "服务器内部错误" : e.getMessage()));
        }
    }

    /**
     * 修改MinIO 文件元数据信息 (JSON POST 模式)
     * 注：仅允许修改用户有权限且只能修改【备注】字段。
     */
    @PreAuthorize("@ss.hasPermi('minio:file:edit')")
    @Log(title = "MinIO 文件元数据信息", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ApiOperation(value = "修改文件元数据", notes = "使用POST+JSON修改文件的备注等信息，并进行权限校验")
    public AjaxResult edit(@RequestBody BizFileInfo bizFileInfo)
    {
        // Controller 层只需传递数据，核心校验和字段过滤全部在 Service 层完成
        return toAjax(bizFileInfoService.updateBizFileRemark(bizFileInfo));
        // 【方法名修改建议】更清晰地表达只修改备注
    }
    /**
     * 软删除MinIO 文件元数据信息 (JSON POST 模式，支持批量操作)
     * 核心逻辑：将数据库记录的 del_flag 标记为 '2' (删除状态)。
     */
    @PreAuthorize("@ss.hasPermi('minio:file:remove')")
    @Log(title = "MinIO 文件元数据信息", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ApiOperation(value = "软删除文件", notes = "使用POST+JSON将文件元数据标记为删除状态，支持批量操作")
    public AjaxResult remove(@RequestBody Long[] fileIds)
    {
        if (fileIds == null || fileIds.length == 0) {
            return AjaxResult.error("请选择要删除的文件ID");
        }

        // 核心逻辑转移到 Service 层，执行批量软删除
        // Service 层方法名变更为：softDeleteBizFileInfoByFileIds
        return toAjax(bizFileInfoService.softDeleteBizFileInfoByFileIds(fileIds));
    }

    /**
     * MinIO 文件下载
     * 
     * @param fileId 文件ID
     * @param response 响应
     */
    @PreAuthorize("@ss.hasPermi('minio:file:download')")
    @Log(title = "MinIO 文件元数据信息", businessType = BusinessType.EXPORT)
    @GetMapping("/download/{fileId}")
    @ApiOperation(value = "文件下载", notes = "根据fileId下载MinIO中的对应文件")
    public void download(@PathVariable("fileId") Long fileId, HttpServletResponse response) {
        try {
            BizFileInfo fileInfo = bizFileInfoService.selectBizFileInfoByFileId(fileId);
            if (fileInfo == null) {
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":500,\"msg\":\"文件资源不存在\"}");
                return;
            }

            // 获取对象名称（即 MinIO 中的真实路径）
            String objectName = fileInfo.getObjectName();
            String originalName = fileInfo.getOriginalName();
            if (originalName == null || originalName.trim().isEmpty()) {
                originalName = "downloaded_file";
            }

            // 从 Minio 客户端获取文件流
            java.io.InputStream in = minioTemplate.getMinioClient().getObject(
                    io.minio.GetObjectArgs.builder()
                            .bucket(minioTemplate.getBucketName())
                            .object(objectName)
                            .build()
            );

            // 清空并设置响应头
            response.reset();
            response.setCharacterEncoding("UTF-8");
            response.setContentType("application/octet-stream");
            // 使用 URLEncoder 对原文件名进行编码，防止中文乱码
            response.setHeader("Content-Disposition", "attachment; filename=" + java.net.URLEncoder.encode(originalName, "UTF-8"));

            // 写入响应输出流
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
            try {
                response.reset();
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":500,\"msg\":\"文件下载失败: " + e.getMessage() + "\"}");
            } catch (java.io.IOException ex) {
                ex.printStackTrace();
            }
        }
    }

}
