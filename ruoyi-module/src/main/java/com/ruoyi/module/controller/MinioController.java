package com.ruoyi.module.controller;

import com.ruoyi.common.core.controller.BaseController; // 引入 BaseController
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.MinioTemplate;
import com.ruoyi.common.utils.StringUtils;
// 引入权限和日志注解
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
import java.util.UUID;

/**
 * MinIO文件上传控制器
 * 注：接口需登录后访问（依赖RuoYi默认的Token认证）
 */
@RestController
@RequestMapping("/minio1")
@Api(tags = "MinIO文件上传接口")
// 1. 继承 BaseController
// 2. 模块访问权限控制：用户需要 'module:minio:list' 权限才能访问此模块的接口
@PreAuthorize("@ss.hasPermi('module:minio:list')")
public class MinioController extends BaseController {

    @Autowired
    private MinioTemplate minioTemplate;
    // 注入MinIO操作模板

    // 从配置文件读取MinIO访问基础路径（避免硬编码，便于环境切换）
    @Value("${minio.url}")
    private String minioBaseUrl;

    // 从配置文件读取MinIO存储桶名（与MinioTemplate保持一致）
    @Value("${minio.bucketName}")
    private String minioBucketName;

    /**
     * MinIO文件上传接口
     * 支持类型：图片、文档等常见文件，限制单个文件大小10MB（与RuoYi全局文件配置一致）
     */
    // 3. 接口操作权限控制：upload 权限
    @PreAuthorize("@ss.hasPermi('module:minio:upload')")
    // 4. 操作日志记录：上传操作记录为 INSERT 类型
    @Log(title = "文件上传", businessType = BusinessType.INSERT)
    @PostMapping("/upload")
    @ApiOperation(value = "文件上传", notes = "上传文件到MinIO，返回可直接访问的文件URL") // 接口描述
    public AjaxResult minioUploadFile(
            @ApiParam(name = "file", value = "待上传文件", required = true)
            @RequestParam("file") MultipartFile file) {
        try {
            // 1. 基础校验：文件是否为空
            if (file.isEmpty()) {
                return AjaxResult.error("上传失败：请选择待上传的文件");
            }

            // 2. 文件名处理：避免空文件名、特殊字符问题
            String originalFileName = file.getOriginalFilename();
            if (StringUtils.isBlank(originalFileName)) {
                return AjaxResult.error("上传失败：文件名不能为空");
            }

            // 3. 文件扩展名处理：解决无扩展名、扩展名异常问题
            int dotIndex = originalFileName.lastIndexOf(".");
            if (dotIndex <= 0 || dotIndex >= originalFileName.length() - 1) {
                return AjaxResult.error("上传失败：文件名格式异常（需包含有效的扩展名，如.jpg、.docx）");
            }
            String fileExt = originalFileName.substring(dotIndex).toLowerCase();
            // 扩展名转小写（统一格式）

            // 4. 构建MinIO存储路径：按「业务目录/UUID.扩展名」存储，避免文件名冲突
            String uuid = UUID.randomUUID().toString().replace("-", "");
            // 生成无横杠的UUID
            String minioSavePath = "business/images/" + uuid + fileExt;
            // 业务目录（可按实际业务修改，如"user/avatar/"）

            // 5. 调用MinIO模板上传：若桶不存在，MinioTemplate已做自动创建处理
            minioTemplate.putObject(minioSavePath, file);
            System.out.printf("文件上传成功：原文件名=%s，MinIO存储路径=%s%n", originalFileName, minioSavePath);

            // 6. 构建可直接访问的文件URL（格式：MinIO基础地址/桶名/存储路径）
            // 注：若MinIO配置了域名或CDN，可替换minioBaseUrl为域名
            String fileAccessUrl = minioBaseUrl + "/" + minioBucketName + "/" + minioSavePath;

            // 7. 返回结果：包含存储路径、访问URL、原文件名（便于前端使用）
            return AjaxResult.success()
                    .put("originalFileName", originalFileName)
                    // 原文件名（用于前端显示）
                    .put("minioSavePath", minioSavePath)
                    // MinIO内部存储路径（用于后续删除/下载）
                    .put("accessUrl", fileAccessUrl);
            // 直接访问URL（前端可直接用于图片展示等）

        } catch (Exception e) {
            // 异常日志优化：打印详细错误信息，便于排查问题
            System.err.printf("文件上传失败：原文件名=%s，错误信息=%s%n",
                    file.getOriginalFilename(), e.getMessage());

            // 【新增：打印完整的异常堆栈信息】
            e.printStackTrace(); // 打印到控制台，以便查看 URI 解析失败的具体代码行

            // 返回用户友好的错误提示，避免暴露底层异常细节
            return AjaxResult.error("文件上传失败：" + (e.getMessage().length() > 100 ? "服务器内部错误" : e.getMessage()));
        }
    }

    // 5. 接口操作权限控制：download 权限
    @PreAuthorize("@ss.hasPermi('module:minio:download')")
    // 6. 操作日志记录：下载操作记录为 OTHER 类型
    @Log(title = "文件下载", businessType = BusinessType.OTHER)
    @GetMapping("/download")
    @ApiOperation(value = "下载文件内容", notes = "根据MinIO路径(objectName)下载文件内容")
    public void minioDownloadFile(
            @ApiParam(name = "objectName", value = "文件在MinIO中的路径（由/list接口返回）", required = true)
            @RequestParam("objectName") String objectName,
            HttpServletResponse response) {
        try {
            // MinioTemplate.getObject方法负责处理文件流写入response
            minioTemplate.getObject(objectName, response);

        } catch (Exception e) {
            System.err.printf("文件下载失败：objectName=%s，错误信息=%s%n", objectName, e.getMessage());
            e.printStackTrace();
            // 下载接口出错时，向响应写入错误信息
            try {
                response.sendError(500, "文件下载失败：" + e.getMessage());
            } catch (Exception ioException) {
                // 忽略二次异常
            }
        }
    }

    //----------------------------------------------------
    // 【新增】获取文件列表接口
    //----------------------------------------------------
    /**
     * 获取MinIO存储桶中的文件列表
     * 返回的文件列表中的 "objectName" 可用于下载接口
     */
    // 7. 接口操作权限控制：list 权限 (与类级别一致)
    @PreAuthorize("@ss.hasPermi('module:minio:list')")
    @GetMapping("/list")
    @ApiOperation(value = "获取文件列表", notes = "获取MinIO存储桶中所有文件的列表，返回MinIO路径(objectName)作为下载标识符")
    public AjaxResult minioListObjects() {
        try {
            // 调用 MinioTemplate 中新增的列表方法
            List<Map<String, Object>> objectList = minioTemplate.listObjects();
            // 返回结果，包含文件列表数据
            return AjaxResult.success(objectList);
        } catch (Exception e) {
            System.err.printf("获取文件列表失败，错误信息=%s%n", e.getMessage());
            e.printStackTrace();
            return AjaxResult.error("获取文件列表失败：" + (e.getMessage().length() > 100 ? "服务器内部错误" : e.getMessage()));
        }
    }

    //----------------------------------------------------
    // 【新增】文件删除接口
    //----------------------------------------------------
    /**
     * 删除 MinIO 中的文件
     * 注：此处仅删除 MinIO 中的文件，如果您的数据库中保存了元数据，
     * 还需要在 Service 层同步删除数据库记录以保持数据一致性。
     * * @param objectName 文件的MinIO路径
     */
    // 8. 接口操作权限控制：remove 权限
    @PreAuthorize("@ss.hasPermi('module:minio:remove')")
    // 9. 操作日志记录：删除操作记录为 DELETE 类型
    @Log(title = "文件删除", businessType = BusinessType.DELETE)
    @DeleteMapping("/remove")
    @ApiOperation(value = "删除文件", notes = "根据MinIO路径(objectName)删除文件")
    public AjaxResult minioRemoveFile(
            @ApiParam(name = "objectName", value = "文件在MinIO中的路径", required = true)
            @RequestParam("objectName") String objectName) {
        try {
            // ⚠️ 数据库权限校验：在实际项目中，这里需要先调用 Service 校验用户是否有权限删除此文件。

            // 1. 调用 MinioTemplate 删除文件
            boolean success = minioTemplate.removeObject(objectName);

            if (success) {
                // 2. 数据库同步删除（【重要】请在您的 Service 层实现此逻辑）
                // fileInfoService.deleteFileInfoByObjectName(objectName);
                return AjaxResult.success("文件删除成功！MinIO路径：" + objectName);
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
    /**
     * 替换 MinIO 中的文件内容（使用相同 objectName 覆盖）
     * * @param objectName 待替换的文件路径（旧文件）
     * @param newFile 新上传的文件对象
     */
    // 10. 接口操作权限控制：edit 权限
    @PreAuthorize("@ss.hasPermi('module:minio:edit')")
    // 11. 操作日志记录：替换操作记录为 UPDATE 类型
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