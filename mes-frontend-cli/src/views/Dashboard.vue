<template>
  <div class="dash">
    <el-card class="banner" shadow="hover">
      <div class="banner-row">
        <div class="left">
          <div class="title">欢迎使用 MES 生产管理系统</div>
          <div style="margin-top:6px;color:#667085;font-size:12px">建议在主页快速查看KPI与待办，支持自动刷新与筛选。</div>
        </div>
        <div class="right">
          <el-switch v-model="autoRefresh" active-text="自动刷新" @change="onToggleAutoRefresh" style="margin-right:8px"></el-switch>
          <el-button size="small" icon="el-icon-refresh" @click="onRefresh" :loading="loadingOverview || loadingNotices">刷新</el-button>
        </div>
      </div>
      <el-alert v-if="errorOverview || errorNotices" type="error" :closable="false" class="error-tip"
                :title="(errorOverview || errorNotices)"></el-alert>
    </el-card>

    <el-row :gutter="16" class="kpis" v-loading="loadingOverview">
      <el-col :xs="12" :sm="12" :md="6" v-for="k in kpis" :key="k.title">
        <el-card shadow="hover" class="kpi" @click="onKpiClick(k)" style="cursor:pointer">
          <div class="kpi-title">{{ k.title }}</div>
          <div class="kpi-value">{{ k.value }}</div>
          <div class="kpi-trend" :class="{up:k.up,down:!k.up}" v-if="k.trend">
            <i :class="k.up ? 'el-icon-caret-top' : 'el-icon-caret-bottom'"></i>
            {{ k.trend }}
          </div>
        </el-card>
      </el-col>
      <el-col v-if="!loadingOverview && kpis.length === 0" :span="24">
        <el-empty description="暂无概览数据"></el-empty>
      </el-col>
    </el-row>

    <!-- 快捷入口 -->
    <el-card class="panel" shadow="hover">
      <div class="panel-header">
        <span>快捷入口</span>
        <div style="display:flex;gap:8px;align-items:center">
          <el-input v-model="shortcutSearch" size="small" placeholder="搜索入口" clearable style="width:200px" />
          <el-switch v-model="showOnlyFav" active-text="仅常用"></el-switch>
          <el-button size="mini" type="primary" @click="openAddShortcut">添加入口</el-button>
          <el-button size="mini" @click="resetShortcutPrefs">重置</el-button>
        </div>
      </div>
      <template v-if="filteredFavorites.length && !showOnlyFav">
        <div class="sub-title">我的常用</div>
        <div class="shortcuts-grid">
          <el-card shadow="hover" class="shortcut-card" v-for="(s, i) in filteredFavorites" :key="'fav-'+i" @click="openEntry(s, $event)" :body-style="{padding:'16px'}">
            <i class="el-icon-star-on fav on" @click.stop="toggleFavorite(s)" title="取消常用"></i>
            <div class="kpi-title" :title="s.to"><i :class="s.icon" style="margin-right:6px"></i>{{ s.title }}</div>
          </el-card>
        </div>
      </template>
      <div class="shortcuts-grid">
        <el-card shadow="hover" class="shortcut-card" v-for="(s, i) in shortcutsToShow" :key="'all-'+i" @click="openEntry(s, $event)" :body-style="{padding:'16px'}">
          <i :class="isFavorite(s) ? 'el-icon-star-on fav on' : 'el-icon-star-off fav'" @click.stop="toggleFavorite(s)" :title="isFavorite(s) ? '取消常用' : '设为常用'"></i>
          <div class="kpi-title" :title="s.to"><i :class="s.icon" style="margin-right:6px"></i>{{ s.title }}</div>
        </el-card>
      </div>
    </el-card>

    <!-- 新增快捷入口对话框 -->
    <el-dialog title="添加快捷入口" :visible.sync="addShortcutDialog.visible" width="520px">
      <div style="display:flex;gap:8px;align-items:center;margin-bottom:8px">
        <el-input v-model="addShortcutDialog.search" placeholder="搜索菜单" clearable style="width:240px" />
      </div>
      <el-select v-model="addShortcutDialog.selected" multiple filterable placeholder="选择左侧菜单项" style="width:100%">
        <el-option
          v-for="opt in filteredRouteOptions"
          :key="opt.to"
          :label="opt.title + ' (' + opt.to + ')'"
          :value="opt.to" />
      </el-select>
      <span slot="footer" class="dialog-footer">
        <el-button @click="addShortcutDialog.visible=false">取 消</el-button>
        <el-button type="primary" @click="confirmAddShortcuts">确 定</el-button>
      </span>
    </el-dialog>

    <!-- 待办事项（大屏一行五列，窄屏自动响应） -->
    <el-card class="panel" shadow="hover">
      <div class="panel-header">
        <span>待办筛选</span>
        <div style="display:flex;gap:8px;align-items:center">
          <el-select v-model="filterGroup" placeholder="选择分组" clearable style="width:160px" @change="onFilterChange">
            <el-option v-for="g in todoGroups" :key="g" :label="g" :value="g" />
          </el-select>
          <el-input v-model="filterText" placeholder="搜索待办关键词" clearable style="width:220px" @input="onFilterChange" />
          <el-button size="mini" @click="resetTodoFilters">重置</el-button>
        </div>
      </div>
    </el-card>
    <div v-if="filteredTodos && filteredTodos.length" class="todos-grid">
      <el-card shadow="hover" class="panel" v-for="(grp, gi) in filteredTodos" :key="gi">
        <div slot="header" class="panel-header">{{ grp.title }}</div>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="24" v-for="(it, ii) in grp.items" :key="ii">
            <div class="notice-line" @click="openTodo(grp, it)" style="cursor:pointer">
              <span class="msg">{{ it.name }}</span>
              <el-badge :value="it.count" class="badge"></el-badge>
            </div>
          </el-col>
        </el-row>
      </el-card>
    </div>

    <el-row :gutter="16">
      <el-col :md="14" :sm="24">
        <el-card shadow="hover" class="panel" v-loading="loadingNotices">
        <div slot="header" class="panel-header">
          <span>动态通知</span>
          <div style="display:flex;align-items:center;gap:8px">
            <el-input v-model="noticeSearch" placeholder="搜索通知" size="small" clearable style="width:200px" />
            <el-button size="mini" @click="markAllNoticesRead" :disabled="!unreadCount">全部已读</el-button>
            <el-button type="text" @click="onRefreshNotices">重新加载</el-button>
          </div>
        </div>
          <template v-if="!loadingNotices && filteredNotices.length">
            <el-timeline>
              <el-timeline-item v-for="(n, i) in filteredNotices" :key="i" :timestamp="n.time" :type="mapNoticeType(n.level)">
                <div class="notice-line" :class="{ read: n.read }">
                  <span class="msg">{{ n.msg }}</span>
                  <span class="actions">
                    <el-link type="primary" @click="openNotice(n)" :underline="false">查看详情</el-link>
                    <el-divider direction="vertical"></el-divider>
                    <el-link @click="markNoticeRead(n)" :underline="false" :disabled="n.read">标记已读</el-link>
                  </span>
                </div>
              </el-timeline-item>
            </el-timeline>
          </template>
          <el-empty v-else-if="!loadingNotices && filteredNotices.length === 0" description="暂无通知"></el-empty>
        </el-card>
      </el-col>

      <el-col :md="10" :sm="24">
        <el-card shadow="hover" class="panel">
          <div slot="header">技术支持</div>
          <div class="support">
            <div>联系邮箱：support@example.com</div>
            <div>帮助文档：/help</div>
            <div>提交工单：/ticket</div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'Dashboard',
  metaInfo: { title: '主页' },
  data() {
    return {
      loadingOverview: false,
      loadingNotices: false,
      errorOverview: '',
      errorNotices: '',
      autoRefresh: false,
      refreshTimer: null,
      kpis: [],
      notices: [],
      shortcuts: [],
      shortcutSearch: '',
      showOnlyFav: false,
      favoriteKeys: JSON.parse(localStorage.getItem('dash_favorites') || '[]'),
      addShortcutDialog: { visible: false, search: '', selected: [] },
      filterText: '',
      filterGroup: '',
      todos: [],
      noticeSearch: ''
    };
  },
  created() {
    this.loadOverview();
    this.loadNotifications();
  },
  computed: {
    todoGroups() {
      const set = new Set((this.todos || []).map(g => g.title || ''));
      return Array.from(set).filter(Boolean);
    },
    filteredTodos() {
      const text = (this.filterText || '').toLowerCase();
      const group = (this.filterGroup || '').toLowerCase();
      const src = Array.isArray(this.todos) ? this.todos : [];
      return src
        .filter(grp => !group || (grp.title || '').toLowerCase().includes(group))
        .map(grp => {
          const items = Array.isArray(grp.items) ? grp.items.filter(it => {
            if (!text) return true;
            const name = (it.name || it.title || '').toLowerCase();
            return name.includes(text);
          }) : [];
          return { ...grp, items };
        })
        .filter(grp => grp.items && grp.items.length);
    },
    filteredNotices() {
      const keyword = (this.noticeSearch || '').toLowerCase();
      return (this.notices || []).filter(n => !keyword || (n.msg || '').toLowerCase().includes(keyword));
    },
    unreadCount() {
      return (this.notices || []).filter(n => !n.read).length;
    },
    filteredShortcuts() {
      const k = (this.shortcutSearch || '').toLowerCase();
      return (this.shortcuts || []).filter(s => !k || (s.title || '').toLowerCase().includes(k));
    },
    filteredFavorites() {
      const list = this.filteredShortcuts.filter(s => this.isFavorite(s));
      return list;
    },
    shortcutsToShow() {
      const list = this.filteredShortcuts;
      return this.showOnlyFav ? list.filter(s => this.isFavorite(s)) : list;
    }
  },
  methods: {
    openAddShortcut() {
      this.addShortcutDialog.visible = true;
      this.addShortcutDialog.search = '';
      this.addShortcutDialog.selected = [];
    },
    confirmAddShortcuts() {
      const toAdds = this.addShortcutDialog.selected || [];
      if (!toAdds.length) {
        this.$message.info('请选择至少一个菜单项');
        return;
      }
      const existing = new Set((this.shortcuts || []).map(s => s.to));
      toAdds.forEach(to => {
        if (!existing.has(to)) {
          const opt = this.routeOptions().find(o => o.to === to);
          this.shortcuts.push({ title: opt ? opt.title : to, icon: opt ? opt.icon : 'el-icon-link', to });
        }
      });
      this.$message.success('已添加到快捷入口');
      this.addShortcutDialog.visible = false;
    },
    routeOptions() {
      // 从路由表生成可选项（与左侧栏子级对应）
      const routes = this.$router && this.$router.options && this.$router.options.routes ? this.$router.options.routes : [];
      const list = [];
      const walk = (arr, baseMeta) => {
        (arr || []).forEach(r => {
          const path = r.path && r.path.startsWith('/') ? r.path : (baseMeta && baseMeta.base ? baseMeta.base + '/' + (r.path || '') : r.path || '');
          const title = (r.meta && (r.meta.bc || r.meta.title)) || r.name || path;
          const icon = (r.meta && r.meta.icon) || 'el-icon-link';
          if (path && path !== '/' && !path.includes('*') && !path.includes(':')) {
            list.push({ title, to: path, icon });
          }
          if (r.children && r.children.length) {
            walk(r.children, { base: path });
          }
        });
      };
      walk(routes);
      // 去重
      const uniq = [];
      const seen = new Set();
      list.forEach(o => { if (!seen.has(o.to)) { seen.add(o.to); uniq.push(o); } });
      return uniq;
    },
    filteredRouteOptions() {
      const key = (this.addShortcutDialog.search || '').toLowerCase();
      return this.routeOptions().filter(o => !key || (o.title || '').toLowerCase().includes(key) || (o.to || '').toLowerCase().includes(key));
    },
    onRefresh() {
      this.loadOverview();
      this.loadNotifications();
    },
    onToggleAutoRefresh(val) {
      if (this.refreshTimer) {
        clearInterval(this.refreshTimer);
        this.refreshTimer = null;
      }
      if (val) {
        this.refreshTimer = setInterval(() => {
          this.onRefresh();
        }, 30000); // 30s 一次
      }
    },
    onKpiClick(k) {
      const link = k?.link || this.routeForKpi(k?.title || '');
      if (link) {
        this.$router.push(link).catch(err => {
          if (err && err.name !== 'NavigationDuplicated') {
            console.error('跳转失败', err);
            this.$message && this.$message.error('跳转失败');
          }
        });
      } else {
        this.$message.info('该指标暂无跳转');
      }
    },
    routeForKpi(title) {
      const t = (title || '').toLowerCase();
      // 通用映射
      if (t.includes('在制') || t.includes('工单')) return '/plans';
      if (t.includes('异常')) return '/quality';
      if (t.includes('产能') || t.includes('负载')) return '/reports';
      if (t.includes('良率')) return '/quality';
      // 新增：根据当前KPI标题映射
      if (t.includes('员工')) return '/system/employees';
      if (t.includes('客户')) return '/partners/customers';
      if (t.includes('产品')) return '/basic/products';
      if (t.includes('质检')) return '/quality/production-inspection';
      return '/dashboard';
    },
    onRefreshNotices() {
      this.loadNotifications();
    },
    resetTodoFilters() {
      this.filterText = '';
      this.filterGroup = '';
    },
    onFilterChange() {
      // 占位：可在此发送日志或执行其他副作用
    },
    openEntry(e) {
      if (!e) return;
      const link = e.to || e.link || '';
      if (!link) return;
      // 外部链接
      if (/^https?:\/\//i.test(link)) {
        window.open(link, '_blank');
        return;
      }
      // 内部路由
      this.$router.push(link).catch(err => {
        if (err && err.name === 'NavigationDuplicated') return;
        // 如果路由实例未就绪，使用 hash 回退
        try { window.location.hash = '#' + link; } catch(_) { return; }
      });
    },
    isFavorite(s) {
      const key = s.to || s.link || s.title;
      return this.favoriteKeys.includes(key);
    },
    toggleFavorite(s) {
      const key = s.to || s.link || s.title;
      const idx = this.favoriteKeys.indexOf(key);
      if (idx >= 0) {
        this.favoriteKeys.splice(idx, 1);
      } else {
        this.favoriteKeys.push(key);
      }
      localStorage.setItem('dash_favorites', JSON.stringify(this.favoriteKeys));
    },
    resetShortcutPrefs() {
      this.shortcutSearch = '';
      this.showOnlyFav = false;
      this.favoriteKeys = [];
      localStorage.removeItem('dash_favorites');
    },
    async loadOverview() {
      this.loadingOverview = true;
      this.errorOverview = '';
      this.kpis = [];
      try {
        const res = await http.get('/dashboard/overview');
        const d = res?.data?.data || {};

        // KPI 映射优先使用后端数组 data.kpis；否则基于单值字段回退
        if (Array.isArray(d.kpis) && d.kpis.length) {
          this.kpis = d.kpis.map(k => {
            const title = k.title || k.name || '';
            const value = k.value != null ? k.value : '-';
            const trend = k.trend || k.delta || '';
            const up = typeof k.up === 'boolean'
              ? k.up
              : (typeof k.delta === 'number' ? k.delta > 0 : (String(trend).includes('+')));
            return { title, value, trend, up };
          });
        } else {
          const trends = d.trends || {};
          const capacity = d.capacityLoad;
          const yieldRate = d.yield;
          this.kpis = [
            { title: '在制工单', value: d.wip != null ? d.wip : '-', trend: trends.wip, up: (trends.wip || '').includes('+') },
            { title: '异常数', value: d.exceptions != null ? d.exceptions : '-', trend: trends.exceptions, up: (trends.exceptions || '').includes('-') },
            { title: '产能负载', value: capacity != null ? Math.round(capacity * 100) + '%' : '-', trend: trends.capacityLoad, up: (trends.capacityLoad || '').includes('+') },
            { title: '良率', value: yieldRate != null ? Math.round(yieldRate * 1000) / 10 + '%' : '-', trend: trends.yield, up: (trends.yield || '').includes('+') }
          ];
        }

        // 待办映射：优先使用 data.todos；若为空则保留现有静态示例作为回退
        if (Array.isArray(d.todos) && d.todos.length) {
          this.todos = d.todos.map(grp => ({
            title: grp.title || grp.name || '',
            items: Array.isArray(grp.items) ? grp.items.map(it => ({
              name: it.name || it.title || '',
              count: it.count != null ? it.count : 0,
              link: it.link || it.path || ''
            })) : []
          }));
        } else {
          this.todos = this.todos && this.todos.length ? this.todos : [
            { title: '生产管理', items: [
              { name: '待排产工单', count: 10 },
              { name: '任务待开工', count: 5 },
              { name: '异常待处理', count: 3 },
              { name: '待入站作业', count: 9 }
            ]},
            { title: '库存管理', items: [
              { name: '库存小于安全量', count: 8 },
              { name: '库龄超阈值', count: 10 },
              { name: '盘点待审核', count: 2 },
              { name: '库存调整待入账', count: 4 }
            ]},
            { title: '采购管理', items: [
              { name: '采购单待审核', count: 10 },
              { name: '到货待入库', count: 6 },
              { name: '供应商对账待确认', count: 1 }
            ]},
            { title: '销售管理', items: [
              { name: '销售单待审核', count: 10 },
              { name: '拣货待出库', count: 7 },
              { name: '客户对账待确认', count: 2 }
            ]},
            { title: '财务管理', items: [
              { name: '采购应付待入账', count: 10 },
              { name: '销售应收待入账', count: 10 }
            ]}
          ];
        }

        // 快捷入口：如果后端提供 data.shortcuts，则覆盖本地；否则保留默认
        if (Array.isArray(d.shortcuts) && d.shortcuts.length) {
          this.shortcuts = d.shortcuts.map(s => ({
            title: s.title || s.name || '-',
            icon: s.icon || 'el-icon-link',
            to: s.to || s.link || '/dashboard'
          }));
        } else if (!this.shortcuts.length) {
          this.shortcuts = [
            { title: '生产工单', icon: 'el-icon-s-claim', to: '/plans' },
            { title: '采购单', icon: 'el-icon-shopping-cart-full', to: '/purchasing/orders' },
            { title: '库存查询', icon: 'el-icon-box', to: '/inventory/query' },
            { title: '销售单', icon: 'el-icon-sell', to: '/sales/orders' }
          ];
        }
      } catch (e) {
        this.errorOverview = e?.response?.data?.message || e.message || '概览数据加载失败';
      } finally {
        this.loadingOverview = false;
      }
    },
    async loadNotifications() {
      this.loadingNotices = true;
      this.errorNotices = '';
      this.notices = [];
      try {
        const res = await http.get('/notifications');
        const list = res?.data?.data || [];
        // 期望每条：{ id:'123', time:'2025-09-22 10:20', level:'warning|success|error', msg:'内容', read:false, link:'/reports/123' }
        this.notices = Array.isArray(list) ? list.map(n => ({
          id: n.id != null ? n.id : (n.time + '-' + (n.msg || '').slice(0,10)),
          time: n.time || '',
          level: n.level || 'info',
          msg: n.msg || '',
          read: !!n.read,
          link: n.link || ''
        })) : [];
      } catch (e) {
        this.errorNotices = e?.response?.data?.message || e.message || '通知加载失败';
      } finally {
        this.loadingNotices = false;
      }
    },
    mapNoticeType(level) {
      if (level === 'error' || level === 'danger') return 'danger';
      if (level === 'warning') return 'warning';
      if (level === 'success') return 'success';
      return 'info';
    },
    markNoticeRead(n) {
      if (!n || n.read) return;
      n.read = true; // 乐观更新
      // RESTful 标记已读：PATCH /api/notifications/{id}/read
      const id = n.id;
      if (id != null) {
        http.patch(`/notifications/${id}/read`).then(() => {
          this.$message.success('已标记为已读');
        }).catch(e => {
          console.error('标记已读失败', e);
          this.$message.error('标记已读失败');
          n.read = false; // 回滚
        });
      }
    },
    markAllNoticesRead() {
      const waiting = (this.notices || []).filter(n => !n.read);
      waiting.forEach(n => { n.read = true; });
      // 批量调用可改为单个循环请求；这里简单串行
      waiting.forEach(n => {
        const id = n.id;
        if (id != null) {
          http.patch(`/notifications/${id}/read`).catch(() => {});
        }
      });
      this.$message.success('已全部标记为已读');
    },
    openNotice(n) {
      if (n && n.link) {
        this.$router.push(n.link);
      } else {
        this.$message.info('暂无详情链接');
      }
    },
    openTodo(grp, it) {
      const link = it?.link || it?.path || this.routeForTodo(grp, it);
      if (link) {
        this.$router.push(link).catch(err => {
          if (err && err.name !== 'NavigationDuplicated') {
            console.error('跳转失败', err);
            this.$message && this.$message.error('跳转失败');
          }
        });
      } else {
        this.$message.info('即将支持该待办的跳转');
      }
    },
    routeForTodo(grp, it) {
      const g = (grp?.title || '').toLowerCase();
      const n = (it?.name || '').toLowerCase();
      // 生产相关
      if (g.includes('生产')) {
        if (n.includes('工单') || n.includes('排产')) return '/plans';
        if (n.includes('任务')) return '/plans';
        if (n.includes('异常')) return '/quality';
        return '/dashboard';
      }
      // 库存相关
      if (g.includes('库存')) {
        if (n.includes('入库')) return '/inventory/inbound';
        if (n.includes('出库') || n.includes('拣货')) return '/inventory/outbound';
        return '/inventory/query';
      }
      // 采购相关
      if (g.includes('采购')) {
        return '/purchasing/orders';
      }
      // 销售相关
      if (g.includes('销售')) {
        return '/sales/orders';
      }
      // 财务相关（暂定跳到报表）
      if (g.includes('财务')) {
        return '/reports';
      }
      // 默认
      return '';
    }
  }
};
</script>

<style scoped>
.dash { color: #1f2d3d; }
.banner { margin-bottom: 16px; background: #ffffff; border: 1px solid #e6e8ef; }
.banner-row { display: flex; align-items: center; justify-content: space-between; }
.title { font-size: 18px; font-weight: 600; color: #344054; }

.error-tip { margin-top: 8px; }

.kpis { margin-bottom: 8px; }
.kpi { text-align: center; background: #ffffff; border: 1px solid #e6e8ef; }
.kpi-title { color: #667085; }
.kpi-value { font-size: 26px; font-weight: 700; margin: 6px 0; color: #1f2d3d; }
.kpi-trend { font-size: 12px; opacity: 0.9; }
.kpi-trend.up { color: #67C23A; }
.kpi-trend.down { color: #F56C6C; }

.panel { margin-top: 8px; background: #ffffff; border: 1px solid #e6e8ef; }
.panel-header { display: flex; align-items: center; justify-content: space-between; }
.support div { margin-bottom: 6px; color: #344054; }
.notice-line { display: flex; align-items: center; justify-content: space-between; }
.notice-line .msg { color: #1f2d3d; }
.notice-line:hover .msg { text-decoration: underline; }
.notice-line.read .msg { color: #98a2b3; }
.notice-line .actions { display: flex; align-items: center; gap: 8px; }
.todos-grid { display: grid; grid-template-columns: repeat(5, 1fr); gap: 16px; }
@media (max-width: 1280px) { .todos-grid { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 960px) { .todos-grid { grid-template-columns: repeat(2, 1fr); } }
@media (max-width: 600px) { .todos-grid { grid-template-columns: 1fr; } }

/* 待办卡片提升可读性：增加最小高度与内边距微调 */
.todos-grid .panel { min-height: 160px; padding-bottom: 8px; }

/* 快捷入口：强制并排一行（横向滚动，不换行） */
.shortcuts-grid { display: flex; gap: 16px; flex-wrap: nowrap; overflow-x: auto; padding-bottom: 4px; }
.shortcuts-grid .shortcut-card { min-width: 180px; position: relative; }
.shortcut-card .fav { position: absolute; top: 8px; right: 8px; color: #cbd5e1; }
.shortcut-card .fav.on { color: #f59e0b; }
/* 可选滚动条美化 */
.shortcuts-grid::-webkit-scrollbar { height: 8px; }
.shortcuts-grid::-webkit-scrollbar-thumb { background: #e6e8ef; border-radius: 4px; }

</style>