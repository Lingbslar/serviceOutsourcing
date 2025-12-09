<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="任务名称" prop="taskName">
        <el-input
          v-model="queryParams.taskName"
          placeholder="请输入任务名称"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="模型名称" prop="modelName">
        <el-input
          v-model="queryParams.modelName"
          placeholder="请输入大模型名称"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="评测标准" prop="evaluationMethod">
        <el-input
          v-model="queryParams.evaluationMethod"
          placeholder="请输入评测标准"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="评测分数 " prop="finalScore">
        <el-input
          v-model="queryParams.finalScore"
          placeholder="请输入最终评测分数 "
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['system:record:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:record:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:record:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['system:record:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="recordList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="记录ID" align="center" prop="recordId" />
      <el-table-column label="任务名称" align="center" prop="taskName" />
      <el-table-column label="大模型名称" align="center" prop="modelName" />
      <el-table-column label="最终评测分数 " align="center" prop="finalScore" />
      <el-table-column label="备注/说明" align="center" prop="remark" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleDetail(scope.row)"
            v-hasPermi="['system:record:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['system:record:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['system:record:remove']"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <el-dialog :title="title" :visible.sync="open" width="800px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="任务名称" prop="taskName">
          <el-input v-model="form.taskName" placeholder="请输入任务名称" :disabled="isDetailView" />
        </el-form-item>
        <el-form-item label="大模型名称" prop="modelName">
          <el-input v-model="form.modelName" placeholder="请输入大模型名称" :disabled="isDetailView" />
        </el-form-item>
        <el-form-item label="评测标准" prop="evaluationMethod">
          <el-input v-model="form.evaluationMethod" placeholder="请输入评测标准" :disabled="isDetailView" />
        </el-form-item>
        <el-form-item label="最终评测分数 " prop="finalScore">
          <el-input v-model="form.finalScore" placeholder="请输入最终评测分数 " :disabled="isDetailView" />
        </el-form-item>
        <el-form-item label="是否使用 Prompt 调优 " prop="isPromptTuned">
          <el-radio-group v-model="form.isPromptTuned" :disabled="isDetailView">
            <el-radio
              v-for="dict in dict.type.sys_yes_no"
              :key="dict.value"
              :label="dict.value"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="数据集ID " prop="datasetFileId">
          <el-input v-model="form.datasetFileId" placeholder="请输入数据集ID " :disabled="isDetailView" />
        </el-form-item>

        <el-form-item label=" Prompt 内容" prop="inputPrompt">
          <el-input v-model="form.inputPrompt" type="textarea" :rows="4" placeholder="请输入内容" :disabled="isDetailView" />
        </el-form-item>

        <el-form-item label="返回结果" prop="modelOutputResult">
          <el-input v-model="form.modelOutputResult" type="textarea" :rows="4" placeholder="请输入内容" :disabled="isDetailView" />
        </el-form-item>

        <el-form-item label="评测人ID" prop="deptId">
          <el-input v-model="form.deptId" placeholder="请输入评测人ID" :disabled="isDetailView" />
        </el-form-item>

        <el-form-item label="备注/说明" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="4" placeholder="请输入内容" :disabled="isDetailView" />
        </el-form-item>

        <el-form-item label="删除标志" prop="delFlag">
          <el-input v-model="form.delFlag" placeholder="请输入删除标志" :disabled="isDetailView" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm" v-show="!isDetailView">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listRecord, getRecord, delRecord, addRecord, updateRecord } from "@/api/system/record"

export default {
  name: "Record",
  dicts: ['sys_yes_no'],
  data() {
    return {
      // 遮罩层
      loading: true,
      // 选中数组
      ids: [],
      // 非单个禁用
      single: true,
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // 总条数
      total: 0,
      // 大模型能力评测记录表格数据
      recordList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 【新增】是否为详情查看模式 (true 表示只读)
      isDetailView: false,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        taskName: null,
        modelName: null,
        evaluationMethod: null,
        finalScore: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        taskName: [
          { required: true, message: "任务名称不能为空", trigger: "blur" }
        ],
        modelName: [
          { required: true, message: "大模型名称不能为空", trigger: "blur" }
        ],
        evaluationMethod: [
          { required: true, message: "评测标准不能为空", trigger: "blur" }
        ],
        finalScore: [
          { required: true, message: "最终评测分数 不能为空", trigger: "blur" }
        ],
        isPromptTuned: [
          { required: true, message: "是否使用 Prompt 调优 不能为空", trigger: "change" }
        ],
        inputPrompt: [
          { required: true, message: " Prompt 内容不能为空", trigger: "blur" }
        ],
        modelOutputResult: [
          { required: true, message: "返回结果不能为空", trigger: "blur" }
        ],
        delFlag: [
          { required: true, message: "删除标志不能为空", trigger: "blur" }
        ]
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** 查询大模型能力评测记录列表 */
    getList() {
      this.loading = true
      listRecord(this.queryParams).then(response => {
        this.recordList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    // 取消按钮
    cancel() {
      this.open = false
      this.reset()
    },
    // 表单重置
    reset() {
      this.form = {
        recordId: null,
        taskName: null,
        modelName: null,
        evaluationMethod: null,
        finalScore: null,
        isPromptTuned: null,
        datasetFileId: null,
        inputPrompt: null,
        modelOutputResult: null,
        deptId: null,
        createBy: null,
        createTime: null,
        remark: null,
        delFlag: null
      }
      // 【关键修改点】：重置 isDetailView 状态
      this.isDetailView = false
      this.resetForm("form")
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.recordId)
      this.single = selection.length!==1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加大模型能力评测记录"
      this.isDetailView = false // 确保是编辑/新增模式
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      this.isDetailView = false // 确保是编辑/新增模式
      const recordId = row.recordId || this.ids
      getRecord(recordId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改大模型能力评测记录"
      })
    },
    /** 【新增】详情按钮操作 */
    handleDetail(row) {
      this.reset()
      this.isDetailView = true // 【关键点】：设置为详情模式
      const recordId = row.recordId
      getRecord(recordId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "大模型能力评测记录详情"
      })
    },
    /** 提交按钮 */
    submitForm() {
      // 只有在非详情模式下才允许提交
      if (this.isDetailView) return;

      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.recordId != null) {
            updateRecord(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addRecord(this.form).then(response => {
              this.$modal.msgSuccess("新增成功")
              this.open = false
              this.getList()
            })
          }
        }
      })
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const recordIds = row.recordId || this.ids
      this.$modal.confirm('是否确认删除大模型能力评测记录编号为"' + recordIds + '"的数据项？').then(function() {
        return delRecord(recordIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('system/record/export', {
        ...this.queryParams
      }, `record_${new Date().getTime()}.xlsx`)
    }
  }
}
</script>
