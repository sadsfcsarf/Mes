<template>
  <div class="logistics-page">
    <el-card class="toolbar" shadow="never">
      <el-row :gutter="12">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.code" placeholder="物流商编号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.name" placeholder="物流商名称" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.status" placeholder="状态" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="启用" value="enabled"></el-option>
            <el-option label="停用" value="disabled"></el-option>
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
      <div class="table-actions">
        <el-button type="primary" icon="el-icon-plus" @click="onCreate">新建</el-button>
        <el-button type="danger" icon="el-icon-delete" :disabled="!hasSelection" @click="onBatchDelete">删除</el-button>
      </div>

      <div class="table-container">
        <el-table :data="rows" border stripe @selection-change="onSelectionChange" style="width: 100%; min-width: 1200px;">
        <el-table-column type="selection" width="48"></el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="160"></el-table-column>
        <el-table-column prop="code" label="物流商编号" min-width="120"></el-table-column>
        <el-table-column prop="name" label="物流商名称" min-width="160" show-overflow-tooltip></el-table-column>
        <el-table-column prop="contact" label="联系人" min-width="100" show-overflow-tooltip></el-table-column>
        <el-table-column prop="phone" label="联系电话" min-width="140" show-overflow-tooltip></el-table-column>
        <el-table-column prop="serviceArea" label="服务区域" min-width="120" show-overflow-tooltip></el-table-column>
        <el-table-column prop="priceLevel" label="价格水平" min-width="100" align="center">
          <template slot-scope="scope">
            <el-tag :type="scope.row.priceLevel === 'high' ? 'danger' : (scope.row.priceLevel === 'medium' ? 'warning' : 'success')" size="small">
              {{ scope.row.priceLevel === 'high' ? '高' : (scope.row.priceLevel === 'medium' ? '中' : '低') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="enabled" label="状态" width="180" align="center">
          <template slot-scope="scope">
            <div class="status-switch-container">
              <span class="switch-label left" :class="{ active: !scope.row.enabled }">停用</span>
              <el-switch
                :value="scope.row.enabled"
                active-color="#13ce66"
                inactive-color="#ff4949"
                @change="toggleEnable(scope.row, $event)"
              />
              <span class="switch-label right" :class="{ active: scope.row.enabled }">启用</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template slot-scope="scope">
            <el-button size="mini" type="primary" @click="onView(scope.row)">查看编辑</el-button>
            <el-popconfirm title="确认删除该物流商?" @confirm="onDelete(scope.row)" confirm-button-text="确定" cancel-button-text="取消">
              <el-button slot="reference" size="mini" type="danger">删除</el-button>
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
    </div>
    </el-card>

    <!-- 新建物流商弹窗 -->
    <el-dialog title="新建物流商" :visible.sync="create.visible" width="720px">
      <el-form :model="create.form" label-width="120px">
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="物流商编号">
              <el-input v-model="create.form.code" placeholder="不输入则自动生成" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="物流商名称" required>
              <el-input v-model="create.form.name" />
            </el-form-item>
          </el-col>
        </el-row>
            
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="联系人">
              <el-input v-model="create.form.contactPerson" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="联系电话">
              <el-input v-model="create.form.phone" placeholder="多个电话用逗号分隔" />
            </el-form-item>
          </el-col>
        </el-row>
            
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="邮箱">
              <el-input v-model="create.form.email" type="email" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="价格水平">
              <el-select v-model="create.form.priceLevel" placeholder="请选择" class="w-full">
                <el-option label="高" value="high"></el-option>
                <el-option label="中" value="medium"></el-option>
                <el-option label="低" value="low"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
            
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="运输方式">
              <el-input v-model="create.form.transportType" placeholder="如：road,air,sea" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="服务评级">
              <el-input-number v-model="create.form.serviceRating" :min="0" :max="5" :step="0.1" class="w-full" />
            </el-form-item>
          </el-col>
        </el-row>
            
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="服务区域">
              <el-input v-model="create.form.serviceArea" placeholder="如：全国、华东、华南" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="地址">
              <el-input v-model="create.form.address" placeholder="详细地址" />
            </el-form-item>
          </el-col>
        </el-row>
            
        <el-row :gutter="12">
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
    
    <!-- 编辑物流商弹窗 -->
    <el-dialog title="编辑物流商" :visible.sync="edit.visible" width="720px">
      <el-form :model="edit.form" label-width="120px">
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="物流商编号">
              <el-input v-model="edit.form.code" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="物流商名称" required>
              <el-input v-model="edit.form.name" />
            </el-form-item>
          </el-col>
        </el-row>
            
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="联系人">
              <el-input v-model="edit.form.contactPerson" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="联系电话">
              <el-input v-model="edit.form.phone" />
            </el-form-item>
          </el-col>
        </el-row>
            
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="邮箱">
              <el-input v-model="edit.form.email" type="email" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="价格水平">
              <el-select v-model="edit.form.priceLevel" placeholder="请选择" class="w-full">
                <el-option label="高" value="high"></el-option>
                <el-option label="中" value="medium"></el-option>
                <el-option label="低" value="low"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
            
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="运输方式">
              <el-input v-model="edit.form.transportType" placeholder="如：road,air,sea" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="服务评级">
              <el-input-number v-model="edit.form.serviceRating" :min="0" :max="5" :step="0.1" class="w-full" />
            </el-form-item>
          </el-col>
        </el-row>
            
        <el-row :gutter="12">
          <el-col :md="12" :sm="24">
            <el-form-item label="服务区域">
              <el-input v-model="edit.form.serviceArea" placeholder="如：全国、华东、华南" />
            </el-form-item>
          </el-col>
          <el-col :md="12" :sm="24">
            <el-form-item label="地址">
              <el-input v-model="edit.form.address" placeholder="详细地址" />
            </el-form-item>
          </el-col>
        </el-row>
            
        <el-row :gutter="12">
          <el-col :md="24" :sm="24">
            <el-form-item label="备注">
              <el-input type="textarea" :rows="3" v-model="edit.form.remark" />
            </el-form-item>
          </el-col>
        </el-row>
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
  name: 'PartnersLogistics',
  metaInfo: { title: '物流商管理' },
  data() {
    return {
      loading: false,
      query: { code: '', name: '', status: '' },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      create: {
        visible: false,
        loading: false,
        form: { 
          code: '', 
          name: '', 
          contactPerson: '', 
          phone: '',
          email: '',
          address: '',
          serviceArea: '',
          transportType: '',
          priceLevel: 'medium',
          serviceRating: 4.0,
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
          contactPerson: '', 
          phone: '',
          email: '',
          address: '',
          serviceArea: '',
          transportType: '',
          priceLevel: 'medium',
          serviceRating: 4.0,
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
    onSearch() {
      this.page.index = 1;
      this.fetch();
    },
    onReset() {
      this.query = { code: '', name: '', status: '' };
      this.page.index = 1;
      this.fetch();
    },
    onExport() {
      const p = new URLSearchParams({
        code: this.query.code || '',
        name: this.query.name || '',
        status: this.query.status || '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/partners/logistics/export?${p.toString()}`, '_blank');
    },
    onCreate() {
      this.resetCreateForm();
      this.create.visible = true;
    },
    onView(row) {
      if (!row || !row.id) {
        this.$message.error('缺少物流商标识');
        return;
      }
      
      // 加载物流商详情并打开编辑对话框
      this.loadLogisticsDetail(row.id);
    },
    onDelete(row) {
      if (!row || !row.id) {
        this.$message.error('缺少物流商标识');
        return;
      }
      
      this.$confirm('确认删除该物流商吗？删除后不可恢复。', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        http.delete(`/partners/logistics/${row.id}`).then(() => {
          this.$message.success('删除成功');
          this.fetch();
        }).catch(e => {
          console.error('删除失败', e);
          this.$message.error(e?.response?.data?.message || e.message || '删除失败');
        });
      }).catch(() => {
        this.$message.info('已取消删除');
      });
    },
    async onBatchDelete() {
      try {
        if (!this.hasSelection) {
          this.$message.warning('请先选择要删除的物流商');
          return;
        }
        
        const ids = this.selection.map(r => Number(r.id)).filter(id => Number.isInteger(id) && id > 0);
        if (ids.length === 0) {
          this.$message.error('选择的物流商数据无效');
          return;
        }
        
        // 显示详细的确认信息
        const logisticsNames = this.selection.map(x => x.name || x.code || '未知').join('、');
        await this.$confirm(
          `确定要删除以下 ${ids.length} 个物流商吗？
${logisticsNames}

删除后不可恢复，请谨慎操作！`, 
          '批量删除确认', 
          { 
            type: 'warning',
            confirmButtonText: '确定删除',
            cancelButtonText: '取消',
            dangerouslyUseHTMLString: false
          }
        );
        
        console.log('批量删除物流商，IDs:', ids);
        await http.post('/partners/logistics/batch-delete', { ids });
        this.$message.success(`已成功删除 ${ids.length} 个物流商`);
        
        // 清空选择状态
        this.selection = [];
        this.$refs.table && this.$refs.table.clearSelection();
        this.fetch();
      } catch(e) {
        if (e !== 'cancel') {
          console.error('批量删除失败', e);
          this.$message.error(e?.response?.data?.message || e.message || '批量删除失败');
        }
      }
    },
    toggleEnable(row, val) {
      if (!row || !row.id) {
        this.$message.error('缺少物流商标识');
        return;
      }
      
      const status = val ? 'active' : 'disabled';
      http.put(`/partners/logistics/${row.id}/status`, { status }).then(() => {
        this.$message.success(val ? '已启用' : '已停用');
        this.fetch();
      }).catch(e => {
        console.error('状态切换失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '状态切换失败');
      });
    },
    onSelectionChange(list) {
      this.selection = list || [];
    },
    onPageChange(p) {
      this.page.index = p;
      this.fetch();
    },
    saveCreate() {
      if (!this.create.form.name) {
        this.$message.error('请输入物流商名称');
        return;
      }
      
      this.create.loading = true;
      const payload = {
        code: this.create.form.code,
        name: this.create.form.name,
        contactPerson: this.create.form.contactPerson,
        phone: this.create.form.phone,
        email: this.create.form.email,
        address: this.create.form.address,
        serviceArea: this.create.form.serviceArea || '全国',
        transportType: this.create.form.transportType || 'road',
        priceLevel: this.create.form.priceLevel || 'medium',
        serviceRating: this.create.form.serviceRating || 4.0,
        remark: this.create.form.remark
      };
      
      http.post('/partners/logistics', payload).then(() => {
        this.$message.success('物流商创建成功');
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
        
        console.log('=== 前端发送请求参数 ===', params);
        const res = await http.get('/partners/logistics', { params });
        console.log('=== 前端接收到的响应 ===', res);
        
        const data = res?.data?.data || res?.data || {};
        console.log('=== 响应数据结构 ===', data);
        
        const list = Array.isArray(data.items) ? data.items : (Array.isArray(data) ? data : []);
        console.log('=== 解析后的列表数据 ===', list);
        
        this.page.total = data.total != null ? data.total : list.length;
        this.rows = list.map(x => ({
          id: x.id,
          createdAt: this.formatDate(x.createdAt || x.created_at),
          code: x.code || '',
          name: x.name || '',
          contact: x.contactPerson || x.contact_person || x.contact || '',
          phone: x.phone || '',
          email: x.email || '',
          address: x.address || '',
          serviceArea: x.serviceArea || x.service_area || '全国',
          transportType: x.transportType || x.transport_type || 'road',
          priceLevel: x.priceLevel || x.price_level || 'medium',
          serviceRating: x.serviceRating || x.service_rating || 4.0,
          status: x.status || 'active',
          enabled: x.status === 'active',
          remark: x.remark || ''
        }));
        
        console.log('=== 处理后的表格数据 ===', this.rows);
        
        if (this.rows.length === 0) {
          console.warn('=== 警告：处理后的数据为空 ===');
          this.$message.warning('未获取到物流商数据，请检查数据库连接');
        } else {
          console.log(`=== 成功加载 ${this.rows.length} 条物流商数据 ===`);
        }
        
      } catch (e) {
        console.error('=== 物流商数据加载失败 ===', e);
        console.error('=== 错误详情 ===', {
          message: e.message,
          response: e.response,
          status: e.response?.status,
          data: e.response?.data
        });
        this.$message.error(e?.response?.data?.message || e.message || '物流商数据加载失败');
      } finally {
        this.loading = false;
      }
    },
    loadLogisticsDetail(id) {
      this.edit.loading = true;
      http.get(`/partners/logistics/${id}`).then(res => {
        const data = res?.data?.data || res?.data || {};
        this.edit.form = {
          id: data.id,
          code: data.code || '',
          name: data.name || '',
          contactPerson: data.contactPerson || data.contact_person || '',
          phone: data.phone || '',
          email: data.email || '',
          address: data.address || '',
          serviceArea: data.serviceArea || data.service_area || '',
          transportType: data.transportType || data.transport_type || '',
          priceLevel: data.priceLevel || data.price_level || 'medium',
          serviceRating: data.serviceRating || data.service_rating || 4.0,
          remark: data.remark || ''
        };
        this.edit.visible = true;
        this.edit.loading = false;
      }).catch(e => {
        this.edit.loading = false;
        console.error('物流商详情加载失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '物流商详情加载失败');
      });
    },
    saveEdit() {
      if (!this.edit.form.name) {
        this.$message.error('请输入物流商名称');
        return;
      }
      
      this.edit.loading = true;
      const payload = {
        code: this.edit.form.code,
        name: this.edit.form.name,
        contactPerson: this.edit.form.contactPerson,
        phone: this.edit.form.phone,
        email: this.edit.form.email,
        address: this.edit.form.address,
        serviceArea: this.edit.form.serviceArea,
        transportType: this.edit.form.transportType,
        priceLevel: this.edit.form.priceLevel,
        serviceRating: this.edit.form.serviceRating,
        status: 'active',
        remark: this.edit.form.remark
      };
      
      http.put(`/partners/logistics/${this.edit.form.id}`, payload).then(() => {
        this.$message.success('物流商修改成功');
        this.edit.visible = false;
        this.edit.loading = false;
        this.fetch();
      }).catch(e => {
        this.edit.loading = false;
        console.error('修改失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '修改失败');
      });
    },
    resetCreateForm() {
      this.create.form = {
        code: '',
        name: '',
        contactPerson: '',
        phone: '',
        email: '',
        address: '',
        serviceArea: '',
        transportType: '',
        priceLevel: 'medium',
        serviceRating: 4.0,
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
    },
  }
};
</script>

<style scoped>
.logistics-page { 
  color: #1f2d3d; 
  padding: 20px;
}
.toolbar { 
  margin-bottom: 12px; 
}
.actions { 
  margin-top: 12px; 
  display: flex; 
  gap: 8px; 
}
.table-card { 
  margin-top: 8px; 
}
.table-container {
  overflow-x: auto;
  min-height: 400px;
}
.table-actions { 
  margin-bottom: 8px; 
  display: flex; 
  gap: 8px; 
}
.pager { 
  display: flex; 
  justify-content: flex-end; 
  margin-top: 12px; 
}

/* 表格样式优化 */
.el-table {
  font-size: 14px;
}

.el-table th {
  background-color: #fafafa;
  color: #606266;
  font-weight: 600;
}

.el-table td {
  padding: 12px 0;
}

/* 弹窗样式优化 */
.el-dialog__body {
  padding: 20px;
}

.el-form-item {
  margin-bottom: 18px;
}

.el-form-item__label {
  font-weight: 500;
  color: #606266;
}

/* 按钮样式 */
.el-button {
  margin-right: 8px;
}

.el-button:last-child {
  margin-right: 0;
}

/* 状态开关容器样式 */
.status-switch-container {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
}

.switch-label {
  font-size: 12px;
  color: #909399;
  font-weight: 400;
  transition: all 0.3s;
  white-space: nowrap;
  user-select: none;
}

.switch-label.active {
  color: #606266;
  font-weight: 500;
}

.switch-label.left.active {
  color: #ff4949;
}

.switch-label.right.active {
  color: #13ce66;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .toolbar .el-row {
    flex-direction: column;
  }
  
  .actions {
    flex-direction: column;
    align-items: stretch;
  }
  
  .el-table {
    font-size: 12px;
  }
}

/* 输入框样式 */
.w-full {
  width: 100%;
}

/* 数字输入框样式 */
.el-input-number {
  width: 100%;
}

.el-input-number .el-input__inner {
  text-align: left;
}
</style>