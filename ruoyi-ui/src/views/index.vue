<template>
  <div class="app-container home">
    <el-row :gutter="20">
      <el-col :sm="24" :lg="12" style="padding-left: 20px">
        <h2>智能评测与文件管理系统</h2>
        <p>
          本系统基于 RuoYi-Vue 深度定制，集成了 <b>MinIO 分布式存储</b> 与 <b>DeepSeek 大模型能力评测</b>。
          致力于提供非结构化数据的高效管理，以及 AI 模型回答质量的自动化评估与 Prompt 优化方案。
        </p>
        <p>
          <b>当前版本:</b> <span>v{{ version }}</span>
        </p>
        <p>
          <el-tag type="success">MinIO存储</el-tag>
          <el-tag type="warning" style="margin-left:10px">DeepSeek评测</el-tag>
          <el-tag type="danger" style="margin-left:10px">Prompt优化</el-tag>
        </p>
        <p>
          <el-button
            type="primary"
            size="mini"
            icon="el-icon-s-promotion"
            plain
            @click="goTarget('https://platform.deepseek.com/')"
          >DeepSeek 官网</el-button
          >
          <el-button
            size="mini"
            icon="el-icon-document"
            plain
            @click="goTarget('http://localhost:9000')"
          >MinIO 控制台</el-button
          >
        </p>
      </el-col>

      <el-col :sm="24" :lg="12" style="padding-left: 50px">
        <el-row>
          <el-col :span="12">
            <h2>技术架构</h2>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="10">
            <h4>后端技术</h4>
            <ul>
              <li>Spring Boot 2.x</li>
              <li><b>MinIO SDK (文件存储)</b></li>
              <li><b>DeepSeek API (AI服务)</b></li>
              <li>MyBatis Plus</li>
              <li>Redis & Quartz</li>
            </ul>
          </el-col>
          <el-col :span="10">
            <h4>前端技术</h4>
            <ul>
              <li>Vue 2.x</li>
              <li>Element UI</li>
              <li>Axios</li>
              <li>Markdown 渲染</li>
              <li>Sass / Scss</li>
            </ul>
          </el-col>
        </el-row>
      </el-col>
    </el-row>
    <el-divider />
    <el-row :gutter="20">
      <el-col :xs="24" :sm="24" :md="12" :lg="8">
        <el-card class="update-log">
          <div slot="header" class="clearfix">
            <span><i class="el-icon-s-operation"></i> 快捷入口</span>
          </div>
          <div class="body">
            <p>
              <el-button type="primary" icon="el-icon-upload" style="width: 100%; margin-bottom: 10px" @click="handleJump('/minio/file')">
                数据集上传 (MinIO)
              </el-button>
            </p>
            <p>
              <el-button type="warning" icon="el-icon-cpu" style="width: 100%; margin-bottom: 10px" @click="handleJump('/system/llm/evaluation')">
                发起 AI 评测任务
              </el-button>
            </p>
            <p>
              <el-button type="success" icon="el-icon-magic-stick" style="width: 100%" @click="handleJump('/llm/prompt/optimization')">
                Prompt 自动优化
              </el-button>
            </p>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="24" :md="12" :lg="8">
        <el-card class="update-log">
          <div slot="header" class="clearfix">
            <span><i class="el-icon-notebook-1"></i> 项目更新日志</span>
          </div>
          <el-collapse accordion v-model="activeName">
            <el-collapse-item title="v1.0.0 - 2025-12-11 (初始化)" name="1">
              <ol>
                <li>集成 MinIO 文件存储服务，支持断点续传与元数据管理。</li>
                <li>接入 DeepSeek 大模型接口，实现对话与流式响应。</li>
                <li>新增“大模型评测”模块，支持自定义题库打分。</li>
                <li>新增“Prompt 优化”工作流。</li>
                <li>完成系统基础权限与角色配置。</li>
              </ol>
            </el-collapse-item>
          </el-collapse>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="24" :md="12" :lg="8">
        <el-card class="update-log">
          <div slot="header" class="clearfix">
            <span><i class="el-icon-info"></i> 系统说明</span>
          </div>
          <div class="body">
            <p>
              <i class="el-icon-warning-outline"></i> <b>注意事项：</b>
            </p>
            <p>1. 请确保 MinIO 服务已启动且 Bucket 配置正确。</p>
            <p>2. AI 评测消耗 Token，请关注 DeepSeek 账号余额。</p>
            <el-divider></el-divider>
            <p>
              <i class="el-icon-user"></i> <b>技术支持：</b>
            </p>
            <p>如遇问题，请联系系统管理员或查阅 <a href="javascript:;" @click="goTarget('http://localhost:8080/swagger-ui.html')">接口文档</a>。</p>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
export default {
  name: "Index",
  data() {
    return {
      // 版本号
      version: "1.0.0",
      activeName: "1" // 默认展开第一个日志
    };
  },
  methods: {
    // 跳转外部链接
    goTarget(href) {
      window.open(href, "_blank");
    },
    // 内部路由跳转
    handleJump(path) {
      // 注意：这里需要确保你的 router 中有对应的路径
      // 如果路由还没建好，点击会跳到 404
      this.$router.push(path).catch(err => {
        this.$message.warning("该功能模块尚未配置路由: " + path);
      });
    }
  }
};
</script>

<style scoped lang="scss">
.home {
  blockquote {
    padding: 10px 20px;
    margin: 0 0 20px;
    font-size: 17.5px;
    border-left: 5px solid #eee;
  }
  hr {
    margin-top: 20px;
    margin-bottom: 20px;
    border: 0;
    border-top: 1px solid #eee;
  }
  .col-item {
    margin-bottom: 20px;
  }

  ul {
    padding: 0;
    margin: 0;
  }

  font-family: "open sans", "Helvetica Neue", Helvetica, Arial, sans-serif;
  font-size: 13px;
  color: #676a6c;
  overflow-x: hidden;

  ul {
    list-style-type: none;
  }

  h4 {
    margin-top: 0px;
  }

  h2 {
    margin-top: 10px;
    font-size: 26px;
    font-weight: 100;
  }

  p {
    margin-top: 10px;

    b {
      font-weight: 700;
    }
  }

  .update-log {
    ol {
      display: block;
      list-style-type: decimal;
      margin-block-start: 1em;
      margin-block-end: 1em;
      margin-inline-start: 0;
      margin-inline-end: 0;
      padding-inline-start: 40px;
    }
  }
}
</style>
