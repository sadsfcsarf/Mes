<template>
  <div>
    <el-card>
      <div slot="header" class="panel-header">
        <span>生产计划</span>
        <el-radio-group v-model="viewMode" size="small" style="margin-left:auto">
          <el-radio-button label="list">列表</el-radio-button>
          <el-radio-button label="board">看板</el-radio-button>
        </el-radio-group>
      </div>
      <el-row :gutter="12">
        <el-col :md="12" :sm="24">
          <el-card shadow="hover">
            <div slot="header">今日计划</div>
            <div class="placeholder">看板卡片占位</div>
          </el-card>
        </el-col>
        <el-col :md="12" :sm="24">
          <el-card shadow="hover">
            <div slot="header">本周计划</div>
            <div class="placeholder">看板卡片占位</div>
          </el-card>
        </el-col>
      </el-row>
      <el-alert v-if="error" type="error" :closable="false" :title="error" class="mb-2" />
      <el-form :inline="true" size="small" class="filters">
        <el-form-item label="时间">
          <el-date-picker v-model="range" type="daterange" start-placeholder="开始" end-placeholder="结束" />
        </el-form-item>
        <el-form-item label="产线">
          <el-select v-model="line" placeholder="选择产线" clearable>
            <el-option label="A线" value="A" />
            <el-option label="B线" value="B" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="status" placeholder="选择状态" clearable>
            <el-option label="进行中" value="RUNNING" />
            <el-option label="待启动" value="PENDING" />
            <el-option label="已完成" value="DONE" />
          </el-select>
        </el-form-item>
        <el-button type="primary" size="small" @click="onSearch">查询</el-button>
      </el-form>
      <!-- 看板视图 -->
      <div v-if="viewMode==='board'" class="board">
        <el-row :gutter="12">
          <el-col :md="12" :sm="24" v-for="item in boardItems" :key="item.no">
            <el-card shadow="hover" @click="onCardClick(item)" style="cursor:pointer">
              <div class="board-item">
                <div class="info">
                  <div class="title">{{ item.no }} · {{ item.line }}</div>
                  <div class="status">{{ item.status }}</div>
                </div>
                <div class="ring">
                  <svg width="64" height="64">
                    <circle cx="32" cy="32" r="28" stroke="#e6e8ef" stroke-width="6" fill="none"></circle>
                    <circle cx="32" cy="32" r="28"
                      :stroke="item.ringColor" stroke-width="6" fill="none"
                      :stroke-dasharray="item.circumference" :stroke-dashoffset="item.offset"
                      stroke-linecap="round" transform="rotate(-90 32 32)"></circle>
                  </svg>
                  <div class="ring-text">{{ item.progress }}%</div>
                </div>
              </div>
              <div class="gantt">
                <div class="bar" :style="{ left: item.barLeft, width: item.barWidth }"></div>
              </div>
            </el-card>
          </el-col>
        </el-row>
      </div>
      <!-- 列表视图 -->
      <el-table v-show="viewMode==='list'" v-loading="loading" :data="rows" stripe style="width: 100%; margin-top: 12px;" @row-click="onRowClick">
        <el-table-column prop="no" label="计划编号" />
        <el-table-column prop="line" label="产线" />
        <el-table-column prop="status" label="状态" />
        <el-table-column prop="start" label="开始" />
        <el-table-column prop="end" label="结束" />
      </el-table>
      <div v-show="viewMode==='list'" style="display:flex;justify-content:flex-end;margin-top:10px">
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
      <!-- 计划详情弹窗 -->
      <el-dialog :visible.sync="detailVisible" title="计划详情" width="560px">
        <div v-if="detailLoading" style="display:flex;align-items:center;justify-content:center;height:160px">
          <i class="el-icon-loading" style="font-size:20px"></i>
        </div>
        <template v-else>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="计划编号">{{ detail.no }}</el-descriptions-item>
            <el-descriptions-item label="产线">{{ detail.line }}</el-descriptions-item>
            <el-descriptions-item label="状态">{{ detail.status }}</el-descriptions-item>
            <el-descriptions-item label="开始">{{ detail.start }}</el-descriptions-item>
            <el-descriptions-item label="结束">{{ detail.end }}</el-descriptions-item>
            <el-descriptions-item label="进度">{{ detail.progress != null ? detail.progress + '%' : '-' }}</el-descriptions-item>
          </el-descriptions>
        </template>
        <span slot="footer" class="dialog-footer">
          <el-button @click="detailVisible=false">关闭</el-button>
        </span>
      </el-dialog>
    </el-card>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'Plans',
  metaInfo: { title: '生产计划' },
  data() {
    return {
      loading: false,
      error: '',
      rows: [],
      page: 1,
      size: 20,
      total: 0,
      range: '',
      line: '',
      status: '',
      viewMode: 'list',
      detailVisible: false,
      detailLoading: false,
      detail: {}
    };
  },
  created() {
    this.load();
  },
  computed: {
    boardItems() {
      const R = 28;
      const C = Math.round(2 * Math.PI * R);
      return (Array.isArray(this.rows) ? this.rows : []).map((r, idx) => {
        const no = r.no || r.planNo || r.code || '';
        const line = r.line || r.lineCode || '';
        const status = r.statusText || r.status || '';
        const pRaw = typeof r.progress === 'number' ? r.progress : 0;
        const p = Math.max(0, Math.min(100, Math.round(pRaw)));
        const offset = Math.round(C * (1 - p / 100));
        const ringColor =
          status === '进行中' || status === 'RUNNING' ? '#67C23A' :
          status === 'PENDING' ? '#E6A23C' :
          status === 'DONE' ? '#409EFF' : '#909399';
        // 简易甘特条（占位）：按索引分布宽度与位置
        const barLeft = (10 + (idx % 5) * 15) + '%';
        const barWidth = (30 + (p % 50)) + '%';
        return { no, line, status, progress: p, circumference: C, offset, ringColor, barLeft, barWidth };
      });
    }
  },
  methods: {
    buildParams() {
      const p = { page: this.page, size: this.size };
      if (Array.isArray(this.range) && this.range.length === 2) {
        p.start = this.range[0];
        p.end = this.range[1];
      }
      if (this.line) p.line = this.line;
      if (this.status) p.status = this.status;
      return p;
    },
    async load() {
      this.loading = true;
      this.error = '';
      try {
        const res = await http.get('/plans', { params: this.buildParams() });
        const d = res?.data?.data || {};
        const list = d.list || d.rows || [];
        this.rows = Array.isArray(list) ? list.map(r => ({
          no: r.no || r.planNo || r.code || '',
          line: r.line || r.lineCode || '',
          status: r.statusText || r.status || '',
          start: r.start || r.startTime || '',
          end: r.end || r.endTime || ''
        })) : [];
        this.total = d.total != null ? d.total : (d.count != null ? d.count : this.rows.length);
      } catch (e) {
        this.error = e?.response?.data?.message || e.message || '生产计划加载失败';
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
    onRowClick(row) {
      const no = row && (row.no || row.planNo || row.code);
      if (!no) { this.$message.info('无法识别计划编号'); return; }
      this.loadPlanDetail(no);
    },
    onCardClick(item) {
      const no = item && item.no;
      if (!no) { this.$message.info('无法识别计划编号'); return; }
      this.loadPlanDetail(no);
    },
    async loadPlanDetail(no) {
      this.detailVisible = true;
      this.detailLoading = true;
      this.detail = {};
      try {
        const res = await http.get(`/plans/${encodeURIComponent(no)}`);
        const d = (res && res.data && res.data.data) || {};
        this.detail = {
          no: d.no || d.planNo || d.code || no,
          line: d.line || d.lineCode || '',
          status: d.statusText || d.status || '',
          start: d.start || d.startTime || '',
          end: d.end || d.endTime || '',
          progress: typeof d.progressPercent === 'number' ? Math.round(d.progressPercent) :
                    (typeof d.progress === 'number' ? Math.round(d.progress) : null)
        };
      } catch (e) {
        console.error('加载计划详情失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '加载计划详情失败');
      } finally {
        this.detailLoading = false;
      }
    }
  }
};
</script>

<style scoped>
.placeholder {
  height: 120px; border: 1px dashed rgba(31,142,250,0.3);
  display: flex; align-items: center; justify-content: center; color: #A9C7FF;
}
.mb-2 { margin-bottom: 8px; }
.filters { margin-bottom: 12px; }
.panel-header { display:flex; align-items:center; justify-content:space-between; }
.board-item { display:flex; align-items:center; justify-content:space-between; }
.board-item .info .title { font-weight:600; color:#1f2d3d; }
.board-item .info .status { color:#667085; font-size:12px; }
.ring { position: relative; width: 64px; height: 64px; }
.ring-text { position:absolute; inset:0; display:flex; align-items:center; justify-content:center; font-size:12px; color:#344054; }
.gantt { position: relative; height: 12px; background:#f5f7fb; border:1px solid #e6e8ef; border-radius:6px; margin-top:8px; }
.gantt .bar { position:absolute; top:0; height:100%; background:#3b82f6; border-radius:6px; }
.mb-2 { margin-bottom: 8px; }
.filters { margin-bottom: 12px; }
</style>