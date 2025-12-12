# LLM-Eval: 大模型能力评测与文件管理系统

## 📖 项目介绍
本项目基于 **RuoYi-Vue** 框架开发，是一个集成了 **MinIO 分布式存储** 和 **DeepSeek 大模型能力评测** 的综合管理平台。

主要解决以下问题：
1. **大模型评测**：自动化测试 LLM (如 DeepSeek) 的回答质量，支持 Prompt 自动优化。
2. **非结构化数据管理**：基于 MinIO 实现海量数据集（文档、图片）的上传、存储与元数据管理。
3. **知识库构建**：通过题库管理和文档提取，为 RAG（检索增强生成）提供数据支撑。

## ✨ 核心功能

### 1. 🤖 大模型评测 (LLM Evaluation)
- **多模型支持**：集成 DeepSeek AI 服务，支持单次对话、多轮对话及流式响应。
- **自动化评测**：自定义评测题库，通过 `EM` (Exact Match) 或 `LLM-based` 方法自动评分。
- **Prompt 优化**：内置 Prompt 优化工作流，自动迭代提示词以获得更优结果。

### 2. 🗄️ 文件存储中心 (MinIO Integration)
- **文件全生命周期**：支持文件的上传、下载、预览、替换及软删除。
- **元数据管理**：文件物理存储在 MinIO，元数据（大小、类型、归属部门）存储在 MySQL `biz_file_info` 表中。
- **安全隔离**：基于部门 ID (`dept_id`) 的文件数据权限控制。

### 3. 🛡️ 系统基础 (System Base)
- **RBAC 权限**：用户、角色、菜单、部门的精细化权限控制。
- **日志监控**：全方位的操作日志与登录日志记录。

## 🛠️ 技术栈
- **后端**：Java 17, Spring Boot 2.x, MyBatis Plus
- **数据库**：MySQL 8.0, Redis
- **文件存储**：MinIO
- **AI 服务**：DeepSeek API
- **前端**：Vue 2, Element UI (若依标准版)

## ⚡ 快速开始 (Quick Start)

### 1. 环境准备
确保你的本地环境已安装：
- JDK >= 1.8 (推荐 17)
- MySQL >= 8.0
- Redis
- MinIO Server (或使用 Docker)

### 2. 数据库初始化
1. 创建数据库 `ruoyi005`。
2. 导入项目根目录下的 SQL 脚本：`ruoyi005.sql`。
   > 注意：该脚本包含核心业务表 `biz_llm_evaluation_record` 和 `biz_file_info`。

### 3. MinIO 配置
启动 MinIO 并创建一个 Bucket（例如 `llm-dataset`），然后在配置文件中更新凭证。

### 4. 修改配置 (application.yml)
```yaml
# 数据库配置
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/ruoyi005?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8
    username: root
    password: your_password

# MinIO 配置
minio:
  url: http://localhost:9000
  accessKey: your_minio_access_key
  secretKey: your_minio_secret_key
  bucketName: ruoyi-local  #

# AI 模型配置 (DeepSeek)
llm:
  api-key: your_deepseek_api_key
  base-url: [https://api.deepseek.com](https://api.deepseek.com)