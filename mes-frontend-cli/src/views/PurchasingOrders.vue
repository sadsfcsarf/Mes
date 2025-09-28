<template>
  <div class="purchasing-page">
    <el-card class="toolbar" shadow="never">
      <div class="flex items-center gap-3">
        <el-input v-model="query.orderNo" placeholder="采购单号" clearable class="w-40" />
        <el-input v-model="query.supplierName" placeholder="供应商名称" clearable class="w-60" />
        <el-select v-model="query.buyer" placeholder="采购员" clearable class="w-40">
          <el-option label="全部" value="" />
          <el-option v-for="b in buyerOptions" :key="b" :label="b" :value="b" />
        </el-select>
        <el-select v-model="query.status" placeholder="状态" clearable class="w-40">
          <el-option label="全部" value="" />
          <el-option label="未审核" value="pending" />
          <el-option label="已审核" value="approved" />
          <el-option label="已完成" value="done" />
        </el-select>
        <el-select v-model="query.category" placeholder="类别" clearable class="w-40">
          <el-option label="全部" value="" />
          <el-option label="物料" value="material" />
          <el-option label="工具" value="tool" />
          <el-option label="设备" value="device" />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          format="yyyy-MM-dd"
          value-format="yyyy-MM-dd"
        />
        <el-button type="primary" :loading="loading" @click="onSearch">筛选</el-button>
        <el-button :disabled="loading" @click="onReset">重置</el-button>
        <el-button :disabled="loading" @click="onExport">导出</el-button>
        <el-dropdown>
          <el-button>
            更多操作<i class="el-icon-arrow-down el-icon--right"></i>
          </el-button>
          <el-dropdown-menu slot="dropdown">
            <el-dropdown-item :disabled="loading || selection.length===0" @click.native="onBatchApprove">批量审核</el-dropdown-item>
            <el-dropdown-item :disabled="loading || selection.length===0" @click.native="onBatchPrint">批量打印</el-dropdown-item>
          </el-dropdown-menu>
        </el-dropdown>
        <el-button type="success" :disabled="loading" @click="onCreate">新建</el-button>
      </div>
    </el-card>

    <el-card class="table-card" shadow="hover">
      <div v-loading="loading">
        <el-table :data="rows" border stripe @selection-change="onSelectionChange">
          <el-table-column type="selection" width="48" />
          <el-table-column prop="createdAt" label="创建" min-width="160" />
          <el-table-column prop="categoryText" label="类别" width="120" />
          <el-table-column prop="orderNo" label="采购单号" min-width="180" />
          <el-table-column prop="supplierName" label="供应商名称" min-width="180" />
          <el-table-column prop="purchaseDate" label="采购日期" width="140" />
          <el-table-column prop="buyer" label="采购员" width="120" />
          <el-table-column prop="plannedQty" label="采购数量" width="120" />
          <el-table-column prop="inboundQty" label="入库数量" width="120" />
          <el-table-column label="状态" width="120">
            <template slot-scope="scope">
              <el-tag :type="statusTagType(scope.row.status)">{{ statusText(scope.row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="220" fixed="right">
            <template slot-scope="scope">
              <el-button type="text" class="link-btn" @click="onApprove(scope.row)">审核</el-button>
              <el-divider direction="vertical"></el-divider>
              <el-button type="text" class="link-btn" @click="onPrint(scope.row)">打印</el-button>
              <el-divider direction="vertical"></el-divider>
              <el-button type="text" class="link-btn" @click="onView(scope.row)">查看</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pager">
          <el-pagination
            background
            layout="total, sizes, prev, pager, next, jumper"
            :page-sizes="[10,20,50,100]"
            :page-size="page.size"
            :current-page="page.index"
            :total="page.total"
            @current-change="onPageChange"
            @size-change="onPageSizeChange"
          />
        </div>
      </div>
    </el-card>

    <el-dialog title="审核确认" :visible.sync="audit.visible" width="420px">
      <div class="text-muted">审核后不可修改，确认审核？</div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="audit.visible=false">取消</el-button>
        <el-button type="primary" :loading="audit.loading" @click="confirmApprove">确认</el-button>
      </span>
    </el-dialog>

    <!-- 采购单详情 -->
    <el-dialog title="采购单详情" :visible.sync="detail.visible" width="420px">
      <el-descriptions :column="1" border size="small">
        <el-descriptions-item label="采购单号">{{ detail.data.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="供应商">{{ detail.data.supplierName }}</el-descriptions-item>
        <el-descriptions-item label="采购日期">{{ detail.data.purchaseDate }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusTagType(detail.data.status)">{{ statusText(detail.data.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="采购数量">{{ detail.data.plannedQty }}</el-descriptions-item>
        <el-descriptions-item label="入库数量">{{ detail.data.inboundQty }}</el-descriptions-item>
        <el-descriptions-item label="备注">{{ detail.data.remark || '-' }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ detail.data.createdAt }}</el-descriptions-item>
      </el-descriptions>
      <span slot="footer" class="dialog-footer">
        <el-button @click="detail.visible=false">关闭</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'PurchasingOrders',
  metaInfo: { title: '采购单' },
  data() {
    return {
      loading: false,
      query: { orderNo: '', supplierName: '', buyer: '', status: '', category: '' },
      dateRange: null,
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      buyerOptions: ['张三', '李四', '王五'],
      audit: { visible: false, loading: false, id: '' },
      detail: { visible: false, data: {} }
    };
  },
  created() { this.fetch(); },
  methods: {
    statusText(s) {
      const t = String(s || 'pending').toLowerCase();
      if (t === 'approved') return '已审核';
      if (t === 'done') return '已完成';
      return '未审核';
    },
    statusTagType(s) {
      const t = String(s || 'pending').toLowerCase();
      if (t === 'approved') return 'success';
      if (t === 'done') return 'info';
      return 'warning';
    },
    onSelectionChange(list) { this.selection = list || []; },
    onSearch() { this.page.index = 1; this.fetch(); },
    onReset() {
      this.query = { orderNo: '', supplierName: '', buyer: '', status: '', category: '' };
      this.dateRange = null;
      this.page.index = 1;
      this.fetch();
    },
    onExport() {
      const p = new URLSearchParams({
        orderNo: this.query.orderNo || '',
        supplierName: this.query.supplierName || '',
        buyer: this.query.buyer || '',
        status: this.query.status || '',
        category: this.query.category || '',
        start: this.dateRange && this.dateRange[0] ? this.dateRange[0] : '',
        end: this.dateRange && this.dateRange[1] ? this.dateRange[1] : '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/purchasing/orders/export?${p.toString()}`, '_blank');
    },
    onPageChange(p) { this.page.index = p; this.fetch(); },
    onPageSizeChange(sz) { this.page.size = sz; this.page.index = 1; this.fetch(); },
    async fetch() {
      this.loading = true;
      this.rows = [];
      try {
        const params = {
          page: this.page.index,
          size: this.page.size,
          orderNo: this.query.orderNo || undefined,
          supplierName: this.query.supplierName || undefined,
          buyer: this.query.buyer || undefined,
          status: this.query.status || undefined,
          category: this.query.category || undefined
        };
        if (this.dateRange && this.dateRange.length === 2) {
          params.start = this.dateRange[0];
          params.end = this.dateRange[1];
        }
        const res = await http.get('/purchasing/orders', { params });
        const api = res && res.data ? res.data : {};
        const data = api && api.data ? api.data : api;
        const list = Array.isArray(data.items) ? data.items : [];
        this.page.total = data.total != null ? data.total : list.length;

        // 越界页码校正
        if (!this._fixingPage) {
          const maxPage = Math.max(1, Math.ceil(this.page.total / this.page.size || 1));
          if (this.page.index > maxPage) {
            this._fixingPage = true;
            this.page.index = maxPage;
            await this.fetch();
            this._fixingPage = false;
            return;
          }
        }

        this.rows = list.map(function(x) {
          return {
            id: x.id || '',
            createdAt: x.createdAt || x.created || '',
            categoryText: x.categoryText || x.category || '',
            orderNo: x.orderNo || '',
            supplierName: x.supplierName || '',
            purchaseDate: x.purchaseDate || x.date || '',
            buyer: x.buyer || '',
            plannedQty: x.plannedQty != null ? x.plannedQty : 0,
            inboundQty: x.inboundQty != null ? x.inboundQty : 0,
            status: (x.status || 'pending').toLowerCase()
          };
        });
      } catch(e) {
        console.error('采购单列表加载失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '采购单列表加载失败');
      } finally {
        this.loading = false;
      }
    },
    onCreate() {
      this.$router.push('/purchasing/orders/new');
    },
    onApprove(row) {
      if (!row || !row.id) return this.$message.warning('未找到该采购单');
      this.audit.id = row.id;
      this.audit.visible = true;
    },
    async confirmApprove() {
      this.audit.loading = true;
      try {
        await http.put('/purchasing/orders/' + (this.audit.id || '') + '/audit');
        this.$message.success('审核成功');
        // 乐观更新：本地更新当前行状态为 approved
        const id = this.audit.id || '';
        const i = this.rows.findIndex(x => x.id === id);
        if (i >= 0) {
          this.$set(this.rows, i, { ...this.rows[i], status: 'approved' });
        }
        this.audit.visible = false;
        // 仍然刷新以与后端状态同步
        this.fetch();
      } catch(e) {
        console.error('审核失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '审核失败');
      } finally {
        this.audit.loading = false;
      }
    },
    onPrint(row) {
      const id = row && row.id ? row.id : '';
      if (!id) return this.$message.warning('无可打印的单据');
      window.open('/purchasing/orders/' + id + '/print', '_blank');
    },
    onView(row) {
      const id = row && row.id ? row.id : '';
      if (!id) return this.$message.warning('未找到该采购单');
      this.detail.data = {
        id: row.id || '',
        orderNo: row.orderNo || '',
        supplierName: row.supplierName || '',
        purchaseDate: row.purchaseDate || '',
        status: row.status || 'pending',
        plannedQty: row.plannedQty != null ? row.plannedQty : 0,
        inboundQty: row.inboundQty != null ? row.inboundQty : 0,
        remark: row.remark || '',
        createdAt: row.createdAt || ''
      };
      this.detail.visible = true;
    },
    async onBatchApprove() {
      if (this.selection.length === 0) return this.$message.warning('请先选择要审核的单据');
      try {
        const ids = this.selection.map(x => Number(x.id)).filter(id => Number.isInteger(id) && id > 0);
        await http.post('/purchasing/orders/batch-audit', { ids });
        this.$message.success('批量审核成功');
        this.fetch();
      } catch(e) {
        console.error('批量审核失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '批量审核失败');
      }
    },
    onBatchPrint() {
      if (this.selection.length === 0) return this.$message.warning('请先选择要打印的单据');
      const ids = this.selection.map(x => Number(x.id)).filter(id => Number.isInteger(id) && id > 0);
      const p = new URLSearchParams({ ids: ids.join(',') });
      window.open('/purchasing/orders/batch-print?' + p.toString(), '_blank');
    }
  }
};
</script>

<style scoped>
.purchasing-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.table-card { margin-top: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.w-40 { width: 10rem; }
.w-60 { width: 15rem; }
.link-btn { padding: 0; }
.text-muted { color: #9aa4b2; }
</style>