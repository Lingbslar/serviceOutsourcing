<template>
  <div class="app-container">
    <h2>📂 MinIO 底层文件操作</h2>

    <el-card class="mb20">
      <div slot="header">
        <span>文件上传</span>
      </div>

      <el-form label-width="100px" style="max-width: 500px">
        <el-form-item label="自定义名">
          <el-input v-model="uploadFileName" placeholder="请输入文件名（选填，不含后缀）" clearable @keyup.enter.native="submitUpload">
            <template slot="append">{{ uploadFileExt }}</template>
          </el-input>
        </el-form-item>
        <el-form-item label="选择文件">
          <el-upload
            ref="upload"
            class="upload-demo"
            action="#"
            :http-request="handleUploadRequest"
            :show-file-list="true"
            :auto-upload="false"
            :limit="1"
            :on-exceed="handleExceed"
            :on-change="handleFileChange"
          >
            <el-button slot="trigger" size="small" type="info" icon="el-icon-folder-opened">选择文件</el-button>
            <el-button style="margin-left: 10px;" size="small" type="primary" icon="el-icon-upload" @click="submitUpload" :disabled="!selectedFile">立即上传</el-button>
            <div slot="tip" class="el-upload__tip">单个文件大小限制10MB；留空则自动生成UUID名</div>
          </el-upload>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <div slot="header">
        <span>MinIO 文件列表</span>
        <el-button style="float: right; padding: 3px 0" type="text" icon="el-icon-refresh" @click="getList">刷新</el-button>
      </div>

      <!-- 搜索筛选区域 -->
      <el-form :inline="true" size="small" class="mb20">
        <el-form-item label="文件名">
          <el-input v-model="searchName" placeholder="请输入文件名关键词" clearable @keyup.enter.native="handleSearch" />
        </el-form-item>
        <el-form-item label="文件类型">
          <el-select v-model="searchType" placeholder="选择文件类型" clearable>
            <el-option label="图片" value="image" />
            <el-option label="文档" value="document" />
            <el-option label="压缩包" value="archive" />
            <el-option label="文本" value="text" />
            <el-option label="可执行文件" value="exe" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="handleSearch">搜索</el-button>
          <el-button icon="el-icon-refresh" @click="handleResetSearch">重置</el-button>
          <el-button type="warning" icon="el-icon-download" @click="handleExportExcel">导出Excel</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="filteredList" border stripe size="medium">
        <el-table-column label="文件信息" align="left" min-width="300">
          <template slot-scope="scope">
            <div class="file-info-cell">
              <div class="file-icon">
                <i :class="getFileIcon(scope.row.objectName)"></i>
              </div>
              <div class="file-texts">
                <div class="file-name-row">
                  <span class="main-name">{{ scope.row.originalName || getBaseName(scope.row.objectName) }}</span>
                  <el-link 
                    v-if="isImage(scope.row.objectName)" 
                    type="primary" 
                    icon="el-icon-view" 
                    style="margin-left: 10px; font-size: 12px"
                    @click="handlePreview(scope.row.objectName)"
                  >预览</el-link>
                </div>
                <div class="path-name">📂 {{ getDirName(scope.row.objectName) }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="大小" align="center" width="120">
          <template slot-scope="scope">
            <el-tag size="small" type="info">{{ (scope.row.size / 1024).toFixed(1) }} KB</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最后修改时间" align="center" prop="lastModified" width="180">
          <template slot-scope="scope">
            <span style="color: #666">{{ parseTime(scope.row.lastModified) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="220">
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
              style="color: #f56c6c"
              @click="handleDelete(scope.row.objectName)"
              v-hasPermi="['module:minio:remove']"
            >删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 图片预览对话框 -->
      <el-dialog title="图片预览" :visible.sync="previewVisible" width="60%" append-to-body>
        <div style="text-align: center">
          <img :src="previewUrl" style="max-width: 100%; border-radius: 8px; box-shadow: 0 4px 12px rgba(0,0,0,0.1)" />
        </div>
      </el-dialog>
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
      // 搜索筛选
      searchName: '',
      searchType: '',
      // 替换功能相关
      openReplace: false,
      replaceLoading: false,
      replaceTitle: '文件替换',
      replacingObjectName: '',
      replaceFile: null,
      replaceFileList: [],
      // 新增上传参数
      uploadFileName: '',
      uploadFileExt: '',
      selectedFile: null,
      // 预览
      previewVisible: false,
      previewUrl: ''
    };
  },
  computed: {
    /** 根据搜索条件过滤后的文件列表 */
    filteredList() {
      let list = this.objectList;
      // 按文件名筛选
      if (this.searchName) {
        const keyword = this.searchName.toLowerCase();
        list = list.filter(item => {
          const name = (item.originalName || item.objectName || '').toLowerCase();
          return name.includes(keyword);
        });
      }
      // 按文件类型筛选
      if (this.searchType) {
        list = list.filter(item => {
          const ext = (item.objectName || '').substring((item.objectName || '').lastIndexOf('.') + 1).toLowerCase();
          switch (this.searchType) {
            case 'image':
              return ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'svg', 'webp'].includes(ext);
            case 'document':
              return ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext);
            case 'archive':
              return ['zip', 'rar', '7z', 'tar', 'gz'].includes(ext);
            case 'text':
              return ['txt', 'csv', 'log', 'md', 'json', 'xml', 'yml', 'yaml'].includes(ext);
            case 'exe':
              return ['exe', 'msi', 'bat', 'sh'].includes(ext);
            default:
              return true;
          }
        });
      }
      return list;
    }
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

    /** 搜索按钮 */
    handleSearch() {
      // filteredList 是 computed 属性，会自动响应
    },

    /** 重置搜索 */
    handleResetSearch() {
      this.searchName = '';
      this.searchType = '';
    },

    /** 导出 Excel */
    handleExportExcel() {
      const data = this.filteredList;
      if (!data || data.length === 0) {
        this.$modal.msgWarning("当前列表没有数据，无法导出");
        return;
      }

      // 构建 CSV 内容（兼容中文的 Excel 格式）
      const BOM = '\uFEFF';
      const header = ['文件名称', '存储路径', '文件大小(KB)', '最后修改时间'];
      const rows = data.map(item => {
        const name = item.originalName || this.getBaseName(item.objectName);
        const path = item.objectName || '';
        const size = (item.size / 1024).toFixed(1);
        const time = this.parseTime(item.lastModified) || '';
        // CSV 中对包含逗号/引号的内容用双引号包裹
        return [
          '"' + name.replace(/"/g, '""') + '"',
          '"' + path.replace(/"/g, '""') + '"',
          size,
          '"' + time + '"'
        ].join(',');
      });

      const csvContent = BOM + header.join(',') + '\n' + rows.join('\n');
      const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `MinIO文件列表_${new Date().getTime()}.csv`;
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      window.URL.revokeObjectURL(url);
      this.$modal.msgSuccess("导出成功！");
    },

    /** 文件选择状态改变 */
    handleFileChange(file) {
      if (file) {
        this.selectedFile = file.raw;
        const name = file.name;
        const dotIndex = name.lastIndexOf('.');
        if (dotIndex !== -1) {
          this.uploadFileExt = name.substring(dotIndex);
          // 默认填充原始文件名（不含后缀）
          if (!this.uploadFileName) {
            this.uploadFileName = name.substring(0, dotIndex);
          }
        }
      } else {
        this.selectedFile = null;
        this.uploadFileExt = '';
      }
    },

    /** 触发上传 */
    submitUpload() {
      if (!this.selectedFile) {
        this.$modal.msgWarning("请先选择一个文件");
        return;
      }
      this.$refs.upload.submit();
    },

    /** 文件上传请求 */
    handleUploadRequest(options) {
      this.$modal.loading("文件上传中...");
      minioUploadFile(options.file, this.uploadFileName).then(response => {
        this.$modal.closeLoading();
        this.$modal.msgSuccess("文件上传成功!");
        this.uploadFileName = '';
        this.uploadFileExt = '';
        this.selectedFile = null;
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
      let fileName = objectName;
      if (fileName.includes("/")) {
        fileName = fileName.substring(fileName.lastIndexOf("/") + 1);
      }
      this.download('minio1/download', {
        objectName: objectName
      }, fileName)
    },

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
    },

    // --- 路径工具函数 ---
    getBaseName(name) {
      if (!name) return "";
      return name.substring(name.lastIndexOf("/") + 1);
    },
    getDirName(name) {
      if (!name || !name.includes("/")) return "根目录";
      return name.substring(0, name.lastIndexOf("/")).replace(/\//g, " / ");
    },
    getFileIcon(name) {
      const ext = name.substring(name.lastIndexOf(".") + 1).toLowerCase();
      const map = {
        'jpg': 'el-icon-picture-outline',
        'jpeg': 'el-icon-picture-outline',
        'png': 'el-icon-picture-outline',
        'gif': 'el-icon-picture-outline',
        'pdf': 'el-icon-document',
        'docx': 'el-icon-document',
        'xlsx': 'el-icon-tickets',
        'zip': 'el-icon-box',
        'rar': 'el-icon-box',
        'txt': 'el-icon-document-remove'
      };
      return map[ext] || 'el-icon-document';
    },
    isImage(name) {
      const ext = name.substring(name.lastIndexOf(".") + 1).toLowerCase();
      return ['jpg', 'jpeg', 'png', 'gif'].includes(ext);
    },
    handlePreview(objectName) {
      // 找到该行对应的 accessUrl
      const row = this.objectList.find(item => item.objectName === objectName);
      if (row && row.accessUrl) {
        this.previewUrl = row.accessUrl;
        this.previewVisible = true;
      } else {
        this.$modal.msgError("无法获取该文件的预览地址");
      }
    }
  }
};
</script>

<style scoped>
.mb20 {
  margin-bottom: 20px;
}
.file-info-cell {
  display: flex;
  align-items: center;
}
.file-icon {
  font-size: 28px;
  color: #409EFF;
  margin-right: 15px;
  background: #f0f7ff;
  width: 45px;
  height: 45px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
}
.file-texts {
  display: flex;
  flex-direction: column;
}
.file-name-row {
  display: flex;
  align-items: center;
}
.main-name {
  font-weight: 600;
  color: #333;
  font-size: 14px;
}
.path-name {
  font-size: 11px;
  color: #999;
  margin-top: 4px;
}
</style>
