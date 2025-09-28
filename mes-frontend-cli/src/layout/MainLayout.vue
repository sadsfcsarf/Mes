<template>
  <el-container class="layout-root">
    <el-aside :width="collapsed ? '64px' : '200px'" class="aside">
      <div class="brand" @click="$router.push('/dashboard')">
        <span class="logo">MES</span>
      </div>
      <el-menu
        :default-active="active"
        :default-openeds="openeds"
        :unique-opened="true"
        router
        class="menu"
        background-color="#ffffff"
        text-color="#344054"
        active-text-color="#1F8EFA"
        :collapse="collapsed"
      >
        <!-- 主页单项 -->
        <el-menu-item index="/dashboard">
          <i class="el-icon-s-home"></i>
          <span slot="title">主页</span>
        </el-menu-item>



        <!-- 基础配置 -->
        <el-submenu index="basic">
          <template slot="title">
            <i class="el-icon-s-operation"></i>
            <span>基础配置</span>
          </template>
          <el-menu-item index="/basic/products">产品定义</el-menu-item>
          <el-menu-item index="/basic/material-tools">原料工具定义</el-menu-item>
          <el-menu-item index="/basic/processes">工序定义</el-menu-item>
          <el-menu-item index="/basic/warehouses">仓库定义</el-menu-item>
        </el-submenu>

        <!-- 往来单位管理 -->
        <el-submenu index="partners">
          <template slot="title">
            <i class="el-icon-user"></i>
            <span>往来单位管理</span>
          </template>
          <el-menu-item index="/partners/suppliers">供应商管理</el-menu-item>
          <el-menu-item index="/partners/customers">客户管理</el-menu-item>
          <el-menu-item index="/partners/logistics">物流商管理</el-menu-item>
        </el-submenu>

        <!-- 设备管理 -->
        <el-submenu index="devices">
          <template slot="title">
            <i class="el-icon-printer"></i>
            <span>设备管理</span>
          </template>
          <el-menu-item index="/devices/list">设备列表</el-menu-item>
          <el-menu-item index="/devices/usage">使用记录</el-menu-item>
        </el-submenu>

        <!-- 库存管理 -->
        <el-submenu index="inventory">
          <template slot="title">
            <i class="el-icon-s-order"></i>
            <span>库存管理</span>
          </template>
          <el-menu-item index="/inventory/query">库存查询</el-menu-item>
          <el-menu-item index="/inventory/inbound">入库记录</el-menu-item>

          <el-menu-item index="/inventory/outbound">出库记录</el-menu-item>
        </el-submenu>

        <!-- 质检管理 -->
        <el-submenu index="quality">
          <template slot="title">
            <i class="el-icon-finished"></i>
            <span>质检管理</span>
          </template>
          <el-menu-item index="/quality">生产质检</el-menu-item>
        </el-submenu>

        <!-- 生产配置 -->
        <el-submenu index="production">
          <template slot="title">
            <i class="el-icon-s-grid"></i>
            <span>生产配置</span>
          </template>
          <el-menu-item index="/production/processes">工序管理</el-menu-item>
          <el-menu-item index="/production/routing">工艺路线</el-menu-item>
        </el-submenu>

        <!-- 采购管理 -->
        <el-submenu index="purchasing">
          <template slot="title">
            <i class="el-icon-shopping-cart-full"></i>
            <span>采购管理</span>
          </template>
          <el-menu-item index="/purchasing/orders">采购单</el-menu-item>

        </el-submenu>

        <!-- 销售管理 -->
        <el-submenu index="sales">
          <template slot="title">
            <i class="el-icon-sell"></i>
            <span>销售管理</span>
          </template>
          <el-menu-item index="/sales/orders">销售单</el-menu-item>
          <el-menu-item index="/sales/details">销售明细</el-menu-item>
        </el-submenu>

        <!-- 系统管理 -->
        <el-submenu index="system">
          <template slot="title">
            <i class="el-icon-s-tools"></i>
            <span>系统管理</span>
          </template>
          <el-menu-item index="/system/employees">员工管理</el-menu-item>
        </el-submenu>
      </el-menu>
      <div class="collapse-btn" @click="collapsed = !collapsed">
        <i :class="collapsed ? 'el-icon-s-unfold' : 'el-icon-s-fold'"></i>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="left">
          <span class="factory-name">{{ companyName }}</span>
          <span class="env-badge">PROD</span>
        </div>
        <div class="right">
          <span class="company-pill">
            <i class="el-icon-office-building" style="margin-right:6px"></i>{{ companyName }}
          </span>
          <el-badge :value="3" class="badge">
            <i class="el-icon-bell" @click="$router.push('/notifications')"></i>
          </el-badge>
          <el-dropdown>
            <span class="el-dropdown-link">
              <i class="el-icon-user"></i> 管理员<i class="el-icon-arrow-down el-icon--right"></i>
            </span>
            <el-dropdown-menu slot="dropdown">
              <el-dropdown-item @click.native="onProfile">个人中心</el-dropdown-item>
              <el-dropdown-item divided @click.native="onLogout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <el-breadcrumb separator="/">
          <el-breadcrumb-item to="/dashboard">主页</el-breadcrumb-item>
          <el-breadcrumb-item v-if="$route.meta && $route.meta.bc">{{$route.meta.bc}}</el-breadcrumb-item>
        </el-breadcrumb>
        <div class="content-card">
          <router-view />
        </div>
      </el-main>
    </el-container>
  </el-container>
</template>

<script>
export default {
  name: 'MainLayout',
  data() {
    return {
      collapsed: false,
      q: ''
    };
  },
  computed: {
    active() {
      return this.$route.path;
    },
    companyName() {
      return this.$store.getters['auth/companyName'] || '江南皮革厂';
    },
    openeds() {
      const p = this.$route.path;
      if (p.startsWith('/system')) return ['system'];
      if (p.startsWith('/basic')) return ['basic'];
      if (p.startsWith('/partners')) return ['partners'];
      if (p.startsWith('/devices')) return ['devices'];
      if (p.startsWith('/inventory')) return ['inventory'];
      if (p.startsWith('/quality')) return ['quality'];
      if (p.startsWith('/production')) return ['production'];
      if (p.startsWith('/purchasing')) return ['purchasing'];
      if (p.startsWith('/sales')) return ['sales'];
      return [];
    }
  },
  created() {
    this.$store.dispatch('auth/fetchProfile').catch(err => {
      console.error('获取公司名失败', err);
    });
  },
  methods: {
    onSelect(index) {
      const target = typeof index === 'string' ? index : (index && index.path) || '';
      if (!target || target === this.$route.path) return;
      this.$router.push(target).catch(err => {
        if (err && err.name !== 'NavigationDuplicated') {
          console.error('导航失败', err);
          this.$message && this.$message.error('导航失败');
        }
      });
    },
    onProfile() {
      this.$message('个人中心开发中');
    },
    onLogout() {
      this.$store.dispatch('auth/logout');
      this.$router.push('/login');
    }
  }
};
</script>

<style scoped>
.layout-root { height: 100vh; background: #ffffff; }
.aside { background: #f6f7fb; border-right: 1px solid #e6e8ef; display: flex; flex-direction: column; }
.brand { height: 56px; display: flex; align-items: center; justify-content: center; color: #1F8EFA; font-weight: 700; letter-spacing: 2px; cursor: pointer; border-bottom: 1px solid #e6e8ef; }
.menu { flex: 1; border-right: none; }
.collapse-btn { height: 40px; display: flex; align-items: center; justify-content: center; cursor: pointer; color: #667085; border-top: 1px solid #e6e8ef; }
.header { background: #ffffff; color: #1f2d3d; display: flex; align-items: center; justify-content: space-between; border-bottom: 1px solid #e6e8ef; }
.header .left .factory-name { font-weight: 600; color: #344054; margin-right: 8px; }
.env-badge { font-size: 12px; padding: 2px 6px; border: 1px solid #1F8EFA; color: #1F8EFA; border-radius: 6px; background: #f0f7ff; }
.header .right { display: flex; align-items: center; gap: 12px; }
.search { width: 220px; }
.badge { cursor: pointer; color: #667085; }
.main { padding: 16px 20px; background: #ffffff; }
.content-card { background: #ffffff; border: 1px solid #e6e8ef; box-shadow: 0 8px 24px rgba(16, 24, 40, 0.06); border-radius: 8px; padding: 16px; min-height: calc(100vh - 56px - 56px); }
@media (max-width: 768px) { .search { display: none; } }
.company-pill { display:inline-flex; align-items:center; height: 32px; padding: 0 12px; border: 1px solid #e6e8ef; border-radius: 6px; color:#667085; background:#ffffff; }
@media (max-width: 768px) { .company-pill { display: none; } }

</style>