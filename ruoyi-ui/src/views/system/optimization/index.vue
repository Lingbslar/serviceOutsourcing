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
                <el-statistic title="最终稳定得分" :value="optimizationData.finalStableScore || 0" suffix="分"></el-statistic>
              </el-col>
              <el-col :span="6">
                <el-statistic title="最佳 Prompt 索引" :value="optimizationData.bestPromptIndex || 0"></el-statistic>
              </el-col>
              <el-col :span="6">
                <div class="el-statistic">
                  <div class="head"><span class="title">初始 Prompt</span></div>
                  <div class="con">
                    <el-tooltip class="item" effect="dark" :content="optimizationData.initialPrompt" placement="top">
                      <span class="value clickable-text">
                        {{ formatInitialPrompt(optimizationData.initialPrompt) }}
                      </span>
                    </el-tooltip>
                  </div>
                </div>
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
import { startAndGetOptimizationReport, getOptimizationReportById } from '@/api/system/llm/optimization';
import { listModelConfigDecrypted } from '@/api/system/modelConfig';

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

      inputParams: {
        questionId: 1,
        initialPrompt: "What motivated Zhao Wei to found WeTech?",
      },
      inputRules: {
        questionId: [{ required: true, message: "问题 ID 不能为空", trigger: "blur" }],
        initialPrompt: [{ required: true, message: "初始 Prompt 不能为空", trigger: "blur" }],
      },

      optimizationData: {},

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
    latestOptimizationRecords() {
      if (!this.optimizationData.optimizationHistory) return [];
      return this.optimizationData.optimizationHistory.slice(-6);
    }
  },
  created() {
    this.loadConfigs();
  },
  methods: {
    loadConfigs() {
      listModelConfigDecrypted({ status: '0' }).then(response => {
        const list = response.data || [];
        this.apiConfigs = list.map(item => ({
          configId: item.configId,
          name: item.configName,
          model: item.modelName,
          baseUrl: item.baseUrl,
          apiKey: item.apiKey
        }));
        if (this.apiConfigs.length > 0) {
          this.selectedConfigIndex = 0;
          this.overrideModel = this.apiConfigs[0].model;
        }
      }).catch(() => {
        this.$modal.msgError('加载模型配置失败');
      });
    },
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
          this.loadConfigs();
          this.modelSelectDialogVisible = true;
        }
      });
    },
    confirmModelSelection() {
      this.modelSelectDialogVisible = false;
      this.handleStartOptimization();
    },
    handleStartOptimization() {
      const config = this.apiConfigs[this.selectedConfigIndex];
      const currentPrompt = this.inputParams.initialPrompt;

      if (config) {
        this.inputParams.model = this.overrideModel;
        this.inputParams.baseUrl = config.baseUrl;
        this.inputParams.apiKey = config.apiKey;
      }

      this.loading = true;
      startAndGetOptimizationReport(this.inputParams).then(response => {
        // 使用解构赋值确保响应式
        this.optimizationData = {
          ...response.data,
          initialPrompt: response.data.initialPrompt || currentPrompt
        };
        this.$modal.msgSuccess(response.msg || "优化启动成功！");
        this.activeTab = 'summary';
      }).catch(error => {
        this.$modal.msgError(error.msg || "优化启动失败");
      }).finally(() => {
        this.loading = false;
      });
    },
    handleLoadMockReport() {
      this.loading = true;
      const casePrompt = "What motivated Zhao Wei to found WeTech?";

      getOptimizationReportById(1).then(response => {
        // 强制合并数据，确保 Vue 监听到变化
        this.optimizationData = Object.assign({}, response.data, { initialPrompt: casePrompt });
        this.inputParams.initialPrompt = casePrompt;
        this.$modal.msgSuccess(response.msg || "加载示例报告成功！");
        this.activeTab = 'summary';
      }).catch(error => {
        this.$modal.msgError(error.msg || "加载模拟数据失败");
      }).finally(() => {
        this.loading = false;
      });
    },
    formatInitialPrompt(value) {
      if (!value) return 'N/A';
      const str = String(value);
      return str.length > 15 ? str.substring(0, 15) + '...' : str;
    },
    scoreType(score) {
      const s = parseFloat(score);
      if (s >= 80) return 'success';
      if (s >= 70) return 'warning';
      return 'info';
    },
    getTabLabel(record, index) {
      const pageNum = index + 2;
      const typeText = record.type === 'Optimization_Trial' ? '尝试' : '复评';
      return `第${pageNum}页: ${typeText}${record.promptIndex} (${record.averageScore}分)`;
    },
    getMockModelOutput(record) {
      const outputObject = {
        record_id: this.optimizationData.questionId + '-' + record.promptIndex,
        prompt_type: record.type,
        prompt_score: record.averageScore,
        model_output_result: this.mockModelOutputTemplate
      };
      return `【这是模拟从 biz_llm_evaluation_record 表中 model_output_result 字段获取的数据】\n\n` +
        JSON.stringify(outputObject.model_output_result, null, 2);
    }
  }
};
</script>

<style lang="scss" scoped>
.llm-optimization-container {
  min-height: calc(100vh - 84px);
  padding: 20px;
}
.box-card::v-deep .el-card__header {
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
.clickable-text {
  cursor: pointer;
  color: #409eff;
  text-decoration: underline;
  font-weight: bold;
  font-size: 14px;
}
.prompt-box {
  margin-bottom: 20px;
  &.best::v-deep textarea {
    background-color: #f0f9eb;
    color: #67c23a;
    font-weight: bold;
    font-size: 14px;
  }
  &.model-output::v-deep textarea {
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
