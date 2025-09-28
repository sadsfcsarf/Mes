import Vue from 'vue';
import Vuex from 'vuex';
import http from '../services/http';

Vue.use(Vuex);

/**
 * 增强版认证模块
 * 
 * 功能特性：
 * 1. 完整的JWT令牌管理（访问令牌 + 刷新令牌）
 * 2. 会话超时自动检测和处理
 * 3. 用户状态持久化存储
 * 4. 自动令牌刷新机制
 * 5. 安全的登出处理
 * 6. 用户活动状态跟踪
 */
const auth = {
  namespaced: true,
  
  state: () => ({
    // 令牌信息
    accessToken: localStorage.getItem('mes_access_token') || '',
    refreshToken: localStorage.getItem('mes_refresh_token') || '',
    tokenType: 'Bearer',
    
    // 用户信息
    user: JSON.parse(localStorage.getItem('mes_user') || 'null'),
    userRoles: JSON.parse(localStorage.getItem('mes_user_roles') || '[]'),
    
    // 会话信息
    sessionId: localStorage.getItem('mes_session_id') || '',
    loginTime: parseInt(localStorage.getItem('mes_login_time') || '0'),
    lastAccessTime: parseInt(localStorage.getItem('mes_last_access_time') || '0'),
    
    // 租户信息
    tenant: JSON.parse(localStorage.getItem('mes_tenant') || 'null'),
    
    // 应用状态
    accountRemember: localStorage.getItem('mes_account_remember') || '',
    isLoading: false,
    
    // 会话超时配置（毫秒）
    sessionTimeout: 8 * 60 * 60 * 1000, // 8小时
    activityCheckInterval: 5 * 60 * 1000, // 5分钟检查一次
    
    // 定时器ID
    sessionCheckTimer: null,
    tokenRefreshTimer: null
  }),
  
  getters: {
    // 基础状态
    isAuthenticated: state => !!(state.accessToken && state.user),
    token: state => state.accessToken,
    refreshToken: state => state.refreshToken,
    user: state => state.user,
    userRoles: state => state.userRoles,
    tenant: state => state.tenant,
    accountRemember: state => state.accountRemember,
    
    // 会话状态
    isSessionValid: state => {
      if (!state.accessToken || !state.lastAccessTime) return false;
      const now = Date.now();
      return (now - state.lastAccessTime) < state.sessionTimeout;
    },
    
    // 会话剩余时间（分钟）
    sessionRemainingMinutes: state => {
      if (!state.lastAccessTime) return 0;
      const now = Date.now();
      const elapsed = now - state.lastAccessTime;
      const remaining = state.sessionTimeout - elapsed;
      return Math.max(0, Math.floor(remaining / 60000));
    },
    
    // 用户显示名称
    userDisplayName: state => {
      return state.user?.name || state.user?.account || '未知用户';
    },
    
    // 租户显示名称
    tenantDisplayName: state => {
      return state.tenant?.name || state.tenant?.code || '未知租户';
    }
  },
  
  mutations: {
    // 设置令牌
    SET_TOKENS(state, { accessToken, refreshToken }) {
      state.accessToken = accessToken || '';
      state.refreshToken = refreshToken || '';
      
      if (accessToken) {
        localStorage.setItem('mes_access_token', accessToken);
      } else {
        localStorage.removeItem('mes_access_token');
      }
      
      if (refreshToken) {
        localStorage.setItem('mes_refresh_token', refreshToken);
      } else {
        localStorage.removeItem('mes_refresh_token');
      }
    },
    
    // 设置用户信息
    SET_USER(state, user) {
      state.user = user;
      if (user) {
        localStorage.setItem('mes_user', JSON.stringify(user));
        // 提取用户角色
        const roles = user.roles || [];
        state.userRoles = roles;
        localStorage.setItem('mes_user_roles', JSON.stringify(roles));
      } else {
        localStorage.removeItem('mes_user');
        localStorage.removeItem('mes_user_roles');
        state.userRoles = [];
      }
    },
    
    // 设置租户信息
    SET_TENANT(state, tenant) {
      state.tenant = tenant;
      if (tenant) {
        localStorage.setItem('mes_tenant', JSON.stringify(tenant));
      } else {
        localStorage.removeItem('mes_tenant');
      }
    },
    
    // 设置会话信息
    SET_SESSION(state, { sessionId, loginTime }) {
      state.sessionId = sessionId || '';
      state.loginTime = loginTime || Date.now();
      state.lastAccessTime = Date.now();
      
      if (sessionId) {
        localStorage.setItem('mes_session_id', sessionId);
      } else {
        localStorage.removeItem('mes_session_id');
      }
      
      localStorage.setItem('mes_login_time', state.loginTime.toString());
      localStorage.setItem('mes_last_access_time', state.lastAccessTime.toString());
    },
    
    // 更新最后访问时间
    UPDATE_LAST_ACCESS_TIME(state) {
      state.lastAccessTime = Date.now();
      localStorage.setItem('mes_last_access_time', state.lastAccessTime.toString());
    },
    
    // 设置记住账号
    SET_ACCOUNT_REMEMBER(state, account) {
      state.accountRemember = account || '';
      if (account) {
        localStorage.setItem('mes_account_remember', account);
      } else {
        localStorage.removeItem('mes_account_remember');
      }
    },
    
    // 设置加载状态
    SET_LOADING(state, loading) {
      state.isLoading = loading;
    },
    
    // 设置定时器
    SET_TIMER(state, { type, timerId }) {
      if (type === 'session') {
        state.sessionCheckTimer = timerId;
      } else if (type === 'refresh') {
        state.tokenRefreshTimer = timerId;
      }
    },
    
    // 清除所有状态
    CLEAR_ALL(state) {
      // 清除状态
      state.accessToken = '';
      state.refreshToken = '';
      state.user = null;
      state.userRoles = [];
      state.tenant = null;
      state.sessionId = '';
      state.loginTime = 0;
      state.lastAccessTime = 0;
      state.isLoading = false;
      
      // 清除定时器
      if (state.sessionCheckTimer) {
        clearInterval(state.sessionCheckTimer);
        state.sessionCheckTimer = null;
      }
      if (state.tokenRefreshTimer) {
        clearTimeout(state.tokenRefreshTimer);
        state.tokenRefreshTimer = null;
      }
      
      // 清除本地存储（保留记住账号）
      localStorage.removeItem('mes_access_token');
      localStorage.removeItem('mes_refresh_token');
      localStorage.removeItem('mes_user');
      localStorage.removeItem('mes_user_roles');
      localStorage.removeItem('mes_tenant');
      localStorage.removeItem('mes_session_id');
      localStorage.removeItem('mes_login_time');
      localStorage.removeItem('mes_last_access_time');
    }
  },
  
  actions: {
    /**
     * 用户登录
     */
    async login({ commit, dispatch }, loginData) {
      try {
        commit('SET_LOADING', true);
        
        const response = await http.post('/auth/login', loginData);
        console.log('[认证] 登录响应:', response.data);
        
        // 检查响应结构
        if (!response.data || typeof response.data !== 'object') {
          throw new Error('登录响应格式错误');
        }
        
        const data = response.data.data;
        if (!data || typeof data !== 'object') {
          throw new Error('登录响应数据为空或格式错误');
        }
        
        if (!data.accessToken) {
          throw new Error('登录响应中缺少访问令牌');
        }
        
        // 保存令牌
        commit('SET_TOKENS', {
          accessToken: data.accessToken,
          refreshToken: data.refreshToken
        });
        
        // 保存用户信息
        commit('SET_USER', data.user);
        
        // 保存租户信息
        commit('SET_TENANT', data.tenant);
        
        // 保存会话信息
        commit('SET_SESSION', {
          sessionId: data.sessionId,
          loginTime: Date.now()
        });
        
        // 启动会话监控
        dispatch('startSessionMonitoring');
        
        console.log('[认证] 登录成功:', data.user?.account);
        return data;
        
      } catch (error) {
        console.error('[认证] 登录失败:', error);
        commit('CLEAR_ALL');
        throw error;
      } finally {
        commit('SET_LOADING', false);
      }
    },
    
    /**
     * 用户登出
     */
    async logout({ commit, state }) {
      try {
        // 如果有访问令牌，调用后端登出接口
        if (state.accessToken) {
          try {
            await http.post('/auth/logout');
          } catch (error) {
            console.warn('[认证] 后端登出失败:', error.message);
          }
        }
        
        console.log('[认证] 用户登出');
        
      } catch (error) {
        console.error('[认证] 登出过程中出错:', error);
      } finally {
        // 无论如何都要清除本地状态
        commit('CLEAR_ALL');
      }
    },
    
    /**
     * 刷新访问令牌
     */
    async refreshToken({ commit, state }) {
      if (!state.refreshToken) {
        throw new Error('没有刷新令牌');
      }
      
      try {
        const response = await http.post('/auth/refresh', {
          refreshToken: state.refreshToken
        });
        
        const newAccessToken = response.data.data.accessToken;
        if (!newAccessToken) {
          throw new Error('刷新令牌响应中缺少访问令牌');
        }
        
        // 更新访问令牌
        commit('SET_TOKENS', {
          accessToken: newAccessToken,
          refreshToken: state.refreshToken // 保持原刷新令牌
        });
        
        // 更新最后访问时间
        commit('UPDATE_LAST_ACCESS_TIME');
        
        console.log('[认证] 令牌刷新成功');
        return newAccessToken;
        
      } catch (error) {
        console.error('[认证] 令牌刷新失败:', error);
        // 刷新失败，清除所有状态
        commit('CLEAR_ALL');
        throw error;
      }
    },
    
    /**
     * 检查会话状态
     */
    async checkSession({ state, dispatch }) {
      if (!state.accessToken) {
        return false;
      }
      
      try {
        const response = await http.get('/auth/session/status');
        const sessionData = response.data.data;
        
        if (!sessionData.valid) {
          console.log('[认证] 服务器端会话无效');
          return false;
        }
        
        return true;
        
      } catch (error) {
        console.error('[认证] 会话检查失败:', error);
        
        // 如果是401错误，尝试刷新令牌
        if (error.response && error.response.status === 401) {
          try {
            await dispatch('refreshToken');
            return true;
          } catch (refreshError) {
            console.error('[认证] 令牌刷新失败:', refreshError);
            return false;
          }
        }
        
        return false;
      }
    },
    
    /**
     * 启动会话监控
     */
    startSessionMonitoring({ commit, dispatch, state, getters }) {
      // 清除现有定时器
      if (state.sessionCheckTimer) {
        clearInterval(state.sessionCheckTimer);
      }
      
      // 启动会话检查定时器
      const timerId = setInterval(async () => {
        try {
          // 检查本地会话是否有效
          if (!getters.isSessionValid) {
            console.log('[认证] 本地会话超时');
            dispatch('handleSessionTimeout');
            return;
          }
          
          // 检查服务器端会话
          const isValid = await dispatch('checkSession');
          if (!isValid) {
            console.log('[认证] 服务器端会话无效');
            dispatch('handleSessionTimeout');
          }
          
        } catch (error) {
          console.error('[认证] 会话监控错误:', error);
        }
      }, state.activityCheckInterval);
      
      commit('SET_TIMER', { type: 'session', timerId });
      
      console.log('[认证] 会话监控已启动');
    },
    
    /**
     * 处理会话超时
     */
    handleSessionTimeout({ commit }) {
      console.log('[认证] 处理会话超时');
      
      // 显示超时提示
      Vue.prototype.$message.warning('会话已超时，请重新登录');
      
      // 清除状态并跳转到登录页
      commit('CLEAR_ALL');
      
      // 跳转到登录页
      if (Vue.prototype.$router) {
        Vue.prototype.$router.push({
          path: '/login',
          query: { reason: 'timeout' }
        });
      }
    },
    
    /**
     * 更新用户活动状态
     */
    updateUserActivity({ commit, getters }) {
      if (getters.isAuthenticated) {
        commit('UPDATE_LAST_ACCESS_TIME');
      }
    },
    
    /**
     * 获取用户资料
     */
    async fetchProfile({ commit }) {
      try {
        const response = await http.get('/auth/profile');
        const data = response.data.data;
        
        if (data.user) {
          commit('SET_USER', data.user);
        }
        
        if (data.tenant) {
          commit('SET_TENANT', data.tenant);
        }
        
        return data;
        
      } catch (error) {
        console.error('[认证] 获取用户资料失败:', error);
        throw error;
      }
    },
    
    /**
     * 设置记住账号
     */
    setAccountRemember({ commit }, account) {
      commit('SET_ACCOUNT_REMEMBER', account);
    }
  }
};

export default new Vuex.Store({
  modules: { auth },
  
  // 全局状态
  state: {
    appVersion: '2.0.0',
    appName: 'MES系统'
  },
  
  // 全局getters
  getters: {
    appInfo: state => ({
      name: state.appName,
      version: state.appVersion
    })
  }
});