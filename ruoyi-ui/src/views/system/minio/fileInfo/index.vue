<template>
  <div class="app-container">
    <h2>📂 MinIO 底层文件操作</h2>

    <el-card class="mb20">
      <div slot="header">
        <span>文件上传</span>
      </div>

      <el-upload
        ref="upload"
        class="upload-demo"
        action="#"
        :http-request="handleUploadRequest"
        :show-file-list="true"
        :auto-upload="true"
        :limit="1"
        :on-exceed="handleExceed"
      >
        <el-button slot="trigger" size="small" type="primary" icon="el-icon-upload">选择文件上传</el-button>
        <div slot="tip" class="el-upload__tip">支持常见文件类型，单个文件大小限制10MB (RuoYi配置)</div>
      </el-upload>
    </el-card>

    <el-card>
      <div slot="header">
        <span>MinIO 文件列表</span>
        <el-button style="float: right; padding: 3px 0" type="text" icon="el-icon-refresh" @click="getList">刷新</el-button>
      </div>

      <el-table v-loading="loading" :data="objectList" border>
        <el-table-column label="文件名" align="left" prop="objectName" :show-overflow-tooltip="true" />
        <el-table-column label="大小 (KB)" align="center" prop="size" width="100">
          <template slot-scope="scope">
            {{ (scope.row.size / 1024).toFixed(2) }}
          </template>
        </el-table-column>
        <el-table-column label="最后修改时间" align="center" prop="lastModified" width="180">
          <template slot-scope="scope">
            <span>{{ parseTime(scope.row.lastModified) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="250">
          <template slot-scope="scope">
            <el-button
              size="mini"
              type="text"
              icon="el-icon-download"
              @click="handleDownload(scope.row.objectName)"
              v-hasPermi="['module:minio:download']"
            >下载</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-refresh"
              @click="openReplaceDialog(scope.row.objectName)"
              v-hasPermi="['module:minio:edit']"
            >替换</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-delete"
              @click="handleDelete(scope.row.objectName)"
              v-hasPermi="['module:minio:remove']"
            >删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog :title="replaceTitle" :visible.sync="openReplace" width="400px" append-to-body>
      <p>替换目标：<el-tag type="info">{{ replacingObjectName }}</el-tag></p>
      <el-upload
        ref="replaceUpload"
        action="#"
        :http-request="handleReplaceRequest"
        :show-file-list="true"
        :auto-upload="false"
        :limit="1"
        :on-exceed="handleExceed"
        :on-change="handleReplaceFileChange"
        :file-list="replaceFileList"
      >
        <el-button size="small" type="primary" icon="el-icon-upload">选择新文件</el-button>
      </el-upload>
      <div slot="footer" class="dialog-footer">
        <el-button @click="openReplace = false">取 消</el-button>
        <el-button type="primary" @click="submitReplace" :loading="replaceLoading">确 定 替换</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
// 导入路径修正为 module，因为 MinIOController 路由是 /minio1 (module)
import { minioUploadFile, minioDownloadFile, minioListObjects, minioRemoveFile, minioReplaceFile } from '@/api/system/minio';
import { parseTime } from '@/utils/ruoyi';

export default {
  name: "MinioObjectManagement",
  data() {
    return {
      loading: false,
      objectList: [],
      // 替换功能相关
      openReplace: false,
      replaceLoading: false,
      replaceTitle: '文件替换',
      replacingObjectName: '',
      replaceFile: null,
      replaceFileList: [],
    };
  },
  created() {
    this.getList();
  },
  methods: {
    parseTime,

    /** 查询 MinIO 文件列表 */
    getList() {
      this.loading = true;
      minioListObjects().then(response => {
        this.objectList = response.data || [];
        this.loading = false;
      }).catch(() => {
        this.$modal.msgError("文件列表加载失败");
        this.loading = false;
      });
    },

    /** 文件上传请求 */
    handleUploadRequest(options) {
      this.$modal.loading("文件上传中...");
      minioUploadFile(options.file).then(response => {
        this.$modal.closeLoading();
        this.$modal.msgSuccess("文件上传成功!");
        this.getList(); // 刷新列表
      }).catch(error => {
        this.$modal.closeLoading();
        this.$modal.msgError(error.msg || "上传失败!");
      }).finally(() => {
        this.$refs.upload.clearFiles(); // 清空上传列表
      });
    },

    /** 文件下载 */
    handleDownload(objectName) {
      this.$modal.loading(`正在准备下载文件: ${objectName}`);
      minioDownloadFile(objectName).then(response => {
        this.$modal.closeLoading();
        const blob = response.data;

        // 检查 Blob 内容是否是 JSON 错误 (用于处理下载失败的非文件流响应)
        if (blob.type.includes('json') || blob.type.includes('text/html')) {
          const reader = new FileReader();
          reader.onload = () => {
            try {
              const errorObj = JSON.parse(reader.result);
              this.$modal.msgError(errorObj.msg || '下载请求失败，请检查权限。');
            } catch (e) {
              this.$modal.msgError('下载失败，服务器返回了非标准响应。');
            }
          };
          reader.readAsText(blob);
        } else {
          // 成功：调用下载工具处理文件流 (假设 this.download 可用)
          this.download(blob, objectName);
          this.$modal.msgSuccess("文件下载成功!");
        }
      }).catch(error => {
        this.$modal.closeLoading();
        this.$modal.msgError(error.msg || "下载失败!");
      });
    }, // <-- 修复点：确保这里有逗号

    /** 文件删除 */
    handleDelete(objectName) {
      this.$modal.confirm(`是否确认删除文件: ${objectName}？ (此操作不可撤销)`).then(() => {
        return minioRemoveFile(objectName);
      }).then(response => {
        this.$modal.msgSuccess(response.msg || "删除成功!");
        this.getList();
      }).catch(() => {});
    },

    // --- 文件替换相关逻辑 ---

    /** 打开替换对话框 */
    openReplaceDialog(objectName) {
      this.replacingObjectName = objectName;
      this.replaceFile = null;
      this.replaceFileList = [];
      this.openReplace = true;
    },

    /** 文件选择改变 */
    handleReplaceFileChange(file, fileList) {
      // 只允许单个文件
      if (fileList.length > 1) {
        fileList.splice(0, fileList.length - 1);
      }
      this.replaceFile = file.raw;
    },

    /** 处理文件超出限制 */
    handleExceed(files, fileList) {
      this.$modal.msgWarning(`当前限制选择 1 个文件，本次选择了 ${files.length} 个文件`);
    },

    /** 提交替换请求 */
    submitReplace() {
      if (!this.replaceFile) {
        this.$modal.msgError("请选择一个新文件进行替换！");
        return;
      }

      this.replaceLoading = true;
      this.$modal.loading(`正在替换文件: ${this.replacingObjectName}`);

      minioReplaceFile(this.replacingObjectName, this.replaceFile).then(response => {
        this.$modal.closeLoading();
        this.$modal.msgSuccess(response.msg || "文件内容替换成功!");
        this.openReplace = false;
        this.getList();
      }).catch(error => {
        this.$modal.closeLoading();
        this.$modal.msgError(error.msg || "文件替换失败!");
      }).finally(() => {
        this.replaceLoading = false;
        this.replaceFile = null; // 清空选择的文件
      });
    },

    /** 占位函数，确保 El-Upload 不使用默认的 action */
    handleReplaceRequest() {
      // Do nothing, handled by submitReplace
    }
  }
};
</script>

<style scoped>
.mb20 {
  margin-bottom: 20px;
}
</style>
