import Vue from 'vue';
import App from './App.vue';
import router from './router';
import store from './store';
import ElementUI from 'element-ui';
import 'element-ui/lib/theme-chalk/index.css';
import './assets/styles/theme.css';
import './services/http'; // 导入HTTP服务配置
import SessionManager from './utils/sessionManager';

// 配置Element UI
Vue.use(ElementUI, {
  size: 'medium' // 设置组件默认尺寸
});

// 关闭生产提示
Vue.config.productionTip = false;

// 全局错误处理
Vue.config.errorHandler = (err, vm, info) => {
  console.error('[全局错误]', err, info);
  
  // 显示用户友好的错误消息
  if (Vue.prototype.$message) {
    Vue.prototype.$message.error('系统发生错误，请刷新页面重试');
  }
  
  // 在开发环境下抛出错误以便调试
  if (process.env.NODE_ENV === 'development') {
    throw err;
  }
};

// 全局未捕获的Promise错误处理
window.addEventListener('unhandledrejection', event => {
  console.error('[未处理的Promise错误]', event.reason);
  
  // 显示用户友好的错误消息
  if (Vue.prototype.$message) {
    Vue.prototype.$message.error('网络请求失败，请检查网络连接');
  }
  
  // 阻止默认的错误处理
  event.preventDefault();
});

// 创建Vue实例
const app = new Vue({
  router,
  store,
  render: h => h(App),
  
  created() {
    console.log('[应用] Vue应用已创建');
    
    // 初始化认证状态
    this.initAuth();
  },
  
  mounted() {
    console.log('[应用] Vue应用已挂载');
    
    // 初始化会话管理器（仅在已登录状态下）
    if (this.$store.getters['auth/isAuthenticated']) {
      this.initSessionManager();
    }
  },
  
  methods: {
    /**
     * 初始化认证状态
     */
    async initAuth() {
      try {
        // 从localStorage恢复认证状态
        await this.$store.dispatch('auth/initializeAuth');
        console.log('[应用] 认证状态已初始化');
      } catch (error) {
        console.error('[应用] 初始化认证状态失败:', error);
      }
    },
    
    /**
     * 初始化会话管理器
     */
    initSessionManager() {
      try {
        SessionManager.init();
        console.log('[应用] 会话管理器已初始化');
      } catch (error) {
        console.error('[应用] 初始化会话管理器失败:', error);
      }
    }
  },
  
  beforeDestroy() {
    // 销毁会话管理器
    SessionManager.destroy();
    console.log('[应用] Vue应用即将销毁');
  }
});

// 监听认证状态变化，动态管理会话管理器
store.watch(
  (state) => state.auth.isAuthenticated,
  (isAuthenticated) => {
    if (isAuthenticated) {
      // 用户登录后启动会话管理器
      SessionManager.init();
      console.log('[应用] 用户已登录，启动会话管理器');
    } else {
      // 用户登出后销毁会话管理器
      SessionManager.destroy();
      console.log('[应用] 用户已登出，销毁会话管理器');
    }
  }
);

// 挂载应用
app.$mount('#app');

// 导出Vue实例供其他模块使用
export default app;