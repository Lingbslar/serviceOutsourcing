<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="问题主题" prop="questionTopic">
        <el-input
          v-model="queryParams.questionTopic"
          placeholder="请输入问题主题"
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
          v-hasPermi="['system:question:add']"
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
          v-hasPermi="['system:question:edit']"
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
          v-hasPermi="['system:question:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['system:question:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="questionList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="问题ID" align="center" prop="questionId" />
      <el-table-column label="问题主题" align="center" prop="questionTopic" />
      <el-table-column label="问题内容" align="center" prop="questionContent" />
      <el-table-column label="创建人" align="center" prop="createBy" />
      <el-table-column label="备注" align="center" prop="remark" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleDetail(scope.row)"
            v-hasPermi="['system:question:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['system:question:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['system:question:remove']"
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
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="问题主题" prop="questionTopic">
          <el-input v-model="form.questionTopic" placeholder="请输入问题主题" :disabled="isDetailView" />
        </el-form-item>

        <el-form-item label="问题内容">
          <el-input
            v-model="form.questionContent"
            type="textarea"
            :rows="4"
            placeholder="请输入问题内容"
            :disabled="isDetailView"
          />
        </el-form-item>

        <el-form-item label="参考答案" prop="referenceAnswer">
          <el-input v-model="form.referenceAnswer" type="textarea" :rows="4" placeholder="请输入内容" :disabled="isDetailView" />
        </el-form-item>

        <el-form-item label="详细答案" prop="longAnswer">
          <el-input v-model="form.longAnswer" type="textarea" :rows="4" placeholder="请输入内容" :disabled="isDetailView" />
        </el-form-item>

        <el-form-item label="提取的文档内容" prop="documentExtracted">
          <el-input v-model="form.documentExtracted" type="textarea" :rows="4" placeholder="请输入内容" :disabled="isDetailView" />
        </el-form-item>

        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="4" placeholder="请输入内容" :disabled="isDetailView" />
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
import { listQuestion, getQuestion, delQuestion, addQuestion, updateQuestion } from "@/api/system/question"

export default {
  name: "Question",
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
      // 问题信息表格数据
      questionList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 是否为详情查看模式 (true 表示只读)
      isDetailView: false,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        questionTopic: null,
        questionContent: null,
        referenceAnswer: null,
        longAnswer: null,
        documentExtracted: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        questionTopic: [
          { required: true, message: "问题主题不能为空", trigger: "blur" }
        ],
        questionContent: [
          { required: true, message: "问题内容不能为空", trigger: "blur" }
        ],
        referenceAnswer: [
          { required: true, message: "参考答案不能为空", trigger: "blur" }
        ],
        longAnswer: [
          { required: true, message: "详细答案不能为空", trigger: "blur" }
        ],
        documentExtracted: [
          { required: true, message: "提取的文档内容不能为空", trigger: "blur" }
        ],
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** 查询问题信息列表 */
    getList() {
      this.loading = true
      listQuestion(this.queryParams).then(response => {
        this.questionList = response.rows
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
        questionId: null,
        questionTopic: null,
        questionContent: null,
        referenceAnswer: null,
        longAnswer: null,
        documentExtracted: null,
        createBy: null,
        createTime: null,
        updateBy: null,
        updateTime: null,
        remark: null
      }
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
      this.ids = selection.map(item => item.questionId)
      this.single = selection.length!==1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加问题信息"
      this.isDetailView = false
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      this.isDetailView = false
      const questionId = row.questionId || this.ids
      getQuestion(questionId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改问题信息"
      })
    },
    /** 详情按钮操作 */
    handleDetail(row) {
      this.reset()
      this.isDetailView = true // 设置为详情模式
      const questionId = row.questionId
      getQuestion(questionId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "问题详细信息"
      })
    },
    /** 提交按钮 */
    submitForm() {
      if (this.isDetailView) return;

      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.questionId != null) {
            updateQuestion(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addQuestion(this.form).then(response => {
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
      const questionIds = row.questionId || this.ids
      this.$modal.confirm('是否确认删除问题信息编号为"' + questionIds + '"的数据项？').then(function() {
        return delQuestion(questionIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('system/question/export', {
        ...this.queryParams
      }, `question_${new Date().getTime()}.xlsx`)
    }
  }
}
</script>
