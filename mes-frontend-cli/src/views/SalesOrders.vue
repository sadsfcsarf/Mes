<template>
  <div class="sales-page">
    <el-card class="toolbar" shadow="never">
      <div class="flex items-center gap-3">
        <el-input v-model="query.orderNo" placeholder="订单号" clearable class="w-40" />
        <el-input v-model="query.customerOrderNo" placeholder="客户订单号" clearable class="w-40" />
        <el-input v-model="query.customerName" placeholder="客户名称" clearable class="w-60" />
        <el-select v-model="query.salesman" placeholder="销售员" clearable class="w-40">
          <el-option label="全部" value="" />
          <el-option v-for="b in salesmanOptions" :key="b" :label="b" :value="b" />
        </el-select>
        <el-select v-model="query.status" placeholder="状态" clearable class="w-40">
          <el-option label="全部" value="" />
          <el-option label="未审核" value="pending" />
          <el-option label="已审核" value="approved" />
          <el-option label="已完成" value="done" />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          start-placeholder="下单开始"
          end-placeholder="下单结束"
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
          <el-table-column label="创建" min-width="180">
            <template slot-scope="scope">
              {{ formatDateTime(scope.row.createdAt) }}
            </template>
          </el-table-column>
          <el-table-column prop="orderNo" label="订单号" min-width="180" />
          <el-table-column prop="customerOrderNo" label="客户订单号" min-width="180" />
          <el-table-column prop="customerName" label="客户名称" min-width="160" />
          <el-table-column prop="salesman" label="销售员" width="120" />
          <el-table-column prop="deliveryDate" label="交付日期" width="140" />
          <el-table-column prop="plannedQty" label="数量" width="120" />
          <el-table-column prop="outboundQty" label="出库数量" width="120" />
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

    <!-- 销售单详情 -->
    <el-dialog title="销售单详情" :visible.sync="detail.visible" width="520px">
      <el-descriptions :column="1" border size="small">
        <el-descriptions-item label="订单号">{{ detail.data.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="客户订单号">{{ detail.data.customerOrderNo }}</el-descriptions-item>
        <el-descriptions-item label="客户名称">{{ detail.data.customerName }}</el-descriptions-item>
        <el-descriptions-item label="销售员">{{ detail.data.salesman }}</el-descriptions-item>
        <el-descriptions-item label="交付日期">{{ detail.data.deliveryDate }}</el-descriptions-item>
        <el-descriptions-item label="数量">{{ detail.data.plannedQty }}</el-descriptions-item>
        <el-descriptions-item label="出库数量">{{ detail.data.outboundQty }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusTagType(detail.data.status)">{{ statusText(detail.data.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ formatDateTime(detail.data.createdAt) }}</el-descriptions-item>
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
  name: 'SalesOrders',
  metaInfo: { title: '销售单' },
  data() {
    return {
      loading: false,
      query: { orderNo: '', customerOrderNo: '', customerName: '', salesman: '', status: '' },
      dateRange: null,
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      salesmanOptions: ['张三', '李四', '王五'],
      audit: { visible: false, loading: false, id: '' },
      detail: { visible: false, data: {} }
    };
  },
  created() { this.fetch(); },
  methods: {
    // 统一解析后端分页返回，兼容多种字段命名
    normalizePageData(res) {
      const root = res && res.data ? res.data : res;
      const data = root && typeof root === 'object' && 'data' in root ? (root.data || {}) : (root || {});
      const list =
        (Array.isArray(data.items) && data.items) ||
        (Array.isArray(data.list) && data.list) ||
        (Array.isArray(data.rows) && data.rows) ||
        (Array.isArray(data.content) && data.content) ||
        (Array.isArray(root.items) && root.items) ||
        (Array.isArray(root.list) && root.list) ||
        (Array.isArray(root.rows) && root.rows) ||
        (Array.isArray(root.content) && root.content) ||
        (Array.isArray(root) ? root : []);
      const totalRaw = (data.total ?? data.totalCount ?? data.totalElements ?? data.count ?? root.total ?? root.totalCount ?? root.totalElements ?? root.count);
      const total = Number.isFinite(Number(totalRaw)) ? Number(totalRaw) : list.length;
      return { list, total };
    },
    statusText(s) {
      const v = (s == null ? '' : String(s)).toLowerCase();
      if (v === 'approved') return '已审核';
      if (v === 'done') return '已完成';
      return '未审核';
    },
    statusTagType(s) {
      const v = (s == null ? '' : String(s)).toLowerCase();
      if (v === 'approved') return 'success';
      if (v === 'done') return 'info';
      return 'warning';
    },
    formatDateTime(v) {
      if (!v) return '';
      const d = new Date(v);
      if (isNaN(d.getTime())) return String(v);
      const pad = n => String(n).padStart(2, '0');
      const yyyy = d.getFullYear();
      const MM = pad(d.getMonth() + 1);
      const dd = pad(d.getDate());
      const HH = pad(d.getHours());
      const mm = pad(d.getMinutes());
      const ss = pad(d.getSeconds());
      return `${yyyy}-${MM}-${dd} ${HH}:${mm}:${ss}`;
    },
    onSelectionChange(list) { this.selection = list || []; },
    onSearch() { this.page.index = 1; this.fetch(); },
    onReset() {
      this.query = { orderNo: '', customerOrderNo: '', customerName: '', salesman: '', status: '' };
      this.dateRange = null;
      this.page.index = 1;
      this.fetch();
    },
    onExport() {
      const p = new URLSearchParams({
        orderNo: this.query.orderNo || '',
        customerOrderNo: this.query.customerOrderNo || '',
        customerName: this.query.customerName || '',
        salesman: this.query.salesman || '',
        status: this.query.status || '',
        start: this.dateRange && this.dateRange[0] ? this.dateRange[0] : '',
        end: this.dateRange && this.dateRange[1] ? this.dateRange[1] : '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/sales/orders/export?${p.toString()}`, '_blank');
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
          customerOrderNo: this.query.customerOrderNo || undefined,
          customerName: this.query.customerName || undefined,
          salesman: this.query.salesman || undefined,
          status: this.query.status || undefined
        };
        if (this.dateRange && this.dateRange.length === 2) {
          params.start = this.dateRange[0];
          params.end = this.dateRange[1];
        }
        console.log('销售单 - 请求参数:', params);
        const res = await http.get('/sales/orders', { params });
        console.log('销售单 - 原始响应:', res);
        const parsed = this.normalizePageData(res);
        const list = parsed.list;
        console.log('销售单 - 列表(items):', list);
        this.page.total = parsed.total;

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
            orderNo: x.orderNo || '',
            customerOrderNo: x.customerOrderNo || x.custOrderNo || '',
            customerName: x.customerName || '',
            salesman: x.salesman || '',
            deliveryDate: x.deliveryDate || x.date || '',
            plannedQty: x.plannedQty != null ? x.plannedQty : 0,
            outboundQty: x.outboundQty != null ? x.outboundQty : 0,
            status: x.status || 'pending'
          };
        });
        console.log('销售单 - 映射后的rows:', this.rows);
      } catch(e) {
        console.error('销售单列表加载失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '销售单列表加载失败');
      } finally {
        this.loading = false;
      }
    },
    onCreate() {
      this.$router.push('/sales/orders/new');
    },
    onApprove(row) {
      if (!row || !row.id) return this.$message.warning('未找到该销售单');
      this.audit.id = row.id;
      this.audit.visible = true;
    },
    async confirmApprove() {
      this.audit.loading = true;
      try {
        const id = this.audit.id || '';
        await http.put('/sales/orders/' + id + '/audit');
        // 乐观更新：用字符串比较 id，避免类型不一致导致未命中
        const idStr = String(id);
        const idx = this.rows.findIndex(x => String(x.id) === idStr);
        if (idx >= 0) {
          const r = Object.assign({}, this.rows[idx], { status: 'approved' });
          this.$set(this.rows, idx, r);
        }
        this.$message.success('审核成功');
        this.audit.visible = false;
        // 暂不立即刷新，避免后端未更新导致状态被覆盖；如需同步可手动点击筛选或翻页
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
      window.open('/sales/orders/' + id + '/print', '_blank');
    },
    onView(row) {
      const id = row && row.id ? row.id : '';
      if (!id) return this.$message.warning('未找到该销售单');
      this.detail.data = {
        id: row.id || '',
        orderNo: row.orderNo || '',
        customerOrderNo: row.customerOrderNo || '',
        customerName: row.customerName || '',
        salesman: row.salesman || '',
        deliveryDate: row.deliveryDate || '',
        plannedQty: row.plannedQty != null ? row.plannedQty : 0,
        outboundQty: row.outboundQty != null ? row.outboundQty : 0,
        status: row.status || 'pending',
        createdAt: row.createdAt || ''
      };
      this.detail.visible = true;
    },
    async onBatchApprove() {
      if (this.selection.length === 0) return this.$message.warning('请先选择要审核的单据');
      try {
        const ids = this.selection.map(x => Number(x.id)).filter(id => Number.isInteger(id) && id > 0);
        await http.post('/sales/orders/batch-audit', { ids });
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
      window.open('/sales/orders/batch-print?' + p.toString(), '_blank');
    }
  }
};
</script>

<style scoped>
.sales-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.table-card { margin-top: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.w-40 { width: 10rem; }
.w-60 { width: 15rem; }
.link-btn { padding: 0; }
.text-muted { color: #9aa4b2; }
</style>