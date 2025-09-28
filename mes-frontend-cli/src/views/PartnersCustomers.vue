<template>
  <div class="customers-page">
    <el-card class="toolbar" shadow="never">
      <el-row :gutter="12">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.code" placeholder="客户编号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.name" placeholder="客户名称" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.status" placeholder="状态" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="启用" value="enabled"></el-option>
            <el-option label="停用" value="disabled"></el-option>
          </el-select>
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.industry" placeholder="所属行业" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="电子制造" value="电子制造"></el-option>
            <el-option label="汽车制造" value="汽车制造"></el-option>
            <el-option label="机械制造" value="机械制造"></el-option>
            <el-option label="化工" value="化工"></el-option>
            <el-option label="纺织" value="纺织"></el-option>
            <el-option label="食品" value="食品"></el-option>
          </el-select>
        </el-col>
      </el-row>
      <el-row :gutter="12" class="mt-2">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.contact" placeholder="联系人" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.phone" placeholder="联系电话" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.salesPerson" placeholder="销售负责人" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="销售张三" value="销售张三"></el-option>
            <el-option label="销售李四" value="销售李四"></el-option>
            <el-option label="销售王五" value="销售王五"></el-option>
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
      <!-- 数据库连接状态提示 -->
      <el-alert
        v-if="showDatabaseWarning"
        title="数据库连接异常"
        type="warning"
        description="当前显示的是模拟数据，请检查数据库连接配置。参考：E:\Web\数据库配置指南.md"
        style="margin-bottom: 16px;"
        show-icon
        closable>
      </el-alert>
      
      <el-tabs v-model="activeTab">
        <el-tab-pane label="客户管理" name="customers"></el-tab-pane>
      </el-tabs>

      <div class="table-actions">
        <el-button type="primary" icon="el-icon-plus" @click="onCreate">新建</el-button>
        <el-button type="danger" icon="el-icon-delete" :disabled="!hasSelection" @click="onBatchDelete">删除</el-button>
      </div>

      <el-table ref="table" :data="rows" border stripe @selection-change="onSelectionChange" :selectable="checkSelectable">
        <el-table-column type="selection" width="48"></el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="160"></el-table-column>
        <el-table-column prop="code" label="客户编号" width="120"></el-table-column>
        <el-table-column prop="name" label="客户名称" min-width="160"></el-table-column>
        <el-table-column prop="contact" label="联系人" width="100"></el-table-column>
        <el-table-column prop="phone" label="联系电话" width="140"></el-table-column>
        <el-table-column prop="email" label="邮箱" width="160"></el-table-column>
        <el-table-column prop="address" label="地址" min-width="200"></el-table-column>
        <el-table-column prop="industry" label="行业" width="100"></el-table-column>
        <el-table-column prop="creditLevel" label="信用等级" width="100"></el-table-column>
        <el-table-column prop="salesPerson" label="销售负责人" width="120"></el-table-column>
        <el-table-column prop="enabled" label="状态" width="100">
          <template slot-scope="scope">
            <el-button
              v-if="scope.row.enabled"
              size="mini"
              type="primary"
              @click="toggleEnable(scope.row, false)"
            >启用</el-button>
            <el-button
              v-else
              size="mini"
              disabled
            >停用</el-button>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template slot-scope="scope">
            <el-link type="primary" :underline="false" @click="onView(scope.row)">查看编辑</el-link>
            <el-divider direction="vertical"></el-divider>
            <el-popconfirm title="确认删除该客户?" @confirm="onDelete(scope.row)">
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

    <!-- 新建客户弹窗 -->
    <el-dialog title="新建客户" :visible.sync="create.visible" width="860px">
      <el-form :model="create.form" label-width="120px">
        <div class="section">
          <div class="section-header">
            <span class="section-title">基本信息</span>
          </div>
          <el-row :gutter="12" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="客户编号" prop="code">
                <el-input v-model="create.form.code" placeholder="不输入则自动生成" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="联系人">
                <el-input v-model="create.form.contact" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="12" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="客户名称" prop="name" required>
                <el-input v-model="create.form.name" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="联系电话">
                <el-input v-model="create.form.mobile" placeholder="多个电话用逗号分隔" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="12" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="行业类型">
                <el-select v-model="create.form.industry" placeholder="请选择行业" class="w-full">
                  <el-option label="电子制造" value="电子制造"></el-option>
                  <el-option label="汽车制造" value="汽车制造"></el-option>
                  <el-option label="机械制造" value="机械制造"></el-option>
                  <el-option label="化工" value="化工"></el-option>
                  <el-option label="纺织" value="纺织"></el-option>
                  <el-option label="食品" value="食品"></el-option>
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="信用等级">
                <el-select v-model="create.form.creditLevel" placeholder="请选择信用等级" class="w-full">
                  <el-option label="A级（优秀）" value="A"></el-option>
                  <el-option label="B级（良好）" value="B"></el-option>
                  <el-option label="C级（一般）" value="C"></el-option>
                  <el-option label="D级（差）" value="D"></el-option>
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="12" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="销售负责人">
                <el-input v-model="create.form.salesPerson" placeholder="如：销售张三" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="付款条件">
                <el-input v-model="create.form.paymentTerms" placeholder="如：月结30天" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="12" class="form-row">
            <el-col :md="24" :sm="24">
              <el-form-item label="地址">
                <el-input v-model="create.form.address" placeholder="详细地址" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <el-row :gutter="12" class="form-row">
          <el-col :md="24" :sm="24">
            <el-form-item label="备注">
              <el-input type="textarea" :rows="3" v-model="create.form.remark" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="create.visible=false">取消</el-button>
        <el-button type="primary" :loading="create.loading" @click="saveCreate">保存</el-button>
      </span>
    </el-dialog>

    <!-- 编辑客户弹窗 -->
    <el-dialog title="编辑客户" :visible.sync="edit.visible" width="860px">
      <el-form :model="edit.form" label-width="120px">
        <div class="section">
          <div class="section-header">
            <span class="section-title">基本信息</span>
          </div>
          <el-row :gutter="12" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="客户编号" prop="code">
                <el-input v-model="edit.form.code" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="联系人">
                <el-input v-model="edit.form.contact" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="12" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="客户名称" prop="name" required>
                <el-input v-model="edit.form.name" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="联系电话">
                <el-input v-model="edit.form.mobile" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="12" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="邮箱">
                <el-input v-model="edit.form.email" type="email" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="行业类型">
                <el-select v-model="edit.form.industry" placeholder="请选择行业" class="w-full">
                  <el-option label="电子制造" value="电子制造"></el-option>
                  <el-option label="汽车制造" value="汽车制造"></el-option>
                  <el-option label="机械制造" value="机械制造"></el-option>
                  <el-option label="化工" value="化工"></el-option>
                  <el-option label="纺织" value="纺织"></el-option>
                  <el-option label="食品" value="食品"></el-option>
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="12" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="信用等级">
                <el-select v-model="edit.form.creditLevel" placeholder="请选择信用等级" class="w-full">
                  <el-option label="A级（优秀）" value="A"></el-option>
                  <el-option label="B级（良好）" value="B"></el-option>
                  <el-option label="C级（一般）" value="C"></el-option>
                  <el-option label="D级（差）" value="D"></el-option>
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="销售负责人">
                <el-input v-model="edit.form.salesPerson" placeholder="如：销售张三" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="12" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="付款条件">
                <el-input v-model="edit.form.paymentTerms" placeholder="如：月结30天" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="地址">
                <el-input v-model="edit.form.address" placeholder="详细地址" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="12" class="form-row">
            <el-col :md="24" :sm="24">
              <el-form-item label="备注">
                <el-input type="textarea" :rows="3" v-model="edit.form.remark" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="edit.visible=false">取消</el-button>
        <el-button type="primary" :loading="edit.loading" @click="saveEdit">保存修改</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'PartnersCustomers',
  metaInfo: { title: '客户管理' },
  data() {
    return {
      activeTab: 'customers',
      loading: false,
      showDatabaseWarning: false,
      query: { code: '', name: '', status: '', contact: '', phone: '', industry: '', salesPerson: '' },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      sellers: [],
      fileList: [],
      create: {
        visible: false,
        loading: false,
        form: {
          code: '',
          name: '',
          contact: '',
          mobile: '',
          email: '',
          address: '',
          industry: '',
          creditLevel: 'A',
          salesPerson: '',
          paymentTerms: '',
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
          contact: '',
          mobile: '',
          email: '',
          address: '',
          industry: '',
          creditLevel: 'A',
          salesPerson: '',
          paymentTerms: '',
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
      this.query = { code: '', name: '', status: '', contact: '', phone: '', industry: '', salesPerson: '' };
      this.page.index = 1;
      this.fetch();
    },
    onExport() {
      const p = new URLSearchParams({
        code: this.query.code || '',
        name: this.query.name || '',
        status: this.query.status || '',
        contact: this.query.contact || '',
        phone: this.query.phone || '',
        industry: this.query.industry || '',
        salesPerson: this.query.salesPerson || '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/partners/customers/export?${p.toString()}`, '_blank');
    },
    onCreate() {
      this.create.visible = true;
      // 暂时移除销售员加载，避免API错误
      // this.loadSellers();
    },
    onView(row) {
      if (!row || !row.id) {
        this.$message.error('缺少客户标识');
        return;
      }
      
      // 加载客户详情并打开编辑对话框
      this.loadCustomerDetail(row.id);
    },
    onDelete(row) {
      if (!row || !row.id) {
        this.$message.error('缺少客户标识');
        return;
      }
      
      console.log('删除客户:', { id: row.id, name: row.name, code: row.code });
      
      this.$confirm(`确认删除客户 "${row.name}" (${row.code}) 吗？删除后不可恢复。`, '删除确认', {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        console.log('用户确认删除，开始执行...');
        http.delete(`/partners/customers/${row.id}`).then(() => {
          this.$message.success(`客户 "${row.name}" 删除成功`);
          this.fetch();
        }).catch(e => {
          console.error('删除失败', e);
          this.$message.error(e?.response?.data?.message || e.message || '删除失败');
        });
      }).catch(() => {
        console.log('用户取消删除');
        this.$message.info('已取消删除');
      });
    },
    onBatchDelete() {
      if (!this.hasSelection) {
        this.$message.error('请选择要删除的客户');
        return;
      }
      
      const ids = this.selection.map(r => Number(r.id)).filter(id => Number.isInteger(id) && id > 0);
      if (ids.length === 0) {
        this.$message.error('选择的客户无效');
        return;
      }
      
      console.log('批量删除客户，选中的IDs:', ids);
      console.log('选中的客户数据:', this.selection);
      
      this.$confirm(`确认删除选中的 ${ids.length} 个客户吗？删除后不可恢复。`, '批量删除', {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning',
        dangerouslyUseHTMLString: true,
        message: `<p>即将删除以下客户：</p><ul>${this.selection.map(item => `<li>${item.name} (${item.code})</li>`).join('')}</ul><p style="color: red;">此操作不可恢复，请谨慎操作！</p>`
      }).then(() => {
        console.log('用户确认批量删除，开始执行...');
        http.post('/partners/customers/batch-delete', { ids }).then(() => {
          this.$message.success(`批量删除成功，共删除 ${ids.length} 个客户`);
          // 清空选择状态
          this.selection = [];
          this.$refs.table && this.$refs.table.clearSelection();
          this.fetch();
        }).catch(e => {
          console.error('批量删除失败', e);
          this.$message.error(e?.response?.data?.message || e.message || '批量删除失败');
        });
      }).catch(() => {
        console.log('用户取消批量删除');
        this.$message.info('已取消删除');
      });
    },
    toggleEnable(row, toEnable) {
      if (!row || !row.id) {
        this.$message.error('缺少客户标识');
        return;
      }
      
      const status = toEnable ? 'active' : 'disabled';
      http.put(`/partners/customers/${row.id}/status`, { status }).then(() => {
        this.$message.success(toEnable ? '已启用' : '已停用');
        this.fetch();
      }).catch(e => {
        console.error('状态切换失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '状态切换失败');
      });
    },
    onSelectionChange(list) {
      this.selection = list || [];
      console.log('客户选择变化:', {
        count: this.selection.length,
        hasSelection: this.hasSelection,
        selectedIds: this.selection.map(item => item.id),
        selectedNames: this.selection.map(item => item.name)
      });
    },
    checkSelectable() {
      // 所有行都可以选择
      return true;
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
    loadSellers() {
      http.get('/system/employees/sellers').then(res => {
        const data = res?.data;
        this.sellers = Array.isArray(data) ? data : (Array.isArray(data?.items) ? data.items : []);
      }).catch(e => {
        // 不显示错误信息，静默失败，使用空数组
        console.warn('销售员加载失败，使用默认值', e);
        this.sellers = [];
      });
    },
    dummyRequest(req) {
      req.onSuccess({ url: 'mock-url' }, req.file);
    },
    onUploadSuccess(resp, file, fileList) {
      file.status = 'success';
      this.fileList = fileList;
      const url = (resp && resp.url) || file.url || '';
      this.create.form.attachments = this.fileList.map(f => ({ name: f.name, url: f.url || url }));
    },
    onUploadRemove(file, fileList) {
      this.fileList = fileList;
      this.create.form.attachments = this.fileList.map(f => ({ name: f.name, url: f.url }));
    },
    saveCreate() {
      if (!this.create.form.name) {
        this.$message.error('请输入客户名称');
        return;
      }
      if (!this.create.form.code) {
        this.$message.error('请输入客户编码');
        return;
      }
      
      this.create.loading = true;
      const payload = {
        code: this.create.form.code,
        name: this.create.form.name,
        contact: this.create.form.contact,
        phone: this.create.form.mobile,
        email: this.create.form.email,
        address: this.create.form.address,
        industry: this.create.form.industry || '制造业',
        creditLevel: this.create.form.creditLevel || 'A',
        paymentTerms: this.create.form.paymentTerms || '月结30天',
        salesPerson: this.create.form.salesPerson || '销售张三',
        remark: this.create.form.remark
      };
      
      http.post('/partners/customers', payload).then(() => {
        this.$message.success('客户创建成功');
        this.create.visible = false;
        this.create.loading = false;
        this.resetCreateForm();
        this.fetch();
      }).catch(e => {
        this.create.loading = false;
        console.error('创建失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '创建失败');
      });
    },
    loadCustomerDetail(id) {
      this.edit.loading = true;
      http.get(`/partners/customers/${id}`).then(res => {
        const data = res?.data || {};
        this.edit.form = {
          id: data.id,
          code: data.code || '',
          name: data.name || '',
          contact: data.contact || '',
          mobile: data.phone || '',
          email: data.email || '',
          address: data.address || '',
          industry: data.industry || '',
          creditLevel: data.creditLevel || 'A',
          salesPerson: data.salesPerson || '',
          paymentTerms: data.paymentTerms || '',
          remark: data.remark || ''
        };
        this.edit.visible = true;
        this.edit.loading = false;
      }).catch(e => {
        this.edit.loading = false;
        console.error('客户详情加载失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '客户详情加载失败');
      });
    },
    saveEdit() {
      if (!this.edit.form.name) {
        this.$message.error('请输入客户名称');
        return;
      }
      if (!this.edit.form.code) {
        this.$message.error('请输入客户编码');
        return;
      }
      
      this.edit.loading = true;
      const payload = {
        code: this.edit.form.code,
        name: this.edit.form.name,
        contact: this.edit.form.contact,
        phone: this.edit.form.mobile,
        email: this.edit.form.email,
        address: this.edit.form.address,
        industry: this.edit.form.industry,
        creditLevel: this.edit.form.creditLevel,
        paymentTerms: this.edit.form.paymentTerms,
        salesPerson: this.edit.form.salesPerson,
        remark: this.edit.form.remark,
        status: 'active'
      };
      
      http.put(`/partners/customers/${this.edit.form.id}`, payload).then(() => {
        this.$message.success('客户修改成功');
        this.edit.visible = false;
        this.edit.loading = false;
        this.fetch();
      }).catch(e => {
        this.edit.loading = false;
        console.error('修改失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '修改失败');
      });
    },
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
          industry: this.query.industry || undefined
        };
        
        console.log('=== 前端发送请求参数 ===', params);
        const res = await http.get('/partners/customers', { params });
        console.log('=== 前端接收到的响应 ===', res);
        
        const parsed = this.normalizePageData(res);
        const data = (res && res.data && res.data.data) ? res.data.data : (res && res.data ? res.data : {});
        console.log('=== 响应数据结构 ===', data);
        
        const list = parsed.list;
        console.log('=== 解析后的列表数据 ===', list);
        console.log('=== 第一条数据详细结构 ===', list[0]);
        if (list.length > 0) {
          console.log('=== 数据字段检查 ===', {
            id: list[0].id,
            code: list[0].code,
            name: list[0].name,
            contact_person: list[0].contact_person,
            contact: list[0].contact,
            phone: list[0].phone,
            email: list[0].email,
            created_at: list[0].created_at,
            createdAt: list[0].createdAt
          });
        }
        
        this.page.total = parsed.total;

        // 越界页码自动校正：例如删到最后一页空白时回退到最后一页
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
          id: x.id,
          createdAt: this.formatDate(x.created_at || x.createdAt),
          code: x.code || '',
          name: x.name || '',
          contact: x.contact_person || x.contact || '',
          phone: x.phone || '',
          email: x.email || '',
          address: x.address || '',
          industry: x.industry || '',
          creditLevel: x.credit_level || x.creditLevel || '',
          salesPerson: x.sales_person || x.salesPerson || '',
          status: x.status || 'active',
          enabled: x.status === 'active'
        }));
        
        console.log('=== 处理后的表格数据 ===', this.rows);
        console.log('=== 分页信息 ===', { total: this.page.total, page: this.page.index, size: this.page.size });
        
        // 检查是否是模拟数据
        this.showDatabaseWarning = list.some(item => 
          item.name && item.name.includes('（模拟数据）')
        );
        
        if (this.rows.length === 0) {
          console.warn('=== 警告：处理后的数据为空 ===');
          this.$message.warning('未获取到客户数据，请检查数据库连接');
        } else {
          console.log(`=== 成功加载 ${this.rows.length} 条客户数据 ===`);
        }
        
      } catch (e) {
        console.error('=== 客户数据加载失败 ===', e);
        console.error('=== 错误详情 ===', {
          message: e.message,
          response: e.response,
          status: e.response?.status,
          data: e.response?.data
        });
        this.$message.error(e?.response?.data?.message || e.message || '客户数据加载失败');
      } finally {
        this.loading = false;
      }
    },
    resetCreateForm() {
      this.create.form = {
        code: '',
        name: '',
        contact: '',
        mobile: '',
        email: '',
        address: '',
        industry: '',
        creditLevel: 'A',
        salesPerson: '',
        paymentTerms: '',
        remark: ''
      };
    },
    formatDate(dateStr) {
      if (!dateStr) return '';
      const date = new Date(dateStr);
      return date.getFullYear() + '-' + 
        String(date.getMonth() + 1).padStart(2, '0') + '-' + 
        String(date.getDate()).padStart(2, '0') + ' ' +
        String(date.getHours()).padStart(2, '0') + ':' + 
        String(date.getMinutes()).padStart(2, '0');
    }
  }
};
</script>

<style scoped>
.customers-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.mt-2 { margin-top: 12px; }
.actions { margin-top: 12px; display: flex; gap: 8px; }
.table-card { margin-top: 8px; }
.table-actions { margin-bottom: 8px; display: flex; gap: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
</style>