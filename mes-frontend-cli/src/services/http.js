import axios from 'axios';
import store from '../store';
import Vue from 'vue';

/**
 * 增强版HTTP服务
 * 
 * 功能特性：
 * 1. 自动JWT令牌管理
 * 2. 请求/响应拦截和日志记录
 * 3. 自动令牌刷新机制
 * 4. 统一错误处理
 * 5. 请求重试机制
 * 6. 会话超时处理
 * 7. 请求频率限制
 * 
 * @author MES System
 * @version 2.0
 */

// 创建axios实例
const http = axios.create({
  baseURL: 'http://localhost:8080/api',
  timeout: 30000, // 30秒超时
  headers: {
    'Content-Type': 'application/json',
    'X-Requested-With': 'XMLHttpRequest'
  }
});

// 请求重试配置
const MAX_RETRY_COUNT = 3;
const RETRY_DELAY = 1000; // 1秒

// 正在刷新令牌的标志
let isRefreshing = false;
// 等待令牌刷新的请求队列
let failedQueue = [];
// 防止重复显示错误消息的标志
let isShowingAuthError = false;
let lastErrorMessage = '';
let lastErrorTime = 0;

/**
 * 处理等待队列中的请求
 */
const processQueue = (error, token = null) => {
  failedQueue.forEach(prom => {
    if (error) {
      prom.reject(error);
    } else {
      prom.resolve(token);
    }
  });
  
  failedQueue = [];
};

/**
 * 延迟函数
 */
const delay = (ms) => new Promise(resolve => setTimeout(resolve, ms));

/**
 * 请求拦截器
 */
http.interceptors.request.use(
  config => {
    // 添加请求ID用于追踪
    config.requestId = Date.now() + Math.random().toString(36).substr(2, 9);
    
    // 添加时间戳防止缓存
    if (config.method === 'get') {
      config.params = {
        ...config.params,
        _t: Date.now()
      };
    }
    
    // 自动添加JWT令牌
    const token = store.getters['auth/token'];
    if (token && !config.headers.Authorization) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    
    // 添加用户代理信息
    config.headers['User-Agent'] = `MES-Frontend/2.0 (${navigator.userAgent})`;
    
    // 添加请求来源信息
    config.headers['X-Request-Source'] = 'web-frontend';
    config.headers['X-Client-Version'] = '2.0.0';
    
    // 记录请求日志
    console.log(`[HTTP请求] ${config.method?.toUpperCase()} ${config.url}`, {
      requestId: config.requestId,
      data: config.data,
      params: config.params,
      headers: {
        Authorization: config.headers.Authorization ? '***' : undefined,
        'Content-Type': config.headers['Content-Type']
      }
    });
    
    // 更新用户活动状态
    if (store.getters['auth/isAuthenticated']) {
      store.dispatch('auth/updateUserActivity');
    }
    
    return config;
  },
  error => {
    console.error('[HTTP请求错误]', error);
    return Promise.reject(error);
  }
);

/**
 * 响应拦截器
 */
http.interceptors.response.use(
  response => {
    // 记录响应日志
    console.log(`[HTTP响应] ${response.status} ${response.config.method?.toUpperCase()} ${response.config.url}`, {
      requestId: response.config.requestId,
      status: response.status,
      data: response.data,
      duration: Date.now() - parseInt(response.config.requestId)
    });
    
    // 检查业务状态码
    if (response.data && typeof response.data === 'object') {
      const { code, success, msg, message } = response.data;
      
      console.log('[响应数据检查]', {
        code,
        success,
        msg,
        message,
        hasData: !!response.data.data
      });
      
      // 处理业务错误 - 修正逻辑：只有当 success 明确为 false 时才认为是错误
      if (success === false || (code && code !== 200 && success !== true)) {
        const errorMsg = msg || message || '请求失败';
        console.warn(`[业务错误] ${errorMsg}`, response.data);
        
        // 特殊错误码处理
        if (code === 401) {
          handleAuthError('令牌无效或已过期');
          return Promise.reject(new Error(errorMsg));
        }
        
        if (code === 403) {
          showErrorMessage('权限不足，无法执行此操作');
          return Promise.reject(new Error(errorMsg));
        }
        
        // 其他业务错误
        showErrorMessage(errorMsg);
        return Promise.reject(new Error(errorMsg));
      }
    }
    
    return response;
  },
  async error => {
    const originalRequest = error.config;
    
    // 记录错误日志
    console.error(`[HTTP错误] ${error.message}`, {
      requestId: originalRequest?.requestId,
      status: error.response?.status,
      url: originalRequest?.url,
      method: originalRequest?.method,
      data: error.response?.data
    });
    
    // 处理网络错误
    if (!error.response) {
      if (error.code === 'ECONNABORTED') {
        showErrorMessage('请求超时，请检查网络连接');
      } else if (error.message.includes('Network Error')) {
        showErrorMessage('网络连接失败，请检查网络设置');
      } else {
        showErrorMessage('网络请求失败，请稍后重试');
      }
      return Promise.reject(error);
    }
    
    const status = error.response.status;
    
    // 处理401未授权错误
    if (status === 401) {
      return handleUnauthorizedError(error, originalRequest);
    }
    
    // 处理403权限不足错误
    if (status === 403) {
      showErrorMessage('权限不足，无法访问该资源');
      return Promise.reject(error);
    }
    
    // 处理404未找到错误
    if (status === 404) {
      showErrorMessage('请求的资源不存在');
      return Promise.reject(error);
    }
    
    // 处理429请求频率限制
    if (status === 429) {
      showErrorMessage('请求过于频繁，请稍后再试', 'warning');
      return Promise.reject(error);
    }
    
    // 处理500服务器错误
    if (status >= 500) {
      showErrorMessage('服务器内部错误，请联系管理员');
      return Promise.reject(error);
    }
    
    // 处理其他HTTP错误
    const errorMsg = error.response?.data?.message || 
                    error.response?.data?.msg || 
                    `HTTP ${status} 错误`;
    showErrorMessage(errorMsg);
    
    return Promise.reject(error);
  }
);

/**
 * 处理401未授权错误
 */
async function handleUnauthorizedError(error, originalRequest) {
  // 避免无限循环
  if (originalRequest._retry) {
    handleAuthError('令牌刷新失败，请重新登录');
    return Promise.reject(error);
  }
  
  // 如果是登录接口失败，直接返回错误
  if (originalRequest.url.includes('/auth/login')) {
    return Promise.reject(error);
  }
  
  originalRequest._retry = true;
  
  // 如果正在刷新令牌，将请求加入队列
  if (isRefreshing) {
    return new Promise((resolve, reject) => {
      failedQueue.push({ resolve, reject });
    }).then(token => {
      originalRequest.headers.Authorization = `Bearer ${token}`;
      return http(originalRequest);
    }).catch(err => {
      return Promise.reject(err);
    });
  }
  
  isRefreshing = true;
  
  try {
    // 尝试刷新令牌
    const newToken = await store.dispatch('auth/refreshToken');
    
    // 处理队列中的请求
    processQueue(null, newToken);
    
    // 重新发送原始请求
    originalRequest.headers.Authorization = `Bearer ${newToken}`;
    return http(originalRequest);
    
  } catch (refreshError) {
    // 刷新失败，处理队列并登出
    processQueue(refreshError, null);
    handleAuthError('登录状态已过期，请重新登录');
    return Promise.reject(refreshError);
  } finally {
    isRefreshing = false;
  }
}

/**
 * 显示错误消息（防重复）
 */
function showErrorMessage(message, type = 'error') {
  const now = Date.now();
  
  // 如果是相同的错误消息且在3秒内，则不重复显示
  if (message === lastErrorMessage && (now - lastErrorTime) < 3000) {
    return;
  }
  
  lastErrorMessage = message;
  lastErrorTime = now;
  
  // 显示消息
  if (type === 'warning') {
    Vue.prototype.$message.warning(message);
  } else {
    Vue.prototype.$message.error(message);
  }
}

/**
 * 处理认证错误
 */
function handleAuthError(message) {
  console.log('[认证错误]', message);
  
  // 防止重复显示错误消息
  if (isShowingAuthError) {
    return;
  }
  
  isShowingAuthError = true;
  
  // 显示错误消息
  Vue.prototype.$message.error(message);
  
  // 清除认证状态
  store.dispatch('auth/logout');
  
  // 跳转到登录页
  if (Vue.prototype.$router && Vue.prototype.$router.currentRoute.path !== '/login') {
    Vue.prototype.$router.push({
      path: '/login',
      query: { 
        redirect: Vue.prototype.$router.currentRoute.fullPath,
        reason: 'auth_error'
      }
    });
  }
  
  // 3秒后重置标志，允许再次显示错误消息
  setTimeout(() => {
    isShowingAuthError = false;
  }, 3000);
}

/**
 * 请求重试装饰器
 */
function withRetry(requestFn) {
  return async function(...args) {
    let lastError;
    
    for (let i = 0; i < MAX_RETRY_COUNT; i++) {
      try {
        return await requestFn.apply(this, args);
      } catch (error) {
        lastError = error;
        
        // 不重试的错误类型
        if (error.response && [400, 401, 403, 404, 422].includes(error.response.status)) {
          throw error;
        }
        
        // 最后一次重试失败
        if (i === MAX_RETRY_COUNT - 1) {
          break;
        }
        
        // 等待后重试
        console.log(`[HTTP重试] 第${i + 1}次重试，${RETRY_DELAY}ms后重试...`);
        await delay(RETRY_DELAY * (i + 1)); // 递增延迟
      }
    }
    
    throw lastError;
  };
}

// 为主要HTTP方法添加重试机制
const originalGet = http.get;
const originalPost = http.post;
const originalPut = http.put;
const originalDelete = http.delete;

http.get = withRetry(originalGet.bind(http));
http.post = withRetry(originalPost.bind(http));
http.put = withRetry(originalPut.bind(http));
http.delete = withRetry(originalDelete.bind(http));

/**
 * 扩展HTTP服务的工具方法
 */

// 上传文件
http.upload = function(url, formData, config = {}) {
  return http.post(url, formData, {
    ...config,
    headers: {
      'Content-Type': 'multipart/form-data',
      ...config.headers
    },
    timeout: 60000 // 上传超时时间60秒
  });
};

// 下载文件
http.download = function(url, config = {}) {
  return http.get(url, {
    ...config,
    responseType: 'blob',
    timeout: 120000 // 下载超时时间2分钟
  });
};

// 批量请求
http.batch = function(requests) {
  return Promise.allSettled(requests.map(req => {
    const { method = 'get', url, data, config = {} } = req;
    return http[method](url, data, config);
  }));
};

// 取消请求的CancelToken
http.CancelToken = axios.CancelToken;
http.isCancel = axios.isCancel;

export default http;