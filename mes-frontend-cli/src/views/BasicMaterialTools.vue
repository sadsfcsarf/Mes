<template>
  <div class="mt-page">
    <el-card class="toolbar" shadow="never">
      <el-row :gutter="12">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.code" placeholder="工具编号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.name" placeholder="工具名称" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.status" placeholder="状态" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="启用" value="enabled"></el-option>
            <el-option label="停用" value="disabled"></el-option>
          </el-select>
        </el-col>
      </el-row>
      <el-row :gutter="12" class="mt-2">
        <el-col :md="6" :sm="12">
          <el-select v-model="query.type" placeholder="工具类型" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="成品" value="finished"></el-option>
            <el-option label="半成品" value="semifinished"></el-option>
            <el-option label="原材料" value="raw"></el-option>
          </el-select>
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.category" placeholder="工具分类" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="包装" value="package"></el-option>
            <el-option label="标签" value="label"></el-option>
            <el-option label="配件" value="part"></el-option>
          </el-select>
        </el-col>
      </el-row>
      <div class="actions">
        <el-button type="primary" @click="onSearch" :loading="loading">筛选</el-button>
        <el-button @click="onReset" :disabled="loading">重置</el-button>
        <el-button @click="onExport" :disabled="loading">导出</el-button>
      </div>
    </el-card>

    <el-card class="table-card" shadow="hover" v-loading="loading">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="工具定义" name="materialTools"></el-tab-pane>
      </el-tabs>

      <div class="table-actions">
        <el-button type="primary" icon="el-icon-plus" @click="onCreate">新建</el-button>
        <el-button type="danger" icon="el-icon-delete" :disabled="!hasSelection" @click="onBatchDelete">删除</el-button>
      </div>

      <el-table :data="rows" border stripe @selection-change="onSelectionChange" ref="materialToolsTable">
        <el-table-column type="selection" width="48" :selectable="checkSelectable"></el-table-column>
        <el-table-column type="index" label="序号" width="60"></el-table-column>
        <el-table-column prop="code" label="编号" width="120"></el-table-column>
        <el-table-column prop="name" label="工具名称" min-width="140"></el-table-column>
        <el-table-column prop="model" label="工具型号" width="140"></el-table-column>
        <el-table-column prop="type" label="工具类型" width="100"></el-table-column>
        <el-table-column prop="category" label="工具分类" width="100"></el-table-column>
        <el-table-column prop="spec" label="规格/尺寸" width="140"></el-table-column>
        <el-table-column prop="unit" label="单位" width="80"></el-table-column>
        <el-table-column prop="billingUnit" label="对账单位" width="100"></el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="160" sortable></el-table-column>
        <el-table-column prop="enabled" label="状态" width="140" align="center">
          <template slot-scope="scope">
            <div class="status-switch-container">
              <span class="switch-label" :class="{active: !scope.row.enabled}">停用</span>
              <el-switch 
                v-model="scope.row.enabled" 
                @change="toggleEnable(scope.row, $event)" 
                active-color="#13ce66"
                inactive-color="#ff4949"
              >
              </el-switch>
              <span class="switch-label" :class="{active: scope.row.enabled}">启用</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template slot-scope="scope">
            <el-link type="primary" :underline="false" @click="onView(scope.row)">查看编辑</el-link>
            <el-divider direction="vertical"></el-divider>
            <el-popconfirm title="确认删除该工具?" @confirm="onDelete(scope.row)">
              <el-link slot="reference" type="danger" :underline="false">删除</el-link>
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

    <!-- 新建工具弹窗 -->
    <el-dialog title="新建工具" :visible.sync="create.visible" width="720px">
      <el-form :model="create.form" label-width="120px">
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="编号">
              <el-input v-model="create.form.code" placeholder="不输入则自动生成" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="工具名称">
              <el-input v-model="create.form.name" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="工具型号">
              <el-input v-model="create.form.model" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="规格/尺寸">
              <el-input v-model="create.form.spec" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="类型">
              <el-select v-model="create.form.type" placeholder="请选择" class="w-full">
                <el-option label="物料" value="material"></el-option>
                <el-option label="工具" value="tool"></el-option>
                <el-option label="消耗品" value="consumable"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="分类">
              <el-select v-model="create.form.category" placeholder="请选择" class="w-full">
                <el-option label="紧固件" value="紧固件"></el-option>
                <el-option label="切削工具" value="切削工具"></el-option>
                <el-option label="润滑剂" value="润滑剂"></el-option>
                <el-option label="焦接材料" value="焦接材料"></el-option>
                <el-option label="安全防护" value="安全防护"></el-option>
                <el-option label="电子元件" value="电子元件"></el-option>
                <el-option label="包装材料" value="包装材料"></el-option>
                <el-option label="清洁用品" value="清洁用品"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="单位">
              <el-input v-model="create.form.unit" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="对账单位">
              <el-input v-model="create.form.billingUnit" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="品牌">
              <el-input v-model="create.form.brand" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="客户料号">
              <el-input v-model="create.form.customerPartNo" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="备注">
          <el-input type="textarea" :rows="3" v-model="create.form.remark" />
        </el-form-item>
      </el-form>

      <span slot="footer" class="dialog-footer">
        <el-button @click="create.visible=false">取消</el-button>
        <el-button type="primary" :loading="create.loading" @click="saveCreate">保存</el-button>
      </span>
    </el-dialog>

    <!-- 编辑工具弹窗 -->
    <el-dialog title="编辑工具" :visible.sync="edit.visible" width="720px">
      <el-form :model="edit.form" label-width="120px">
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="编号">
              <el-input v-model="edit.form.code" :disabled="true" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="工具名称">
              <el-input v-model="edit.form.name" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="工具型号">
              <el-input v-model="edit.form.model" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="规格/尺寸">
              <el-input v-model="edit.form.spec" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="类型">
              <el-select v-model="edit.form.type" placeholder="请选择" class="w-full">
                <el-option label="物料" value="material"></el-option>
                <el-option label="工具" value="tool"></el-option>
                <el-option label="消耗品" value="consumable"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="分类">
              <el-select v-model="edit.form.category" placeholder="请选择" class="w-full">
                <el-option label="紧固件" value="紧固件"></el-option>
                <el-option label="切削工具" value="切削工具"></el-option>
                <el-option label="润滑剂" value="润滑剂"></el-option>
                <el-option label="焦接材料" value="焦接材料"></el-option>
                <el-option label="安全防护" value="安全防护"></el-option>
                <el-option label="电子元件" value="电子元件"></el-option>
                <el-option label="包装材料" value="包装材料"></el-option>
                <el-option label="清洁用品" value="清洁用品"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="单位">
              <el-input v-model="edit.form.unit" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="对账单位">
              <el-input v-model="edit.form.billingUnit" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="品牌">
              <el-input v-model="edit.form.brand" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="客户料号">
              <el-input v-model="edit.form.customerPartNo" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="状态">
              <el-switch 
                v-model="edit.form.enabled" 
                active-text="启用"
                inactive-text="停用"
                active-color="#13ce66"
                inactive-color="#ff4949"
              >
              </el-switch>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="备注">
          <el-input type="textarea" :rows="3" v-model="edit.form.remark" />
        </el-form-item>
      </el-form>

      <span slot="footer" class="dialog-footer">
        <el-button @click="edit.visible=false">取消</el-button>
        <el-button type="primary" :loading="edit.loading" @click="saveEdit">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'BasicMaterialTools',
  metaInfo: { title: '原料工具定义' },
  data() {
    return {
      activeTab: 'materialTools',
      loading: false,
      query: {
        code: '',
        name: '',
        status: '',
        type: '',
        category: ''
      },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      create: {
        visible: false,
        loading: false,
        form: {
          code: '',
          name: '',
          model: '',
          type: '',
          category: '',
          spec: '',
          unit: '',
          billingUnit: '',
          brand: '',
          customerPartNo: '',
          remark: ''
        }
      },
      edit: {
        visible: false,
        loading: false,
        form: {
          id: '',
          code: '',
          name: '',
          model: '',
          type: '',
          category: '',
          spec: '',
          unit: '',
          billingUnit: '',
          brand: '',
          customerPartNo: '',
          remark: '',
          enabled: true
        }
      }
    };
  },
  computed: {
    hasSelection() {
      return this.selection.length > 0;
    }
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
    onSearch() {
      console.log('执行筛选，当前查询条件:', this.query);
      this.page.index = 1;
      this.fetch();
    },
    onReset() {
      console.log('重置筛选条件');
      this.query = { code: '', name: '', status: '', type: '', category: '' };
      this.page.index = 1;
      this.fetch();
    },
    onExport() {
      const params = new URLSearchParams({
        code: this.query.code || '',
        name: this.query.name || '',
        status: this.query.status || '',
        type: this.query.type || '',
        category: this.query.category || '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/basic/material-tools/export?${params.toString()}`, '_blank');
    },
    onCreate() {
      this.create.visible = true;
    },
    async onView(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少工具标识');
      
      try {
        this.edit.loading = true;
        const res = await http.get(`/basic/material-tools/${encodeURIComponent(id)}`);
        console.log('工具详情 API 响应:', res);
        
        // 处理 ApiResponse 包装的数据
        const apiResponse = res?.data || {};
        const tool = apiResponse.data || {};
        console.log('工具详情解析的数据:', tool);
        
        // 填充编辑表单数据
        this.edit.form = {
          id: tool.id || id,
          code: tool.code || '',
          name: tool.name || '',
          model: tool.model || '',
          type: tool.type || '',
          category: tool.category || '',
          spec: tool.spec || '',
          unit: tool.unit || '',
          billingUnit: tool.billingUnit || '',
          brand: tool.brand || '',
          customerPartNo: tool.customerPartNo || '',
          remark: tool.remark || '',
          enabled: tool.enabled !== false && tool.status !== 'disabled'
        };
        
        this.edit.visible = true;
      } catch (e) {
        console.error('获取工具详情失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '获取工具详情失败');
      } finally {
        this.edit.loading = false;
      }
    },
    async onDelete(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) {
        this.$message.warning('缺少工具标识，无法删除');
        return;
      }
      
      try {
        console.log('删除工具:', id, row);
        const res = await http.delete(`/basic/material-tools/${encodeURIComponent(id)}`);
        console.log('删除响应:', res);
        
        // 处理 ApiResponse 包装的数据
        const apiResponse = res?.data || {};
        if (apiResponse.success !== false) {
          this.$message.success('删除成功');
          this.fetch(); // 刷新列表
        } else {
          this.$message.error(apiResponse.message || '删除失败');
        }
      } catch (e) {
        console.error('删除失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '删除失败');
      }
    },
    async onBatchDelete() {
      if (!this.selection.length) {
        this.$message.warning('请先选择要删除的工具');
        return;
      }
      
      // 二次确认
      try {
        await this.$confirm(`确认删除选中的 ${this.selection.length} 个工具吗？`, '批量删除确认', {
          confirmButtonText: '确定删除',
          cancelButtonText: '取消',
          type: 'warning'
        });
      } catch {
        return; // 用户取消
      }
      
      const ids = this.selection.map(r => r.id || r.code).filter(Boolean);
      if (!ids.length) {
        this.$message.warning('选中的工具缺少有效标识，无法删除');
        return;
      }
      
      try {
        console.log('批量删除工具:', ids);
        const res = await http.post('/basic/material-tools/batch-delete', { ids });
        console.log('批量删除响应:', res);
        
        // 处理 ApiResponse 包装的数据
        const apiResponse = res?.data || {};
        if (apiResponse.success !== false) {
          this.$message.success(`批量删除成功，删除了 ${ids.length} 个工具`);
          this.selection = []; // 清空选择
          this.$refs.materialToolsTable.clearSelection(); // 清空表格选择
          this.fetch(); // 刷新列表
        } else {
          this.$message.error(apiResponse.message || '批量删除失败');
        }
      } catch (e) {
        console.error('批量删除失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '批量删除失败');
      }
    },
    toggleEnable(row, toEnable) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少工具标识');
      
      // 保存原始状态，用于失败时回滚
      const originalState = row.enabled;
      
      http.patch(`/basic/material-tools/${encodeURIComponent(id)}/enable`, { enabled: toEnable }).then(() => {
        this.$message.success(toEnable ? '已启用' : '已停用');
        // 可选：重新获取数据以确保状态同步
        // this.fetch();
      }).catch(e => {
        // API 调用失败时，回滚开关状态
        row.enabled = originalState;
        console.error('状态切换失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '状态切换失败');
      });
    },
    checkSelectable() {
      // 所有行都可以选择，如果需要特殊逻辑可以在这里添加
      return true;
    },
    onSelectionChange(list) {
      this.selection = list || [];
      console.log('选择变化:', this.selection.length, '条记录');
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
    async saveCreate() {
      if (!this.create || !this.create.form) return;
      
      // 基础验证
      if (!this.create.form.name || this.create.form.name.trim() === '') {
        return this.$message.error('请输入工具名称');
      }
      
      try {
        this.create.loading = true;
        const payload = Object.assign({}, this.create.form);
        
        console.log('新建工具请求数据:', payload);
        const res = await http.post('/basic/material-tools', payload);
        console.log('新建工具 API 响应:', res);
        
        // 处理 ApiResponse 包装的数据
        const apiResponse = res?.data || {};
        const data = apiResponse.data || {};
        
        if (apiResponse.success !== false) {
          this.$message.success(data.message || '工具创建成功');
          
          // 重置表单
          this.create.form = {
            code: '',
            name: '',
            model: '',
            type: '',
            category: '',
            spec: '',
            unit: '',
            billingUnit: '',
            brand: '',
            customerPartNo: '',
            remark: ''
          };
          
          this.create.visible = false;
          this.fetch(); // 刷新列表
        } else {
          this.$message.error(apiResponse.message || '工具创建失败');
        }
      } catch (e) {
        console.error('工具保存失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '工具保存失败');
      } finally {
        this.create.loading = false;
      }
    },
    async saveEdit() {
      if (!this.edit || !this.edit.form) return;
      if (!this.edit.form.id) return this.$message.error('缺少工具标识');
      
      try {
        this.edit.loading = true;
        const payload = Object.assign({}, this.edit.form);
        const id = payload.id;
        delete payload.id; // 移除 id 字段，不需要在请求体中发送
        
        console.log('更新工具请求数据:', payload);
        const res = await http.put(`/basic/material-tools/${encodeURIComponent(id)}`, payload);
        console.log('更新工具 API 响应:', res);
        
        // 处理 ApiResponse 包装的数据
        const apiResponse = res?.data || {};
        const data = apiResponse.data || {};
        
        if (apiResponse.success !== false) {
          this.$message.success(data.message || '更新成功');
          this.edit.visible = false;
          this.fetch(); // 刷新列表
        } else {
          this.$message.error(apiResponse.message || '更新失败');
        }
      } catch (e) {
        console.error('工具更新失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '工具更新失败');
      } finally {
        this.edit.loading = false;
      }
    },
    async fetch() {
      this.loading = true;
      this.rows = [];
      try {
        // 构建筛选参数，确保空值不传递
        const params = {};
        if (this.query.code && this.query.code.trim()) {
          params.code = this.query.code.trim();
        }
        if (this.query.name && this.query.name.trim()) {
          params.name = this.query.name.trim();
        }
        if (this.query.status && this.query.status !== '') {
          params.status = this.query.status;
        }
        if (this.query.type && this.query.type !== '') {
          params.type = this.query.type;
        }
        if (this.query.category && this.query.category !== '') {
          params.category = this.query.category;
        }
        
        // 添加分页参数
        params.page = this.page.index;
        params.size = this.page.size;
        
        console.log('原料工具筛选参数:', params);
        const res = await http.get('/basic/material-tools', { params });
        console.log('原料工具API响应:', res);
        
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

        console.log('最终列表数据:', list);
        this.rows = list.map(x => ({
          id: x.id || x.code || '',
          code: x.code || '',
          name: x.name || '',
          model: x.model || '',
          type: x.type || '',
          category: x.category || '',
          spec: x.spec || '',
          unit: x.unit || '',
          billingUnit: x.billingUnit || '',
          brand: x.brand || '',
          customerPartNo: x.customerPartNo || '',
          createdAt: x.createdAt || x.created_at || '',
          enabled: x.enabled !== false
        }));
      } catch (e) {
        console.error('工具数据加载失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '工具数据加载失败');
      } finally {
        this.loading = false;
      }
    }
  }
};
</script>

<style scoped>
.mt-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.mt-2 { margin-top: 12px; }
.actions { margin-top: 12px; display: flex; gap: 8px; }
.table-card { margin-top: 8px; }
.table-actions { margin-bottom: 8px; display: flex; gap: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }

.status-switch-container {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 0 4px;
}

.switch-label {
  font-size: 12px;
  color: #999;
  min-width: 30px;
  text-align: center;
  white-space: nowrap;
  flex-shrink: 0;
}

.switch-label.active {
  font-weight: bold;
}

/* 停用状态文字颜色 */
.status-switch-container .switch-label:first-child.active {
  color: #ff4949;
}

/* 启用状态文字颜色 */
.status-switch-container .switch-label:last-child.active {
  color: #13ce66;
}
</style>