<template>
  <div>
    <el-card>
      <div slot="header">报表</div>
      <el-form :inline="true" size="small" class="filters">
        <el-form-item label="时间">
          <el-date-picker v-model="range" type="daterange" start-placeholder="开始" end-placeholder="结束" />
        </el-form-item>
        <el-form-item label="产线">
          <el-select v-model="line" placeholder="选择产线">
            <el-option label="A线" value="A" />
            <el-option label="B线" value="B" />
          </el-select>
        </el-form-item>
        <el-button type="primary" size="small" @click="onSearch">查询</el-button>
        <el-button size="small" @click="onExport">导出 CSV</el-button>
      </el-form>
      <el-alert v-if="error" type="error" :closable="false" :title="error" class="mb-2" />
      <el-table v-loading="loading" :data="list" border size="small">
        <el-table-column prop="date" label="日期" min-width="120" />
        <el-table-column prop="line" label="产线" min-width="100" />
        <el-table-column prop="outputQty" label="产出数量" min-width="120" />
        <el-table-column prop="yield" label="良率" min-width="100" />
        <el-table-column prop="defects" label="缺陷数" min-width="100" />
      </el-table>
      <div style="display:flex;justify-content:flex-end;margin-top:10px">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          :page-size="size"
          :current-page="page"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
          :page-sizes="[10,20,50,100]"
        />
      </div>
    </el-card>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'Reports',
  metaInfo: { title: '报表' },
  data() {
    return {
      range: '',
      line: '',
      loading: false,
      error: '',
      list: [],
      page: 1,
      size: 20,
      total: 0
    };
  },
  created() {
    this.load();
  },
  methods: {
    buildParams() {
      const p = { page: this.page, size: this.size };
      if (Array.isArray(this.range) && this.range.length === 2) {
        p.start = this.range[0];
        p.end = this.range[1];
      }
      if (this.line) p.line = this.line;
      return p;
    },
    async load() {
      this.loading = true;
      this.error = '';
      try {
        const res = await http.get('/reports', { params: this.buildParams() });
        const d = res?.data?.data || {};
        const rows = d.list || d.rows || [];
        this.list = Array.isArray(rows) ? rows.map(r => ({
          date: r.date || r.bizDate || '',
          line: r.line || r.lineCode || '',
          outputQty: r.outputQty != null ? r.outputQty : r.qty != null ? r.qty : 0,
          yield: r.yield != null ? (typeof r.yield === 'number' ? Math.round(r.yield * 1000) / 10 + '%' : r.yield) : '-',
          defects: r.defects != null ? r.defects : r.defectCount != null ? r.defectCount : 0
        })) : [];
        this.total = d.total != null ? d.total : (d.count != null ? d.count : this.list.length);
      } catch (e) {
        this.error = e?.response?.data?.message || e.message || '报表数据加载失败';
      } finally {
        this.loading = false;
      }
    },
    onSearch() {
      this.page = 1;
      this.load();
    },
    handleSizeChange(s) {
      this.size = s;
      this.page = 1;
      this.load();
    },
    handleCurrentChange(p) {
      this.page = p;
      this.load();
    },
    async onExport() {
      try {
        const res = await http.get('/reports/export', { params: this.buildParams(), responseType: 'blob' });
        const blob = res?.data;
        if (!blob) return this.$message.error('导出失败');
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        const start = Array.isArray(this.range) ? this.range[0] : '';
        const end = Array.isArray(this.range) ? this.range[1] : '';
        a.download = `reports_${start || 'start'}_${end || 'end'}_${this.line || 'all'}.csv`;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        window.URL.revokeObjectURL(url);
        this.$message.success('导出开始');
      } catch (e) {
        console.error('导出失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '导出失败');
      }
    }
  }
};
</script>

<style scoped>
.filters { margin-bottom: 12px; }
.mb-2 { margin-bottom: 8px; }
.placeholder {
  height: 260px; border: 1px dashed rgba(31,142,250,0.3);
  display: flex; align-items: center; justify-content: center; color: #A9C7FF;
}
</style>