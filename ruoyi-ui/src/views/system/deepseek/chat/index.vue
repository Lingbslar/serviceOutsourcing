<template>
  <div class="app-container deepseek-chat-container">

    <div class="chat-main">
      <div v-for="(msg, index) in chatHistory" :key="index" :class="['chat-bubble', msg.role]">
        <template v-if="msg.role === 'assistant'">
          <div class="avatar assistant-avatar">AI</div>
          <div class="content assistant-content">
            <div class="content-text">{{ msg.content }}</div>
          </div>
        </template>

        <template v-else>
          <div class="content user-content">
            <div class="content-text">{{ msg.content }}</div>
          </div>
          <div class="avatar user-avatar">你</div>
        </template>
      </div>

      <div ref="chatEnd" style="height: 0;"></div>
    </div>

    <div class="chat-footer">
      <el-input
        v-model="currentMessage"
        type="textarea"
        :rows="3"
        placeholder="请输入您的问题..."
        @keyup.enter.native="handleSend"
        class="chat-input"
        resize="none"
      />

      <div class="chat-controls">
        <div class="chat-mode-select">
          <label>模式选择:</label>
          <el-radio-group v-model="chatMode" size="mini">
            <el-radio-button label="single" :disabled="isSending">单次对话</el-radio-button>
            <el-radio-button label="multi" :disabled="isSending">多轮对话</el-radio-button>
            <el-radio-button label="stream" :disabled="isSending">流式对话</el-radio-button>
          </el-radio-group>
        </div>

        <div class="chat-model-select">
          <label>模型选择:</label>
          <el-select v-model="selectedConfigIndex" @change="handleConfigChange" size="mini" placeholder="请选择API节点" style="width: 180px">
            <el-option
              v-for="(config, index) in apiConfigs"
              :key="index"
              :label="config.name + ' (' + config.model + ')'"
              :value="index">
            </el-option>
          </el-select>
          <el-button type="text" size="mini" icon="el-icon-setting" @click="goToConfig" style="margin-left: 10px;">管理配置</el-button>
        </div>

        <el-button
          type="primary"
          :loading="isSending"
          :disabled="!currentMessage.trim()"
          @click="handleSend"
        >
          {{ isSending ? '发送中...' : '发送' }}
          <i class="el-icon-s-promotion el-icon--right"></i>
        </el-button>
      </div>
    </div>

  </div>
</template>

<script>
// 引入 API 文件
import { singleChat, multiChat } from "@/api/system/deepseek";
import { getToken } from "@/utils/auth";

export default {
  name: "DeepSeekChat",
  data() {
    return {
      // 当前用户输入的消息
      currentMessage: "",
      // 对话历史记录：包含 role ('user'/'assistant') 和 content (string)
      chatHistory: [
        { role: 'assistant', content: '你好！我是 阿里云通义千问 AI 助手，请问有什么可以帮您的？' }
      ],
      // 当前选中的对话模式：'single', 'multi', 'stream'
      chatMode: 'multi',
      // 动态加载的 API 配置列表
      apiConfigs: [],
      // 当前选中的配置索引
      selectedConfigIndex: 0,
      // 是否正在发送请求/等待响应
      isSending: false,
    };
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
        // 提供默认值
        this.apiConfigs = [
          {
            name: '阿里云 (Qwen)',
            model: 'qwen-plus',
            baseUrl: 'https://dashscope.aliyuncs.com/compatible-mode/v1',
            apiKey: 'sk-bf9a9811873b44ceae4e79422dae99b0'
          },
          {
            name: 'DeepSeek 官方',
            model: 'deepseek-chat',
            baseUrl: 'https://api.deepseek.com/v1',
            apiKey: 'sk-36c6537064a8405da56e9dc895dfd271'
          }
        ];
        localStorage.setItem('deepseek_api_configs', JSON.stringify(this.apiConfigs));
      }
      this.selectedConfigIndex = 0;
    },
    goToConfig() {
      // 假设配置页面注册路由为 /system/deepseek/config
      this.$router.push('/system/deepseek/config');
    },
    handleConfigChange() {
      this.$modal.msgSuccess("已切换至节点: " + this.apiConfigs[this.selectedConfigIndex].name);
    },
    currentConfig() {
      return this.apiConfigs[this.selectedConfigIndex] || {};
    },
    /** 消息发送主函数 */
    async handleSend() {
      const message = this.currentMessage.trim();
      if (!message || this.isSending) return;

      this.isSending = true;
      this.currentMessage = ""; // 清空输入框

      // 1. 记录用户消息到历史记录
      this.chatHistory.push({ role: 'user', content: message });
      this.scrollToEnd();

      // 2. 根据模式调用不同的 API
      try {
        if (this.chatMode === 'single') {
          await this.processSingleChat(message);
        } else if (this.chatMode === 'multi') {
          await this.processMultiChat(message);
        } else if (this.chatMode === 'stream') {
          // 流式对话需要特殊处理，不能使用 Axios request
          this.processStreamChat(message);
        }
      } catch (error) {
        console.error('聊天请求失败:', error);
        this.chatHistory.push({
          role: 'assistant',
          content: '抱歉，请求失败。错误信息: ' + (error.msg || error.message || '未知错误')
        });
        this.isSending = false;
        this.scrollToEnd();
      }
    },

    /** 处理单次对话 */
    async processSingleChat(message) {
      // 添加一个临时的 AI 回答占位符
      this.chatHistory.push({ role: 'assistant', content: '...' });
      this.scrollToEnd();

      const config = this.currentConfig();
      const response = await singleChat(message, config.model, config.baseUrl, config.apiKey);

      // 替换占位符为实际内容
      this.chatHistory.pop();
      this.chatHistory.push({ role: 'assistant', content: response.data });
      this.$modal.msgSuccess("单次对话完成");
      this.isSending = false;
      this.scrollToEnd();
    },

    async processMultiChat(message) {
      // 构造 history 数组：
      // 1. .slice(1, -1)：排除第一条默认消息 (Welcome) 和最后一条用户输入 (message)
      // 2. .filter(...)：进一步过滤掉初始的 AI 提示语，以防在其他模式切换时残留。
      const historyForApi = this.chatHistory
        .slice(1, -1) // 【关键点：从索引 1 开始，排除索引 0 的欢迎语】
        .filter(msg => msg.role !== 'assistant' || msg.content.indexOf('AI 助手') === -1)
        .map(msg => ({
          role: msg.role,
          content: msg.content
        }));

      const config = this.currentConfig();
      const requestData = {
        message: message, // 当前消息
        history: historyForApi, // 历史记录
        model: config.model, // 选中的模型
        baseUrl: config.baseUrl,
        apiKey: config.apiKey
      };

      // 添加一个临时的 AI 回答占位符
      this.chatHistory.push({ role: 'assistant', content: '等待 AI 回答...' });
      this.scrollToEnd();

      const response = await multiChat(requestData);

      // 替换占位符为实际内容
      this.chatHistory.pop();
      this.chatHistory.push({ role: 'assistant', content: response.data });
      this.$modal.msgSuccess("多轮对话完成");
      this.isSending = false;
      this.scrollToEnd();
    },

    /** 处理流式对话 (使用 EventSource) */
    processStreamChat(message) {
      // ⚠️ 【重要说明】: 流式对话的完整实现需要后端接口 /system/deepseek/streamChat 保持连接，并以 SSE 格式返回数据。
      // 在实际项目中，您需要确保前端能够通过 `EventSource` 或 `fetch` API 持续接收数据。

      const config = this.currentConfig();
      let urlStr = `/system/deepseek/streamChat?message=${encodeURIComponent(message)}&Authorization=${getToken()}`;
      if (config.model) {
        urlStr += `&model=${encodeURIComponent(config.model)}`;
      }
      if (config.baseUrl) {
        urlStr += `&baseUrl=${encodeURIComponent(config.baseUrl)}`;
      }
      if (config.apiKey) {
        urlStr += `&apiKey=${encodeURIComponent(config.apiKey)}`;
      }
      const url = process.env.VUE_APP_BASE_API + urlStr;

      // 1. 添加 AI 消息占位符
      this.chatHistory.push({ role: 'assistant', content: '' });
      let currentAiMessage = this.chatHistory[this.chatHistory.length - 1];

      // 2. 使用 EventSource 进行连接
      const eventSource = new EventSource(url);

      eventSource.onopen = () => {
        console.log("SSE 连接已建立");
        this.scrollToEnd();
      };

      eventSource.onmessage = (event) => {
        const data = event.data;
        if (data === "[DONE]") {
          // 接收完成
          eventSource.close();
          this.isSending = false;
          this.$modal.msgSuccess("流式对话完成");
        } else {
          try {
            // 解析 DeepSeek (类似 OpenAI) API 返回的标准 SSE JSON 数据块
            const jsonObj = JSON.parse(data);
            if (jsonObj.choices && jsonObj.choices.length > 0) {
              const delta = jsonObj.choices[0].delta;
              if (delta && delta.content) {
                currentAiMessage.content += delta.content;
                this.scrollToEnd();
              }
            }
          } catch (e) {
            console.error("解析流数据失败:", e, "原始数据:", data);
          }
        }
      };

      eventSource.onerror = (error) => {
        console.error("SSE 连接错误:", error);
        eventSource.close();
        this.isSending = false;
        currentAiMessage.content += "\n\n[连接中断或发生错误]";
        this.scrollToEnd();
      };
    },

    /** 滚动到底部 */
    scrollToEnd() {
      this.$nextTick(() => {
        this.$refs.chatEnd.scrollIntoView({ behavior: 'smooth', block: 'end' });
      });
    }
  },
  watch: {
    // 切换模式时，如果切换到单次对话，清空历史记录
    chatMode(newMode) {
      if (newMode === 'single') {
        this.chatHistory = [
          { role: 'assistant', content: '您已切换到【单次对话】模式，本次对话将不记录上下文。' }
        ];
      } else if (newMode === 'multi') {
        this.chatHistory = [
          { role: 'assistant', content: '您已切换到【多轮对话】模式，系统将发送所有历史记录。' }
        ];
      } else if (newMode === 'stream') {
        this.chatHistory = [
          { role: 'assistant', content: '您已切换到【流式对话】模式，AI回答将实时显示。' }
        ];
      }
    }
  }
};
</script>

<style lang="scss" scoped>
.deepseek-chat-container {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 84px); // 减去头部和标签栏高度
  padding: 0;
}

.chat-main {
  flex-grow: 1;
  overflow-y: auto;
  padding: 20px;
  background-color: #f5f7fa;
}

.chat-bubble {
  display: flex;
  margin-bottom: 20px;

  &.user {
    justify-content: flex-end; // 用户消息靠右
  }

  &.assistant {
    justify-content: flex-start; // AI 消息靠左
  }

  .avatar {
    width: 36px;
    height: 36px;
    border-radius: 50%;
    text-align: center;
    line-height: 36px;
    font-size: 14px;
    font-weight: bold;
    flex-shrink: 0;
  }

  .user-avatar {
    background-color: #1890ff;
    color: #fff;
    margin-left: 10px;
  }

  .assistant-avatar {
    background-color: #606266;
    color: #fff;
    margin-right: 10px;
  }

  .content {
    max-width: 65%;
    padding: 10px 15px;
    border-radius: 8px;
    word-break: break-word;
    white-space: pre-wrap;
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  }

  .user-content {
    background-color: #e1f3d8;
    color: #303133;
  }

  .assistant-content {
    background-color: #ffffff;
    color: #303133;
  }
}

.chat-footer {
  padding: 15px 20px;
  border-top: 1px solid #e4e7ed;
  background-color: #fff;

  .chat-input {
    margin-bottom: 10px;
  }

  .chat-controls {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .chat-mode-select,
    .chat-model-select {
      display: flex;
      align-items: center;
      margin-right: 15px;
      label {
        margin-right: 10px;
        color: #606266;
        white-space: nowrap;
      }
    }
  }
}
</style>
