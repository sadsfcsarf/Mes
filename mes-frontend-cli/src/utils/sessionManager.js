/**
 * 会话管理工具类
 * 负责处理用户会话超时、自动续期等功能
 */

import store from '../store';
import router from '../router';

class SessionManager {
  constructor() {
    this.sessionTimeout = 30 * 60 * 1000; // 30分钟会话超时
    this.warningTime = 5 * 60 * 1000; // 5分钟前警告
    this.checkInterval = 60 * 1000; // 每分钟检查一次
    this.lastActivityTime = Date.now();
    this.warningShown = false;
    this.timeoutTimer = null;
    this.warningTimer = null;
    this.checkTimer = null;
    
    this.init();
  }
  
  /**
   * 初始化会话管理
   */
  init() {
    this.bindActivityEvents();
    this.startSessionCheck();
    console.log('[会话管理] 会话管理器已初始化');
  }
  
  /**
   * 绑定用户活动事件
   */
  bindActivityEvents() {
    const events = [
      'mousedown', 'mousemove', 'keypress', 'scroll', 
      'touchstart', 'click', 'focus', 'blur'
    ];
    
    const updateActivity = () => {
      this.updateLastActivity();
    };
    
    events.forEach(event => {
      document.addEventListener(event, updateActivity, true);
    });
    
    // 监听页面可见性变化
    document.addEventListener('visibilitychange', () => {
      if (!document.hidden) {
        this.updateLastActivity();
      }
    });
  }
  
  /**
   * 更新最后活动时间
   */
  updateLastActivity() {
    this.lastActivityTime = Date.now();
    this.warningShown = false;
    
    // 清除现有的定时器
    this.clearTimers();
    
    // 重新设置定时器
    this.setWarningTimer();
    this.setTimeoutTimer();
  }
  
  /**
   * 开始会话检查
   */
  startSessionCheck() {
    this.checkTimer = setInterval(() => {
      this.checkSession();
    }, this.checkInterval);
    
    // 设置初始定时器
    this.setWarningTimer();
    this.setTimeoutTimer();
  }
  
  /**
   * 设置警告定时器
   */
  setWarningTimer() {
    this.warningTimer = setTimeout(() => {
      this.showSessionWarning();
    }, this.sessionTimeout - this.warningTime);
  }
  
  /**
   * 设置超时定时器
   */
  setTimeoutTimer() {
    this.timeoutTimer = setTimeout(() => {
      this.handleSessionTimeout();
    }, this.sessionTimeout);
  }
  
  /**
   * 清除所有定时器
   */
  clearTimers() {
    if (this.warningTimer) {
      clearTimeout(this.warningTimer);
      this.warningTimer = null;
    }
    
    if (this.timeoutTimer) {
      clearTimeout(this.timeoutTimer);
      this.timeoutTimer = null;
    }
  }
  
  /**
   * 检查会话状态
   */
  checkSession() {
    const now = Date.now();
    const timeSinceLastActivity = now - this.lastActivityTime;
    
    // 检查是否需要显示警告
    if (timeSinceLastActivity >= (this.sessionTimeout - this.warningTime) && !this.warningShown) {
      this.showSessionWarning();
    }
    
    // 检查是否会话超时
    if (timeSinceLastActivity >= this.sessionTimeout) {
      this.handleSessionTimeout();
    }
  }
  
  /**
   * 显示会话警告
   */
  showSessionWarning() {
    if (this.warningShown) return;
    
    this.warningShown = true;
    const remainingTime = Math.ceil((this.sessionTimeout - (Date.now() - this.lastActivityTime)) / 1000 / 60);
    
    console.log('[会话管理] 显示会话警告，剩余时间:', remainingTime, '分钟');
    
    // 使用Element UI的消息框显示警告
    if (window.Vue && window.Vue.prototype.$confirm) {
      window.Vue.prototype.$confirm(
        `您的会话将在 ${remainingTime} 分钟后过期，是否继续当前会话？`,
        '会话即将过期',
        {
          confirmButtonText: '继续会话',
          cancelButtonText: '退出登录',
          type: 'warning',
          closeOnClickModal: false,
          closeOnPressEscape: false,
          showClose: false
        }
      ).then(() => {
        // 用户选择继续会话
        this.extendSession();
      }).catch(() => {
        // 用户选择退出登录
        this.logout();
      });
    }
  }
  
  /**
   * 处理会话超时
   */
  handleSessionTimeout() {
    console.log('[会话管理] 会话已超时，自动退出登录');
    
    // 清除定时器
    this.clearTimers();
    
    // 显示超时消息
    if (window.Vue && window.Vue.prototype.$message) {
      window.Vue.prototype.$message({
        type: 'warning',
        message: '会话已超时，请重新登录',
        duration: 3000
      });
    }
    
    // 执行登出
    this.logout('timeout');
  }
  
  /**
   * 延长会话
   */
  extendSession() {
    console.log('[会话管理] 延长会话');
    
    // 更新最后活动时间
    this.updateLastActivity();
    
    // 尝试刷新token
    if (store.getters['auth/isAuthenticated']) {
      store.dispatch('auth/refreshToken').catch(error => {
        console.error('[会话管理] 刷新token失败:', error);
        this.logout('auth_error');
      });
    }
  }
  
  /**
   * 登出用户
   */
  logout(reason = 'manual') {
    console.log('[会话管理] 执行登出，原因:', reason);
    
    // 清除定时器
    this.clearTimers();
    
    // 清除会话检查
    if (this.checkTimer) {
      clearInterval(this.checkTimer);
      this.checkTimer = null;
    }
    
    // 执行登出操作
    store.dispatch('auth/logout').then(() => {
      // 跳转到登录页面，带上原因参数
      const currentPath = router.currentRoute.path;
      const query = { reason };
      
      if (currentPath !== '/login') {
        query.redirect = currentPath;
      }
      
      router.push({
        path: '/login',
        query
      });
    });
  }
  
  /**
   * 停止会话管理
   */
  destroy() {
    console.log('[会话管理] 销毁会话管理器');
    
    // 清除所有定时器
    this.clearTimers();
    
    if (this.checkTimer) {
      clearInterval(this.checkTimer);
      this.checkTimer = null;
    }
    
    // 移除事件监听器
    const events = [
      'mousedown', 'mousemove', 'keypress', 'scroll', 
      'touchstart', 'click', 'focus', 'blur', 'visibilitychange'
    ];
    
    events.forEach(event => {
      document.removeEventListener(event, this.updateLastActivity, true);
    });
  }
  
  /**
   * 获取剩余会话时间（毫秒）
   */
  getRemainingTime() {
    const timeSinceLastActivity = Date.now() - this.lastActivityTime;
    return Math.max(0, this.sessionTimeout - timeSinceLastActivity);
  }
  
  /**
   * 获取剩余会话时间（格式化字符串）
   */
  getRemainingTimeFormatted() {
    const remaining = this.getRemainingTime();
    const minutes = Math.floor(remaining / 60000);
    const seconds = Math.floor((remaining % 60000) / 1000);
    return `${minutes}:${seconds.toString().padStart(2, '0')}`;
  }
  
  /**
   * 检查会话是否即将过期
   */
  isSessionExpiringSoon() {
    const remaining = this.getRemainingTime();
    return remaining <= this.warningTime;
  }
  
  /**
   * 手动刷新会话
   */
  refreshSession() {
    console.log('[会话管理] 手动刷新会话');
    this.updateLastActivity();
    
    if (store.getters['auth/isAuthenticated']) {
      return store.dispatch('auth/refreshToken');
    }
    
    return Promise.resolve();
  }
}

// 创建单例实例
let sessionManager = null;

export default {
  /**
   * 获取会话管理器实例
   */
  getInstance() {
    if (!sessionManager) {
      sessionManager = new SessionManager();
    }
    return sessionManager;
  },
  
  /**
   * 初始化会话管理
   */
  init() {
    return this.getInstance();
  },
  
  /**
   * 销毁会话管理器
   */
  destroy() {
    if (sessionManager) {
      sessionManager.destroy();
      sessionManager = null;
    }
  }
};