<template>
  <div class="login-container">
    <!-- 动态高科技背景特效 -->
    <div class="bg-effects">
      <div class="orb orb-1"></div>
      <div class="orb orb-2"></div>
      <div class="orb orb-3"></div>
      <div class="grid-layer"></div>
    </div>

    <!-- 毛玻璃登录面板 -->
    <div class="glass-panel">
      <div class="login-header">
        <div class="logo-box">
          <i class="el-icon-monitor"></i>
        </div>
        <h3 class="title">{{title}}</h3>
        <p class="subtitle">AI COMMAND CENTER</p>
      </div>

      <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="login-form">
        <!-- 用户名 -->
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            type="text"
            auto-complete="off"
            placeholder="管理员账号"
          >
            <i slot="prefix" class="el-icon-user"></i>
          </el-input>
        </el-form-item>
        
        <!-- 密码 -->
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            auto-complete="off"
            placeholder="登录凭证"
            @keyup.enter.native="handleLogin"
          >
            <i slot="prefix" class="el-icon-lock"></i>
          </el-input>
        </el-form-item>

        <!-- 验证码 -->
        <el-form-item prop="code" v-if="captchaEnabled" class="captcha-item">
          <el-input
            v-model="loginForm.code"
            auto-complete="off"
            placeholder="验证矩阵码"
            @keyup.enter.native="handleLogin"
          >
            <i slot="prefix" class="el-icon-key"></i>
          </el-input>
          <div class="login-code">
            <img :src="codeUrl" @click="getCode" class="login-code-img"/>
          </div>
        </el-form-item>

        <!-- 记住密码和注册 -->
        <div class="form-actions">
          <el-checkbox v-model="loginForm.rememberMe">自动登入序列</el-checkbox>
          <router-link v-if="register" class="link-type" :to="'/register'">开启新序列(注册)</router-link>
        </div>

        <!-- 提交按钮 -->
        <el-form-item style="width:100%; margin-top: 10px;">
          <el-button
            :loading="loading"
            type="primary"
            class="glow-btn"
            @click.native.prevent="handleLogin"
          >
            <span v-if="!loading">启 动 链 接</span>
            <span v-else>安 全 握 手 中 ...</span>
          </el-button>
        </el-form-item>
      </el-form>
      
    </div>
    <!-- 底部版权 -->
    <div class="el-login-footer">
      <span>SYSTEM CORE ONLINE  © 2026 AI-EVAL</span>
    </div>
  </div>
</template>

<script>
import { getCodeImg } from "@/api/login"
import Cookies from "js-cookie"
import { encrypt, decrypt } from '@/utils/jsencrypt'

export default {
  name: "Login",
  data() {
    return {
      title: process.env.VUE_APP_TITLE,
      codeUrl: "",
      loginForm: {
        username: "admin",
        password: "admin123",
        rememberMe: false,
        code: "",
        uuid: ""
      },
      loginRules: {
        username: [
          { required: true, trigger: "blur", message: "请输入您的账号" }
        ],
        password: [
          { required: true, trigger: "blur", message: "请输入您的密码" }
        ],
        code: [{ required: true, trigger: "change", message: "请输入验证码" }]
      },
      loading: false,
      // 验证码开关
      captchaEnabled: true,
      // 注册开关
      register: true,
      redirect: undefined
    }
  },
  watch: {
    $route: {
      handler: function(route) {
        this.redirect = route.query && route.query.redirect
      },
      immediate: true
    }
  },
  created() {
    this.getCode()
    this.getCookie()
  },
  methods: {
    getCode() {
      getCodeImg().then(res => {
        this.captchaEnabled = res.captchaEnabled === undefined ? true : res.captchaEnabled
        // 强制显示注册入口 (即使后端配置未开启)
        this.register = true 
        if (this.captchaEnabled) {
          this.codeUrl = "data:image/gif;base64," + res.img
          this.loginForm.uuid = res.uuid
        }
      })
    },
    getCookie() {
      const username = Cookies.get("username")
      const password = Cookies.get("password")
      const rememberMe = Cookies.get('rememberMe')
      this.loginForm = {
        username: username === undefined ? this.loginForm.username : username,
        password: password === undefined ? this.loginForm.password : decrypt(password),
        rememberMe: rememberMe === undefined ? false : Boolean(rememberMe)
      }
    },
    handleLogin() {
      this.$refs.loginForm.validate(valid => {
        if (valid) {
          this.loading = true
          if (this.loginForm.rememberMe) {
            Cookies.set("username", this.loginForm.username, { expires: 30 })
            Cookies.set("password", encrypt(this.loginForm.password), { expires: 30 })
            Cookies.set('rememberMe', this.loginForm.rememberMe, { expires: 30 })
          } else {
            Cookies.remove("username")
            Cookies.remove("password")
            Cookies.remove('rememberMe')
          }
          this.$store.dispatch("Login", this.loginForm).then(() => {
            this.$router.push({ path: this.redirect || "/" }).catch(()=>{})
          }).catch(() => {
            this.loading = false
            if (this.captchaEnabled) {
              this.getCode()
            }
          })
        }
      })
    }
  }
}
</script>

<style lang="scss" scoped>
/* 全局容器：深色高科技基调 */
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  width: 100vw;
  background-color: #030712;
  position: relative;
  overflow: hidden;
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', Arial, sans-serif;
  margin: 0;
  padding: 0;
}

/* 动态背景特效：光球与网格 */
.bg-effects {
  position: absolute;
  top: 0; left: 0; right: 0; bottom: 0;
  z-index: 0;
  overflow: hidden;

  .grid-layer {
    position: absolute;
    width: 200%;
    height: 200%;
    top: -50%;
    left: -50%;
    background-image: 
      linear-gradient(rgba(255, 255, 255, 0.03) 1px, transparent 1px),
      linear-gradient(90deg, rgba(255, 255, 255, 0.03) 1px, transparent 1px);
    background-size: 50px 50px;
    transform: perspective(500px) rotateX(60deg) translateY(-100px);
    animation: gridMove 20s linear infinite;
  }

  .orb {
    position: absolute;
    border-radius: 50%;
    filter: blur(80px);
    opacity: 0.5;
    animation: orbFloat 15s infinite alternate ease-in-out;
  }
  .orb-1 { width: 400px; height: 400px; background: #3b82f6; top: -100px; left: -100px; }
  .orb-2 { width: 500px; height: 500px; background: #8b5cf6; bottom: -150px; right: -150px; animation-delay: -5s; }
  .orb-3 { width: 300px; height: 300px; background: #06b6d4; top: 40%; left: 60%; animation-delay: -10s; }
}

@keyframes gridMove {
  0% { transform: perspective(500px) rotateX(60deg) translateY(0); }
  100% { transform: perspective(500px) rotateX(60deg) translateY(50px); }
}

@keyframes orbFloat {
  0% { transform: translate(0, 0) scale(1); }
  100% { transform: translate(50px, 50px) scale(1.1); }
}

/* 毛玻璃登录面板 */
.glass-panel {
  position: relative;
  z-index: 10;
  width: 420px;
  padding: 45px 35px;
  background: rgba(17, 25, 40, 0.6);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 24px;
  box-shadow: 0 4px 30px rgba(0, 0, 0, 0.5), inset 0 1px 0 rgba(255,255,255,0.1);
}

/* 头部样式 */
.login-header {
  text-align: center;
  margin-bottom: 35px;

  .logo-box {
    display: inline-flex;
    justify-content: center;
    align-items: center;
    width: 64px;
    height: 64px;
    border-radius: 16px;
    background: linear-gradient(135deg, rgba(59,130,246,0.2), rgba(139,92,246,0.2));
    border: 1px solid rgba(59,130,246,0.4);
    box-shadow: 0 0 20px rgba(59,130,246,0.3);
    margin-bottom: 15px;

    i {
      font-size: 32px;
      color: #60a5fa;
    }
  }

  .title {
    font-size: 24px;
    font-weight: 600;
    color: #f8fafc;
    margin: 0 0 8px 0;
    letter-spacing: 2px;
  }

  .subtitle {
    font-size: 13px;
    color: #94a3b8;
    letter-spacing: 4px;
    margin: 0;
  }
}

/* 覆盖 Element UI 输入框样式 */
::v-deep .el-input__inner {
  background: rgba(0, 0, 0, 0.2) !important;
  border: 1px solid rgba(255, 255, 255, 0.08) !important;
  color: #f8fafc !important;
  height: 48px;
  line-height: 48px;
  border-radius: 12px;
  padding-left: 40px;
  transition: all 0.3s ease;

  &::placeholder {
    color: #475569;
  }

  &:focus {
    border-color: #3b82f6 !important;
    background: rgba(59, 130, 246, 0.1) !important;
    box-shadow: 0 0 15px rgba(59, 130, 246, 0.3);
  }
}

::v-deep .el-input__prefix {
  left: 12px;
  top: 4px;
  color: #64748b;
  font-size: 18px;
  transition: color 0.3s;
}

::v-deep .el-input.is-active .el-input__inner,
::v-deep .el-input__inner:focus {
  ~ .el-input__prefix {
    color: #3b82f6;
  }
}

::v-deep .el-form-item__error {
  padding-top: 6px;
  font-size: 12px;
}

/* 验证码布局 */
.captcha-item {
  ::v-deep .el-input {
    width: 60%;
    float: left;
  }
  .login-code {
    width: 36%;
    height: 48px;
    float: right;
    border-radius: 12px;
    overflow: hidden;
    border: 1px solid rgba(255, 255, 255, 0.08);

    img {
      width: 100%;
      height: 100%;
      cursor: pointer;
      object-fit: cover;
      opacity: 0.8;
      transition: opacity 0.3s;
      
      &:hover { opacity: 1; }
    }
  }
}

/* 复选框及链接 */
.form-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 25px;
  
  ::v-deep .el-checkbox__label {
    color: #94a3b8;
    font-size: 13px;
  }
  ::v-deep .el-checkbox__inner {
    background: transparent;
    border-color: rgba(255, 255, 255, 0.2);
  }
  ::v-deep .el-checkbox__input.is-checked .el-checkbox__inner {
    background: #3b82f6;
    border-color: #3b82f6;
  }
  ::v-deep .el-checkbox__input.is-checked + .el-checkbox__label {
    color: #60a5fa;
  }

  .link-type {
    color: #60a5fa;
    font-size: 13px;
    text-decoration: none;
    transition: color 0.3s;
    &:hover { color: #93c5fd; }
  }
}

/* 发光按钮 */
.glow-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: bold;
  letter-spacing: 4px;
  border-radius: 12px;
  background: linear-gradient(90deg, #2563eb, #7c3aed);
  border: none;
  position: relative;
  overflow: hidden;
  z-index: 1;
  transition: transform 0.2s;

  &::before {
    content: '';
    position: absolute;
    top: 0; left: 0; right: 0; bottom: 0;
    background: linear-gradient(90deg, #3b82f6, #8b5cf6, #ec4899);
    z-index: -1;
    opacity: 0;
    transition: opacity 0.3s;
  }

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 10px 20px rgba(59, 130, 246, 0.4);
    &::before { opacity: 1; }
  }

  &:active {
    transform: translateY(0);
  }
}

/* 底部文字 */
.el-login-footer {
  position: absolute;
  bottom: 20px;
  width: 100%;
  text-align: center;
  color: rgba(255, 255, 255, 0.3);
  font-size: 12px;
  letter-spacing: 2px;
  z-index: 10;
}
</style>
