<template>
  <div class="warehouses-page">
    <el-card class="toolbar" shadow="never">
      <el-row :gutter="12">
        <el-col :md="8" :sm="12">
          <el-input v-model="query.code" placeholder="仓库编号" clearable />
        </el-col>
        <el-col :md="8" :sm="12">
          <el-input v-model="query.name" placeholder="仓库名称" clearable />
        </el-col>
        <el-col :md="8" :sm="12">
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
        <el-button @click="onCreate" :disabled="loading">新建</el-button>
        <el-button type="danger" :disabled="!hasSelection || loading" @click="onBatchDelete">删除</el-button>
      </div>
    </el-card>

    <el-card class="table-card" shadow="hover" v-loading="loading">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="仓库定义" name="warehouses"></el-tab-pane>
      </el-tabs>

      <el-table
        :data="rows"
        border
        row-key="id"
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        @selection-change="onSelectionChange"
      >
        <el-table-column type="selection" width="48"></el-table-column>
        <el-table-column prop="code" label="仓库编号" min-width="140"></el-table-column>
        <el-table-column prop="name" label="仓库名称" min-width="160"></el-table-column>
        <el-table-column prop="type" label="仓库类型" width="120">
          <template slot-scope="scope">
            <el-tag v-if="scope.row.type === 'cold'" type="info">冷藏仓库</el-tag>
            <el-tag v-else-if="scope.row.type === 'dangerous'" type="danger">危险品仓库</el-tag>
            <el-tag v-else type="">普通仓库</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="location" label="位置" min-width="180"></el-table-column>
        <el-table-column prop="manager" label="管理员" width="100"></el-table-column>
        <el-table-column prop="phone" label="联系电话" width="140"></el-table-column>
        <el-table-column prop="capacity" label="容量" width="100">
          <template slot-scope="scope">
            {{ scope.row.capacity || 0 }}
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="220" show-overflow-tooltip></el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="160" :formatter="formatCreatedAt"></el-table-column>
        <el-table-column prop="updatedAt" label="更新时间" width="160" :formatter="formatUpdatedAt"></el-table-column>
        <el-table-column label="状态" width="140" align="center">
          <template slot-scope="scope">
            <div class="status-switch-container">
              <span class="switch-label" :class="{active: !scope.row.enabled}">停用</span>
              <el-switch
                v-model="scope.row.enabled"
                active-color="#13ce66"
                inactive-color="#ff4949"
                @change="onToggle(scope.row)"
              >
              </el-switch>
              <span class="switch-label" :class="{active: scope.row.enabled}">启用</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template slot-scope="scope">
            <el-link type="primary" :underline="false" @click="onView(scope.row)">查看编辑</el-link>
            <el-divider direction="vertical"></el-divider>
            <el-popconfirm title="确认删除该仓库?" @confirm="onDelete(scope.row)">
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

    <!-- 新增/编辑对话框 -->
    <el-dialog
      :title="editForm.id ? '编辑仓库' : '新增仓库'"
      :visible.sync="editDialog.visible"
      width="600px"
      @close="onEditDialogClose"
    >
      <el-form
        ref="editForm"
        :model="editForm"
        :rules="editRules"
        label-width="100px"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="仓库编码" prop="code">
              <el-input v-model="editForm.code" placeholder="请输入仓库编码" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="仓库名称" prop="name">
              <el-input v-model="editForm.name" placeholder="请输入仓库名称" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="仓库类型" prop="type">
              <el-select v-model="editForm.type" placeholder="请选择仓库类型" style="width: 100%">
                <el-option label="普通仓库" value="normal"></el-option>
                <el-option label="冷藏仓库" value="cold"></el-option>
                <el-option label="危险品仓库" value="dangerous"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="管理员" prop="manager">
              <el-input v-model="editForm.manager" placeholder="请输入管理员姓名" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="联系电话" prop="phone">
              <el-input v-model="editForm.phone" placeholder="请输入联系电话" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="仓库容量" prop="capacity">
              <el-input v-model="editForm.capacity" placeholder="请输入仓库容量" type="number" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item label="仓库位置" prop="location">
              <el-input v-model="editForm.location" placeholder="请输入仓库位置" />
            </el-form-item>
          </el-col>
        </el-row>
        

        

        
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="editForm.remark"
            type="textarea"
            :rows="3"
            placeholder="请输入备注信息"
          />
        </el-form-item>
      </el-form>
      
      <div slot="footer" class="dialog-footer">
        <el-button @click="editDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="onSave" :loading="editDialog.loading">保存</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'BasicWarehouses',
  metaInfo: { title: '仓库定义' },
  data() {
    return {
      activeTab: 'warehouses',
      loading: false,
      query: { code: '', name: '', status: '' },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      editDialog: {
        visible: false,
        loading: false
      },
      editForm: {
        id: '',
        code: '',
        name: '',
        type: 'normal',
        location: '',
        manager: '',
        phone: '',
        capacity: '',
        remark: ''
      },
      editRules: {
        code: [
          { required: true, message: '请输入仓库编码', trigger: 'blur' },
          { min: 2, max: 20, message: '长度在 2 到 20 个字符', trigger: 'blur' }
        ],
        name: [
          { required: true, message: '请输入仓库名称', trigger: 'blur' },
          { min: 2, max: 50, message: '长度在 2 到 50 个字符', trigger: 'blur' }
        ]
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
      this.query = { code: '', name: '', status: '' };
      this.page.index = 1;
      this.fetch();
    },
    onCreate() {
      this.editForm = {
        id: '',
        code: '',
        name: '',
        type: 'normal',
        location: '',
        manager: '',
        phone: '',
        capacity: '',
        remark: ''
      };
      this.editDialog.visible = true;
    },
    onView(row) {
      this.editForm = {
        id: row.id || '',
        code: row.code || '',
        name: row.name || '',
        type: row.type || 'normal',
        location: row.location || '',
        manager: row.manager || '',
        phone: row.phone || '',
        capacity: row.capacity || '',
        remark: row.remark || ''
      };
      this.editDialog.visible = true;
    },
    onEditDialogClose() {
      this.$refs.editForm && this.$refs.editForm.resetFields();
    },
    async onSave() {
      try {
        await this.$refs.editForm.validate();
        this.editDialog.loading = true;
        
        const formData = { ...this.editForm };
        delete formData.id; // 移除id字段，后端不需要
        
        if (this.editForm.id) {
          // 编辑
          await http.put(`/basic/warehouses/${this.editForm.id}`, formData);
          this.$message.success('仓库更新成功');
        } else {
          // 新增
          await http.post('/basic/warehouses', formData);
          this.$message.success('仓库创建成功');
        }
        
        this.editDialog.visible = false;
        this.fetch();
      } catch (error) {
        console.error('保存仓库失败:', error);
        this.$message.error(error?.response?.data?.message || error.message || '保存失败');
      } finally {
        this.editDialog.loading = false;
      }
    },
    onAddChild(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少仓库标识');
      this.$message(`为 ${id} 新增子仓库开发中`);
    },
    onDelete(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少仓库标识');
      http.delete(`/basic/warehouses/${encodeURIComponent(id)}`).then(() => {
        this.$message.success('删除成功');
        this.fetch();
      }).catch(e => {
        console.error('删除失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '删除失败');
      });
    },
    async onBatchDelete() {
      try {
        if (!this.selection.length) {
          this.$message.warning('请先选择要删除的仓库');
          return;
        }
        
        const ids = this.selection.map(r => Number(r.id)).filter(id => Number.isInteger(id) && id > 0);
        if (ids.length === 0) {
          this.$message.error('选择的仓库数据无效');
          return;
        }
        
        // 显示详细的确认信息
        const warehouseNames = this.selection.map(x => x.name || x.code || '未知').join('、');
        await this.$confirm(
          `确定要删除以下 ${ids.length} 个仓库吗？
${warehouseNames}

删除后不可恢复，请谨慎操作！`, 
          '批量删除确认', 
          { 
            type: 'warning',
            confirmButtonText: '确定删除',
            cancelButtonText: '取消',
            dangerouslyUseHTMLString: false
          }
        );
        
        console.log('批量删除仓库，IDs:', ids);
        await http.post('/basic/warehouses/batch-delete', { ids });
        this.$message.success(`已成功删除 ${ids.length} 个仓库`);
        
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
    onToggle(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少仓库标识');
      http.patch(`/basic/warehouses/${encodeURIComponent(id)}/enable`, { enabled: row.enabled }).then(() => {
        this.$message.success(row.enabled ? '已启用' : '已停用');
      }).catch(e => {
        console.error('状态切换失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '状态切换失败');
        row.enabled = !row.enabled;
      });
    },
    toggleWarehouseStatus(row) {
      // 切换状态
      row.enabled = !row.enabled;
      this.onToggle(row);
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
    formatDate(val) {
      if (!val) return '';
      if (typeof val === 'string') {
        const m = val.match(/^(\d{4}-\d{2}-\d{2})[ T](\d{2}:\d{2})/);
        return m ? `${m[1]} ${m[2]}` : val.slice(0, 16);
      }
      const d = new Date(val);
      if (isNaN(d.getTime())) return '';
      const pad = n => (n < 10 ? '0' + n : '' + n);
      const yyyy = d.getFullYear();
      const mm = pad(d.getMonth() + 1);
      const dd = pad(d.getDate());
      const hh = pad(d.getHours());
      const mi = pad(d.getMinutes());
      return `${yyyy}-${mm}-${dd} ${hh}:${mi}`;
    },
    formatCreatedAt(row, column, cellValue) {
      return this.formatDate(cellValue || row.created_at);
    },
    formatUpdatedAt(row, column, cellValue) {
      return this.formatDate(cellValue || row.updated_at);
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
        const res = await http.get('/basic/warehouses', { params });
        console.log('仓库API响应:', res);
        
        const parsed = this.normalizePageData(res);
        const list = parsed.list;
        console.log('最终列表:', list);
        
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

        this.rows = list.map(x => ({
          id: x.id || x.code || '',
          code: x.code || '',
          name: x.name || '',
          type: x.type || 'normal',
          location: x.location || '',
          manager: x.manager || '',
          phone: x.phone || '',
          capacity: x.capacity || 0,
          currentUsage: x.currentUsage || x.current_usage || 0,
          remark: x.remark || '',
          createdAt: x.createdAt || x.created_at || '',
          updatedAt: x.updatedAt || x.updated_at || '',
          enabled: x.enabled !== false,
          children: Array.isArray(x.children)
            ? x.children.map(c => ({
                id: c.id || c.code || '',
                code: c.code || '',
                name: c.name || '',
                type: c.type || 'normal',
                location: c.location || '',
                manager: c.manager || '',
                phone: c.phone || '',
                capacity: c.capacity || 0,
                currentUsage: c.currentUsage || c.current_usage || 0,
                remark: c.remark || '',
                createdAt: c.createdAt || c.created_at || '',
                updatedAt: c.updatedAt || c.updated_at || '',
                enabled: c.enabled !== false
              }))
            : undefined
        }));
      } catch (e) {
        console.error('仓库数据加载失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '仓库数据加载失败');
      } finally {
        this.loading = false;
      }
    }
  }
};
</script>

<style scoped>
.warehouses-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.actions { margin-top: 12px; display: flex; gap: 8px; }
.table-card { margin-top: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }

.status-switch {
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