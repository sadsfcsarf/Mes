import Vue from 'vue';
import Router from 'vue-router';
import store from '../store';
import Login from '../views/Login.vue';
import MainLayout from '../layout/MainLayout.vue';

Vue.use(Router);

// 懒加载组件
const Dashboard = () => import('../views/Dashboard.vue');
const Reports = () => import('../views/Reports.vue');
const Plans = () => import('../views/Plans.vue');
const Notifications = () => import('../views/Notifications.vue');
const QualityDetail = () => import('../views/QualityDetail.vue');
const SystemEmployees = () => import('../views/SystemEmployees.vue');
const EmployeeNew = () => import('../views/EmployeeNew.vue');
const BasicProducts = () => import('../views/BasicProducts.vue');
const BasicWarehouses = () => import('../views/BasicWarehouses.vue');
const BasicMaterialTools = () => import('../views/BasicMaterialTools.vue');
const ProcessDefinition = () => import('../views/ProcessDefinition.vue');
const RoutingDefinition = () => import('../views/RoutingDefinition.vue');
const SalesOrders = () => import('../views/SalesOrders.vue');
const SalesOrderNew = () => import('../views/SalesOrderNew.vue');
const SalesDetails = () => import('../views/SalesDetails.vue');
const PurchasingOrders = () => import('../views/PurchasingOrders.vue');
const PurchasingOrderNew = () => import('../views/PurchasingOrderNew.vue');
const PartnersSuppliers = () => import('../views/PartnersSuppliers.vue');
const PartnersCustomers = () => import('../views/PartnersCustomers.vue');
const PartnersLogistics = () => import('../views/PartnersLogistics.vue');
const EquipmentList = () => import('../views/EquipmentList.vue');
const EquipmentUsage = () => import('../views/EquipmentUsage.vue');
const InventoryQuery = () => import('../views/InventoryQuery.vue');
const InventoryInbound = () => import('../views/InventoryInbound.vue');
const InventoryOutbound = () => import('../views/InventoryOutbound.vue');

const router = new Router({
  mode: 'hash',
  routes: [
    { 
      path: '/login', 
      name: 'Login', 
      component: Login, 
      meta: { 
        bc: '登录',
        requiresAuth: false,  // 登录页面不需要认证
        isPublic: true        // 公开页面标识
      } 
    },
    {
      path: '/',
      component: MainLayout,
      meta: { requiresAuth: true }, // 主布局需要认证
      children: [
        { 
          path: '', 
          redirect: '/dashboard' 
        },
        { 
          path: 'dashboard', 
          name: 'Dashboard', 
          component: Dashboard, 
          meta: { 
            bc: '主页',
            requiresAuth: true,
            title: '仪表板'
          } 
        },
        { 
          path: 'reports', 
          name: 'Reports', 
          component: Reports, 
          meta: { 
            bc: '报表',
            requiresAuth: true,
            title: '报表管理'
          } 
        },
        { 
          path: 'plans', 
          name: 'Plans', 
          component: Plans, 
          meta: { 
            bc: '生产计划',
            requiresAuth: true,
            title: '生产计划'
          } 
        },
        { 
          path: 'notifications', 
          name: 'Notifications', 
          component: Notifications, 
          meta: { 
            bc: '通知',
            requiresAuth: true,
            title: '系统通知'
          } 
        },
        { 
          path: 'quality', 
          redirect: '/quality/production-inspection' 
        },
        { 
          path: 'quality/production-inspection', 
          name: 'QualityProductionInspection', 
          meta: { 
            title: '生产质检',
            requiresAuth: true
          }, 
          component: () => import('../views/QualityProductionInspection.vue') 
        },
        { 
          path: 'quality/:id(\\d+)', 
          name: 'QualityDetail', 
          component: QualityDetail, 
          meta: { 
            bc: '质检详情',
            requiresAuth: true
          } 
        },
        { 
          path: 'system/employees', 
          name: 'SystemEmployees', 
          component: SystemEmployees, 
          meta: { 
            bc: '员工管理',
            requiresAuth: true,
            requiresRole: 'ADMIN'  // 需要管理员权限
          } 
        },
        { 
          path: 'system/employees/new', 
          name: 'EmployeeNew', 
          component: EmployeeNew, 
          meta: { 
            bc: '新建员工',
            requiresAuth: true,
            requiresRole: 'ADMIN'
          } 
        },
        { 
          path: 'basic/products', 
          name: 'BasicProducts', 
          component: BasicProducts, 
          meta: { 
            bc: '产品定义',
            requiresAuth: true
          } 
        },
        { 
          path: 'basic/warehouses', 
          name: 'BasicWarehouses', 
          component: BasicWarehouses, 
          meta: { 
            bc: '仓库定义',
            requiresAuth: true
          } 
        },
        { 
          path: 'basic/material-tools', 
          name: 'BasicMaterialTools', 
          component: BasicMaterialTools, 
          meta: { 
            bc: '原料工具定义',
            requiresAuth: true
          } 
        },
        { 
          path: 'basic/processes', 
          name: 'ProcessDefinition', 
          component: ProcessDefinition, 
          meta: { 
            bc: '工序定义',
            requiresAuth: true
          } 
        },
        { 
          path: 'partners/suppliers', 
          name: 'PartnersSuppliers', 
          component: PartnersSuppliers, 
          meta: { 
            bc: '供应商管理',
            requiresAuth: true
          } 
        },
        { 
          path: 'partners/customers', 
          name: 'PartnersCustomers', 
          component: PartnersCustomers, 
          meta: { 
            bc: '客户管理',
            requiresAuth: true
          } 
        },
        { 
          path: 'partners/logistics', 
          name: 'PartnersLogistics', 
          component: PartnersLogistics, 
          meta: { 
            bc: '物流商管理',
            requiresAuth: true
          } 
        },
        { 
          path: 'devices/list', 
          name: 'EquipmentList', 
          component: EquipmentList, 
          meta: { 
            bc: '工具设备列表',
            requiresAuth: true
          } 
        },
        { 
          path: 'devices/usage', 
          name: 'EquipmentUsage', 
          component: EquipmentUsage, 
          meta: { 
            bc: '设备使用记录',
            requiresAuth: true
          } 
        },
        { 
          path: 'inventory/query', 
          name: 'InventoryQuery', 
          component: InventoryQuery, 
          meta: { 
            bc: '库存查询',
            requiresAuth: true
          } 
        },
        { 
          path: 'inventory/inbound', 
          name: 'InventoryInbound', 
          component: InventoryInbound, 
          meta: { 
            bc: '入库记录',
            requiresAuth: true
          } 
        },
        { 
          path: 'inventory/outbound', 
          name: 'InventoryOutbound', 
          component: InventoryOutbound, 
          meta: { 
            bc: '出库记录',
            requiresAuth: true
          } 
        },
        { 
          path: 'production/processes', 
          name: 'ProcessDefinition', 
          component: ProcessDefinition, 
          meta: { 
            bc: '工序管理',
            requiresAuth: true
          } 
        },
        { 
          path: 'production/routing', 
          name: 'RoutingDefinition', 
          component: RoutingDefinition, 
          meta: { 
            bc: '工艺路线',
            requiresAuth: true
          } 
        },
        { 
          path: 'sales/orders', 
          name: 'SalesOrders', 
          component: SalesOrders, 
          meta: { 
            bc: '销售单',
            requiresAuth: true
          } 
        },
        { 
          path: 'sales/orders/new', 
          name: 'SalesOrderNew', 
          component: SalesOrderNew, 
          meta: { 
            bc: '新建销售订单',
            requiresAuth: true
          } 
        },
        { 
          path: 'sales/details', 
          name: 'SalesDetails', 
          component: SalesDetails, 
          meta: { 
            bc: '销售明细',
            requiresAuth: true
          } 
        },
        { 
          path: 'purchasing/orders', 
          name: 'PurchasingOrders', 
          component: PurchasingOrders, 
          meta: { 
            bc: '采购单',
            requiresAuth: true
          } 
        },
        { 
          path: 'purchasing/orders/new', 
          name: 'PurchasingOrderNew', 
          component: PurchasingOrderNew, 
          meta: { 
            bc: '新建采购订单',
            requiresAuth: true
          } 
        }
      ]
    },
    { 
      path: '*', 
      redirect: '/login'  // 未匹配的路由重定向到登录页
    }
  ]
});

/**
 * 增强版路由守卫
 * 
 * 功能特性：
 * 1. 严格的登录状态验证
 * 2. 会话超时自动检测
 * 3. 角色权限验证
 * 4. 自动令牌刷新
 * 5. 安全日志记录
 */
router.beforeEach(async (to, from, next) => {
  try {
    console.log(`[路由守卫] 导航到: ${to.path}, 来源: ${from.path}`);
    
    // 1. 检查是否为公开页面
    if (to.meta.isPublic || to.path === '/login') {
      // 如果已登录用户访问登录页，重定向到首页
      if (to.path === '/login' && store.getters['auth/isAuthenticated']) {
        console.log('[路由守卫] 已登录用户访问登录页，重定向到首页');
        return next('/dashboard');
      }
      return next();
    }

    // 2. 检查是否需要认证
    if (to.meta.requiresAuth !== false) {
      const token = store.getters['auth/token'];
      
      // 没有令牌，重定向到登录页
      if (!token) {
        console.log('[路由守卫] 未找到访问令牌，重定向到登录页');
        store.dispatch('auth/logout'); // 清理状态
        return next({
          path: '/login',
          query: { redirect: to.fullPath } // 保存原始路径用于登录后跳转
        });
      }

      // 3. 验证会话状态
      try {
        const sessionValid = await store.dispatch('auth/checkSession');
        if (!sessionValid) {
          console.log('[路由守卫] 会话已过期，重定向到登录页');
          store.dispatch('auth/logout');
          Vue.prototype.$message.warning('会话已过期，请重新登录');
          return next({
            path: '/login',
            query: { redirect: to.fullPath }
          });
        }
      } catch (error) {
        console.error('[路由守卫] 会话验证失败:', error);
        
        // 如果是401错误，说明令牌无效
        if (error.response && error.response.status === 401) {
          store.dispatch('auth/logout');
          Vue.prototype.$message.error('登录状态已失效，请重新登录');
          return next({
            path: '/login',
            query: { redirect: to.fullPath }
          });
        }
        
        // 其他错误，尝试刷新令牌
        try {
          await store.dispatch('auth/refreshToken');
          console.log('[路由守卫] 令牌刷新成功');
        } catch (refreshError) {
          console.error('[路由守卫] 令牌刷新失败:', refreshError);
          store.dispatch('auth/logout');
          Vue.prototype.$message.error('登录状态验证失败，请重新登录');
          return next({
            path: '/login',
            query: { redirect: to.fullPath }
          });
        }
      }

      // 4. 检查角色权限
      if (to.meta.requiresRole) {
        const userRoles = store.getters['auth/userRoles'];
        const requiredRole = to.meta.requiresRole;
        
        if (!userRoles || !userRoles.includes(requiredRole)) {
          console.log(`[路由守卫] 权限不足，需要角色: ${requiredRole}, 用户角色: ${userRoles}`);
          Vue.prototype.$message.error('权限不足，无法访问该页面');
          return next('/dashboard'); // 重定向到首页
        }
      }

      // 5. 更新最后访问时间
      store.commit('auth/updateLastAccessTime');
    }

    // 6. 设置页面标题
    if (to.meta.title) {
      document.title = `${to.meta.title} - MES系统`;
    } else if (to.meta.bc) {
      document.title = `${to.meta.bc} - MES系统`;
    }

    console.log(`[路由守卫] 导航成功: ${to.path}`);
    next();

  } catch (error) {
    console.error('[路由守卫] 未知错误:', error);
    Vue.prototype.$message.error('页面访问异常，请重试');
    next('/login');
  }
});

/**
 * 路由后置守卫 - 用于清理和日志记录
 */
router.afterEach((to, from) => {
  try {
    // 记录页面访问日志
    console.log(`[路由日志] 页面切换: ${from.path} -> ${to.path}`);
    
    // 更新用户活动状态
    if (store.getters['auth/isAuthenticated']) {
      store.dispatch('auth/updateUserActivity');
    }
    
    // 页面加载完成后的处理
    Vue.nextTick(() => {
      // 可以在这里添加页面加载完成后的逻辑
      // 例如：埋点统计、性能监控等
    });
    
  } catch (error) {
    console.error('[路由后置守卫] 错误:', error);
  }
});

export default router;