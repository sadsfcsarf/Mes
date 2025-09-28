<template>
  <div class="process-page">
    <el-card class="toolbar" shadow="never">
      <div class="flex items-center gap-3">
        <el-input v-model="query.code" placeholder="工序编号" clearable class="w-40" />
        <el-input v-model="query.name" placeholder="工序名称" clearable class="w-60" />
        <el-select v-model="query.status" placeholder="状态" clearable class="w-40">
          <el-option label="全部" value="" />
          <el-option label="启用" value="enabled" />
          <el-option label="停用" value="disabled" />
        </el-select>
        <el-button type="primary" :loading="loading" @click="onSearch">筛选</el-button>
        <el-button :disabled="loading" @click="onReset">重置</el-button>
        <el-button :disabled="loading" @click="onExport">导出</el-button>
        <el-button type="success" :disabled="loading" @click="onCreate">新建</el-button>
        <el-button type="danger" :disabled="loading || selection.length===0" @click="onBatchDelete">删除</el-button>
      </div>
    </el-card>

    <el-card class="table-card" shadow="hover">
      <div v-loading="loading">
        <el-table :data="rows" border stripe @selection-change="onSelectionChange">
          <el-table-column type="selection" width="48" />
          <el-table-column type="index" label="序号" width="70" />
          <el-table-column prop="code" label="工序编号" width="140" />
          <el-table-column prop="name" label="工序名称" min-width="160" />
          <el-table-column prop="defects" label="不良项目" min-width="200" />
          <el-table-column label="状态" width="160" align="center">
            <template slot-scope="scope">
              <div class="status-switch">
                <el-switch
                  v-model="scope.row.enabled"
                  active-color="#13ce66"
                  inactive-color="#ff4949"
                  @change="onToggleEnabled(scope.row)"
                >
                </el-switch>
                <span class="status-text">{{ scope.row.enabled ? '启用' : '停用' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="operator" label="操作人" width="140" />
          <el-table-column label="操作" width="160" fixed="right">
            <template slot-scope="scope">
              <el-button type="text" class="link-btn" @click="onEdit(scope.row)">查看编辑</el-button>
              <el-divider direction="vertical"></el-divider>
              <el-button type="text" class="link-btn" @click="onDelete(scope.row)">删除</el-button>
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

    <el-dialog title="工序信息" :visible.sync="edit.visible" width="600px">
      <el-form :model="edit.form" label-width="100px">
        <el-form-item label="工序编号">
          <el-input v-model="edit.form.code" placeholder="GX0001" />
        </el-form-item>
        <el-form-item label="工序名称">
          <el-input v-model="edit.form.name" placeholder="印刷/覆膜/切割" />
        </el-form-item>
        <el-form-item label="不良项目">
          <el-input v-model="edit.form.defects" type="textarea" :rows="3" placeholder="破损、尺寸偏差、污染..." />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="edit.form.enabled" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="edit.visible=false">取消</el-button>
        <el-button type="primary" :loading="edit.loading" @click="onSave">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'ProcessDefinition',
  metaInfo: { title: '工序定义' },
  data() {
    return {
      loading: false,
      query: { code: '', name: '', status: '' },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      edit: {
        visible: false,
        loading: false,
        form: { id: '', code: '', name: '', defects: '', enabled: true }
      }
    };
  },
  created() {
    this.fetch();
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
    onSelectionChange(list) { this.selection = list || []; },
    onSearch() { this.page.index = 1; this.fetch(); },
    onReset() { this.query = { code: '', name: '', status: '' }; this.page.index = 1; this.fetch(); },
    onExport() {
      const p = new URLSearchParams({
        code: this.query.code || '',
        name: this.query.name || '',
        status: this.query.status || '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/basic/processes/export?${p.toString()}`, '_blank');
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
          code: this.query.code || undefined,
          name: this.query.name || undefined,
          status: this.query.status || undefined
        };
        const res = await http.get('/basic/processes', { params });
        console.log('工序 API 响应:', res);
        
        const parsed = this.normalizePageData(res);
        const list = parsed.list;
        this.page.total = parsed.total;

        // 越界页码校正
        if (!this._fixingPage) {
          const maxPage = Math.max(1, Math.ceil((this.page.total || 0) / (this.page.size || 1)));
          if (this.page.index > maxPage) {
            this._fixingPage = true;
            this.page.index = maxPage;
            await this.fetch();
            this._fixingPage = false;
            return;
          }
        }
        
        console.log('工序最终列表数据:', list);
        this.rows = list.map(function(x) {
          return {
            id: x.id || '',
            code: x.code || '',
            name: x.name || '',
            defects: x.defects || x.defectItems || '',
            enabled: x.enabled !== false,
            operator: x.operator || x.updatedBy || ''
          };
        });
      } catch(e) {
        console.error('工序列表加载失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '工序列表加载失败');
      } finally {
        this.loading = false;
      }
    },
    onCreate() {
      this.edit.form = { id: '', code: '', name: '', defects: '', enabled: true };
      this.edit.visible = true;
    },
    onEdit(row) {
      this.edit.form = {
        id: row.id || '',
        code: row.code || '',
        name: row.name || '',
        defects: row.defects || '',
        enabled: row.enabled !== false
      };
      this.edit.visible = true;
    },
    async onSave() {
      this.edit.loading = true;
      try {
        const f = this.edit.form;
        const payload = { code: f.code, name: f.name, defects: f.defects, enabled: f.enabled };
        if (f.id) {
          await http.put('/basic/processes/' + f.id, payload);
          this.$message.success('已更新工序');
        } else {
          await http.post('/basic/processes', payload);
          this.$message.success('已新增工序');
        }
        this.edit.visible = false;
        this.fetch();
      } catch(e) {
        console.error('保存工序失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '保存失败');
      } finally {
        this.edit.loading = false;
      }
    },
    async onDelete(row) {
      try {
        await this.$confirm('确定删除该工序吗？', '提示', { type: 'warning' });
        await http.delete('/basic/processes/' + (row.id || ''));
        this.$message.success('已删除');
        this.fetch();
      } catch(e) {
        if (e !== 'cancel') {
          console.error('删除工序失败', e);
          this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '删除失败');
        }
      }
    },
    async onBatchDelete() {
      try {
        if (this.selection.length === 0) {
          this.$message.warning('请先选择要删除的工序');
          return;
        }
        
        const ids = this.selection.map(x => Number(x.id)).filter(id => Number.isInteger(id) && id > 0);
        if (ids.length === 0) {
          this.$message.error('选择的工序数据无效');
          return;
        }
        
        // 显示详细的确认信息
        const processNames = this.selection.map(x => x.name || x.code || '未知').join('、');
        await this.$confirm(
          `确定要删除以下 ${ids.length} 个工序吗？
${processNames}

删除后不可恢复，请谨慎操作！`, 
          '批量删除确认', 
          { 
            type: 'warning',
            confirmButtonText: '确定删除',
            cancelButtonText: '取消',
            dangerouslyUseHTMLString: false
          }
        );
        
        console.log('批量删除工序，IDs:', ids);
        await http.post('/basic/processes/batch-delete', { ids });
        this.$message.success(`已成功删除 ${ids.length} 个工序`);
        
        // 清空选择状态
        this.selection = [];
        this.$refs.table && this.$refs.table.clearSelection();
        this.fetch();
      } catch(e) {
        if (e !== 'cancel') {
          console.error('批量删除失败', e);
          this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '批量删除失败');
        }
      }
    },
    async onToggleEnabled(row) {
      try {
        await http.put('/basic/processes/' + (row.id || '') + '/enabled', { enabled: !!row.enabled });
        this.$message.success('状态已更新');
      } catch(e) {
        console.error('更新启停状态失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '更新失败');
        row.enabled = !row.enabled;
      }
    }
  }
};
</script>

<style scoped>
.process-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.table-card { margin-top: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.w-40 { width: 10rem; }
.w-60 { width: 15rem; }
.link-btn { padding: 0; }

.status-switch {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.status-text {
  font-size: 12px;
  color: #606266;
  min-width: 28px;
  text-align: center;
}
</style>