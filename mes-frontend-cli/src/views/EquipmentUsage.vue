<template>
  <div class="usage-page">
    <el-card class="toolbar" shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="工具" name="tools" />
        <el-tab-pane label="设备" name="devices" />
      </el-tabs>

      <el-row :gutter="12" class="mt-2">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.code" :placeholder="activeTab==='tools' ? '工具编号' : '设备编号'" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.name" :placeholder="activeTab==='tools' ? '工具名称' : '设备名称'" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.type" placeholder="入库类型" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="使用入库" value="use_in"></el-option>
            <el-option label="维修入库" value="repair_in"></el-option>
            <el-option label="报废入库" value="scrap_in"></el-option>
            <el-option label="使用出库" value="use_out"></el-option>
            <el-option label="维修出库" value="repair_out"></el-option>
          </el-select>
        </el-col>
        <el-col :md="6" :sm="12">
          <el-date-picker
            v-model="query.range"
            type="daterange"
            value-format="yyyy-MM-dd"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            class="w-full"
          />
        </el-col>
      </el-row>
      <el-row :gutter="12" class="mt-2">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.receiver" placeholder="领用人" clearable />
        </el-col>
        <el-col :md="6" :sm="12" class="actions">
          <el-button type="primary" @click="onSearch" :loading="loading">筛选</el-button>
          <el-button @click="onReset" :disabled="loading">重置</el-button>
          <el-button @click="onExport" :disabled="loading">导出</el-button>
        </el-col>
      </el-row>
    </el-card>

    <el-card class="table-card" shadow="hover" v-loading="loading">
      <div class="table-actions">
        <el-button type="primary" icon="el-icon-plus" @click="onCreate">新建</el-button>
        <el-button type="danger" icon="el-icon-delete" :disabled="!hasSelection" @click="onBatchDelete">删除</el-button>
      </div>

      <el-table :data="rows" border stripe @selection-change="onSelectionChange">
        <el-table-column type="selection" width="48" />
        <el-table-column type="index" label="序号" width="80" />
        <el-table-column prop="createdAt" label="创建时间" min-width="160" />
        <el-table-column prop="ioDate" label="入库/出库日期" min-width="140" />
        <el-table-column prop="typeText" label="入库类型" width="120" />

        <template v-if="activeTab==='tools'">
          <el-table-column prop="name" label="工具名称" min-width="160" />
          <el-table-column prop="model" label="工具型号" width="120" />
        </template>
        <template v-else>
          <el-table-column prop="name" label="设备名称" min-width="160" />
          <el-table-column prop="model" label="设备型号" width="120" />
        </template>

        <el-table-column prop="receiver" label="领用人" width="120" />
        <el-table-column prop="operator" label="操作人" width="120" />

        <el-table-column label="操作" width="180" fixed="right">
          <template slot-scope="scope">
            <el-link type="primary" :underline="false" @click="onView(scope.row)">查看编辑</el-link>
            <el-divider direction="vertical"></el-divider>
            <el-popconfirm title="确认删除该记录？" @confirm="onDelete(scope.row)" confirm-button-text="确定" cancel-button-text="取消">
              <el-link slot="reference" :underline="false">删除</el-link>
            </el-popconfirm>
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
    </el-card>

    <!-- 新建使用记录弹窗 -->
    <el-dialog title="新建使用记录" :visible.sync="create.visible" width="520px">
      <el-form :model="create.form" label-width="120px">
        <el-form-item :label="activeTab==='tools' ? '工具名称' : '设备名称'" required>
          <el-input v-model="create.form.name" :placeholder="activeTab==='tools' ? '请输入工具名称' : '请输入设备名称'" class="w-full" />
        </el-form-item>
        <el-form-item label="入库类型" required>
          <el-select v-model="create.form.type" placeholder="请选择" class="w-full">
            <el-option label="使用入库" value="use_in" />
            <el-option label="维修入库" value="repair_in" />
            <el-option label="报废入库" value="scrap_in" />
            <el-option label="使用出库" value="use_out" />
            <el-option label="维修出库" value="repair_out" />
          </el-select>
        </el-form-item>
        <el-form-item label="领用人" required>
          <el-input v-model="create.form.receiver" placeholder="请输入领用人姓名" class="w-full" />
        </el-form-item>
        <el-form-item label="入库/出库日期" required>
          <el-date-picker v-model="create.form.ioDate" type="date" value-format="yyyy-MM-dd" class="w-full" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="create.form.remark" type="textarea" :rows="3" placeholder="请输入备注信息" />
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="create.visible=false">取消</el-button>
        <el-button type="primary" :loading="create.loading" @click="saveCreate">保存</el-button>
      </span>
    </el-dialog>

    <!-- 查看编辑使用记录弹窗 -->
    <el-dialog :title="edit.isView ? '查看使用记录' : '编辑使用记录'" :visible.sync="edit.visible" width="520px">
      <el-form :model="edit.form" label-width="120px">
        <el-form-item :label="activeTab==='tools' ? '工具编号' : '设备编号'">
          <el-input v-model="edit.form.code" :disabled="true" />
        </el-form-item>
        <el-form-item :label="activeTab==='tools' ? '工具名称' : '设备名称'">
          <el-input v-model="edit.form.name" :disabled="edit.isView" />
        </el-form-item>
        <el-form-item label="入库类型">
          <el-select v-model="edit.form.type" :disabled="edit.isView" class="w-full">
            <el-option label="使用入库" value="use_in" />
            <el-option label="维修入库" value="repair_in" />
            <el-option label="报废入库" value="scrap_in" />
            <el-option label="使用出库" value="use_out" />
            <el-option label="维修出库" value="repair_out" />
          </el-select>
        </el-form-item>
        <el-form-item label="领用人">
          <el-input v-model="edit.form.receiver" :disabled="edit.isView" />
        </el-form-item>
        <el-form-item label="操作人">
          <el-input v-model="edit.form.operator" :disabled="edit.isView" />
        </el-form-item>
        <el-form-item label="入库/出库日期">
          <el-date-picker 
            v-model="edit.form.ioDate" 
            type="date" 
            value-format="yyyy-MM-dd" 
            :disabled="edit.isView"
            class="w-full" 
          />
        </el-form-item>
        <el-form-item label="创建时间">
          <el-input v-model="edit.form.createdAt" :disabled="true" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input 
            v-model="edit.form.remark" 
            type="textarea" 
            :rows="3" 
            :disabled="edit.isView"
            placeholder="请输入备注信息" 
          />
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="edit.visible=false">{{ edit.isView ? '关闭' : '取消' }}</el-button>
        <el-button v-if="!edit.isView" type="primary" :loading="edit.loading" @click="saveEdit">保存</el-button>
        <el-button v-if="edit.isView" type="primary" @click="switchToEdit">编辑</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'EquipmentUsage',
  metaInfo: { title: '使用记录' },
  data() {
    return {
      activeTab: 'tools',
      loading: false,
      query: { code: '', name: '', type: '', range: [], receiver: '' },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      create: { visible: false, loading: false, form: { name: '', type: '', receiver: '', ioDate: '', remark: '' } },
      edit: { 
        visible: false, 
        loading: false, 
        isView: true,
        form: { 
          id: '', 
          code: '', 
          name: '', 
          type: '', 
          receiver: '', 
          operator: '', 
          ioDate: '', 
          createdAt: '', 
          remark: '' 
        } 
      }
    };
  },
  watch: {
    activeTab(newTab, oldTab) {
      console.log('标签页切换:', oldTab, '->', newTab);
      this.page.index = 1;
      this.rows = []; // 清空当前数据
      this.fetch();
    }
  },
  created() {
    this.fetch();
  },
  computed: {
    hasSelection() {
      return this.selection.length > 0;
    }
  },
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
    onSearch() {
      this.page.index = 1;
      this.fetch();
    },
    onReset() {
      this.query = { code: '', name: '', type: '', range: [], receiver: '' };
      this.page.index = 1;
      this.fetch();
    },
    onExport() {
      const base = this.activeTab === 'tools' ? '/equipment/tools/usage-records/export' : '/equipment/devices/usage/export';
      const p = new URLSearchParams({
        code: this.query.code || '',
        name: this.query.name || '',
        type: this.query.type || '',
        receiver: this.query.receiver || '',
        startDate: Array.isArray(this.query.range) && this.query.range[0] ? this.query.range[0] : '',
        endDate: Array.isArray(this.query.range) && this.query.range[1] ? this.query.range[1] : '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`${base}?${p.toString()}`, '_blank');
    },
    onCreate() {
      this.create.form = { name: '', type: '', receiver: '', ioDate: '', remark: '' };
      this.create.visible = true;
    },
    saveCreate() {
      this.create.loading = true;
      const base = this.activeTab === 'tools' ? '/equipment/tools/usage-records' : '/equipment/devices/usage';
      const payload = Object.assign({}, this.create.form);
      http.post(base, payload)
        .then(() => {
          this.$message.success('保存成功');
          this.create.visible = false;
          this.create.loading = false;
          this.fetch();
        })
        .catch(e => {
          this.create.loading = false;
          console.error('保存失败', e);
          this.$message.error(e?.response?.data?.message || e.message || '保存失败');
        });
    },
    async onView(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少记录标识');
      
      // 先请求详情数据再填充表单
      try {
        const base = this.activeTab === 'tools' ? '/equipment/tools/usage-records' : '/equipment/devices/usage';
        const res = await http.get(`${base}/${id}`);
        const d = (res && res.data) ? (res.data.data || res.data) : row;

        this.edit.form = {
          id: (d.id ?? row.id) || '',
          code: d.code ?? row.code ?? id,
          name: d.name ?? row.name ?? '',
          type: d.type ?? row.type ?? '',
          receiver: d.receiver ?? row.receiver ?? '',
          operator: d.operator ?? row.operator ?? '',
          ioDate: this.formatDateForInput(d.ioDate ?? row.ioDate),
          createdAt: d.createdAt ?? row.createdAt ?? '',
          remark: d.remark ?? row.remark ?? ''
        };
      } catch (e) {
        // 回退到表格行数据
        this.edit.form = {
          id: row.id || '',
          code: row.code || id,
          name: row.name || '',
          type: row.type || '',
          receiver: row.receiver || '',
          operator: row.operator || '',
          ioDate: this.formatDateForInput(row.ioDate),
          createdAt: row.createdAt || '',
          remark: row.remark || ''
        };
      }
      
      this.edit.isView = true;
      this.edit.visible = true;
    },
    switchToEdit() {
      this.edit.isView = false;
    },
    saveEdit() {
      this.edit.loading = true;
      const base = this.activeTab === 'tools' ? '/equipment/tools/usage-records' : '/equipment/devices/usage';
      const payload = {
        id: this.edit.form.id,
        name: this.edit.form.name,
        type: this.edit.form.type,
        receiver: this.edit.form.receiver,
        operator: this.edit.form.operator,
        ioDate: this.edit.form.ioDate,
        remark: this.edit.form.remark
      };
      
      http.put(`${base}/${this.edit.form.id}`, payload)
        .then(() => {
          this.$message.success('更新成功');
          this.edit.visible = false;
          this.edit.loading = false;
          this.fetch();
        })
        .catch(e => {
          this.edit.loading = false;
          console.error('更新失败', e);
          this.$message.error(e?.response?.data?.message || e.message || '更新失败');
        });
    },
    onDelete(row) {
      const base = this.activeTab === 'tools' ? '/equipment/tools/usage-records' : '/equipment/devices/usage';
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少记录标识');
      http.delete(`${base}/${encodeURIComponent(id)}`).then(() => {
        this.$message.success('删除成功');
        this.fetch();
      }).catch(e => {
        console.error('删除失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '删除失败');
      });
    },
    onBatchDelete() {
      if (!this.hasSelection) return;
      const base = this.activeTab === 'tools' ? '/equipment/tools/usage-records/batch-delete' : '/equipment/devices/usage/batch-delete';
      const ids = this.selection.map(r => r.id || r.code).filter(Boolean);
      http.post(base, { ids }).then(() => {
        this.$message.success('批量删除成功');
        this.fetch();
      }).catch(e => {
        console.error('批量删除失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '批量删除失败');
      });
    },
    onSelectionChange(list) {
      this.selection = list || [];
    },
    onPageChange(p) {
      this.page.index = p;
      this.fetch();
    },
    onPageSizeChange(sz) {
      this.page.size = sz;
      this.page.index = 1;
      this.fetch();
    },
    async fetch() {
      console.log('开始fetch，当前标签页:', this.activeTab);
      this.loading = true;
      this.rows = [];
      try {
        const base = this.activeTab === 'tools' ? '/equipment/tools/usage-records' : '/equipment/devices/usage';
        console.log('API路径:', base);
        const params = {
          page: this.page.index,
          size: this.page.size,
          code: this.query.code || undefined,
          name: this.query.name || undefined,
          type: this.query.type || undefined,
          receiver: this.query.receiver || undefined,
          startDate: Array.isArray(this.query.range) && this.query.range[0] ? this.query.range[0] : undefined,
          endDate: Array.isArray(this.query.range) && this.query.range[1] ? this.query.range[1] : undefined
        };
        console.log('请求参数:', params);
        const res = await http.get(base, { params });
        console.log('API响应数据:', res);
        
        // 处理不同的响应格式
        const parsed = this.normalizePageData(res);
        const data = (res && res.data && res.data.data) ? res.data.data : (res && res.data ? res.data : {});
        const list = parsed.list;
        
        console.log('解析后的数据:', { data, list });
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

        this.rows = list.map(x => ({
          id: x.id || x.code || '',
          createdAt: this.formatDateTime(x.createdAt || x.created_at),
          ioDate: this.formatDate(x.ioDate || x.date || x.io_date),
          typeText: x.typeText || this.typeMap(x.type),
          name: x.name || '',
          model: x.model || '',
          receiver: x.receiver || '',
          operator: x.operator || ''
        }));
      } catch (e) {
        console.error('使用记录加载失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '使用记录加载失败');
      } finally {
        this.loading = false;
      }
    },
    typeMap(t) {
      if (t === 'use_in') return '使用入库';
      if (t === 'repair_in') return '维修入库';
      if (t === 'scrap_in') return '报废入库';
      if (t === 'use_out') return '使用出库';
      if (t === 'repair_out') return '维修出库';
      return '';
    },
    formatDateTime(dateStr) {
      if (!dateStr) return '';
      try {
        const date = new Date(dateStr);
        return date.toLocaleString('zh-CN', {
          year: 'numeric',
          month: '2-digit',
          day: '2-digit',
          hour: '2-digit',
          minute: '2-digit',
          second: '2-digit'
        });
      } catch (e) {
        return dateStr;
      }
    },
    formatDate(dateStr) {
      if (!dateStr) return '';
      try {
        const date = new Date(dateStr);
        return date.toLocaleDateString('zh-CN', {
          year: 'numeric',
          month: '2-digit',
          day: '2-digit'
        });
      } catch (e) {
        return dateStr;
      }
    },
    formatDateForInput(dateStr) {
      if (!dateStr) return '';
      try {
        const date = new Date(dateStr);
        const year = date.getFullYear();
        const month = String(date.getMonth() + 1).padStart(2, '0');
        const day = String(date.getDate()).padStart(2, '0');
        return `${year}-${month}-${day}`;
      } catch (e) {
        return dateStr;
      }
    }
  }
};
</script>

<style scoped>
.usage-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.mt-2 { margin-top: 12px; }
.actions { display: flex; gap: 8px; }
.table-card { margin-top: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
</style>