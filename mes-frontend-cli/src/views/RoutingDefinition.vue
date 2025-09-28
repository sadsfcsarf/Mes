<template>
  <div class="routing-page">
    <el-card class="toolbar" shadow="never">
      <div class="flex items-center gap-3">
        <el-input v-model="query.code" placeholder="工艺编号" clearable class="w-40" />
        <el-input v-model="query.name" placeholder="工艺名称" clearable class="w-60" />
        <el-select v-model="query.status" placeholder="状态" clearable class="w-40">
          <el-option label="全部" value="" />
          <el-option label="启用" value="enabled" />
          <el-option label="停用" value="disabled" />
        </el-select>
        <el-select v-model="query.reportMode" placeholder="报工方式" clearable class="w-40">
          <el-option label="全部" value="" />
          <el-option label="按工序顺序" value="ordered" />
          <el-option label="不按工序顺序" value="unordered" />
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
          <el-table-column prop="code" label="工艺编号" width="140" />
          <el-table-column prop="name" label="工艺名称" min-width="160" />
          <el-table-column label="工艺路线" min-width="360">
            <template slot-scope="scope">
              <div class="route-steps">
                <div v-for="(s, i) in (scope.row.steps || [])" :key="(s.id || i)" class="route-item">
                  <div class="step">
                    <span class="num">{{ i + 1 }}</span>
                    <span class="label">{{ s.name || s }}</span>
                  </div>
                  <div v-if="i < (scope.row.steps.length - 1)" class="sep">—</div>
                </div>
                <span v-if="!scope.row.steps || scope.row.steps.length===0" class="text-muted">未配置</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="reportModeText" label="报工方式" width="140" />
          <el-table-column label="状态" width="160">
            <template slot-scope="scope">
              <div class="switch-cell">
                <el-tag :type="scope.row.enabled ? 'success' : 'info'" disable-transitions>
                  {{ scope.row.enabled ? '启用' : '停用' }}
                </el-tag>
                <el-switch
                  v-model="scope.row.enabled"
                  @change="onToggleEnabled(scope.row)"
                />
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="operator" label="操作人" width="140" />
          <el-table-column label="操作" width="160" fixed="right">
            <template slot-scope="scope">
              <el-button type="text" class="link-btn" @click="onEdit(scope.row)">查看编辑</el-button>
              <el-divider direction="vertical"></el-divider>
              <el-button type="text" class="link-btn" @click="handleDelete(scope.row)">删除</el-button>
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

    <el-dialog title="工艺路线" :visible.sync="edit.visible" width="720px">
      <el-form :model="edit.form" label-width="100px">
        <el-form-item label="工艺编号">
          <el-input v-model="edit.form.code" placeholder="GY0001" />
        </el-form-item>
        <el-form-item label="工艺名称">
          <el-input v-model="edit.form.name" placeholder="工艺一/工艺二" />
        </el-form-item>
        <el-form-item label="报工方式">
          <el-select v-model="edit.form.reportMode" placeholder="请选择">
            <el-option label="按工序顺序" value="ordered" />
            <el-option label="不按工序顺序" value="unordered" />
          </el-select>
        </el-form-item>
        <el-form-item label="工艺路线">
          <div class="flex items-center gap-2">
            <el-input v-model="stepInput" placeholder="输入工序名称后点击添加" class="w-60" />
            <el-button @click="addStep">添加步骤</el-button>
            <el-button type="warning" @click="clearSteps">清空</el-button>
          </div>
          <div class="route-steps mt-2">
            <div v-for="(s, i) in edit.form.steps" :key="i" class="route-item">
              <div class="step editable">
                <span class="num">{{ i + 1 }}</span>
                <el-input v-model="edit.form.steps[i].name" placeholder="步骤名称" class="w-40" />
                <i class="el-icon-delete" style="cursor:pointer;color:#ff4d4f" @click="removeStep(i)"></i>
              </div>
              <div v-if="i < (edit.form.steps.length - 1)" class="sep">—</div>
            </div>
            <span v-if="edit.form.steps.length === 0" class="text-muted">尚未添加步骤</span>
          </div>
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
  name: 'RoutingDefinition',
  metaInfo: { title: '工艺路线' },
  data() {
    return {
      loading: false,
      query: { code: '', name: '', status: '', reportMode: '' },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      edit: {
        visible: false,
        loading: false,
        form: { id: '', code: '', name: '', reportMode: 'ordered', steps: [], enabled: true }
      },
      stepInput: ''
    };
  },
  created() { this.fetch(); },
  methods: {
    onSelectionChange(list) { this.selection = list || []; },
    onSearch() { 
      console.log('工艺路线筛选 - 筛选条件:', this.query);
      this.page.index = 1; 
      this.fetch(); 
    },
    onReset() { 
      this.query = { code: '', name: '', status: '', reportMode: '' }; 
      this.page.index = 1; 
      this.fetch(); 
    },
    onExport() {
      const p = new URLSearchParams({
        code: this.query.code || '',
        name: this.query.name || '',
        status: this.query.status || '',
        reportMode: this.query.reportMode || '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/routings/export?${p.toString()}`, '_blank');
    },
    onPageChange(p) { this.page.index = p; this.fetch(); },
    async fetch() {
      this.loading = true;
      this.rows = [];
      try {
        const params = {
          page: this.page.index,
          size: this.page.size,
          code: this.query.code || undefined,
          name: this.query.name || undefined,
          status: this.query.status || undefined,
          reportMode: this.query.reportMode || undefined
        };
        console.log('工艺路线筛选 - 请求参数:', params);
        const res = await http.get('/routings', { params });
        console.log('工艺路线筛选 - 响应数据:', res.data);
        const api = res && res.data ? res.data : {};
        const data = api.data || api; // 兼容ApiResponse包裹与未包裹
        const list = Array.isArray(data.items) ? data.items : (Array.isArray(api) ? api : []);
        this.page.total = data.total != null ? data.total : list.length;
        this.rows = list.map(function(x) {
          const steps = Array.isArray(x.steps) ? x.steps : [];
          return {
            id: x.id || '',
            code: x.code || '',
            name: x.name || '',
            steps: steps.map(function(s) {
              return typeof s === 'string' ? { name: s } : { name: s.name || '' };
            }),
            reportModeText: x.reportModeText || (x.reportMode === 'unordered' ? '不按工序顺序' : '按工序顺序'),
            enabled: x.enabled !== false,
            operator: x.operator || x.updatedBy || ''
          };
        });
      } catch(e) {
        console.error('工艺路线加载失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '工艺路线加载失败');
      } finally {
        this.loading = false;
      }
    },
    onCreate() {
      this.edit.form = { id: '', code: '', name: '', reportMode: 'ordered', steps: [], enabled: true };
      this.edit.visible = true;
    },
    onEdit(row) {
      this.edit.form = {
        id: row.id || '',
        code: row.code || '',
        name: row.name || '',
        reportMode: row.reportModeText === '不按工序顺序' ? 'unordered' : 'ordered',
        steps: (row.steps || []).map(function(s) { return { name: s.name || '' }; }),
        enabled: row.enabled !== false
      };
      this.edit.visible = true;
    },
    addStep() {
      const v = (this.stepInput || '').trim();
      if (!v) { this.$message.warning('请输入步骤名称'); return; }
      this.edit.form.steps.push({ name: v });
      this.stepInput = '';
    },
    clearSteps() { this.edit.form.steps = []; },
    removeStep(i) { this.edit.form.steps.splice(i, 1); },
    async onSave() {
      this.edit.loading = true;
      try {
        const f = this.edit.form;
        const payload = { code: f.code, name: f.name, reportMode: f.reportMode, steps: f.steps, enabled: f.enabled };
        if (f.id) {
          await http.put('/routings/' + f.id, payload);
          this.$message.success('已更新工艺路线');
        } else {
          await http.post('/routings', payload);
          this.$message.success('已新增工艺路线');
        }
        this.edit.visible = false;
        this.fetch();
      } catch(e) {
        console.error('保存工艺路线失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '保存失败');
      } finally {
        this.edit.loading = false;
      }
    },
    async handleDelete(row) {
      console.log('点击删除按钮，行数据:', row);
      try {
        await this.$confirm('确定删除该工艺路线吗？', '提示', { 
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning' 
        });
        console.log('用户确认删除，准备调用删除API');
        await this.onDelete(row);
      } catch(e) {
        if (e !== 'cancel') {
          console.error('删除确认失败', e);
        } else {
          console.log('用户取消删除');
        }
      }
    },
    async onDelete(row) {
      console.log('开始删除工艺路线，ID:', row.id);
      try {
        const deleteUrl = '/routings/' + (row.id || '');
        console.log('删除API URL:', deleteUrl);
        const response = await http.delete(deleteUrl);
        console.log('删除API响应:', response);
        
        // 检查删除是否真正成功
        const responseData = response && response.data ? response.data : {};
        console.log('删除响应数据:', responseData);
        
        if (responseData.success === false) {
          throw new Error(responseData.message || '删除失败');
        }
        
        // 立即从本地数据中移除该行
        const index = this.rows.findIndex(r => r.id === row.id);
        if (index > -1) {
          this.rows.splice(index, 1);
          this.page.total = Math.max(0, this.page.total - 1);
          console.log('已从本地数据移除，剩余数据:', this.rows.length);
        }
        
        this.$message.success('已删除');
        
        // 不自动刷新，避免重新加载模拟数据
        console.log('删除完成，不自动刷新以避免重新加载模拟数据');
      } catch(e) {
        console.error('删除工艺路线失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '删除失败');
        
        // 删除失败时恢复数据
        this.fetch();
      }
    },
    async onBatchDelete() {
      try {
        if (this.selection.length === 0) {
          this.$message.warning('请先选择要删除的工艺路线');
          return;
        }
        const selectedNames = this.selection.map(x => x.name || x.code).filter(Boolean);
        const confirmMessage = `确定要批量删除以下 ${this.selection.length} 个工艺路线吗？\n\n${selectedNames.join('\n')}\n\n此操作不可恢复！`;
        
        await this.$confirm(confirmMessage, '批量删除确认', { 
          type: 'warning',
          confirmButtonText: '确定删除',
          cancelButtonText: '取消',
          confirmButtonClass: 'el-button--danger'
        });
        const ids = this.selection.map(x => Number(x.id)).filter(id => Number.isInteger(id) && id > 0);
        console.log('批量删除IDs:', ids);
        
        const response = await http.post('/routings/batch-delete', { ids });
        console.log('批量删除API响应:', response);
        
        // 检查批量删除是否真正成功
        const responseData = response && response.data ? response.data : {};
        console.log('批量删除响应数据:', responseData);
        
        if (responseData.success === false) {
          throw new Error(responseData.message || '批量删除失败');
        }
        
        // 立即从本地数据中移除选中的行
        this.rows = this.rows.filter(row => !ids.includes(row.id));
        this.page.total = Math.max(0, this.page.total - ids.length);
        this.selection = []; // 清空选择
        console.log('已从本地数据移除批量删除项，剩余数据:', this.rows.length);
        
        this.$message.success(`成功删除 ${ids.length} 个工艺路线`);
        
        // 不自动刷新，避免重新加载模拟数据
        console.log('批量删除完成，不自动刷新以避免重新加载模拟数据');
      } catch(e) {
        if (e !== 'cancel') {
          console.error('批量删除失败', e);
          this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '批量删除失败');
          
          // 删除失败时恢复数据
          this.fetch();
        }
      }
    },
    async onToggleEnabled(row) {
      try {
        await http.put('/routings/' + (row.id || '') + '/enabled', { enabled: !!row.enabled });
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
.routing-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.table-card { margin-top: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.w-40 { width: 10rem; }
.w-60 { width: 15rem; }
.link-btn { padding: 0; }
.route-steps { display: flex; align-items: center; flex-wrap: nowrap; gap: 8px; }
.route-item { display: inline-flex; align-items: center; }
.step { display: inline-flex; align-items: center; gap: 6px; }
.step .num { display: inline-flex; align-items: center; justify-content: center; width: 26px; height: 26px; border-radius: 50%; border: 1px solid #1F8EFA; color: #1F8EFA; font-weight: 600; }
.step .label { color: #344054; white-space: nowrap; }
.sep { color: #9aa4b2; margin: 0 6px; }
.switch-cell { display: inline-flex; align-items: center; gap: 8px; white-space: nowrap; }
.mt-2 { margin-top: 12px; }
.editable .w-40 { width: 10rem; }
.text-muted { color: #9aa4b2; }
</style>