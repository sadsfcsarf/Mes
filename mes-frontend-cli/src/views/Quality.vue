<template>
  <div class="quality-page">
    <el-card class="toolbar" shadow="never">
      <el-row :gutter="12">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.orderNo" placeholder="工单号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.modelNo" placeholder="料号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.productName" placeholder="品名" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.status" placeholder="状态" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="待检验" value="pending"></el-option>
            <el-option label="已检验" value="passed"></el-option>
            <el-option label="不合格" value="failed"></el-option>
          </el-select>
        </el-col>
      </el-row>
      <div class="actions">
        <el-button type="primary" @click="onSearch" :loading="loading">筛选</el-button>
        <el-button @click="onReset" :disabled="loading">重置</el-button>
      </div>
    </el-card>

    <el-card class="table-card" shadow="hover" v-loading="loading">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="生产质检" name="quality"></el-tab-pane>
      </el-tabs>

      <el-table :data="rows" border stripe>
        <el-table-column label="序号" type="index" width="60"></el-table-column>
        <el-table-column prop="orderNo" label="工单号" min-width="140"></el-table-column>
        <el-table-column prop="modelNo" label="料号/品名" min-width="180">
          <template slot-scope="scope">
            <div class="cell-two">
              <div class="primary">{{ scope.row.modelNo }}</div>
              <div class="sub">{{ scope.row.productName }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="qtyOut" label="产出数量" width="100"></el-table-column>
        <el-table-column prop="qtyPass" label="检验合格数" width="120"></el-table-column>
        <el-table-column prop="qtyFail" label="检验不合格数" width="140"></el-table-column>
        <el-table-column prop="status" label="检验状态" width="120">
          <template slot-scope="scope">
            <el-tag v-if="scope.row.status==='pending'" type="warning">待检验</el-tag>
            <el-tag v-else-if="scope.row.status==='passed'" type="success">已检验</el-tag>
            <el-tag v-else type="danger">不合格</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operator" label="操作人" width="100"></el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="160"></el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template slot-scope="scope">
            <el-link type="primary" :underline="false" @click="onInspect(scope.row)">检验</el-link>
            <el-divider direction="vertical"></el-divider>
            <el-link :underline="false" @click="onView(scope.row)">查看</el-link>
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
  name: 'Quality',
  metaInfo: { title: '质量管理' },
  data() {
    return {
      activeTab: 'quality',
      loading: false,
      query: {
        orderNo: '',
        modelNo: '',
        productName: '',
        status: ''
      },
      page: { index: 1, size: 10, total: 0 },
      rows: []
    };
  },
  created() {
    this.fetch();
  },
  methods: {
    onSearch() {
      this.page.index = 1;
      this.fetch();
    },
    onReset() {
      this.query = { orderNo: '', modelNo: '', productName: '', status: '' };
      this.page.index = 1;
      this.fetch();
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
          page: this.page.index,
          size: this.page.size,
          orderNo: this.query.orderNo || undefined,
          modelNo: this.query.modelNo || undefined,
          productName: this.query.productName || undefined,
          status: this.query.status || undefined
        };
        const res = await http.get('/quality/inspections', { params });
        const data = res?.data || {};
        const list = Array.isArray(data.items) ? data.items : (Array.isArray(res?.data) ? res.data : []);
        this.page.total = data.total != null ? data.total : list.length;
        this.rows = list.map(x => ({
          id: x.id || x.orderId || x.orderNo || '',
          orderNo: x.orderNo || '',
          modelNo: x.modelNo || '',
          productName: x.productName || '',
          qtyOut: x.qtyOut != null ? x.qtyOut : 0,
          qtyPass: x.qtyPass != null ? x.qtyPass : 0,
          qtyFail: x.qtyFail != null ? x.qtyFail : 0,
          status: x.status || 'pending',
          operator: x.operator || '',
          createdAt: x.createdAt || ''
        }));
      } catch (e) {
        console.error('质量数据加载失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '质量数据加载失败');
      } finally {
        this.loading = false;
      }
    },
    onInspect(row) {
      const id = row && (row.id || row.orderNo) ? (row.id || row.orderNo) : '';
      if (!id) return this.$message.info('缺少工单标识');
      this.$router.push({ path: `/quality/${encodeURIComponent(id)}`, query: { mode: 'inspect' } });
    },
    onView(row) {
      const id = row && (row.id || row.orderNo) ? (row.id || row.orderNo) : '';
      if (!id) return this.$message.info('缺少工单标识');
      this.$router.push(`/quality/${encodeURIComponent(id)}`);
    }
  }
};
</script>

<style scoped>
.quality-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.actions { margin-top: 12px; display: flex; gap: 8px; }
.table-card { margin-top: 8px; }
.cell-two .primary { color: #1f2d3d; }
.cell-two .sub { color: #667085; font-size: 12px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
</style>