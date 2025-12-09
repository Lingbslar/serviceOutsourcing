<template>
  <div class="app-container">
    <div v-if="isListView">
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
          <el-button type="info" plain icon="el-icon-back" size="mini" @click="handleGoBack">
            返回上级
          </el-button>
        </el-col>
        <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
      </el-row>

      <el-table v-loading="loading" :data="questionList">
        <el-table-column label="问题ID" align="center" prop="questionId" width="80" />
        <el-table-column label="问题主题" align="center" prop="questionTopic" :show-overflow-tooltip="true" />
        <el-table-column label="问题内容" align="center" prop="questionContent" :show-overflow-tooltip="true" />
        <el-table-column label="参考答案" align="center" prop="referenceAnswer" :show-overflow-tooltip="true" />
        <el-table-column label="创建人" align="center" prop="createBy" width="100" />
        <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="160">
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
              icon="el-icon-cpu"
              @click="handlePredict(scope.row)"
              v-hasPermi="['system:llm:evaluation:generateAnswer']"
            >预测</el-button>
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
    </div>

    <div v-else class="evaluation-chat-container">
      <el-page-header @back="isListView = true" :content="`问题评测：${currentQuestion.questionTopic}`"></el-page-header>

      <el-card class="box-card evaluation-header-card" :body-style="{ padding: '10px' }">
        <el-row :gutter="20">
          <el-col :span="12">
            <h4 class="card-title">问题详情 (用户提问)</h4>
            <el-tag type="info">核心问题: {{ currentQuestion.coreQuestion || currentQuestion.questionContent }}</el-tag>
            <el-tag type="info" style="margin-left: 10px;">问题主题: {{ currentQuestion.questionTopic }}</el-tag>

            <h4 class="card-title">短回答 Prompt (AI 输入)</h4>
            <el-input
              type="textarea"
              :rows="5"
              :value="removeDocumentContent(evaluationResult.shortPrompt)"
              readonly
            ></el-input>

            <h4 class="card-title">长回答 Prompt (AI 输入)</h4>
            <el-input
              type="textarea"
              :rows="5"
              :value="removeDocumentContent(evaluationResult.longPrompt)"
              readonly
            ></el-input>
          </el-col>

          <el-col :span="12">
            <h4 class="card-title">AI 生成短回答</h4>
            <el-input type="textarea" :rows="3" :value="evaluationResult.shortAnswer" readonly></el-input>

            <h4 class="card-title">AI 生成长回答</h4>
            <el-input type="textarea" :rows="8" :value="evaluationResult.longAnswer" readonly></el-input>

            <h4 class="card-title">💡 评测指标结果</h4>
            <div class="metrics-bubbles-container">
              <div v-for="(result, key) in evaluationResult.evaluationResults" :key="key" class="metric-bubble">
                <el-card :header="getMetricName(key)" shadow="hover" :body-style="{ padding: '10px' }">
                  <p class="score-display">得分: <strong>{{ result.得分 || result.finalAverageScore || 'N/A' }}</strong></p>
                  <p v-if="result.计算过程">计算过程:</p>
                  <pre class="calculation-pre">{{ formatCalculation(result.计算过程) }}</pre>
                </el-card>
              </div>

              <div class="metric-bubble final-score-bubble">
                <el-card header="最终综合评测分数" shadow="always" :body-style="{ padding: '10px' }">
                  <p class="final-score-text">{{ evaluationResult.finalAverageScore }}</p>
                </el-card>
              </div>
            </div>
          </el-col>
        </el-row>
      </el-card>

      <el-card class="box-card chat-area" :body-style="{ padding: '10px' }">
        <div slot="header" class="clearfix">
          <span>多轮对话测试</span>
        </div>
        <div class="chat-history">
          <div v-for="(msg, index) in chatHistory" :key="index" :class="['message', msg.role]">
            <span class="role-tag">{{ msg.role === 'user' ? '用户' : 'AI' }}</span>
            <span class="content">{{ msg.content }}</span>
          </div>
        </div>
        <el-input
          v-model="userMessage"
          type="textarea"
          :rows="2"
          placeholder="继续提问..."
          @keyup.enter.native="handleChatSend"
          style="margin-top: 10px;"
        >
          <el-button slot="append" icon="el-icon-s-promotion" @click="handleChatSend" :loading="chatLoading">发送</el-button>
        </el-input>
      </el-card>
    </div>

    <el-dialog :title="detailTitle" :visible.sync="openDetail" width="800px" append-to-body>
      <el-form ref="detailForm" :model="currentQuestion" label-width="100px">
        <el-form-item label="问题主题">{{ currentQuestion.questionTopic }}</el-form-item>
        <el-form-item label="核心问题">{{ currentQuestion.questionContent }}</el-form-item>
        <el-form-item label="参考答案">
          <el-input type="textarea" :rows="4" :value="currentQuestion.referenceAnswer" readonly></el-input>
        </el-form-item>
        <el-form-item label="详细答案">
          <el-input type="textarea" :rows="6" :value="currentQuestion.longAnswer" readonly></el-input>
        </el-form-item>
        <el-form-item label="提取文档">
          <el-input type="textarea" :rows="8" :value="currentQuestion.documentExtracted" readonly></el-input>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="openDetail = false">关 闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listQuestionForEvaluation, generateAnswerAndEvaluate, multiTurnChat } from '@/api/system/llm/evaluation'

export default {
  name: "EvaluationWindow",
  data() {
    return {
      // 视图控制
      isListView: true, // true: 显示列表, false: 显示评测详情
      loading: true,
      showSearch: true,
      total: 0,
      questionList: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        questionTopic: null,
      },

      // 详情弹窗
      openDetail: false,
      detailTitle: '',

      // 评测详情数据
      currentQuestion: {}, // 当前被选中的问题数据
      evaluationResult: {
        shortAnswer: '',
        longAnswer: '',
        shortPrompt: '',
        longPrompt: '',
        evaluationResults: {},
        finalAverageScore: null
      },

      // 多轮对话数据
      chatHistory: [],
      userMessage: '',
      chatLoading: false,
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** 查询问题列表 */
    getList() {
      this.loading = true
      listQuestionForEvaluation(this.queryParams).then(response => {
        this.questionList = response.rows
        this.total = response.total
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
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

    /** 详情按钮操作 */
    handleDetail(row) {
      this.currentQuestion = row;
      this.detailTitle = "问题详细信息";
      this.openDetail = true;
    },

    /** 预测按钮操作 */
    handlePredict(row) {
      this.currentQuestion = row
      this.isListView = false // 切换到评测对话视图
      this.evaluationResult = {} // 清空上次结果
      this.chatHistory = [] // 清空对话历史

      // 1. 发起 AI 评测请求
      this.$modal.loading("正在调用大模型进行生成和评测...");
      generateAnswerAndEvaluate(row.questionId).then(response => {
        this.evaluationResult = response.data
        this.$modal.closeLoading();
        this.$modal.msgSuccess("评测结果获取成功!");

        // 初始化对话历史，将核心问题作为第一条用户消息
        const coreQuestion = row.questionContent || 'N/A';
        this.chatHistory.push({ role: 'user', content: coreQuestion });
        this.chatHistory.push({ role: 'ai', content: `AI已根据您的核心问题生成初始回答，请查看右侧结果。您可以继续提问：` });

      }).catch(() => {
        this.$modal.closeLoading();
        this.$modal.msgError("评测失败，请检查服务连接!");
        this.isListView = true; // 失败则返回列表
      })
    },

    /** 多轮对话发送 */
    handleChatSend() {
      if (!this.userMessage.trim() || this.chatLoading) {
        return;
      }

      const userMsg = this.userMessage.trim();
      this.chatHistory.push({ role: 'user', content: userMsg });
      this.userMessage = '';
      this.chatLoading = true;

      const history = this.chatHistory.map(msg => ({
        role: msg.role === 'user' ? 'user' : 'assistant',
        content: msg.content
      })).slice(0, -1); // 排除当前用户消息，因为后端可能会自动添加

      const data = {
        questionId: this.currentQuestion.questionId,
        message: userMsg,
        history: history,
      }

      // 假设 multiTurnChat API 返回 { content: "AI的回复" }
      multiTurnChat(data).then(response => {
        this.chatHistory.push({ role: 'ai', content: response.data.content || response.data.modelResponse || 'AI返回空消息' });
      }).catch(error => {
        this.chatHistory.push({ role: 'ai', content: `[错误]: 对话请求失败。${error.msg || ''}` });
      }).finally(() => {
        this.chatLoading = false;
        // 滚动到底部
        this.$nextTick(() => {
          const chatArea = document.querySelector('.chat-history');
          if (chatArea) {
            chatArea.scrollTop = chatArea.scrollHeight;
          }
        });
      });
    },

    /** 返回列表 */
    handleGoBack() {
      this.$router.back()
    },

    /** 格式化指标名称 */
    getMetricName(key) {
      const names = {
        ROUGE_Evaluation: 'ROUGE 评测',
        BLEU_Evaluation: 'BLEU 评测',
        BERTScore_Evaluation: 'BERTScore 评测',
        CharF_Evaluation: 'CharF 评测'
      };
      return names[key] || key;
    },

    /** 格式化计算过程 JSON */
    formatCalculation(jsonStringOrObject) {
      let content = '';
      if (typeof jsonStringOrObject === 'string') {
        try {
          // 尝试解析内嵌的 JSON 字符串
          const parsed = JSON.parse(jsonStringOrObject);
          content = JSON.stringify(parsed, null, 2);
        } catch (e) {
          // 如果解析失败，直接显示原始字符串
          content = jsonStringOrObject;
        }
      } else if (typeof jsonStringOrObject === 'object') {
        content = JSON.stringify(jsonStringOrObject, null, 2);
      }
      // 移除 "计算过程": {} 这一层，只显示其内容
      return content.replace(/"计算过程":\s*\{\s*|\s*\}\s*,?/g, '').trim();
    },

    /** 清理 Prompt 文本，移除参考文档部分 */
    removeDocumentContent(promptText) {
      if (!promptText) return '';
      const parts = promptText.split('--- 问题要求 ---');
      if (parts.length > 1) {
        return '--- 问题要求 ---\n' + parts[1].trim();
      }
      return promptText;
    }
  }
}
</script>

<style scoped>
.evaluation-chat-container {
  padding: 20px;
}
.evaluation-header-card {
  margin-top: 20px;
}
.card-title {
  margin-top: 10px;
  margin-bottom: 5px;
  font-size: 14px;
  font-weight: bold;
  color: #303133;
}

/* 评测指标气泡样式 */
.metrics-bubbles-container {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 15px;
}
.metric-bubble {
  flex: 1 1 calc(50% - 10px); /* 两列布局 */
  min-width: 350px;
}
.score-display {
  font-size: 14px;
  color: #606266;
  margin-bottom: 5px;
}
.calculation-pre {
  background-color: #f5f7fa;
  border-radius: 4px;
  padding: 8px;
  white-space: pre-wrap;
  font-size: 12px;
  max-height: 150px;
  overflow-y: auto;
}

/* 最终分数气泡 */
.final-score-bubble {
  flex: 1 1 100%; /* 独占一行 */
  text-align: center;
}
.final-score-text {
  font-size: 30px;
  font-weight: bold;
  color: #409eff; /* RuoYi 主题蓝 */
  margin: 0;
  padding: 10px 0;
}

/* 对话区域样式 */
.chat-area {
  margin-top: 20px;
}
.chat-history {
  height: 300px;
  overflow-y: auto;
  padding: 10px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  margin-bottom: 10px;
}
.message {
  display: flex;
  margin-bottom: 15px;
  max-width: 80%;
}
.message.user {
  justify-content: flex-end;
  margin-left: auto;
}
.message.ai {
  justify-content: flex-start;
  margin-right: auto;
}
.role-tag {
  font-size: 12px;
  padding: 2px 6px;
  border-radius: 10px;
  color: white;
  margin-right: 8px;
  flex-shrink: 0;
}
.message.user .role-tag {
  background-color: #409eff;
  order: 2; /* 靠右显示 */
  margin-left: 8px;
  margin-right: 0;
}
.message.ai .role-tag {
  background-color: #67c23a;
}
.content {
  background: #f0f2f5;
  padding: 8px 12px;
  border-radius: 8px;
  word-break: break-word;
  font-size: 14px;
  line-height: 1.5;
}
.message.user .content {
  background: #ecf5ff;
  border: 1px solid #409eff;
  order: 1;
}
</style>
