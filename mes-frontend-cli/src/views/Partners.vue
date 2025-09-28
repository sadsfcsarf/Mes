<template>
  <div class="partners-page">
    <el-card class="toolbar" shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="供应商" name="supplier" />
        <el-tab-pane label="客户" name="customer" />
      </el-tabs>

      <el-row :gutter="12" class="mt-2">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.code" :placeholder="phCode" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.name" :placeholder="phName" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.status" placeholder="状态" clearable class="w-full">
            <el-option label="全部" value="" />
            <el-option label="启用" value="enabled" />
            <el-option label="停用" value="disabled" />
          </el-select>
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.level" placeholder="等级" clearable class="w-full">
            <el-option label="全部" value="" />
            <el-option label="A级" value="A" />
            <el-option label="B级" value="B" />
            <el-option label="C级" value="C" />
          </el-select>
        </el-col>
      </el-row>

      <div class="actions">
        <el-button type="primary" @click="onSearch" :loading="loading">筛选</el-button>
        <el-button @click="onReset" :disabled="loading">重置</el-button>
        <el-button @click="onExport" :disabled="loading">导出</el-button>
        <el-button type="success" @click="onCreate" :disabled="loading">新建</el-button>
      </div>
    </el-card>

    <el-card class="table-card" shadow="hover">
      <el-table :data="rows" border stripe @selection-change="onSelectionChange">
        <el-table-column type="selection" width="48" />
        <el-table-column type="index" label="序号" width="70" />
        <el-table-column prop="code" :label="activeTab === 'supplier' ? '供应商编号' : '客户编号'" width="140" />
        <el-table-column prop="name" :label="activeTab === 'supplier' ? '供应商名称' : '客户名称'" min-width="180" />
        <el-table-column prop="contact" label="联系人" width="120" />
        <el-table-column prop="phone" label="联系电话" width="140" />
        <el-table-column prop="email" label="邮箱" min-width="160" />
        <el-table-column prop="address" label="地址" min-width="200" />
        <el-table-column prop="levelText" label="等级" width="80" />
        <el-table-column prop="enabledText" label="状态" width="100" />
        <el-table-column label="操作" width="180" fixed="right">
          <template slot-scope="scope">
            <el-button type="text" class="link-btn" @click="onEdit(scope.row)">编辑</el-button>
            <el-divider direction="vertical"></el-divider>
            <el-button type="text" class="link-btn" @click="onView(scope.row)">查看</el-button>
            <el-divider direction="vertical"></el-divider>
            <el-button type="text" class="link-btn" @click="onToggleStatus(scope.row)">
              {{ scope.row.enabled ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          background
          layout="prev, pager, next, jumper"
          :page-size="page.size"
          :current-page="page.index"
          :total="page.total"
          @current-change="onPageChange"
        />
      </div>
    </el-card>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'Partners',
  metaInfo: { title: '合作伙伴' },
  data() {
    return {
      activeTab: 'supplier',
      loading: false,
      query: {
        code: '', name: '', status: '', level: ''
      },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: []
    };
  },
  computed: {
    phCode() {
      return this.activeTab === 'supplier' ? '供应商编号' : '客户编号';
    },
    phName() {
      return this.activeTab === 'supplier' ? '供应商名称' : '客户名称';
    }
  },
  watch: {
    activeTab() {
      this.page.index = 1;
      this.fetch();
    }
  },
  created() {
    this.fetch();
  },
  methods: {
    onSelectionChange(list) {
      this.selection = list || [];
    },
    onSearch() {
      this.page.index = 1;
      this.fetch();
    },
    onReset() {
      this.query = { code: '', name: '', status: '', level: '' };
      this.page.index = 1;
      this.fetch();
    },
    onExport() {
      const p = new URLSearchParams({
        type: this.activeTab,
        code: this.query.code || '',
        name: this.query.name || '',
        status: this.query.status || '',
        level: this.query.level || '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/partners/export?${p.toString()}`, '_blank');
    },
    onCreate() {
      this.$router.push({ path: '/partners/new', query: { type: this.activeTab } });
    },
    onEdit(row) {
      const id = row && row.id ? row.id : '';
      if (!id) return this.$message.warning('未找到该记录');
      this.$router.push({ path: `/partners/${id}/edit`, query: { type: this.activeTab } });
    },
    onView(row) {
      const id = row && row.id ? row.id : '';
      if (!id) return this.$message.warning('未找到该记录');
      this.$router.push({ path: `/partners/${id}`, query: { type: this.activeTab } });
    },
    async onToggleStatus(row) {
      if (!row || !row.id) return this.$message.warning('未找到该记录');
      try {
        const action = row.enabled ? 'disable' : 'enable';
        await http.put(`/partners/${row.id}/${action}`);
        this.$message.success(row.enabled ? '停用成功' : '启用成功');
        this.fetch();
      } catch (e) {
        console.error('状态切换失败', e);
        this.$message.error('状态切换失败');
      }
    },
    onPageChange(p) {
      this.page.index = p;
      this.fetch();
    },
    async fetch() {
      this.loading = true;
      this.rows = [];
      try {
        const params = {
          type: this.activeTab,
          page: this.page.index,
          size: this.page.size,
          code: this.query.code || undefined,
          name: this.query.name || undefined,
          status: this.query.status || undefined,
          level: this.query.level || undefined
        };
        const res = await http.get('/partners', { params });
        const data = res && res.data ? res.data : {};
        const list = Array.isArray(data.items) ? data.items : (Array.isArray(res && res.data ? res.data : []) ? res.data : []);
        this.page.total = data.total != null ? data.total : list.length;
        this.rows = list.map(function(x) {
          var enabled = x.enabled !== false;
          return {
            id: x.id || x.code || '',
            code: x.code || '',
            name: x.name || '',
            contact: x.contact || '',
            phone: x.phone || '',
            email: x.email || '',
            address: x.address || '',
            levelText: x.levelText || x.level || '',
            enabled: enabled,
            enabledText: enabled ? '启用' : '停用'
          };
        });
      } catch (e) {
        console.error('合作伙伴数据加载失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '合作伙伴数据加载失败');
      } finally {
        this.loading = false;
      }
    }
  }
};
</script>

<style scoped>
.partners-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.mt-2 { margin-top: 12px; }
.actions { margin-top: 12px; display: flex; gap: 8px; }
.table-card { margin-top: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.link-btn { padding: 0; }
</style>