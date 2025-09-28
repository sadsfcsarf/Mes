<template>
  <div class="quality-detail">
    <el-card class="header-card" shadow="hover" v-if="mode!=='review'">
      <div class="top">
        <div>
          <div class="title">质检详情</div>
          <div class="sub">工单：{{ detail.orderNo }} · 料号：{{ detail.modelNo }} · 品名：{{ detail.productName }}</div>
        </div>
        <div class="actions">
          <el-button @click="$router.back()">返回</el-button>
          <el-button type="primary" v-if="mode==='inspect'">开始检验</el-button>
        </div>
      </div>
      <el-alert
        v-if="error"
        type="error"
        :closable="false"
        class="mt-2"
        :title="error"
      />
    </el-card>

    <el-card class="mt-2" shadow="never" v-if="mode==='review'">
      <div slot="header">审核操作</div>
      <div class="flex items-center gap-2">
        <el-select v-model="review.result" placeholder="请选择审核状态" class="w-40">
          <el-option label="已检验" value="qualified" />
          <el-option label="不合格" value="unqualified" />
          <el-option label="待检验" value="pending" />
        </el-select>
        <el-input v-model="review.remark" placeholder="填写审核备注" class="flex-1" />
        <el-button type="primary" :loading="submitting" @click="onSubmitReview">确认审核</el-button>
      </div>
    </el-card>

    <el-row v-if="mode!=='review'" :gutter="16" class="mt-2">
      <el-col :md="12" :sm="24">
        <el-card shadow="never">
          <div slot="header">基础信息</div>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="工单号">{{ detail.orderNo }}</el-descriptions-item>
            <el-descriptions-item label="料号">{{ detail.modelNo }}</el-descriptions-item>
            <el-descriptions-item label="品名">{{ detail.productName }}</el-descriptions-item>
            <el-descriptions-item label="操作人">{{ detail.operator }}</el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ detail.createdAt }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag v-if="detail.status==='pending'" type="warning">待检验</el-tag>
              <el-tag v-else-if="detail.status==='passed'" type="success">已检验</el-tag>
              <el-tag v-else type="danger">不合格</el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>

      <el-col :md="12" :sm="24">
        <el-card shadow="never">
          <div slot="header">检验统计</div>
          <el-row :gutter="8">
            <el-col :span="8">
              <div class="kpi">
                <div class="kpi-title">产出数量</div>
                <div class="kpi-value">{{ detail.qtyOut }}</div>
              </div>
            </el-col>
            <el-col :span="8">
              <div class="kpi">
                <div class="kpi-title">合格数</div>
                <div class="kpi-value">{{ detail.qtyPass }}</div>
              </div>
            </el-col>
            <el-col :span="8">
              <div class="kpi">
                <div class="kpi-title">不合格数</div>
                <div class="kpi-value">{{ detail.qtyFail }}</div>
              </div>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
    </el-row>

    <el-card v-if="mode!=='review'" class="mt-2" shadow="hover" v-loading="loadingDefects">
      <div slot="header">缺陷记录</div>
      <el-table :data="defects" border stripe>
        <el-table-column type="index" width="60" label="序号"></el-table-column>
        <el-table-column prop="code" label="缺陷代码" width="120"></el-table-column>
        <el-table-column prop="desc" label="缺陷描述" min-width="180"></el-table-column>
        <el-table-column prop="qty" label="数量" width="100"></el-table-column>
        <el-table-column prop="level" label="等级" width="100">
          <template slot-scope="scope">
            <el-tag v-if="scope.row.level==='critical'" type="danger">严重</el-tag>
            <el-tag v-else-if="scope.row.level==='major'" type="warning">较重</el-tag>
            <el-tag v-else type="info">一般</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="记录时间" min-width="160"></el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'QualityDetail',
  metaInfo: { title: '质检详情' },
  data() {
    return {
      id: '',
      mode: '',
      loading: false,
      error: '',
      detail: {
        orderNo: '',
        modelNo: '',
        productName: '',
        operator: '',
        createdAt: '',
        status: 'pending',
        qtyOut: 0,
        qtyPass: 0,
        qtyFail: 0
      },
      review: { result: 'qualified', remark: '' },
      submitting: false,
      loadingDefects: false,
      defects: []
    };
  },
  created() {
    this.id = this.$route.params.id || '';
    this.mode = this.$route.query.mode || this.$route.query.action || '';
    this.fetchDetail();
    this.fetchDefects();
  },
  methods: {
    async fetchDetail() {
      this.loading = true;
      this.error = '';
      try {
        const res = await http.get(`/quality/production-inspection/${encodeURIComponent(this.id)}`);
        const d = (res && res.data) ? res.data : {};
        this.detail = {
          orderNo: d.workOrder || this.id,
          modelNo: d.productCode || '',
          productName: d.productName || '',
          operator: d.inspector || '',
          createdAt: d.createdAt || d.inspectionDate || '',
          status: d.result || 'pending',
          qtyOut: d.sampleQuantity != null ? d.sampleQuantity : 0,
          qtyPass: d.qualifiedQuantity != null ? d.qualifiedQuantity : 0,
          qtyFail: d.defectQuantity != null ? d.defectQuantity : 0
        };
      } catch (e) {
        console.error('质检详情加载失败', e);
        this.error = e?.response?.data?.message || e.message || '质检详情加载失败';
      } finally {
        this.loading = false;
      }
    },
    async fetchDefects() {
      this.loadingDefects = true;
      try {
        const res = await http.get(`/quality/production-inspection/${encodeURIComponent(this.id)}/defects`);
        const list = (res && res.data) ? res.data : [];
        this.defects = Array.isArray(list) ? list.map(x => ({
          code: x.code || '',
          desc: x.description || x.desc || '',
          qty: x.quantity != null ? x.quantity : (x.qty != null ? x.qty : 0),
          level: x.level || 'minor',
          createdAt: x.recordTime || x.createdAt || ''
        })) : [];
      } catch (e) {
        console.error('缺陷记录加载失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '缺陷记录加载失败');
      } finally {
        this.loadingDefects = false;
      }
    },
    async onSubmitReview() {
      const id = this.id;
      if (!id) {
        this.$message.error('缺少质检ID');
        return;
      }
      const payload = {
        result: this.review.result || 'qualified',
        remark: this.review.remark || ''
      };
      this.submitting = true;
      try {
        await http.put(`/quality/production-inspection/${encodeURIComponent(id)}`, payload);
        this.$message.success('审核已提交');
        // 刷新详情
        await this.fetchDetail();
      } catch (e) {
        console.error('审核提交失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '审核提交失败');
      } finally {
        this.submitting = false;
      }
    }
  }
};
</script>

<style scoped>
.quality-detail { color: #1f2d3d; }
.header-card .top { display: flex; justify-content: space-between; align-items: center; }
.title { font-size: 18px; font-weight: 600; color: #344054; }
.sub { font-size: 12px; color: #667085; }
.mt-2 { margin-top: 12px; }
.kpi { text-align: center; padding: 8px 0; }
.kpi-title { font-size: 12px; color: #667085; }
.kpi-value { font-size: 20px; font-weight: 700; color: #1f2d3d; }
</style>