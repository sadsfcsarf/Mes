<template>
  <div class="quality-page">
    <el-card class="toolbar" shadow="never">
      <div class="flex flex-wrap gap-2">
        <el-input v-model="query.workOrder" placeholder="工单号" clearable class="w-56" />
        <el-input v-model="query.productCode" placeholder="科号" clearable class="w-56" />
        <el-input v-model="query.productName" placeholder="品名" clearable class="w-56" />
        <el-select v-model="query.status" placeholder="状态" clearable class="w-40">
          <el-option label="全部" value="" />
          <el-option label="已检验" value="qualified" />
          <el-option label="待检验" value="pending" />
          <el-option label="不合格" value="unqualified" />
        </el-select>
        <div class="flex items-center gap-2 ml-auto">
          <el-button type="primary" @click="onSearch" :loading="loading">筛选</el-button>
          <el-button @click="onReset" :disabled="loading">重置</el-button>
        </div>
      </div>
    </el-card>

    <el-card class="table-card" shadow="hover">
      <el-table
        :data="rows"
        :key="'quality-' + page.index + '-' + rows.length"
        border
        stripe>
        <el-table-column type="index" label="序号" width="70" />
        <el-table-column prop="workOrder" label="工单号" width="140" />
        <el-table-column label="货号/品名" min-width="220">
          <template slot-scope="scope">
            <div class="flex flex-col">
              <span>{{ scope.row.productCode }}</span>
              <span class="text-gray-500">{{ scope.row.productName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="sampleQuantity" label="产出数量" width="110" />
        <el-table-column prop="qualifiedQuantity" label="检验合格数" width="110" />
        <el-table-column prop="defectQuantity" label="检验不合格数" width="120" />
        <el-table-column label="检验状态" width="110">
          <template slot-scope="scope">
            <el-tag :type="statusTagType(scope.row.result)" disable-transitions>
              {{ statusText(scope.row.result) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="inspector" label="操作人" width="100" />
        <el-table-column label="创建时间" width="180">
          <template slot-scope="scope">
            <span class="nowrap-cell">{{ formatDateTime(scope.row.inspectionDate || scope.row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template slot-scope="scope">
            <template v-if="scope.row.result === 'pending'">
              <el-button type="text" class="link-btn" @click="onInspect(scope.row)">检验</el-button>
              <span class="mx-1">|</span>
              <el-button type="text" class="link-btn" @click="onView(scope.row)">查看</el-button>
            </template>
            <template v-else-if="scope.row.result === 'qualified'">
              <el-button type="text" class="link-btn" @click="onReview(scope.row)">审核</el-button>
              <span class="mx-1">|</span>
              <el-button type="text" class="link-btn" @click="onView(scope.row)">查看</el-button>
            </template>
            <template v-else>
              <el-button type="text" class="link-btn" @click="onView(scope.row)">查看</el-button>
            </template>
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

    <el-dialog title="生产质检详情" :visible.sync="detail.visible" width="720px">
      <div v-if="detail.loading" class="p-6 text-center">加载中...</div>
      <div v-else class="p-2">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="检验单号">{{ detail.form.inspectionNo }}</el-descriptions-item>
          <el-descriptions-item label="工单号">{{ detail.form.workOrder }}</el-descriptions-item>
          <el-descriptions-item label="产品编码">{{ detail.form.productCode }}</el-descriptions-item>
          <el-descriptions-item label="产品名称">{{ detail.form.productName }}</el-descriptions-item>
          <el-descriptions-item label="批次号">{{ detail.form.batchNo }}</el-descriptions-item>
          <el-descriptions-item label="检验类型">{{ detail.form.inspectionType }}</el-descriptions-item>
          <el-descriptions-item label="检验人">{{ detail.form.inspector }}</el-descriptions-item>
          <el-descriptions-item label="检验日期">{{ formatDateTime(detail.form.inspectionDate) }}</el-descriptions-item>
          <el-descriptions-item label="抽样数量">{{ detail.form.sampleQuantity }}</el-descriptions-item>
          <el-descriptions-item label="合格数量">{{ detail.form.qualifiedQuantity }}</el-descriptions-item>
          <el-descriptions-item label="不良数量">{{ detail.form.defectQuantity }}</el-descriptions-item>
          <el-descriptions-item label="合格率(%)">{{ detail.form.qualificationRate }}</el-descriptions-item>
          <el-descriptions-item label="结果">{{ detail.form.resultText }}</el-descriptions-item>
          <el-descriptions-item label="备注">{{ detail.form.remark }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="detail.visible=false">关闭</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'QualityProductionInspection',
  metaInfo: { title: '生产质检' },
  data() {
    return {
      loading: false,
      query: {
        workOrder: '',
        productCode: '',
        productName: '',
        status: ''
      },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      detail: {
        visible: false,
        loading: false,
        form: {}
      }
    };
  },
  created() {
    this.fetch();
  },
  methods: {
    onSearch() {
      console.log('质检筛选 - 筛选条件:', this.query);
      this.page.index = 1;
      this.fetch();
    },
    onReset() {
      this.query = { workOrder: '', productCode: '', productName: '', status: '' };
      this.page.index = 1;
      this.fetch();
    },
    onPageChange(p) {
      this.page.index = p;
      this.fetch();
    },
    formatDateTime(v) {
      if (!v) return '';
      const d = new Date(v);
      if (isNaN(d.getTime())) return String(v);
      const y = d.getFullYear();
      const m = String(d.getMonth() + 1).padStart(2, '0');
      const day = String(d.getDate()) .padStart(2, '0');
      const hh = String(d.getHours()).padStart(2, '0');
      const mm = String(d.getMinutes()).padStart(2, '0');
      const ss = String(d.getSeconds()).padStart(2, '0');
      return y + '/' + m + '/' + day + ' ' + hh + ':' + mm + ':' + ss;
    },
    statusText(result) {
      if (result === 'qualified') return '已检验';
      if (result === 'pending') return '待检验';
      if (result === 'unqualified') return '不合格';
      return String(result || '');
    },
    statusTagType(result) {
      if (result === 'qualified') return 'success';
      if (result === 'pending') return 'warning';
      if (result === 'unqualified') return 'danger';
      return 'info';
    },
    async fetch() {
      this.loading = true;
      this.rows = [];
      try {
        const params = {
          page: this.page.index,
          size: this.page.size,
          workOrder: this.query.workOrder || undefined,
          productCode: this.query.productCode || undefined,
          productName: this.query.productName || undefined,
          result: this.query.status || undefined
        };
        console.log('质检筛选 - 请求参数:', params);
        const res = await http.get('/quality/production-inspection', { params });
        console.log('质检筛选 - 响应数据:', res.data);
        const api = res && res.data ? res.data : {};
        const data = api.data || api; // 兼容可能返回未包裹的结构
        const list = Array.isArray(data.items) ? data.items : (Array.isArray(data) ? data : []);
        this.page.total = data.total != null ? data.total : list.length;

        this.rows = list.map(function(x) {
          const result = x.result || '';
          const resultText = result === 'qualified' ? '合格' : (result === 'unqualified' ? '不合格' : String(result));
          return {
            id: x.id || '',
            inspectionNo: x.inspectionNo || '',
            workOrder: x.workOrder || '',
            productCode: x.productCode || '',
            productName: x.productName || '',
            batchNo: x.batchNo || '',
            inspectionType: x.inspectionType || '',
            inspector: x.inspector || '',
            inspectionDate: x.inspectionDate || x.date || '',
            sampleQuantity: x.sampleQuantity != null ? x.sampleQuantity : '',
            qualifiedQuantity: x.qualifiedQuantity != null ? x.qualifiedQuantity : '',
            defectQuantity: x.defectQuantity != null ? x.defectQuantity : '',
            qualificationRate: x.qualificationRate != null ? x.qualificationRate : '',
            resultText: resultText,
            result: result,
            remark: x.remark || ''
          };
        });
      } catch (e) {
        console.error('生产质检数据加载失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '生产质检数据加载失败');
      } finally {
        this.loading = false;
      }
    },
    async onView(row) {
      this.detail.visible = true;
      this.detail.loading = true;
      this.detail.form = {};
      try {
        const id = row && row.id ? row.id : '';
        if (!id) {
          this.detail.form = row;
        } else {
          const res = await http.get('/quality/production-inspection/' + id);
          const api = res && res.data ? res.data : {};
          const data = api.data || api || {};
          const x = data || {};
          const result = x.result || '';
          const resultText = result === 'qualified' ? '合格' : (result === 'unqualified' ? '不合格' : String(result));
          this.detail.form = {
            id: x.id || '',
            inspectionNo: x.inspectionNo || '',
            workOrder: x.workOrder || '',
            productCode: x.productCode || '',
            productName: x.productName || '',
            batchNo: x.batchNo || '',
            inspectionType: x.inspectionType || '',
            inspector: x.inspector || '',
            inspectionDate: x.inspectionDate || x.date || '',
            sampleQuantity: x.sampleQuantity != null ? x.sampleQuantity : '',
            qualifiedQuantity: x.qualifiedQuantity != null ? x.qualifiedQuantity : '',
            defectQuantity: x.defectQuantity != null ? x.defectQuantity : '',
            qualificationRate: x.qualificationRate != null ? x.qualificationRate : '',
            resultText: resultText,
            result: result,
            remark: x.remark || ''
          };
        }
      } catch (e) {
        console.error('生产质检详情加载失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '生产质检详情加载失败');
      } finally {
        this.detail.loading = false;
      }
    },
    onInspect(row) {
      const id = row && row.id ? String(row.id) : '';
      if (!id) {
        this.$message.warning('缺少质检ID，无法进入检验');
        return;
      }
      this.$router.push({ name: 'QualityDetail', params: { id } });
    },
    onReview(row) {
      const id = row && row.id ? String(row.id) : '';
      if (!id) {
        this.$message.warning('缺少质检ID，无法进入审核');
        return;
      }
      this.$router.push({ name: 'QualityDetail', params: { id }, query: { action: 'review' } });
    }
  }
};
</script>

<style scoped>
.quality-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.table-card { margin-top: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.nowrap-cell { white-space: nowrap; }
.w-56 { width: 14rem; }
.w-40 { width: 10rem; }
.ml-auto { margin-left: auto; }
.flex { display: flex; }
.flex-wrap { flex-wrap: wrap; }
.gap-2 { gap: 0.5rem; }
.items-center { align-items: center; }
.p-2 { padding: 0.5rem; }
.p-6 { padding: 1.5rem; }
.link-btn { color: #409EFF; }
</style>