<template>
  <div class="page">
    <div class="card">
      <div class="card-top"></div>
      <h2 class="title">用户登录</h2>
      <p class="subtitle">请输入您的账号信息</p>

      <!-- 会话超时提示 -->
      <el-alert
        v-if="sessionTimeoutMessage"
        :title="sessionTimeoutMessage"
        type="warning"
        :closable="false"
        class="timeout-alert"
      />

      <el-form 
        :model="form" 
        :rules="rules" 
        ref="form" 
        label-width="0" 
        status-icon 
        class="form" 
        @submit.native.prevent="onSubmit"
        :disabled="loading"
      >
        <el-form-item prop="factoryCode">
          <el-input
            v-model="form.factoryCode"
            prefix-icon="el-icon-office-building"
            maxlength="32"
            placeholder="请输入工厂代码"
            clearable
            :disabled="loading"
            @keyup.enter.native="focusNext('account')"
          />
        </el-form-item>

        <el-form-item prop="account">
          <el-input
            ref="account"
            v-model="form.account"
            prefix-icon="el-icon-user"
            maxlength="64"
            placeholder="请输入用户名"
            clearable
            :disabled="loading"
            @keyup.enter.native="focusNext('password')"
          />
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            ref="password"
            v-model="form.password"
            prefix-icon="el-icon-lock"
            type="password"
            show-password
            maxlength="128"
            placeholder="请输入密码"
            :disabled="loading"
            @keyup.enter.native="onSubmit"
          />
        </el-form-item>

        <div class="row-aux">
          <el-checkbox v-model="rememberAccount" :disabled="loading">
            记住我
          </el-checkbox>
          <el-link type="primary" @click="onForgot" :disabled="loading">
            忘记密码？
          </el-link>
        </div>

        <el-form-item>
          <el-button 
            type="primary" 
            :loading="loading" 
            native-type="submit" 
            class="btn"
            :disabled="!isFormValid"
          >
            <span v-if="loading">登录中...</span>
            <span v-else>登录</span>
          </el-button>
        </el-form-item>

        <!-- 错误信息显示 -->
        <div v-if="errorMsg" class="error">
          <i class="el-icon-warning"></i>
          {{ errorMsg }}
        </div>

        <!-- 登录提示信息 -->
        <div v-if="loginHint" class="login-hint">
          <i class="el-icon-info"></i>
          {{ loginHint }}
        </div>

        <div class="row-more">
          还没有账号？
          <el-link type="primary" @click="onTrial" :disabled="loading">
            立即注册
          </el-link>
        </div>
      </el-form>

      <!-- 安全提示 -->
      <div class="security-tips">
        <el-collapse>
          <el-collapse-item title="安全提示" name="security">
            <ul>
              <li>请确保在安全的网络环境下登录</li>
              <li>不要在公共设备上保存登录信息</li>
              <li>发现异常登录请及时联系管理员</li>
              <li>定期修改密码以保障账户安全</li>
            </ul>
          </el-collapse-item>
        </el-collapse>
      </div>
    </div>

    <!-- 系统信息 -->
    <div class="system-info">
      <div class="version">MES系统 v2.0.0</div>
      <div class="copyright">© 2025 登录系统 · 安全登录</div>
    </div>

    <!-- 加载遮罩 -->
    <div v-if="loading" class="loading-overlay">
      <div class="loading-content">
        <i class="el-icon-loading"></i>
        <p>正在验证登录信息...</p>
      </div>
    </div>
  </div>
</template>

<script>
import { mapGetters, mapActions } from 'vuex';

export default {
  name: 'Login',
  
  data() {
    return {
      loading: false,
      errorMsg: '',
      loginHint: '',
      sessionTimeoutMessage: '',
      rememberAccount: false,
      
      form: {
        factoryCode: '',
        account: '',
        password: ''
      },
      
      rules: {
        factoryCode: [
          { required: true, message: '请输入工厂代码', trigger: 'blur' },
          { min: 2, max: 32, message: '长度在 2 到 32 个字符', trigger: 'blur' },
          { pattern: /^[A-Za-z0-9_-]+$/, message: '只能包含字母、数字、下划线和横线', trigger: 'blur' }
        ],
        account: [
          { required: true, message: '请输入用户名', trigger: 'blur' },
          { min: 3, max: 64, message: '长度在 3 到 64 个字符', trigger: 'blur' },
          { pattern: /^[A-Za-z0-9_@.-]+$/, message: '只能包含字母、数字和常用符号', trigger: 'blur' }
        ],
        password: [
          { required: true, message: '请输入密码', trigger: 'blur' },
          { min: 6, max: 128, message: '长度在 6 到 128 个字符', trigger: 'blur' }
        ]
      },
      
      // 登录重试配置
      maxRetryCount: 3,
      currentRetryCount: 0,
      retryDelay: 2000
    };
  },
  
  computed: {
    ...mapGetters('auth', ['accountRemember']),
    
    // 表单是否有效
    isFormValid() {
      return this.form.factoryCode.length >= 2 && 
             this.form.account.length >= 3 && 
             this.form.password.length >= 6;
    }
  },
  
  created() {
    this.initializeForm();
    this.checkUrlParams();
  },
  
  mounted() {
    // 自动聚焦到第一个输入框
    this.$nextTick(() => {
      if (this.form.factoryCode) {
        if (this.form.account) {
          this.$refs.password?.focus();
        } else {
          this.$refs.account?.focus();
        }
      }
    });
  },
  
  methods: {
    ...mapActions('auth', ['login', 'setAccountRemember']),
    
    /**
     * 初始化表单数据
     */
    initializeForm() {
      // 恢复记住的账号
      if (this.accountRemember) {
        this.form.account = this.accountRemember;
        this.rememberAccount = true;
      }
      
      // 从URL参数获取工厂代码
      const urlParams = new URLSearchParams(window.location.search);
      const factoryCode = urlParams.get('factory') || urlParams.get('tenant');
      if (factoryCode) {
        this.form.factoryCode = factoryCode;
      }
    },
    
    /**
     * 检查URL参数
     */
    checkUrlParams() {
      const query = this.$route.query;
      
      // 处理会话超时
      if (query.reason === 'timeout') {
        this.sessionTimeoutMessage = '会话已超时，请重新登录';
      } else if (query.reason === 'auth_error') {
        this.sessionTimeoutMessage = '登录状态异常，请重新登录';
      }
      
      // 显示登录提示
      if (query.redirect) {
        this.loginHint = '请先登录以访问该页面';
      }
    },
    
    /**
     * 聚焦到下一个输入框
     */
    focusNext(fieldName) {
      this.$nextTick(() => {
        this.$refs[fieldName]?.focus();
      });
    },
    
    /**
     * 提交登录表单
     */
    onSubmit() {
      if (this.loading) return;
      
      this.$refs.form.validate(async (valid) => {
        if (!valid) {
          this.errorMsg = '请检查输入信息';
          return;
        }
        
        await this.performLogin();
      });
    },
    
    /**
     * 执行登录
     */
    async performLogin() {
      this.loading = true;
      this.errorMsg = '';
      this.loginHint = '';
      
      try {
        const { factoryCode, account, password } = this.form;
        
        // 调用登录action
        const result = await this.login({
          factoryCode,
          account,
          password
        });
        
        console.log('[登录] 登录成功:', result);
        
        // 处理记住账号
        if (this.rememberAccount) {
          this.setAccountRemember(account);
        } else {
          this.setAccountRemember('');
        }
        
        // 显示成功消息
        this.$message.success(`欢迎回来，${result.user?.name || account}！`);
        
        // 重置重试计数
        this.currentRetryCount = 0;
        
        // 跳转到目标页面
        const redirect = this.$route.query.redirect || '/dashboard';
        this.$router.push(redirect);
        
      } catch (error) {
        console.error('[登录] 登录失败:', error);
        
        this.currentRetryCount++;
        
        // 处理不同类型的错误
        let errorMessage = '登录失败，请重试';
        
        if (error.response) {
          const status = error.response.status;
          const data = error.response.data;
          
          if (status === 401) {
            errorMessage = '用户名或密码错误';
          } else if (status === 403) {
            errorMessage = '账户已被禁用，请联系管理员';
          } else if (status === 429) {
            errorMessage = '登录尝试过于频繁，请稍后再试';
          } else if (data && (data.message || data.msg)) {
            errorMessage = data.message || data.msg;
          }
        } else if (error.message) {
          if (error.message.includes('timeout')) {
            errorMessage = '登录超时，请检查网络连接';
          } else if (error.message.includes('Network Error')) {
            errorMessage = '网络连接失败，请检查网络设置';
          } else {
            errorMessage = error.message;
          }
        }
        
        this.errorMsg = errorMessage;
        
        // 如果达到最大重试次数，显示额外提示
        if (this.currentRetryCount >= this.maxRetryCount) {
          this.errorMsg += '。如果问题持续存在，请联系系统管理员。';
        }
        
        // 登录失败后聚焦到密码框
        this.$nextTick(() => {
          this.$refs.password?.focus();
          this.$refs.password?.select();
        });
        
      } finally {
        this.loading = false;
      }
    },
    
    /**
     * 忘记密码处理
     */
    onForgot() {
      this.$alert(
        '请联系系统管理员重置密码，或通过以下方式找回：\n\n' +
        '1. 联系IT支持部门\n' +
        '2. 发送邮件至 support@company.com\n' +
        '3. 拨打服务热线 400-xxx-xxxx',
        '忘记密码',
        {
          type: 'info',
          confirmButtonText: '我知道了'
        }
      );
    },
    
    /**
     * 注册申请处理
     */
    onTrial() {
      this.$confirm(
        '新用户注册需要管理员审核，是否提交注册申请？',
        '用户注册',
        {
          confirmButtonText: '提交申请',
          cancelButtonText: '取消',
          type: 'info'
        }
      ).then(() => {
        this.$message({
          type: 'success',
          message: '注册申请已提交，我们将在1-2个工作日内与您联系。'
        });
      }).catch(() => {
        // 用户取消
      });
    }
  }
};
</script>

<style scoped>
.page {
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 24px 16px;
  position: relative;
}

.card {
  width: 100%;
  max-width: 480px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.1);
  padding: 32px 28px 24px;
  position: relative;
  backdrop-filter: blur(10px);
}

.card-top {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 6px;
  border-top-left-radius: 16px;
  border-top-right-radius: 16px;
  background: linear-gradient(90deg, #667eea, #764ba2);
}

.title {
  margin: 8px 0 0;
  text-align: center;
  font-size: 28px;
  font-weight: 700;
  color: #1a202c;
  letter-spacing: -0.5px;
}

.subtitle {
  text-align: center;
  color: #718096;
  margin: 8px 0 24px;
  font-size: 15px;
}

.timeout-alert {
  margin-bottom: 20px;
}

.form {
  margin-top: 8px;
}

.form .el-form-item {
  margin-bottom: 20px;
}

.form .el-input {
  height: 48px;
}

.form .el-input__inner {
  height: 48px;
  border-radius: 8px;
  border: 2px solid #e2e8f0;
  font-size: 15px;
  transition: all 0.3s ease;
}

.form .el-input__inner:focus {
  border-color: #667eea;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.1);
}

.row-aux {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: -4px 0 24px;
}

.btn {
  width: 100%;
  height: 48px;
  background: linear-gradient(90deg, #667eea, #764ba2);
  border: none;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 600;
  transition: all 0.3s ease;
}

.btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 8px 25px rgba(102, 126, 234, 0.3);
}

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.error {
  color: #e53e3e;
  font-size: 14px;
  text-align: center;
  margin: 16px 0;
  padding: 12px;
  background: #fed7d7;
  border-radius: 8px;
  border-left: 4px solid #e53e3e;
}

.login-hint {
  color: #3182ce;
  font-size: 14px;
  text-align: center;
  margin: 16px 0;
  padding: 12px;
  background: #bee3f8;
  border-radius: 8px;
  border-left: 4px solid #3182ce;
}

.row-more {
  text-align: center;
  font-size: 14px;
  color: #718096;
  margin-top: 20px;
}

.security-tips {
  margin-top: 24px;
  font-size: 13px;
}

.security-tips ul {
  margin: 0;
  padding-left: 20px;
  color: #718096;
}

.security-tips li {
  margin-bottom: 4px;
}

.system-info {
  margin-top: 24px;
  text-align: center;
  color: rgba(255, 255, 255, 0.8);
}

.version {
  font-size: 14px;
  margin-bottom: 8px;
  font-weight: 500;
}

.copyright {
  font-size: 12px;
  opacity: 0.8;
}

.loading-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
}

.loading-content {
  background: #fff;
  padding: 32px;
  border-radius: 12px;
  text-align: center;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.3);
}

.loading-content i {
  font-size: 32px;
  color: #667eea;
  margin-bottom: 16px;
}

.loading-content p {
  margin: 0;
  color: #4a5568;
  font-size: 16px;
}

/* 响应式设计 */
@media (max-width: 640px) {
  .page {
    padding: 16px 12px;
  }
  
  .card {
    max-width: 100%;
    padding: 24px 20px;
  }
  
  .title {
    font-size: 24px;
  }
  
  .form .el-input {
    height: 44px;
  }
  
  .form .el-input__inner {
    height: 44px;
  }
  
  .btn {
    height: 44px;
  }
}

/* 暗色主题适配 */
@media (prefers-color-scheme: dark) {
  .page {
    background: linear-gradient(135deg, #2d3748 0%, #4a5568 100%);
  }
  
  .card {
    background: #2d3748;
    color: #e2e8f0;
  }
  
  .title {
    color: #f7fafc;
  }
  
  .subtitle {
    color: #a0aec0;
  }
}
</style>