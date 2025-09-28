<template>
  <div class="inbound-page">
    <el-card class="toolbar" shadow="never">
      <div class="flex items-center gap-3">
        <el-select v-model="type" placeholder="类别" class="w-40" @change="onTypeChange">
          <el-option label="物料" value="material" />
          <el-option label="工具" value="tool" />
          <el-option label="设备" value="device" />
        </el-select>
        <el-input v-model="code" placeholder="编号" clearable class="w-60" />
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          format="yyyy-MM-dd"
          value-format="yyyy-MM-dd"
        />
        <el-button type="primary" :loading="loading" @click="onSearch">查询</el-button>
        <el-button :disabled="loading" @click="onReset">重置</el-button>
        <el-button :disabled="loading" @click="onExport">导出</el-button>
      </div>
    </el-card>

    <el-card class="table-card" shadow="hover">
      <div v-loading="loading">
        <el-table :data="rows" border stripe size="small">
          <el-table-column type="index" label="序号" width="70" />
          <el-table-column prop="date" label="入库日期" min-width="160" :formatter="formatDateTime" :show-overflow-tooltip="true" column-class-name="nowrap-cell" />
          <el-table-column prop="typeText" label="入库类型" width="120" />
          <el-table-column prop="sourceText" label="来源" width="140" />
          <el-table-column prop="orderNo" label="单号" width="160" />
          <el-table-column prop="batchNo" label="批次号" width="160" />
          <el-table-column prop="code" label="编号" width="140" />
          <el-table-column prop="name" label="名称" min-width="160" />
          <el-table-column prop="model" label="型号" width="140" />
          <el-table-column prop="qty" label="入库数量" width="120" />
          <el-table-column label="仓库位置" min-width="180">
            <template slot-scope="scope">
              <div class="flex items-center gap-2">
                <template v-if="!scope.row._editingLocation">
                  <span>{{ scope.row.locationText || '未设置' }}</span>
                  <i class="el-icon-edit" style="cursor:pointer" @click="startEditLocation(scope.row)"></i>
                </template>
                <template v-else>
                  <el-select v-model="scope.row._newLocation" placeholder="请选择" class="w-40">
                    <el-option
                      v-for="w in warehouseOptions"
                      :key="w.value || w.code"
                      :label="w.label || w.name"
                      :value="w.value || w.code"
                    />
                  </el-select>
                  <i class="el-icon-check" style="cursor:pointer;color:#52c41a" @click="confirmLocation(scope.row)"></i>
                </template>
              </div>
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
      </div>
    </el-card>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'InventoryInbound',
  metaInfo: { title: '入库记录' },
  data() {
    return {
      type: this.$route.query.type || 'material',
      code: this.$route.query.code || '',
      dateRange: null,
      loading: false,
      rows: [],
      page: { index: 1, size: 10, total: 0 },
      warehouseOptions: []
    };
  },
  watch: {
    '$route.query'(q) {
      this.type = q.type || this.type;
      this.code = q.code || '';
      this.page.index = 1;
      this.fetch();
    }
  },
  created() {
    this.fetch();
    this.fetchWarehouseOptions();
  },
  methods: {
    formatDateTime(row, column, cellValue) {
      function pick(v) {
        if (v == null) return null;
        if (v instanceof Date) return v;
        if (typeof v === 'string' || typeof v === 'number') {
          const d = new Date(v);
          return isNaN(d.getTime()) ? null : d;
        }
        if (typeof v === 'object') {
          const cand = v.time ?? v.date ?? v.created_at ?? v.value ?? v.$date ?? null;
          return pick(cand);
        }
        return null;
      }
      const d = pick(cellValue) ?? pick(row && (row.date ?? row.created_at));
      if (!d) return cellValue != null ? String(cellValue) : '';
      const pad = n => String(n).padStart(2, '0');
      return d.getFullYear() + '/' + pad(d.getMonth()+1) + '/' + pad(d.getDate()) + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds());
    },
    onTypeChange() {
      this.page.index = 1;
      this.fetch();
    },
    onSearch() {
      this.page.index = 1;
      this.fetch();
    },
    onReset() {
      this.code = '';
      this.dateRange = null;
      this.page.index = 1;
      this.fetch();
    },
    onExport() {
      const p = new URLSearchParams({
        type: this.type,
        code: this.code || '',
        start: this.dateRange && this.dateRange[0] ? this.dateRange[0] : '',
        end: this.dateRange && this.dateRange[1] ? this.dateRange[1] : '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/inventory-query/inbound/export?${p.toString()}`, '_blank');
    },
    onPageChange(p) {
      this.page.index = p;
      this.fetch();
    },
    async fetchWarehouseOptions() {
      try {
        const res = await http.get('/warehouses/options');
        const data = res && res.data ? res.data : {};
        this.warehouseOptions = Array.isArray(data.items) ? data.items : (Array.isArray(res && res.data ? res.data : []) ? res.data : []);
      } catch(e) {
        console.error('仓库选项加载失败', e);
        this.warehouseOptions = [];
      }
    },
    startEditLocation(row) {
      row._editingLocation = true;
      row._newLocation = row._newLocation || '';
    },
    async confirmLocation(row) {
      try {
        const payload = { location: row._newLocation || '' };
        await http.put('/inventory-query/inbound/' + (row.id || '' ) + '/location', payload);
        row.locationText = this.findWarehouseLabel(row._newLocation) || row._newLocation || '';
        row._editingLocation = false;
        this.$message.success('已更新仓库位置');
      } catch(e) {
        console.error('更新仓库位置失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '更新失败');
      }
    },
    findWarehouseLabel(val) {
      var opt = (this.warehouseOptions || []).find(function(x) {
        var v = x.value || x.code;
        return v === val;
      });
      return opt ? (opt.label || opt.name || '') : '';
    },
    async fetch() {
      this.loading = true;
      this.rows = [];
      try {
        const params = {
          type: this.type,
          page: this.page.index,
          size: this.page.size
        };
        if (this.code) params.code = this.code;
        if (this.dateRange && this.dateRange.length === 2) {
          params.start = this.dateRange[0];
          params.end = this.dateRange[1];
        }
        const res = await http.get('/inventory-query/inbound', { params });
        const api = res && res.data ? res.data : {};
        const data = api && api.data ? api.data : {};
        const list = Array.isArray(data.items) ? data.items : [];
        this.page.total = data.total != null ? data.total : list.length;
        const mapped = list.map(function(x) {
          // 字段兼容：created_at/date、material_code/code、quantity/qty、location
          const dt = x.date || x.created_at || x.inDate || '';
          return {
            id: x.id || '',
            date: dt,
            typeText: x.typeText || x.type || '',
            sourceText: x.sourceText || x.source || '',
            orderNo: x.orderNo || x.billNo || '',
            batchNo: x.batchNo || '',
            code: x.code || x.material_code || '',
            name: x.name || '',
            model: x.model || '',
            qty: (x.qty != null ? x.qty : (x.quantity != null ? x.quantity : 0)),
            locationText: x.locationText || x.location || '',
            _editingLocation: false,
            _newLocation: x.location || ''
          };
        });
        // 触发渲染
        this.rows = mapped.slice();
      } catch (e) {
        console.error('入库记录加载失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '入库记录加载失败');
      } finally {
        this.loading = false;
      }
    }
  }
};
</script>

<style scoped>
.inbound-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.table-card { margin-top: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.w-40 { width: 10rem; }
.w-60 { width: 15rem; }
.nowrap-cell .cell { white-space: nowrap; }

</style>