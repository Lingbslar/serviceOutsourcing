package com.ruoyi.common.utils;

import io.minio.*;
import io.minio.messages.Item;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Component
public class MinioTemplate {
    @Value("${minio.bucketName}")
    public String bucketName;
    @Autowired
    private MinioClient minioClient;

    public String getBucketName() {
        return bucketName;
    }

    public void setBucketName(String bucketName) {
        this.bucketName = bucketName;
    }

    public MinioClient getMinioClient() {
        return minioClient;
    }

    public void setMinioClient(MinioClient minioClient) {
        this.minioClient = minioClient;
    }



    /**
     * 判断桶是否存在,如果存在返回true,如果不存在返回false
     *
     * @param bucketName
     * @return
     */
    public Boolean existBucket(String bucketName) throws Exception {
        boolean exist = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!exist) {
            return false;
        }
        return true;

    }

    /**
     * 创建桶
     *
     * @param bucketName
     * @return
     */
    public void makeBucket(String bucketName) throws Exception {
        minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
    }

    /**
     * 上传对象
     *
     * @param objectName
     * @param file
     * @return
     * @throws Exception
     */
    public void putObject(String objectName, MultipartFile file) throws Exception {

        //判断 桶是否存在
        boolean flag = existBucket(bucketName);

        if (flag) {
            PutObjectArgs args = PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .contentType(file.getContentType())
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .build();
            minioClient.putObject(args);
        }
    }

    /**
     * 删除对象
     *
     * @param objectName
     * @return
     * @throws Exception
     */
    public boolean removeObject(String objectName) throws Exception {
        boolean flag = existBucket(bucketName);
        if (flag) {
            RemoveObjectArgs args = RemoveObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .build();
            minioClient.removeObject(args);
            return true;
        }
        return false;
    }

    /**
     * 获取对象信息
     *
     * @param objectName
     * @return
     * @throws Exception
     */
    public ObjectStat getMessage(String objectName) throws Exception {
        boolean flag = existBucket(bucketName);
        if (flag) {
            ObjectStat statObject = minioClient.statObject(StatObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .build());
            return statObject;
        }
        return null;
    }

    /**
     * 返回的文件路径,不会过期.
     *
     * @param objectName
     * @return
     */
    public String getObjectUrl(String objectName) throws Exception {
        Boolean flag = existBucket(bucketName);
        String url = "";
        if (flag) {
            url = minioClient.getObjectUrl(bucketName, objectName);

        }
        return url;

    }

    /**
     * 下载
     *
     * @param filename
     * @param response
     */
    public void getObject(String filename, HttpServletResponse response) {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = minioClient.getObject(GetObjectArgs.builder().bucket(bucketName).object(filename).build());
            int length = 0;
            byte[] buffer = new byte[1024];
            out = response.getOutputStream();
            response.reset();
            response.addHeader("Content-Disposition",
                    " attachment;filename=" + URLEncoder.encode(filename, "UTF-8"));
            response.setContentType("application/octet-stream");
            while ((length = in.read(buffer)) > 0) {
                out.write(buffer, 0, length);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
            if (out != null) {
                try {
                    out.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    // MinioTemplate.java

    //----------------------------------------------------
    // 【新增】列出存储桶中的所有对象（文件列表）
    //----------------------------------------------------
    /**
     * 列出存储桶中的所有对象（文件列表）
     *
     * @return 包含对象信息的列表，其中 key "objectName" 为文件在MinIO中的唯一标识符
     */
    public List<Map<String, Object>> listObjects() throws Exception {
        // 判断桶是否存在
        if (!existBucket(bucketName)) {
            return Collections.emptyList(); // 如果桶不存在，返回空列表
        }

        // 设置 recursive(true) 递归遍历所有子目录
        Iterable<Result<Item>> results = minioClient.listObjects(
                ListObjectsArgs.builder()
                        .bucket(bucketName)
                        .recursive(true)
                        .build());

        List<Map<String, Object>> objectList = new ArrayList<>();

        // 遍历结果并提取关键信息
        for (Result<Item> result : results) {
            Item item = result.get();
            // 排除目录
            if (item.isDir()) {
                continue;
            }

            Map<String, Object> objectInfo = new HashMap<>();

            String objectName = item.objectName();
            // 【核心标识符】：这个值就是前端选中文件后需要传回给后端的
            objectInfo.put("objectName", objectName);
            objectInfo.put("size", item.size());
            objectInfo.put("lastModified", item.lastModified());

            // 构造文件访问 URL (方便前端直接预览)
            String fileAccessUrl = getObjectUrl(objectName);
            objectInfo.put("accessUrl", fileAccessUrl);

            objectList.add(objectInfo);
        }

        return objectList;
    }

    // MinioTemplate.java

    //----------------------------------------------------
    // 【新增】替换文件（本质是覆盖上传）
    //----------------------------------------------------
    /**
     * 替换 MinIO 中的指定文件（覆盖旧文件）
     *
     * @param objectName 待替换的文件在MinIO中的路径（即旧文件的 objectName）
     * @param newFile 新的 MultipartFile 文件对象
     * @return 替换是否成功
     */
    @SneakyThrows
    public boolean replaceObject(String objectName, MultipartFile newFile) {
        // 2. 调用 putObject 覆盖上传
        // 传入 objectName 即可覆盖，无需 MinIO SDK 额外方法
        try (InputStream inputStream = newFile.getInputStream()) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            // 使用旧的 objectName
                            .stream(inputStream, newFile.getSize(), -1)
                            .contentType(newFile.getContentType())
                            .build());
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 【新增】按天生成文件存储路径
     * 格式为：yyyy/MM/dd/UUID.ext
     * @param fileExt 文件扩展名，例如 .jpg
     * @return 存储路径
     */
    public String generateObjectName(String fileExt) {
        // 1. 获取当前日期，格式化为 yyyy/MM/dd
        LocalDate today = LocalDate.now();
        String datePath = today.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));

        // 2. 生成UUID
        String uuid = UUID.randomUUID().toString().replace("-", "");

        // 3. 组合路径：例如：2025/10/04/a1b2c3d4.docx
        return datePath + "/" + uuid + fileExt;
    }



}