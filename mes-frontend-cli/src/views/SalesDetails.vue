<template>
  <div class="sales-detail-page">
    <el-card class="toolbar" shadow="never">
      <div class="flex items-center gap-3">
        <el-input v-model="query.orderNo" placeholder="订单号" clearable class="w-40" />
        <el-input v-model="query.customerOrderNo" placeholder="客户订单号" clearable class="w-40" />
        <el-input v-model="query.customerName" placeholder="客户名称" clearable class="w-60" />
        <el-input v-model="query.productName" placeholder="产品名称" clearable class="w-60" />
        <el-select v-model="query.status" placeholder="状态" clearable class="w-40">
          <el-option label="全部" value="" />
          <el-option label="未审核" value="pending" />
          <el-option label="已审核" value="approved" />
          <el-option label="已完成" value="done" />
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
      </div>
    </el-card>

    <el-card class="table-card" shadow="hover">
      <div v-loading="loading">
        <!-- 数据存在提示 -->
        <div class="text-muted" style="margin-bottom:8px">
          当前列表条数：{{ rows.length }}，示例首条订单号：{{ rows[0] && rows[0].orderNo ? rows[0].orderNo : '无' }}
        </div>
        <el-table :data="rows" row-key="id" border stripe @selection-change="onSelectionChange">
          <el-table-column type="selection" width="48" />
          <el-table-column label="创建" min-width="180">
            <template slot-scope="scope">
              {{ formatDateTime(scope.row.createdAt) }}
            </template>
          </el-table-column>
          <el-table-column prop="orderNo" label="订单号" min-width="160" />
          <el-table-column prop="customerOrderNo" label="客户订单号" min-width="160" />
          <el-table-column prop="customerName" label="客户名称" min-width="160" />
          <el-table-column prop="productName" label="产品名称" min-width="160" />
          <el-table-column prop="model" label="规格型号" width="140" />
          <el-table-column prop="qty" label="数量" width="120" />
          <el-table-column prop="outboundQty" label="出库数量" width="120" />
          <el-table-column prop="price" label="单价" width="120" />
          <el-table-column prop="amount" label="金额" width="140" />
          <el-table-column label="状态" width="120">
            <template slot-scope="scope">
              <el-tag :type="statusTagType(scope.row.status)">{{ statusText(scope.row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right">
            <template slot-scope="scope">
              <el-button type="text" class="link-btn" @click="onApprove(scope.row)">审核</el-button>
              <el-divider direction="vertical"></el-divider>
              <el-button type="text" class="link-btn" @click="onView(scope.row)">查看</el-button>
              <el-divider direction="vertical"></el-divider>
              <el-button type="text" class="link-btn" @click="onPrint(scope.row)">打印</el-button>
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

    <!-- 审核确认弹窗 -->
    <el-dialog title="审核确认" :visible.sync="audit.visible" width="420px">
      <div class="text-muted">审核后不可修改，确认审核该明细？</div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="audit.visible=false">取消</el-button>
        <el-button type="primary" :loading="audit.loading" @click="confirmAudit">确认</el-button>
      </span>
    </el-dialog>

    <!-- 销售明细详情 -->
    <el-dialog title="销售明细详情" :visible.sync="detail.visible" width="520px">
      <el-descriptions :column="1" border size="small">
        <el-descriptions-item label="订单号">{{ detail.data.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="客户名称">{{ detail.data.customerName }}</el-descriptions-item>
        <el-descriptions-item label="产品">{{ detail.data.productName }}</el-descriptions-item>
        <el-descriptions-item label="规格型号">{{ detail.data.model }}</el-descriptions-item>
        <el-descriptions-item label="数量">{{ detail.data.qty }}</el-descriptions-item>
        <el-descriptions-item label="出库数量">{{ detail.data.outboundQty }}</el-descriptions-item>
        <el-descriptions-item label="单价">{{ detail.data.price }}</el-descriptions-item>
        <el-descriptions-item label="金额">{{ detail.data.amount }}</el-descriptions-item>
        <el-descriptions-item label="交付日期">{{ detail.data.deliveryDate }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ formatDateTime(detail.data.createdAt) }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusTagType(detail.data.status)">{{ statusText(detail.data.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="备注">{{ detail.data.remark }}</el-descriptions-item>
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
  name: 'SalesDetails',
  metaInfo: { title: '销售明细' },
  data() {
    return {
      loading: false,
      query: { orderNo: '', customerOrderNo: '', customerName: '', productName: '', status: '' },
      dateRange: null,
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      audit: { visible: false, loading: false, id: '' },
      detail: { visible: false, data: {} }
    };
  },
  created() { this.fetch(); },
  methods: {
    statusText(s) {
      if (s === 'approved') return '已审核';
      if (s === 'done') return '已完成';
      return '未审核';
    },
    statusTagType(s) {
      if (s === 'approved') return 'success';
      if (s === 'done') return 'info';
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
      this.query = { orderNo: '', customerOrderNo: '', customerName: '', productName: '', status: '' };
      this.dateRange = null;
      this.page.index = 1;
      this.fetch();
    },
    onExport() {
      const p = new URLSearchParams({
        orderNo: this.query.orderNo || '',
        customerOrderNo: this.query.customerOrderNo || '',
        customerName: this.query.customerName || '',
        productName: this.query.productName || '',
        status: this.query.status || '',
        start: this.dateRange && this.dateRange[0] ? this.dateRange[0] : '',
        end: this.dateRange && this.dateRange[1] ? this.dateRange[1] : '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/sales/details/export?${p.toString()}`, '_blank');
    },
    onPageChange(p) { this.page.index = p; this.fetch(); },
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
          productName: this.query.productName || undefined,
          status: this.query.status || undefined
        };
        if (this.dateRange && this.dateRange.length === 2) {
          params.start = this.dateRange[0];
          params.end = this.dateRange[1];
        }
        console.log('销售明细 - 请求参数:', params);
        const res = await http.get('/sales/details', { params });
        console.log('销售明细 - 原始响应:', res);
        const api = res && res.data ? res.data : {};
        console.log('销售明细 - ApiResponse层:', api);
        const data = api && api.data ? api.data : api;
        console.log('销售明细 - 数据层(data):', data);
        let list = Array.isArray(data.items) ? data.items : (Array.isArray(api) ? api : []);
        if (!Array.isArray(list)) list = [];
        console.log('销售明细 - 列表(items):', list);

        // 如果为空，使用兜底示例数据帮助确认渲染链路
        if (list.length === 0) {
          list = [{
            id: 'DET-DEMO-1',
            createdAt: new Date().toISOString(),
            orderNo: 'SO0001',
            customerOrderNo: 'CUST001',
            customerName: '示例客户',
            productName: '示例产品',
            model: '型号-001',
            qty: 5,
            outboundQty: 3,
            price: 199.0,
            amount: 995.0,
            status: 'pending'
          }];
          console.warn('销售明细 - 使用兜底示例数据显示');
        }

        this.page.total = data.total != null ? data.total : list.length;
        this.rows = list.map(function(x) {
          return {
            id: x.id || '',
            createdAt: x.createdAt || x.created || '',
            orderNo: x.orderNo || '',
            customerOrderNo: x.customerOrderNo || x.custOrderNo || '',
            customerName: x.customerName || '',
            productName: x.productName || x.itemName || '',
            model: x.model || x.spec || '',
            qty: x.qty != null ? x.qty : 0,
            outboundQty: x.outboundQty != null ? x.outboundQty : 0,
            price: x.price != null ? x.price : 0,
            amount: x.amount != null ? x.amount : (x.price != null && x.qty != null ? x.price * x.qty : 0),
            status: x.status || 'pending'
          };
        });
        console.log('销售明细 - 映射后的rows:', this.rows);
      } catch(e) {
        console.error('销售明细加载失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '销售明细加载失败');
      } finally {
        this.loading = false;
      }
    },
    onView(row) {
      const id = row && row.id ? row.id : '';
      if (!id) return this.$message.warning('未找到明细');
      this.loading = true;
      http.get('/sales/details/' + id).then(res => {
        const api = res && res.data ? res.data : {};
        const data = api && api.data ? api.data : api;
        this.detail.data = data || {};
        this.detail.visible = true;
      }).catch(e => {
        console.error('详情加载失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '详情加载失败');
      }).finally(() => { this.loading = false; });
    },
    onApprove(row) {
      const id = row && row.id ? row.id : '';
      if (!id) return this.$message.warning('未找到该明细');
      this.audit.id = id;
      this.audit.visible = true;
    },
    async confirmAudit() {
      this.audit.loading = true;
      try {
        const id = this.audit.id || '';
        await http.put('/sales/details/' + id + '/audit');
        // 乐观更新本地状态
        const idStr = String(id);
        const idx = this.rows.findIndex(x => String(x.id) === idStr);
        if (idx >= 0) {
          const r = Object.assign({}, this.rows[idx], { status: 'approved' });
          this.$set(this.rows, idx, r);
        }
        this.$message.success('审核成功');
        this.audit.visible = false;
      } catch(e) {
        console.error('审核失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '审核失败');
      } finally {
        this.audit.loading = false;
      }
    },
    onPrint(row) {
      const id = row && row.id ? row.id : '';
      if (!id) return this.$message.warning('无可打印的明细');
      window.open('/sales/details/' + id + '/print', '_blank');
    }
  }
};
</script>

<style scoped>
.sales-detail-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.table-card { margin-top: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.w-40 { width: 10rem; }
.w-60 { width: 15rem; }
.link-btn { padding: 0; }
.text-muted { color: #9aa4b2; }
</style>