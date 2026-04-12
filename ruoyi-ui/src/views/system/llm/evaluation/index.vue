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
          <el-button
            type="success"
            plain
            icon="el-icon-magic-stick"
            size="mini"
            @click="handleRandomPredict"
            :disabled="questionList.length === 0"
          >
            随机抽取问题
          </el-button>
        </el-col>
        <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
      </el-row>

      <el-table v-loading="loading" :data="questionList">
        <el-table-column label="问题ID" align="center" prop="questionId" width="80" />
        <el-table-column label="问题主题" align="center" prop="questionTopic" :show-overflow-tooltip="true" />
        <el-table-column label="核心问题" align="center" prop="questionContent" :show-overflow-tooltip="true" />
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
            <el-tag type="info">核心问题: {{ currentQuestion.questionContent }}</el-tag>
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

            <h4 class="card-title">AI 生成短回答</h4>
            <el-input type="textarea" :rows="3" :value="evaluationResult.shortAnswer" readonly></el-input>

            <h4 class="card-title">AI 生成长回答</h4>
            <el-input type="textarea" :rows="8" :value="evaluationResult.longAnswer" readonly></el-input>
          </el-col>

          <el-col :span="12">
            <h4 class="card-title">💡 评测指标结果</h4>
            <div class="metrics-bubbles-container">
              <div v-for="(result, key) in evaluationResult.evaluationResults" :key="key" class="metric-bubble">
                <el-card :header="getMetricName(key)" shadow="hover" :body-style="{ padding: '10px' }">
                  <p class="score-display">得分: <strong>{{ parseJsonString(result).得分 || 'N/A' }}</strong></p>

                  <p v-if="parseJsonString(result).计算过程 || parseJsonString(result).评测维度说明">计算过程/说明:</p>

                  <pre class="calculation-pre">{{ formatCalculation(result) }}</pre>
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

      <el-card class="box-card chat-area-premium" :body-style="{ padding: '0' }">
        <div slot="header" class="chat-header">
          <i class="el-icon-cpu"></i>
          <span>AI 评测助手</span>
          <el-select v-model="overrideModel" size="mini" placeholder="切换模型" style="margin-left: auto; width: 140px; background: rgba(255,255,255,0.2)" filterable>
            <el-option-group label="DeepSeek">
              <el-option label="DeepSeek-V3" value="deepseek-chat" />
              <el-option label="DeepSeek-R1 (推理)" value="deepseek-reasoner" />
            </el-option-group>
            <el-option-group label="通义千问">
              <el-option label="Qwen-Plus" value="qwen-plus" />
              <el-option label="Qwen-Max" value="qwen-max" />
              <el-option label="Qwen-Turbo" value="qwen-turbo" />
              <el-option label="Qwen-Long" value="qwen-long" />
            </el-option-group>
          </el-select>
          <el-button type="text" size="mini" style="color: white; margin-left:10px" icon="el-icon-refresh" @click="chatHistory=[]">刷新</el-button>
          <el-button type="text" size="mini" style="color: white" icon="el-icon-close" @click="isListView = true">退出</el-button>
        </div>
        
        <div class="chat-wrapper">
          <div class="chat-history" ref="chatHistory">
            <div v-for="(msg, index) in chatHistory" :key="index" :class="['message-item', msg.role]">
              <div class="avatar">
                 <i :class="msg.role === 'user' ? 'el-icon-user' : 'el-icon-cpu'"></i>
              </div>
              <div class="content-bubble shadow-sm">
                <div class="role-label">{{ msg.role === 'user' ? '您' : 'AI 助手' }}</div>
                <div class="text" v-html="formatMessage(msg.content)"></div>
              </div>
            </div>
            <div v-if="streamingText" class="message-item assistant">
              <div class="avatar"><i class="el-icon-cpu"></i></div>
              <div class="content-bubble streaming">
                <div class="role-label">AI 助手</div>
                <div class="text" v-html="formatMessage(streamingText)"></div>
              </div>
            </div>
          </div>
          
          <div class="chat-input-wrapper">
            <el-input
              v-model="userMessage"
              type="textarea"
              :rows="2"
              placeholder="对评测结果有疑问？继续追问 AI..."
              @keyup.enter.native="handleChatStreamSend"
              :disabled="isStreaming"
            ></el-input>
            <div class="input-actions">
               <el-button type="primary" icon="el-icon-s-promotion" @click="handleChatStreamSend" :loading="isStreaming">发送</el-button>
               <el-button icon="el-icon-refresh" @click="chatHistory = []" size="mini">重置对话</el-button>
            </div>
          </div>
        </div>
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
    
    <!-- 选择模型节点的对话框 -->
    <el-dialog title="选择评测节点与模型" :visible.sync="modelSelectDialogVisible" width="450px" append-to-body>
      <el-form label-width="100px">
        <el-form-item label="具体模型">
          <el-select v-model="overrideModel" placeholder="选择模型" style="width: 100%" filterable allow-create>
            <el-option-group label="DeepSeek">
               <el-option label="deepseek-chat" value="deepseek-chat" />
               <el-option label="deepseek-reasoner" value="deepseek-reasoner" />
               <el-option label="deepseek-coder" value="deepseek-coder" />
             </el-option-group>
             <el-option-group label="通义千问">
               <el-option label="qwen-turbo" value="qwen-turbo" />
               <el-option label="qwen-plus" value="qwen-plus" />
               <el-option label="qwen-max" value="qwen-max" />
               <el-option label="qwen-max-latest" value="qwen-max-latest" />
               <el-option label="qwen-long" value="qwen-long" />
             </el-option-group>
          </el-select>
        </el-form-item>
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
        <el-button type="primary" @click="confirmModelAndPredict">开 始 评 测</el-button>
        <el-button @click="modelSelectDialogVisible = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listQuestionForEvaluation, generateAnswerAndEvaluate, multiTurnChat } from '@/api/system/llm/evaluation'
import { getToken } from '@/utils/auth'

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
        llmShortAnswer: '', // 注意：这里根据您的JSON结构更正为 llmShortAnswer
        llmLongAnswer: '',  // 注意：这里根据您的JSON结构更正为 llmLongAnswer
        shortPrompt: '',
        longPrompt: '',
        evaluationResults: {},
        finalAverageScore: null
      },

      // 多轮对话数据
      chatHistory: [],
      userMessage: '',
      chatLoading: false,
      isStreaming: false,
      streamingText: '',

      // 模型选择
      modelSelectDialogVisible: false,
      apiConfigs: [],
      selectedConfigIndex: 0,
      predictedRow: null, // 临时存储待预测的行
      overrideModel: '',
      modelTypeOptions: [
        { label: 'DeepSeek', options: ['deepseek-chat', 'deepseek-reasoner', 'deepseek-coder'] },
        { label: '通义千问', options: ['qwen-turbo', 'qwen-plus', 'qwen-max', 'qwen-max-latest', 'qwen-long'] }
      ],
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** 查询问题列表 */
    getList() {
      this.loading = true
      // 重要的优化：如果总数大于 pageSize，应该重新加载所有数据，以确保随机抽取是从所有数据中进行的。
      // 但在实际生产环境中，为避免性能问题，我们只在当前页进行随机抽取，或者增加一个获取所有ID的API。
      // 为了简单，这里我们只加载当前页。
      listQuestionForEvaluation(this.queryParams).then(response => {
        this.questionList = response.rows
        this.total = response.total
        this.loading = false
      }).catch(() => {
        this.$modal.msgError("问题列表加载失败，请检查 API");
        this.loading = false
      })
    },

    /** 随机抽取按钮操作 ⭐️ 新增逻辑 */
    handleRandomPredict() {
      if (this.questionList.length === 0) {
        this.$modal.msgWarning("当前列表无数据，无法抽取！");
        return;
      }
      // 随机生成一个索引
      const randomIndex = Math.floor(Math.random() * this.questionList.length);
      const randomQuestion = this.questionList[randomIndex];

      this.$modal.msgSuccess(`已随机抽取问题ID: ${randomQuestion.questionId}`);
      this.handlePredict(randomQuestion); // 调用预测处理逻辑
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

    /** 预测按钮操作 - 修改为先选择模型 */
    handlePredict(row) {
      this.predictedRow = row;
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
      this.modelSelectDialogVisible = true;
    },

    /** 节点选后同步更新模型型号 */
    onConfigChange(index) {
      this.overrideModel = this.apiConfigs[index].model;
    },

    /** 确认模型并开始预测 */
    confirmModelAndPredict() {
      if (this.predictedRow == null) return;
      const row = this.predictedRow;
      const config = this.apiConfigs[this.selectedConfigIndex];
      
      this.modelSelectDialogVisible = false;
      this.currentQuestion = row
      this.isListView = false // 切换到评测对话视图
      this.evaluationResult = {} // 清空上次结果
      this.chatHistory = [] // 清空对话历史

      // 1. 发起 AI 评测请求
      this.$modal.loading("正在调用大模型进行生成和评测...");
      
      const params = {
        questionId: row.questionId,
        model: this.overrideModel, // 使用覆盖模型
        baseUrl: config.baseUrl,
        apiKey: config.apiKey
      };

      generateAnswerAndEvaluate(params).then(response => {
        this.evaluationResult = response.data
        this.$modal.closeLoading();
        this.$modal.msgSuccess("评测结果获取成功!");

        // 初始化对话历史，加入评测背景信息
        const coreQuestion = row.questionContent || 'N/A';
        this.chatHistory.push({ role: 'user', content: coreQuestion });
        this.chatHistory.push({ 
          role: 'assistant', 
          content: `我是您的评测助手（当前使用模型：${this.overrideModel}）。基于您的提问，系统已生成初始回答，综合得分为 **${this.evaluationResult.finalAverageScore}**。您可以针对右侧的具体指标细节向我提问。` 
        });

      }).catch(() => {
        this.$modal.closeLoading();
        this.$modal.msgError("评测失败，请检查服务连接!");
        this.isListView = true; // 失败则返回列表
      })
    },

    /** 跳转到配置页 */
    goToConfig() {
      this.$router.push('/system/deepseek/config');
      this.modelSelectDialogVisible = false;
    },

    /** 流式对话发送 ⚡️ 修复：改用 fetch 以支持 Authorization Header */
    async handleChatStreamSend() {
      if (!this.userMessage.trim() || this.isStreaming) return;

      const userMsg = this.userMessage.trim();
      this.chatHistory.push({ role: 'user', content: userMsg });
      this.userMessage = '';
      this.isStreaming = true;
      this.streamingText = '';
      
      this.scrollToBottom();

      const config = this.apiConfigs[this.selectedConfigIndex] || {};
      const baseUrl = process.env.VUE_APP_BASE_API;
      
      const history = this.chatHistory.slice(0, -1).map(msg => ({
        role: msg.role === 'user' ? 'user' : 'assistant',
        content: msg.content
      }));

      try {
        const response = await fetch(`${baseUrl}/system/deepseek/streamChat`, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer ' + getToken()
          },
          body: JSON.stringify({
            message: userMsg,
            history: history,
            model: this.overrideModel,
            baseUrl: config.baseUrl,
            apiKey: config.apiKey
          })
        });

        if (!response.ok) throw new Error('网络响应异常: ' + response.status);

        const reader = response.body.getReader();
        const decoder = new TextDecoder();
        
        while (true) {
          const { done, value } = await reader.read();
          if (done) break;
          
          const chunk = decoder.decode(value, { stream: true });
          const lines = chunk.split('\n');
          
          for (const line of lines) {
            if (line.startsWith('data: ')) {
              const dataStr = line.substring(6).trim();
              if (dataStr === '[DONE]') {
                this.chatHistory.push({ role: 'assistant', content: this.streamingText });
                this.streamingText = '';
                this.isStreaming = false;
                this.scrollToBottom();
                return;
              }
              try {
                const data = JSON.parse(dataStr);
                const text = (data.choices && data.choices[0].delta && data.choices[0].delta.content) || data.content || '';
                this.streamingText += text;
                this.scrollToBottom();
              } catch (e) {
                // 非 JSON 忽略
              }
            }
          }
        }
      } catch (e) {
        console.error("Stream Error:", e);
        this.$modal.msgError("对话失败: " + e.message);
      } finally {
        this.isStreaming = false;
      }
    },

    /** 滚动聊天记录到底部 */
    scrollToBottom() {
      this.$nextTick(() => {
        const chatArea = this.$refs.chatHistory;
        if (chatArea) {
          chatArea.scrollTop = chatArea.scrollHeight;
        }
      });
    },

    /** 格式化消息内容 (简单处理换行) */
    formatMessage(content) {
      if (!content) return '';
      return content.replace(/\n/g, '<br>');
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

    /** ⭐️ 新增方法：解析 JSON 字符串，防止模板访问属性失败 */
    parseJsonString(jsonStringOrObject) {
      if (typeof jsonStringOrObject === 'string') {
        try {
          return JSON.parse(jsonStringOrObject);
        } catch (e) {
          return {};
        }
      }
      return jsonStringOrObject || {};
    },

    /** 格式化计算过程 JSON (已修复，依赖 parseJsonString) */
    formatCalculation(jsonStringOrObject) {
      let parsedObject = this.parseJsonString(jsonStringOrObject);
      if (!Object.keys(parsedObject).length) {
        return '无详细计算过程';
      }

      // 1. 提取我们需要的“计算过程”或“评测维度说明”
      let displayObject = parsedObject.计算过程 || parsedObject.评测维度说明 || parsedObject;

      // 2. 格式化并返回
      return JSON.stringify(displayObject, (key, value) => {
        // 过滤掉长答案/短答案的完整文本，只保留计算相关字段
        if (typeof value === 'string' && value.length > 200 && (key.includes('答案') || key.includes('llm回答'))) {
          return value.substring(0, 200) + '... (已截断)';
        }
        return value;
      }, 2);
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
/* 样式部分保持不变 */
.evaluation-chat-container {
  padding: 20px;
}
.evaluation-header-card {
  margin-top: 20px;
  border-radius: 8px;
}
.card-title {
  margin-top: 15px;
  margin-bottom: 10px;
  font-size: 15px;
  font-weight: 600;
  color: #1f2d3d;
  border-left: 4px solid #409eff;
  padding-left: 10px;
}
.metrics-bubbles-container {
  display: flex;
  flex-wrap: wrap;
  gap: 15px;
  margin-top: 15px;
}
.metric-bubble {
  flex: 1 1 calc(50% - 15px);
  min-width: 300px;
}
.score-display {
  font-size: 16px;
  color: #409eff;
  font-weight: bold;
  margin-bottom: 8px;
}
.calculation-pre {
  background-color: #f8f9fa;
  border-radius: 6px;
  padding: 10px;
  white-space: pre-wrap;
  font-size: 12px;
  max-height: 200px;
  overflow-y: auto;
  border: 1px solid #ebeef5;
  color: #606266;
  font-family: Menlo, Monaco, Consolas, "Courier New", monospace;
}
.final-score-bubble {
  flex: 1 1 100%;
  text-align: center;
}
.final-score-text {
  font-size: 42px;
  font-weight: 800;
  color: #409eff;
  margin: 0;
  padding: 20px 0;
  text-shadow: 0 2px 4px rgba(64, 158, 255, 0.2);
}

/* Premium Chat Styles */
.chat-area-premium {
  margin-top: 25px;
  border-radius: 12px;
  overflow: hidden;
  border: none;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
}
.chat-header {
  background: linear-gradient(135deg, #409eff 0%, #36d1dc 100%);
  color: white;
  padding: 12px 20px;
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: bold;
}
.chat-wrapper {
  display: flex;
  flex-direction: column;
  height: 500px;
}
.chat-history {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background-image: radial-gradient(#f0f2f5 1px, transparent 1px);
  background-size: 20px 20px;
}
.message-item {
  display: flex;
  margin-bottom: 20px;
  animation: fadeIn 0.3s ease;
}
@keyframes fadeIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}
.message-item.user {
  flex-direction: row-reverse;
}
.avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: #f0f2f5;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}
.message-item.user .avatar {
  background: #ecf5ff;
  color: #409eff;
  margin-left: 12px;
}
.message-item.assistant .avatar {
  background: #f0f9eb;
  color: #67c23a;
  margin-right: 12px;
}
.content-bubble {
  max-width: 75%;
  padding: 12px 16px;
  border-radius: 4px 16px 16px 16px;
  position: relative;
}
.message-item.user .content-bubble {
  background: #409eff;
  color: white;
  border-radius: 16px 4px 16px 16px;
}
.message-item.assistant .content-bubble {
  background: white;
  border: 1px solid #ebeef5;
}
.role-label {
  font-size: 11px;
  margin-bottom: 4px;
  opacity: 0.8;
}
.text {
  font-size: 14px;
  line-height: 1.6;
}
.streaming::after {
  content: '|';
  animation: blink 1s infinite;
}
@keyframes blink {
  50% { opacity: 0; }
}
.chat-input-wrapper {
  padding: 20px;
  background: white;
  border-top: 1px solid #ebeef5;
}
.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
}
</style>
