<template>
  <div class="app-container">
    <el-card class="box-card">
      <div slot="header" class="clearfix">
        <span>API 节点与模型配置</span>
        <el-button style="float: right; padding: 3px 0" type="text" @click="handleAdd">添加新配置</el-button>
      </div>
      
      <el-table :data="apiConfigs" style="width: 100%">
        <el-table-column prop="name" label="配置名称" width="150"></el-table-column>
        <el-table-column prop="model" label="模型 (Model)" width="180"></el-table-column>
        <el-table-column prop="baseUrl" label="API Base URL"></el-table-column>
        <el-table-column prop="apiKey" label="API Key">
          <template slot-scope="scope">
            <span>{{ scope.row.apiKey ? '***************' : '' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template slot-scope="scope">
            <el-button size="mini" type="text" icon="el-icon-edit" @click="handleEdit(scope.row, scope.$index)">编辑</el-button>
            <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.$index)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="配置名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入配置名称，如：DeepSeek官方 或 阿里云Qwen" />
        </el-form-item>
        <el-form-item label="模型名称" prop="model">
          <el-select v-model="form.model" placeholder="请选择或输入模型名称" filterable allow-create style="width: 100%">
            <el-option-group label="DeepSeek">
              <el-option label="deepseek-chat" value="deepseek-chat" />
              <el-option label="deepseek-reasoner (R1/Research)" value="deepseek-reasoner" />
            </el-option-group>
            <el-option-group label="阿里云通义千问">
              <el-option label="qwen-turbo" value="qwen-turbo" />
              <el-option label="qwen-plus" value="qwen-plus" />
              <el-option label="qwen-max" value="qwen-max" />
              <el-option label="qwen-long" value="qwen-long" />
            </el-option-group>
          </el-select>
        </el-form-item>
        <el-form-item label="Base URL" prop="baseUrl">
          <el-input v-model="form.baseUrl" placeholder="请输入API基地址" />
        </el-form-item>
        <el-form-item label="API Key" prop="apiKey">
          <el-input v-model="form.apiKey" type="password" placeholder="请输入API Key" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: "DeepSeekConfig",
  data() {
    return {
      // API 配置列表
      apiConfigs: [],
      // 弹出层标题
      dialogTitle: "",
      // 是否显示弹出层
      dialogVisible: false,
      // 表单参数
      form: {},
      // 当前编辑的索引
      currentIndex: -1,
      // 表单校验
      rules: {
        name: [
          { required: true, message: "配置名称不能为空", trigger: "blur" }
        ],
        model: [
          { required: true, message: "模型名称不能为空", trigger: "blur" }
        ],
        baseUrl: [
          { required: true, message: "Base URL不能为空", trigger: "blur" }
        ],
        apiKey: [
          { required: true, message: "API Key不能为空", trigger: "blur" }
        ]
      }
    };
  },
  created() {
    this.getList();
  },
  methods: {
    // 获取保存的配置
    getList() {
      const saved = localStorage.getItem('deepseek_api_configs');
      if (saved) {
        this.apiConfigs = JSON.parse(saved);
        // 如果已存在配置，且没有阿里或DeepSeek，可以考虑在此合并，
        // 但为了简单，如果用户从未配置过，我们将提供这组默认值。
      } else {
        // 提供默认值
        this.apiConfigs = [
          {
            name: '阿里 Qwen-Plus (默认)',
            model: 'qwen-plus',
            baseUrl: 'https://dashscope.aliyuncs.com/compatible-mode/v1',
            apiKey: 'sk-bf9a9811873b44ceae4e79422dae99b0'
          },
          {
            name: '阿里 Qwen-Max (最强)',
            model: 'qwen-max',
            baseUrl: 'https://dashscope.aliyuncs.com/compatible-mode/v1',
            apiKey: 'sk-bf9a9811873b44ceae4e79422dae99b0'
          },
          {
            name: 'DeepSeek Chat (V3)',
            model: 'deepseek-chat',
            baseUrl: 'https://api.deepseek.com/v1',
            apiKey: 'sk-36c6537064a8405da56e9dc895dfd271'
          },
          {
            name: 'DeepSeek Reasoner (R1)',
            model: 'deepseek-reasoner',
            baseUrl: 'https://api.deepseek.com/v1',
            apiKey: 'sk-36c6537064a8405da56e9dc895dfd271'
          }
        ];
        this.saveList();
      }
    },
    // 保存配置到本地
    saveList() {
      localStorage.setItem('deepseek_api_configs', JSON.stringify(this.apiConfigs));
    },
    // 取消按钮
    cancel() {
      this.dialogVisible = false;
      this.reset();
    },
    // 表单重置
    reset() {
      this.form = {
        name: undefined,
        model: undefined,
        baseUrl: undefined,
        apiKey: undefined
      };
      this.resetForm("form");
    },
    // 新增按钮操作
    handleAdd() {
      this.reset();
      this.currentIndex = -1;
      this.dialogTitle = "添加 API 配置";
      this.dialogVisible = true;
    },
    // 修改按钮操作
    handleEdit(row, index) {
      this.reset();
      this.form = Object.assign({}, row);
      this.currentIndex = index;
      this.dialogTitle = "修改 API 配置";
      this.dialogVisible = true;
    },
    // 提交按钮
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.currentIndex > -1) {
            // 修改
            this.$set(this.apiConfigs, this.currentIndex, Object.assign({}, this.form));
            this.$modal.msgSuccess("修改成功");
          } else {
            // 新增
            this.apiConfigs.push(Object.assign({}, this.form));
            this.$modal.msgSuccess("添加成功");
          }
          this.saveList();
          this.dialogVisible = false;
        }
      });
    },
    // 删除按钮操作
    handleDelete(index) {
      this.$confirm('是否确认删除该配置项?', "警告", {
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          type: "warning"
        }).then(() => {
          this.apiConfigs.splice(index, 1);
          this.saveList();
          this.$modal.msgSuccess("删除成功");
        }).catch(() => {});
    }
  }
};
</script>
