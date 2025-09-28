<template>
  <div class="suppliers-page">
    <el-card class="toolbar" shadow="never">
      <el-row :gutter="12">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.code" placeholder="供应商编号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.name" placeholder="供应商名称" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.status" placeholder="状态" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="启用" value="enabled"></el-option>
            <el-option label="停用" value="disabled"></el-option>
          </el-select>
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.contact" placeholder="联系人" clearable />
        </el-col>
      </el-row>
      <el-row :gutter="12" class="mt-2">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.phone" placeholder="联系电话" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.sales" placeholder="销售员" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="张三" value="zhangsan"></el-option>
            <el-option label="李四" value="lisi"></el-option>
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
        <el-tab-pane label="供应商管理" name="suppliers"></el-tab-pane>
      </el-tabs>

      <div class="table-actions">
        <el-button type="primary" icon="el-icon-plus" @click="onCreate">新建</el-button>
        <el-button type="danger" icon="el-icon-delete" :disabled="!hasSelection" @click="onBatchDelete">删除</el-button>
      </div>

      <el-table ref="table" :data="rows" border stripe @selection-change="onSelectionChange">
        <el-table-column type="selection" width="48"></el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="160"></el-table-column>
        <el-table-column prop="code" label="供应商编号" width="120"></el-table-column>
        <el-table-column prop="name" label="供应商名称" min-width="160"></el-table-column>
        <el-table-column prop="contact" label="联系人" width="100"></el-table-column>
        <el-table-column prop="phone" label="联系电话" width="140"></el-table-column>
        <el-table-column prop="purchaser" label="采购员" width="100"></el-table-column>
        <el-table-column prop="enabled" label="状态" width="150">
          <template slot-scope="scope">
            <div class="status-switch">
              <el-switch
                v-model="scope.row.enabled"
                active-text="启用"
                inactive-text="停用"
                active-color="#13ce66"
                inactive-color="#ff4949"
                @change="toggleEnable(scope.row, $event)"
              />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template slot-scope="scope">
            <el-link type="primary" :underline="false" @click="onView(scope.row)">查看编辑</el-link>
            <el-divider direction="vertical"></el-divider>
            <el-link :underline="false" @click="onOpenOrders(scope.row)">采购清单</el-link>
            <el-divider direction="vertical"></el-divider>
            <el-popconfirm title="确认删除该供应商?" @confirm="onDelete(scope.row)">
              <el-link slot="reference" type="danger" :underline="false">删除</el-link>
            </el-popconfirm>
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

    <!-- 编辑供应商弹窗 -->
    <el-dialog title="查看编辑供应商" :visible.sync="edit.visible" width="600px">
      <el-form :model="edit.form" label-width="120px">
        <el-form-item label="供应商编码">
          <el-input v-model="edit.form.code" :disabled="true" />
        </el-form-item>
        <el-form-item label="供应商名称" required>
          <el-input v-model="edit.form.name" />
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="edit.form.contact" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="edit.form.phone" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="edit.form.email" />
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="edit.form.address" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="信用等级">
          <el-select v-model="edit.form.creditRating" class="w-full">
            <el-option label="A级" value="A" />
            <el-option label="B级" value="B" />
            <el-option label="C级" value="C" />
            <el-option label="D级" value="D" />
          </el-select>
        </el-form-item>
        <el-form-item label="付款条件">
          <el-select v-model="edit.form.paymentTerms" class="w-full">
            <el-option label="现金结算" value="现金结算" />
            <el-option label="月结30天" value="月结30天" />
            <el-option label="月结45天" value="月结45天" />
            <el-option label="月结60天" value="月结60天" />
            <el-option label="预付款" value="预付款" />
            <el-option label="信用证" value="信用证" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="edit.form.status" class="w-full">
            <el-option label="启用" value="active" />
            <el-option label="禁用" value="disabled" />
          </el-select>
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="edit.visible=false">取消</el-button>
        <el-button type="primary" :loading="edit.loading" @click="saveEdit">保存</el-button>
      </span>
    </el-dialog>

    <!-- 采购清单弹窗 -->
    <el-dialog :title="`${orders.supplierName} - 采购清单`" :visible.sync="orders.visible" width="1000px">
      <div class="orders-header">
        <el-button type="primary" icon="el-icon-plus" @click="createOrder">新建采购订单</el-button>
      </div>
      <el-table :data="orders.list" border stripe v-loading="orders.loading">
        <el-table-column prop="orderNo" label="订单编号" width="140" />
        <el-table-column prop="orderDate" label="订单日期" width="120" />
        <el-table-column prop="deliveryDate" label="交付日期" width="120" />
        <el-table-column prop="totalAmount" label="订单金额" width="120">
          <template slot-scope="scope">
            ¥{{ (scope.row.totalAmount || 0).toFixed(2) }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template slot-scope="scope">
            <el-tag :type="getOrderStatusType(scope.row.status)">
              {{ getOrderStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="buyer" label="采购员" width="100" />
        <el-table-column prop="remark" label="备注" min-width="150" />
        <el-table-column label="操作" width="150">
          <template slot-scope="scope">
            <el-button type="text" @click="viewOrder(scope.row)">查看</el-button>
            <el-button type="text" @click="editOrder(scope.row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="orders-footer">
        <span>共 {{ orders.list.length }} 条采购订单</span>
      </div>
    </el-dialog>

    <!-- 新建供应商弹窗 -->
    <el-dialog title="新建供应商" :visible.sync="create.visible" width="500px">
      <el-form :model="create.form" :rules="createRules" ref="createForm" label-width="100px">
        <el-form-item label="供应商编号" prop="code">
          <el-input v-model="create.form.code" placeholder="不输入则自动生成" />
        </el-form-item>
        <el-form-item label="供应商名称" prop="name">
          <el-input v-model="create.form.name" placeholder="请输入供应商名称" />
        </el-form-item>
        <el-form-item label="联系人" prop="contact">
          <el-input v-model="create.form.contact" placeholder="请输入联系人姓名" />
        </el-form-item>
        <el-form-item label="联系电话" prop="phone">
          <el-input v-model="create.form.phone" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="create.form.email" placeholder="请输入邮箱地址" />
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="create.form.address" placeholder="请输入地址" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input type="textarea" :rows="3" v-model="create.form.remark" placeholder="请输入备注信息" />
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="onCancelCreate">取消</el-button>
        <el-button type="primary" :loading="create.loading" @click="saveCreate">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'PartnersSuppliers',
  metaInfo: { title: '供应商管理' },
  data() {
    return {
      activeTab: 'suppliers',
      loading: false,
      query: { code: '', name: '', status: '', contact: '', phone: '', sales: '' },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],

      create: {
        visible: false,
        loading: false,
        form: {
          code: '',
          name: '',
          contact: '',
          phone: '',
          email: '',
          address: '',
          remark: ''
        }
      },
      createRules: {
        name: [
          { required: true, message: '请输入供应商名称', trigger: 'blur' }
        ],
        contact: [
          { required: true, message: '请输入联系人', trigger: 'blur' }
        ],
        phone: [
          { required: true, message: '请输入联系电话', trigger: 'blur' },
          { pattern: /^1[3-9]\d{9}$|^0\d{2,3}-?\d{7,8}$/, message: '请输入正确的电话号码', trigger: 'blur' }
        ]
      },
      edit: {
        visible: false,
        loading: false,
        form: {
          id: '',
          code: '',
          name: '',
          contact: '',
          phone: '',
          email: '',
          address: '',
          creditRating: 'B',
          paymentTerms: '月结30天',
          status: 'active'
        }
      },
      orders: {
        visible: false,
        loading: false,
        supplierId: '',
        supplierName: '',
        list: []
      }
    };
  },
  computed: {
    hasSelection() {
      const result = this.selection.length > 0;
      console.log('hasSelection 计算:', { selectionCount: this.selection.length, hasSelection: result });
      return result;
    }
  },
  created() {
    this.fetch();
  },
  methods: {
    onSearch() {
      this.page.index = 1;
      this.fetch();
    },
    onReset() {
      this.query = { code: '', name: '', status: '', contact: '', phone: '', sales: '' };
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
        sales: this.query.sales || '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/partners/suppliers/export?${p.toString()}`, '_blank');
    },
    onCreate() {
      // 重置表单
      this.create.form = {
        code: '',
        name: '',
        contact: '',
        phone: '',
        email: '',
        address: '',
        remark: ''
      };
      this.create.visible = true;
      // 清除验证状态
      this.$nextTick(() => {
        if (this.$refs.createForm) {
          this.$refs.createForm.clearValidate();
        }
      });
    },
    onCancelCreate() {
      this.create.visible = false;
      // 重置表单
      this.create.form = {
        code: '',
        name: '',
        contact: '',
        phone: '',
        email: '',
        address: '',
        remark: ''
      };
    },
    onView(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少供应商标识');
      
      // 设置编辑表单数据
      this.edit.form = {
        id: row.id,
        code: row.code || '',
        name: row.name || '',
        contact: row.contact || '',
        phone: row.phone || '',
        email: row.email || '',
        address: row.address || '',
        creditRating: row.creditRating || 'B',
        paymentTerms: row.paymentTerms || '月结30天',
        status: row.status || 'active'
      };
      this.edit.visible = true;
    },
    onOpenOrders(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少供应商标识');
      
      // 设置采购清单数据
      this.orders.supplierId = id;
      this.orders.supplierName = row.name || '';
      this.orders.visible = true;
      this.loadOrders();
    },
    onDelete(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) {
        this.$message.warning('缺少供应商标识');
        return;
      }
      
      console.log('删除供应商:', { id, name: row.name });
      
      http.delete(`/partners/suppliers/${encodeURIComponent(id)}`).then(() => {
        this.$message.success(`供应商 "${row.name}" 删除成功`);
        this.fetch();
      }).catch(e => {
        console.error('删除失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '删除失败');
      });
    },
    onBatchDelete() {
      if (!this.hasSelection) {
        this.$message.warning('请先选择要删除的供应商');
        return;
      }
      
      const count = this.selection.length;
      this.$confirm(`确认删除选中的 ${count} 个供应商吗？`, '批量删除确认', {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        const ids = this.selection.map(r => r.id || r.code).filter(Boolean);
        console.log('批量删除供应商 IDs:', ids);
        
        http.post('/partners/suppliers/batch-delete', { ids }).then(() => {
          this.$message.success(`批量删除成功，共删除 ${count} 个供应商`);
          // 清空选择状态
          this.selection = [];
          if (this.$refs.table) {
            this.$refs.table.clearSelection();
          }
          this.fetch();
        }).catch(e => {
          console.error('批量删除失败', e);
          this.$message.error(e?.response?.data?.message || e.message || '批量删除失败');
        });
      }).catch(() => {
        console.log('用户取消了批量删除操作');
      });
    },
    toggleEnable(row, toEnable) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) {
        this.$message.info('缺少供应商标识');
        // 恢复原状态
        row.enabled = !toEnable;
        return;
      }
      
      const status = toEnable ? 'active' : 'disabled';
      http.put(`/partners/suppliers/${encodeURIComponent(id)}/status`, { status }).then(() => {
        this.$message.success(toEnable ? '已启用' : '已停用');
        // 不需要重新获取数据，开关状态已经更新
      }).catch(e => {
        console.error('状态切换失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '状态切换失败');
        // 恢复原状态
        row.enabled = !toEnable;
      });
    },
    onSelectionChange(list) {
      this.selection = list || [];
      console.log('供应商选择变化:', {
        count: this.selection.length,
        items: this.selection.map(item => ({ id: item.id, name: item.name }))
      });
    },
    onPageChange(p) {
      this.page.index = p;
      this.fetch();
    },

    saveCreate() {
      // 验证表单
      this.$refs.createForm.validate((valid) => {
        if (!valid) {
          this.$message.warning('请完善必填信息');
          return;
        }
        
        this.create.loading = true;
        const payload = Object.assign({}, this.create.form);
        
        // 如果没有填写编号，生成一个
        if (!payload.code || payload.code.trim() === '') {
          payload.code = 'SUP' + Date.now().toString().slice(-6);
        }
        
        console.log('创建供应商请求数据:', payload);
        
        // 添加更详细的调试信息
        console.log('HTTP 请求 URL:', '/api/partners/suppliers');
        console.log('HTTP 请求方法:', 'POST');
        console.log('HTTP 请求数据:', JSON.stringify(payload, null, 2));
        
        http.post('/partners/suppliers', payload).then((res) => {
          console.log('创建供应商响应:', res);
          console.log('响应状态:', res.status);
          console.log('响应数据:', res.data);
          
          this.$message.success('供应商创建成功');
          this.create.visible = false;
          this.create.loading = false;
          // 重置表单
          this.create.form = {
            code: '',
            name: '',
            contact: '',
            phone: '',
            email: '',
            address: '',
            remark: ''
          };
          this.fetch();
        }).catch(e => {
          this.create.loading = false;
          console.error('创建供应商失败', e);
          console.error('错误详情:', {
            message: e.message,
            response: e.response,
            status: e.response?.status,
            data: e.response?.data
          });
          
          // 提供更详细的错误信息
          let errorMessage = '创建供应商失败';
          if (e.response?.status === 404) {
            errorMessage = '后端服务未启动或接口不存在';
          } else if (e.response?.status === 500) {
            errorMessage = '服务器内部错误: ' + (e.response?.data?.message || '未知错误');
          } else if (e.response?.data?.message) {
            errorMessage = e.response.data.message;
          } else if (e.message) {
            errorMessage = e.message;
          }
          
          this.$message.error(errorMessage);
        });
      });
    },
    saveEdit() {
      this.edit.loading = true;
      const payload = Object.assign({}, this.edit.form);
      http.put(`/partners/suppliers/${payload.id}`, payload).then(() => {
        this.$message.success('更新成功');
        this.edit.visible = false;
        this.edit.loading = false;
        this.fetch();
      }).catch(e => {
        this.edit.loading = false;
        console.error('更新失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '更新失败');
      });
    },
    loadOrders() {
      if (!this.orders.supplierId) return;
      this.orders.loading = true;
      http.get(`/purchasing/orders?supplierId=${this.orders.supplierId}`).then(res => {
        this.orders.list = res?.data?.items || [];
        this.orders.loading = false;
      }).catch(e => {
        this.orders.loading = false;
        console.error('采购清单加载失败', e);
        this.$message.error('采购清单加载失败');
        // 提供模拟数据
        this.orders.list = [
          {
            id: 1,
            orderNo: 'PO202509240001',
            orderDate: '2025-09-20',
            deliveryDate: '2025-10-20',
            totalAmount: 15600.00,
            status: 'pending',
            buyer: '张采购',
            remark: '紧急订单'
          },
          {
            id: 2,
            orderNo: 'PO202509240002',
            orderDate: '2025-09-18',
            deliveryDate: '2025-10-15',
            totalAmount: 8900.50,
            status: 'confirmed',
            buyer: '李采购',
            remark: '常规补货'
          }
        ];
      });
    },
    getOrderStatusType(status) {
      const types = {
        'pending': 'warning',
        'confirmed': 'success',
        'delivered': 'info',
        'cancelled': 'danger'
      };
      return types[status] || 'info';
    },
    getOrderStatusText(status) {
      const texts = {
        'pending': '待确认',
        'confirmed': '已确认',
        'delivered': '已交付',
        'cancelled': '已取消'
      };
      return texts[status] || '未知';
    },
    createOrder() {
      this.$router.push('/purchasing/orders/new');
    },
    viewOrder(order) {
      this.$router.push(`/purchasing/orders/${order.id}`);
    },
    editOrder(order) {
      this.$router.push(`/purchasing/orders/${order.id}/edit`);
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
          contact: this.query.contact || undefined,
          phone: this.query.phone || undefined,
          sales: this.query.sales || undefined
        };
        const res = await http.get('/partners/suppliers', { params });
        console.log('供应商 API 响应:', res);
        
        // 处理 ApiResponse 包装的数据
        const apiResponse = res?.data || {};
        const data = apiResponse.data || {};
        console.log('供应商解析的数据:', data);
        
        const list = Array.isArray(data.items) ? data.items : [];
        this.page.total = data.total != null ? data.total : list.length;
        
        console.log('供应商最终列表数据:', list);
        this.rows = list.map(x => ({
          id: x.id || x.code || '',
          createdAt: x.createdAt || '',
          code: x.code || '',
          name: x.name || '',
          contact: x.contact || '',
          phone: x.phone || '',
          purchaser: x.purchaser || '',
          enabled: x.enabled !== false
        }));
      } catch (e) {
        console.error('供应商数据加载失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '供应商数据加载失败');
      } finally {
        this.loading = false;
      }
    }
  }
};
</script>

<style scoped>
.orders-header {
  margin-bottom: 16px;
}

.orders-footer {
  margin-top: 16px;
  text-align: right;
  color: #666;
  font-size: 14px;
}

.w-full {
  width: 100%;
}

/* 开关样式优化 */
.status-switch {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
  min-width: 120px;
}

.status-switch .el-switch {
  display: flex;
  align-items: center;
}

.status-switch .el-switch__label {
  font-size: 12px;
  white-space: nowrap;
  min-width: 24px;
  text-align: center;
}

.status-switch .el-switch__label.el-switch__label--left {
  margin-right: 10px;
}

.status-switch .el-switch__label.el-switch__label--right {
  margin-left: 10px;
}

/* 确保开关核心部分有足够宽度 */
.status-switch .el-switch__core {
  min-width: 40px;
}

.suppliers-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.mt-2 { margin-top: 12px; }
.actions { margin-top: 12px; display: flex; gap: 8px; }
.table-card { margin-top: 8px; }
.table-actions { margin-bottom: 8px; display: flex; gap: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.form-row { margin-bottom: 12px; }
.form-row:last-child { margin-bottom: 0; }
.section { margin-bottom: 16px; }
.section-header { display: flex; align-items: center; justify-content: space-between; margin: 8px 0 12px; }
.section-title { font-weight: 600; color: #344054; }


</style>