<template>
  <div class="app-container llm-optimization-container">
    <el-card v-loading="loading" class="box-card" header="🚀 Prompt 优化评测结果报告">

      <div v-if="!optimizationData.questionId" class="input-section">
        <h3 class="input-title">输入问题信息以启动优化</h3>
        <el-form ref="inputForm" :model="inputParams" :rules="inputRules" label-width="150px">
          <el-form-item label="问题 ID (Key)" prop="questionId">
            <el-input-number v-model="inputParams.questionId" :min="1" controls-position="right"></el-input-number>
          </el-form-item>
          <el-form-item label="初始 Prompt" prop="initialPrompt">
            <el-input
              type="textarea"
              :rows="4"
              v-model="inputParams.initialPrompt"
              placeholder="请输入需要优化的初始Prompt..."
            ></el-input>
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              icon="el-icon-magic-stick"
              @click="openModelSelectDialog"
              :disabled="loading"
            >
              启动 Prompt 优化评测
            </el-button>
            <el-button
              type="info"
              icon="el-icon-view"
              @click="handleLoadMockReport"
              :disabled="loading"
            >
              加载示例报告 (ID: 1)
            </el-button>
          </el-form-item>
        </el-form>
      </div>

      <el-tabs v-model="activeTab" type="border-card" v-if="optimizationData.questionId">

        <el-tab-pane label="优化结果总结 (第一页)" name="summary">
          <div class="summary-section">
            <h3 class="summary-title">⭐ 最佳 Prompt 优化结果概览</h3>

            <el-row :gutter="20" class="score-display">
              <el-col :span="6">
                <el-statistic title="最终稳定得分" :value="optimizationData.finalStableScore" suffix="分"></el-statistic>
              </el-col>
              <el-col :span="6">
                <el-statistic title="最佳 Prompt 索引" :value="optimizationData.bestPromptIndex"></el-statistic>
              </el-col>
              <el-col :span="6">
                <el-statistic title="初始 Prompt" :value="optimizationData.initialPrompt" :formatter="formatInitialPrompt"></el-statistic>
              </el-col>
              <el-col :span="6">
                <el-statistic title="问题 ID" :value="optimizationData.questionId"></el-statistic>
              </el-col>
            </el-row>

            <el-divider content-position="left">✅ 最佳 Prompt (优化后)</el-divider>
            <el-input
              type="textarea"
              :rows="5"
              :value="optimizationData.bestPrompt"
              readonly
              class="prompt-box best"
            ></el-input>

            <el-divider content-position="left">优化后的三次复评得分</el-divider>
            <el-tag v-for="(score, index) in optimizationData.reEvaluationScores" :key="index" :type="scoreType(score)" class="score-tag">
              第 {{ index + 1 }} 次复评: {{ score }} 分
            </el-tag>
          </div>
        </el-tab-pane>

        <el-tab-pane
          v-for="(record, index) in latestOptimizationRecords"
          :key="index"
          :label="getTabLabel(record, index)"
          :name="`history-${index}`"
        >
          <div class="history-detail">
            <h3 class="history-title">
              {{ record.type === 'Optimization_Trial' ? '优化尝试' : '最终复评' }} 详情 (页码: {{ index + 2 }})
            </h3>

            <p class="average-score-display">
              平均评测得分:
              <el-tag :type="scoreType(record.averageScore)" size="medium">{{ record.averageScore }} 分</el-tag>
              <el-tag type="warning" size="medium" style="margin-left: 10px;">{{ record.type }}</el-tag>
            </p>

            <el-divider content-position="left">优化 Prompt</el-divider>
            <el-input
              type="textarea"
              :rows="4"
              :value="record.prompt"
              readonly
              class="prompt-box history-prompt"
            ></el-input>

            <el-divider content-position="left">模型输出结果 (biz_llm_evaluation_record.model_output_result)</el-divider>
            <el-input
              type="textarea"
              :rows="12"
              :value="getMockModelOutput(record)"
              readonly
              class="prompt-box model-output"
            ></el-input>

          </div>
        </el-tab-pane>

      </el-tabs>

    </el-card>

    <!-- 选择模型节点的对话框 -->
    <el-dialog title="选择评测模型" :visible.sync="modelSelectDialogVisible" width="450px" append-to-body>
      <el-form label-width="100px">
        <el-form-item label="API 节点">
          <el-select v-model="selectedConfigIndex" placeholder="请选择API节点" style="width: 100%">
            <el-option
              v-for="(config, index) in apiConfigs"
              :key="index"
              :label="config.name + ' (' + config.model + ')'"
              :value="index">
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="text" size="mini" icon="el-icon-setting" @click="goToConfig">前往管理模型配置</el-button>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="confirmModelSelection" :loading="loading">确 定</el-button>
        <el-button @click="modelSelectDialogVisible = false">取 消</el-button>
      </div>
    </el-dialog>

  </div>

</template>



<script>
// JavaScript/Vue 逻辑部分保持不变
import { startAndGetOptimizationReport, getOptimizationReportById } from '@/api/system/llm/optimization';

export default {
  name: "LlmOptimizationReport",
  data() {
    return {
      loading: false,
      activeTab: 'summary',
      modelSelectDialogVisible: false,
      apiConfigs: [],
      selectedConfigIndex: 0,
      overrideModel: '',

      // 存储用户输入的参数
      inputParams: {
        questionId: 1,
        initialPrompt: "What motivated Zhao Wei to found WeTech?",
      },
      inputRules: {
        questionId: [{ required: true, message: "问题 ID 不能为空", trigger: "blur" }],
        initialPrompt: [{ required: true, message: "初始 Prompt 不能为空", trigger: "blur" }],
      },

      // 报告数据结构
      optimizationData: {},

      // 模拟的 model_output_result 结构（作为示例数据）
      mockModelOutputTemplate: {
        "Motivation": "Primarily driven by the philosophy of 'doing well by doing good,' merging his lifelong passion for environmentalism with technological innovation. His goal was to prove that profit and planetary protection are not mutually exclusive.",
        "Professional_Background": "Zhao Wei's experience in diverse tech firms exposed him to the industry's significant resource consumption. This led him to believe that technology could be a force for **environmental stewardship** rather than just consumption.",
        "Market_Pain_Points": "Identified a growing market gap for **eco-friendly gadgets** that didn't compromise on performance or design, targeting a segment underserved by large, slow-moving electronics giants.",
        "Core_Vision": "To build a sustainable tech ecosystem, producing high-quality, durable goods (e.g., solar chargers made from recycled plastics).",
        "Target_Customer": "Environmentally conscious consumers and businesses seeking sustainable tech solutions. Operations and community efforts are initially rooted in **Fuzhou** but have expanded to international markets."
      }
    };
  },
  computed: {
    /** 计算属性：获取最新的六条历史记录 (用于 Tab 2-7) */
    latestOptimizationRecords() {
      if (!this.optimizationData.optimizationHistory) return [];
      // 确保只返回最新的 6 条记录
      return this.optimizationData.optimizationHistory.slice(-6);
    }
  },
  created() {
    this.loadConfigs();
  },
  methods: {
    loadConfigs() {
      const saved = localStorage.getItem('deepseek_api_configs');
      if (saved) {
        this.apiConfigs = JSON.parse(saved);
      } else {
        this.apiConfigs = [
          { name: '阿里 Qwen-Plus (默认)', model: 'qwen-plus', baseUrl: 'https://dashscope.aliyuncs.com/compatible-mode/v1', apiKey: 'sk-bf9a9811873b44ceae4e79422dae99b0' },
          { name: '阿里 Qwen-Max (最强)', model: 'qwen-max', baseUrl: 'https://dashscope.aliyuncs.com/compatible-mode/v1', apiKey: 'sk-bf9a9811873b44ceae4e79422dae99b0' },
          { name: 'DeepSeek Chat (V3)', model: 'deepseek-chat', baseUrl: 'https://api.deepseek.com/v1', apiKey: 'sk-36c6537064a8405da56e9dc895dfd271' },
          { name: 'DeepSeek Reasoner (R1)', model: 'deepseek-reasoner', baseUrl: 'https://api.deepseek.com/v1', apiKey: 'sk-36c6537064a8405da56e9dc895dfd271' }
        ];
      }
      this.selectedConfigIndex = 0;
      this.overrideModel = this.apiConfigs[0].model;
    },
    /** 节点选后同步更新模型选项 */
    onConfigChange(index) {
      this.overrideModel = this.apiConfigs[index].model;
    },
    goToConfig() {
      this.$router.push('/system/deepseek/config');
      this.modelSelectDialogVisible = false;
    },
    openModelSelectDialog() {
      this.$refs.inputForm.validate(valid => {
        if (valid) {
          this.loadConfigs(); // 重新加载以防用户在另一页面修改了
          this.modelSelectDialogVisible = true;
        }
      });
    },
    confirmModelSelection() {
      this.modelSelectDialogVisible = false;
      this.handleStartOptimization();
    },
    /** 启动 Prompt 优化流程 */
    handleStartOptimization() {
      const config = this.apiConfigs[this.selectedConfigIndex];
      if (config) {
        this.inputParams.model = this.overrideModel; // 使用选择的具体模型
        this.inputParams.baseUrl = config.baseUrl;
        this.inputParams.apiKey = config.apiKey;
      }
      
      this.loading = true;
      startAndGetOptimizationReport(this.inputParams).then(response => {
        this.optimizationData = response.data;
        this.$modal.msgSuccess(response.msg || "优化启动成功并获取结果！");
        this.activeTab = 'summary'; // 切换到总结页
      }).catch(error => {
        this.$modal.msgError(error.msg || "优化启动失败，请检查后端服务");
      }).finally(() => {
        this.loading = false;
      });
    },

    /** 加载模拟报告数据 */
    handleLoadMockReport() {
      this.loading = true;
      // 使用模拟 API 获取数据
      getOptimizationReportById(1).then(response => {
        this.optimizationData = response.data;
        this.$modal.msgSuccess(response.msg || "加载示例报告成功！");
        this.activeTab = 'summary';
      }).catch(error => {
        this.$modal.msgError(error.msg || "加载模拟数据失败");
      }).finally(() => {
        this.loading = false;
      });
    },

    /** 格式化初始 Prompt，只显示前几个词 */
    formatInitialPrompt(value) {
      if (!value) return 'N/A';
      return value.length > 20 ? value.substring(0, 20) + '...' : value;
    },

    /** 根据分数范围返回 Tag 类型 */
    scoreType(score) {
      const s = parseFloat(score);
      if (s >= 80) return 'success';
      if (s >= 70) return 'warning';
      return 'info';
    },

    /** 获取历史记录 Tab 的标签名称 */
    getTabLabel(record, index) {
      const pageNum = index + 2; // 第二页到第七页
      const typeText = record.type === 'Optimization_Trial' ? '尝试' : '复评';
      return `第${pageNum}页: ${typeText}${record.promptIndex} (${record.averageScore}分)`;
    },

    /** 模拟获取 model_output_result，并格式化为 JSON 字符串 */
    getMockModelOutput(record) {
      // 这里的逻辑保持不变，用于展示 biz_llm_evaluation_record.model_output_result 格式
      const outputObject = {
        record_id: this.optimizationData.questionId + '-' + record.promptIndex,
        prompt_type: record.type,
        prompt_score: record.averageScore,
        model_output_result: this.mockModelOutputTemplate // 引用模拟的对象
      };

      return `【这是模拟从 biz_llm_evaluation_record 表中 model_output_result 字段获取的数据】\n\n` +
        JSON.stringify(outputObject.model_output_result, null, 2);
    }
  }
};
</script>


<style lang="scss" scoped>
// 🚀 修复 SassError：将 `/deep/` 替换为 `::v-deep` 并移除空格
.llm-optimization-container {
  min-height: calc(100vh - 84px);
  padding: 20px;
}
.box-card::v-deep .el-card__header { /* 修正此处 */
  font-size: 20px;
  font-weight: bold;
  color: #303133;
}
.input-section {
  padding: 20px;
  border: 1px dashed #dcdfe6;
  border-radius: 4px;
  margin-bottom: 20px;
}
.input-title {
  color: #409eff;
  font-size: 18px;
  margin-bottom: 20px;
}
.summary-section, .history-detail {
  padding: 10px;
}
.summary-title, .history-title {
  color: #1890ff;
  font-size: 18px;
  margin-bottom: 20px;
  border-bottom: 2px solid #e4e7ed;
  padding-bottom: 10px;
}
.score-display {
  padding: 15px 0;
  text-align: center;
  margin-bottom: 20px;
  .el-statistic {
    padding: 10px;
    background-color: #f7f9fc;
    border-radius: 4px;
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
  }
}
.prompt-box {
  margin-bottom: 20px;

  &.best::v-deep textarea { /* 修正此处 */
    background-color: #f0f9eb;
    color: #67c23a;
    font-weight: bold;
    font-size: 14px;
  }

  &.model-output::v-deep textarea { /* 修正此处 */
    background-color: #fcf6e9;
    font-family: Consolas, monospace;
    font-size: 12px;
  }
}
.score-tag {
  margin-right: 10px;
  margin-bottom: 10px;
  font-size: 13px;
}
.average-score-display {
  font-weight: bold;
  font-size: 14px;
  margin-bottom: 20px;
}
</style>
