<template>
  <div class="products-page">
    <el-card class="toolbar" shadow="never">
      <el-row :gutter="12">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.code" placeholder="料号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.customerCode" placeholder="客户料号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.name" placeholder="品名" clearable />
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
          <el-select v-model="query.type" placeholder="物料类型" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="成品" value="finished"></el-option>
            <el-option label="半成品" value="semifinished"></el-option>
            <el-option label="原材料" value="raw"></el-option>
          </el-select>
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.category" placeholder="物料分类" clearable class="w-full">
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
        <el-tab-pane label="产品定义" name="products"></el-tab-pane>
      </el-tabs>

      <div class="table-actions">
        <el-button type="primary" icon="el-icon-plus" @click="onCreate">新建</el-button>
        <el-button type="danger" icon="el-icon-delete" :disabled="!hasSelection" @click="onBatchDelete">删除</el-button>
      </div>

      <el-table :data="rows" border stripe @selection-change="onSelectionChange" ref="productTable">
        <el-table-column type="selection" width="48" :selectable="checkSelectable"></el-table-column>
        <el-table-column type="index" label="序号" width="60"></el-table-column>
        <el-table-column prop="code" label="料号" width="120"></el-table-column>
        <el-table-column prop="customerCode" label="客户料号" width="140"></el-table-column>
        <el-table-column prop="name" label="品名" min-width="140"></el-table-column>
        <el-table-column prop="model" label="物料型号" width="140"></el-table-column>
        <el-table-column prop="type" label="物料类型" width="100"></el-table-column>
        <el-table-column prop="category" label="物料分类" width="100"></el-table-column>
        <el-table-column prop="spec" label="规格/尺寸" width="140"></el-table-column>
        <el-table-column prop="unit" label="单位" width="80"></el-table-column>
        <el-table-column prop="billingUnit" label="对账单位" width="100"></el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="160" sortable></el-table-column>
        <el-table-column prop="status" label="状态" width="140" align="center">
          <template slot-scope="scope">
            <div class="status-switch-container">
              <span class="switch-label" :class="{active: !scope.row.enabled}">停用</span>
              <el-switch 
                :value="scope.row.enabled" 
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
            <el-popconfirm title="确认删除该物料?" @confirm="onDelete(scope.row)">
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

    <!-- 产品详情弹窗 -->
    <el-dialog title="产品详情" :visible.sync="detail.visible" width="720px">
      <el-form :model="detail.form" label-width="120px" :disabled="!detail.editing">
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="料号">
              <el-input v-model="detail.form.code" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="品名">
              <el-input v-model="detail.form.name" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="物料型号">
              <el-input v-model="detail.form.model" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="规格/尺寸">
              <el-input v-model="detail.form.spec" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="物料类型">
              <el-select v-model="detail.form.type" placeholder="请选择" class="w-full">
                <el-option label="成品" value="finished"></el-option>
                <el-option label="半成品" value="semifinished"></el-option>
                <el-option label="原材料" value="raw"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="物料分类">
              <el-select v-model="detail.form.category" placeholder="请选择" class="w-full">
                <el-option label="包装" value="package"></el-option>
                <el-option label="标签" value="label"></el-option>
                <el-option label="配件" value="part"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="单位">
              <el-input v-model="detail.form.unit" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="对账单位">
              <el-input v-model="detail.form.billingUnit" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="品牌">
              <el-input v-model="detail.form.brand" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="客户料号">
              <el-input v-model="detail.form.customerPartNo" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="备注">
          <el-input type="textarea" :rows="3" v-model="detail.form.remark" />
        </el-form-item>

        <el-form-item label="状态">
          <el-switch 
            v-model="detail.form.enabled" 
            active-text="启用"
            inactive-text="停用"
            active-color="#13ce66"
            inactive-color="#ff4949"
          />
        </el-form-item>
      </el-form>

      <span slot="footer" class="dialog-footer">
        <el-button @click="detail.visible=false">取消</el-button>
        <el-button v-if="!detail.editing" type="primary" @click="detail.editing=true">编辑</el-button>
        <el-button v-if="detail.editing" type="primary" :loading="detail.loading" @click="saveDetail">保存</el-button>
      </span>
    </el-dialog>

    <!-- 新建产品弹窗 -->
    <el-dialog title="新建产品" :visible.sync="create.visible" width="720px">
      <el-form :model="create.form" label-width="120px">
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="料号">
              <el-input v-model="create.form.code" placeholder="不输入则自动生成" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="品名">
              <el-input v-model="create.form.name" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="物料型号">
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
            <el-form-item label="物料类型">
              <el-select v-model="create.form.type" placeholder="请选择" class="w-full">
                <el-option label="成品" value="finished"></el-option>
                <el-option label="半成品" value="semifinished"></el-option>
                <el-option label="原材料" value="raw"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="物料分类">
              <el-select v-model="create.form.category" placeholder="请选择" class="w-full">
                <el-option label="包装" value="package"></el-option>
                <el-option label="标签" value="label"></el-option>
                <el-option label="配件" value="part"></el-option>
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

        <el-form-item label="上传附件">
          <el-upload
            action="#"
            :auto-upload="false"
            :file-list="create.files"
            list-type="text">
            <el-button size="small" type="primary">点击上传</el-button>
            <div slot="tip" class="el-upload__tip">文件大小建议不超过5M</div>
          </el-upload>
        </el-form-item>
      </el-form>

      <span slot="footer" class="dialog-footer">
        <el-button @click="create.visible=false">取消</el-button>
        <el-button type="primary" :loading="create.loading" @click="saveCreate">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'BasicProducts',
  metaInfo: { title: '产品定义' },
  data() {
    return {
      activeTab: 'products',
      loading: false,
      query: {
        code: '',
        customerCode: '',
        name: '',
        status: '',
        type: '',
        category: ''
      },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      detail: {
        visible: false,
        editing: false,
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
      },
      create: {
        visible: false,
        loading: false,
        files: [],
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
      this.page.index = 1;
      this.fetch();
    },
    onReset() {
      this.query = { code: '', customerCode: '', name: '', status: '', type: '', category: '' };
      this.page.index = 1;
      this.fetch();
    },
    onExport() {
      const params = new URLSearchParams({
        code: this.query.code || '',
        customerCode: this.query.customerCode || '',
        name: this.query.name || '',
        status: this.query.status || '',
        type: this.query.type || '',
        category: this.query.category || '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/basic/products/export?${params.toString()}`, '_blank');
    },
    onCreate() {
      this.create.visible = true;
    },
    async onView(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少产品标识');
      
      try {
        this.detail.loading = true;
        const res = await http.get(`/basic/products/${encodeURIComponent(id)}`);
        console.log('产品详情 API 响应:', res);
        
        // 处理 ApiResponse 包装的数据
        const apiResponse = res?.data || {};
        const product = apiResponse.data || {};
        console.log('产品详情解析的数据:', product);
        
        // 填充表单数据
        this.detail.form = {
          id: product.id || id,
          code: product.code || '',
          name: product.name || '',
          model: product.model || '',
          type: product.type || '',
          category: product.category || '',
          spec: product.spec || '',
          unit: product.unit || '',
          billingUnit: product.billingUnit || '',
          brand: product.brand || '',
          customerPartNo: product.customerPartNo || '',
          remark: product.remark || '',
          enabled: product.enabled !== false && product.status !== 'disabled'
        };
        
        this.detail.editing = false;
        this.detail.visible = true;
      } catch (e) {
        console.error('获取产品详情失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '获取产品详情失败');
      } finally {
        this.detail.loading = false;
      }
    },
    async saveDetail() {
      if (!this.detail.form.id) return this.$message.error('缺少产品标识');
      
      try {
        this.detail.loading = true;
        const payload = Object.assign({}, this.detail.form);
        delete payload.id; // 不传递id到请求体中
        
        const res = await http.put(`/basic/products/${encodeURIComponent(this.detail.form.id)}`, payload);
        console.log('产品更新 API 响应:', res);
        
        this.$message.success('保存成功');
        this.detail.editing = false;
        this.detail.visible = false;
        this.fetch(); // 刷新列表
      } catch (e) {
        console.error('保存产品失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '保存产品失败');
      } finally {
        this.detail.loading = false;
      }
    },
    async onDelete(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) {
        this.$message.warning('缺少产品标识，无法删除');
        return;
      }
      
      try {
        console.log('删除产品:', id, row);
        const res = await http.delete(`/basic/products/${encodeURIComponent(id)}`);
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
        this.$message.warning('请先选择要删除的产品');
        return;
      }
      
      // 二次确认
      try {
        await this.$confirm(`确认删除选中的 ${this.selection.length} 个产品吗？`, '批量删除确认', {
          confirmButtonText: '确定删除',
          cancelButtonText: '取消',
          type: 'warning'
        });
      } catch {
        return; // 用户取消
      }
      
      const ids = this.selection.map(r => r.id || r.code).filter(Boolean);
      if (!ids.length) {
        this.$message.warning('选中的产品缺少有效标识，无法删除');
        return;
      }
      
      try {
        console.log('批量删除产品:', ids);
        const res = await http.post('/basic/products/batch-delete', { ids });
        console.log('批量删除响应:', res);
        
        // 处理 ApiResponse 包装的数据
        const apiResponse = res?.data || {};
        if (apiResponse.success !== false) {
          this.$message.success(`批量删除成功，删除了 ${ids.length} 个产品`);
          this.selection = []; // 清空选择
          this.$refs.productTable.clearSelection(); // 清空表格选择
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
      if (!id) return this.$message.info('缺少产品标识');
      http.patch(`/basic/products/${encodeURIComponent(id)}/enable`, { enabled: toEnable }).then(() => {
        this.$message.success(toEnable ? '已启用' : '已停用');
        this.fetch();
      }).catch(e => {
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
        return this.$message.error('请输入产品名称');
      }
      
      try {
        this.create.loading = true;
        const payload = Object.assign({}, this.create.form);
        
        console.log('新建产品请求数据:', payload);
        const res = await http.post('/basic/products', payload);
        console.log('新建产品 API 响应:', res);
        
        // 处理 ApiResponse 包装的数据
        const apiResponse = res?.data || {};
        const data = apiResponse.data || {};
        
        if (apiResponse.success !== false) {
          this.$message.success(data.message || '产品创建成功');
          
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
          this.$message.error(apiResponse.message || '产品创建失败');
        }
      } catch (e) {
        console.error('产品保存失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '产品保存失败');
      } finally {
        this.create.loading = false;
      }
    },
    async fetch() {
      this.loading = true;
      this.rows = [];
      try {
        const params = {
          page: this.page.index,
          size: this.page.size,
          code: this.query.code || undefined,
          customerCode: this.query.customerCode || undefined,
          name: this.query.name || undefined,
          status: this.query.status || undefined,
          type: this.query.type || undefined,
          category: this.query.category || undefined
        };
        const res = await http.get('/basic/products', { params });
        console.log('产品 API 响应:', res);
        
        const parsed = this.normalizePageData(res);
        const list = parsed.list;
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
        
        console.log('产品最终列表数据:', list);
        this.rows = list.map(x => ({
          id: x.id || x.code || '',
          code: x.code || '',
          customerCode: x.customerPartNo || x.customerCode || '', // 映射 customerPartNo 到 customerCode
          name: x.name || '',
          model: x.model || '',
          type: x.type || '',
          category: x.category || '',
          spec: x.spec || '',
          unit: x.unit || '',
          billingUnit: x.billingUnit || '',
          createdAt: x.createdAt || x.created_time || '',
          enabled: x.enabled !== false && x.status !== 'disabled' && x.status !== 'inactive'
        }));
      } catch (e) {
        console.error('产品数据加载失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '产品数据加载失败');
      } finally {
        this.loading = false;
      }
    }
  }
};
</script>

<style scoped>
.products-page { color: #1f2d3d; }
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