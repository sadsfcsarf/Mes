<template>
  <div class="employees-page">
    <el-card class="toolbar" shadow="never">
      <el-row :gutter="12">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.employeeNo" placeholder="员工编号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.name" placeholder="姓名" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.department" placeholder="部门" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.position" placeholder="职位" clearable />
        </el-col>
      </el-row>
      <el-row :gutter="12" class="mt-2">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.phone" placeholder="手机号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.status" placeholder="状态" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="在职" value="active"></el-option>
            <el-option label="离职" value="disabled"></el-option>
          </el-select>
        </el-col>
        <el-col :md="6" :sm="12">
          <el-checkbox v-model="query.allEmployees">显示全部员工</el-checkbox>
        </el-col>
        <el-col :md="6" :sm="12">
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
        <el-tab-pane label="员工管理" name="employees"></el-tab-pane>
      </el-tabs>

      <div class="table-actions">
        <el-button type="primary" icon="el-icon-plus" @click="onCreate">新建</el-button>
        <el-button type="danger" icon="el-icon-delete" :disabled="!hasSelection" @click="onBatchDelete">删除</el-button>
      </div>

      <el-table :data="rows" border stripe @selection-change="onSelectionChange">
        <el-table-column type="selection" width="48"></el-table-column>
        <el-table-column type="index" label="序号" width="60"></el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="160" sortable></el-table-column>
        <el-table-column prop="employeeNo" label="员工编号" width="120"></el-table-column>
        <el-table-column prop="name" label="姓名" width="100"></el-table-column>
        <el-table-column prop="gender" label="性别" width="80"></el-table-column>
        <el-table-column prop="department" label="部门" width="120"></el-table-column>
        <el-table-column prop="position" label="职位" width="120"></el-table-column>
        <el-table-column prop="phone" label="手机号" width="140"></el-table-column>
        <el-table-column prop="email" label="邮箱" width="160"></el-table-column>
        <el-table-column prop="hireDate" label="入职日期" width="120"></el-table-column>
        <el-table-column prop="salary" label="薪资" width="100"></el-table-column>
        <el-table-column prop="status" label="状态" width="140" align="center">
          <template slot-scope="scope">
            <div class="status-switch-container">
              <span class="switch-label" :class="{active: scope.row.status !== 'active'}">离职</span>
              <el-switch 
                :value="scope.row.status === 'active'" 
                @change="toggleEnable(scope.row, $event)" 
                active-color="#13ce66"
                inactive-color="#ff4949"
              >
              </el-switch>
              <span class="switch-label" :class="{active: scope.row.status === 'active'}">在职</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template slot-scope="scope">
            <el-link type="primary" :underline="false" @click="onView(scope.row)">查看编辑</el-link>
            <el-divider direction="vertical"></el-divider>
            <el-popconfirm title="确认删除该员工?" @confirm="onDelete(scope.row)" confirm-button-text="确定" cancel-button-text="取消">
              <el-link slot="reference" :underline="false">删除</el-link>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :page-sizes="[5,10,20,50,100]"
          :page-size="page.size"
          :current-page="page.index"
          :total="page.total"
          @current-change="onPageChange"
          @size-change="onPageSizeChange"
        />
      </div>
    </el-card>

    <!-- 新建员工对话框 -->
    <el-dialog
      title="新建员工"
      :visible.sync="createDialog.visible"
      width="800px"
      @close="onCreateDialogClose"
    >
      <el-form
        ref="createForm"
        :model="createForm"
        :rules="createRules"
        label-width="100px"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="员工编号" prop="employeeNo">
              <el-input v-model="createForm.employeeNo" placeholder="不填写则自动生成" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="员工姓名" prop="name">
              <el-input v-model="createForm.name" placeholder="请输入员工姓名" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="性别" prop="gender">
              <el-radio-group v-model="createForm.gender">
                <el-radio label="male">男</el-radio>
                <el-radio label="female">女</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="createForm.phone" placeholder="请输入手机号" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="部门" prop="department">
              <el-input v-model="createForm.department" placeholder="请输入部门" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="职位" prop="position">
              <el-input v-model="createForm.position" placeholder="请输入职位" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="createForm.email" placeholder="请输入邮箱" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="入职日期" prop="hireDate">
              <el-date-picker
                v-model="createForm.hireDate"
                type="date"
                placeholder="选择入职日期"
                style="width: 100%"
                format="yyyy-MM-dd"
                value-format="yyyy-MM-dd"
              />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="薪资" prop="salary">
              <el-input v-model="createForm.salary" placeholder="请输入薪资" type="number" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="紧急联系人" prop="emergencyContact">
              <el-input v-model="createForm.emergencyContact" placeholder="请输入紧急联系人" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="紧急联系电话" prop="emergencyPhone">
              <el-input v-model="createForm.emergencyPhone" placeholder="请输入紧急联系电话" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="地址" prop="address">
              <el-input v-model="createForm.address" placeholder="请输入地址" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="createForm.remark"
            type="textarea"
            :rows="3"
            placeholder="请输入备注信息"
          />
        </el-form-item>
      </el-form>
      
      <div slot="footer" class="dialog-footer">
        <el-button @click="createDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="onSaveCreate" :loading="createDialog.loading">保存</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'SystemEmployees',
  metaInfo: { title: '员工管理' },
  data() {
    return {
      activeTab: 'employees',
      loading: false,
      query: {
        employeeNo: '',
        name: '',
        department: '',
        position: '',
        phone: '',
        status: '',
        allEmployees: false
      },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      createDialog: {
        visible: false,
        loading: false
      },
      createForm: {
        employeeNo: '',
        name: '',
        gender: 'male',
        department: '',
        position: '',
        phone: '',
        email: '',
        hireDate: '',
        salary: '',
        address: '',
        emergencyContact: '',
        emergencyPhone: '',
        remark: ''
      },
      createRules: {
        name: [
          { required: true, message: '请输入员工姓名', trigger: 'blur' },
          { min: 2, max: 20, message: '长度在 2 到 20 个字符', trigger: 'blur' }
        ],
        department: [
          { required: true, message: '请输入部门', trigger: 'blur' }
        ],
        position: [
          { required: true, message: '请输入职位', trigger: 'blur' }
        ],
        phone: [
          { required: true, message: '请输入手机号', trigger: 'blur' },
          { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
        ],
        email: [
          { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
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
    // 统一解析后端分页返回，兼容更多字段命名，确保 total 正确
    normalizePageData(res) {
      const root = res && res.data ? res.data : res;
      const data = root && typeof root === 'object' && 'data' in root ? (root.data || {}) : (root || {});
      const list =
        (Array.isArray(data.items) && data.items) ||
        (Array.isArray(data.list) && data.list) ||
        (Array.isArray(data.rows) && data.rows) ||
        (Array.isArray(data.content) && data.content) ||
        (Array.isArray(data.records) && data.records) ||
        (Array.isArray(data.record) && data.record) ||
        (Array.isArray(root.items) && root.items) ||
        (Array.isArray(root.list) && root.list) ||
        (Array.isArray(root.rows) && root.rows) ||
        (Array.isArray(root.content) && root.content) ||
        (Array.isArray(root.records) && root.records) ||
        (Array.isArray(root) ? root : []);

      // 常见 total 字段
      let totalRaw =
        (data.total ?? data.totalCount ?? data.totalElements ?? data.count ?? data.totalRecords ??
         root.total ?? root.totalCount ?? root.totalElements ?? root.count ?? root.totalRecords);

      // 若只给了总页数，尝试用页大小推算
      if ((totalRaw == null || totalRaw === '') && (data.pages != null || data.totalPages != null)) {
        const pages = Number(data.pages ?? data.totalPages);
        const size = Number(data.size ?? data.pageSize ?? (this.page && this.page.size));
        if (Number.isFinite(pages) && Number.isFinite(size)) {
          totalRaw = pages * size;
        }
      }

      const total = Number.isFinite(Number(totalRaw)) ? Number(totalRaw) : (Array.isArray(list) ? list.length : 0);
      return { list: Array.isArray(list) ? list : [], total };
    },
    // 当后端未真正分页（返回全量列表）时，启用前端分页兜底
    shouldClientPage(list, total) {
      const len = Array.isArray(list) ? list.length : 0;
      return len === Number(total || 0) && len > Number((this.page && this.page.size) || 0);
    },
    pageSlice(list) {
      const size = Number((this.page && this.page.size)) || 10;
      const idx = Number((this.page && this.page.index)) || 1;
      const start = (idx - 1) * size;
      const end = start + size;
      return (Array.isArray(list) ? list : []).slice(start, end);
    },
    onSearch() {
      this.page.index = 1;
      this.fetch();
    },
    onReset() {
      this.query = { employeeNo: '', name: '', department: '', position: '', phone: '', status: '', allEmployees: false };
      this.page.index = 1;
      this.fetch();
    },
    onExport() {
      const params = new URLSearchParams({
        employeeNo: this.query.employeeNo || '',
        name: this.query.name || '',
        department: this.query.department || '',
        position: this.query.position || '',
        phone: this.query.phone || '',
        status: this.query.status || '',
        allEmployees: this.query.allEmployees ? 'true' : '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/system/employees/export?${params.toString()}`, '_blank');
    },
    onCreate() {
      this.createDialog.visible = true;
      this.resetCreateForm();
    },
    onView(row) {
      const id = row && row.id ? row.id : '';
      if (!id) return this.$message.info('缺少员工标识');
      this.$message(`查看编辑：${id}`);
    },
    onDelete(row) {
      const id = row && row.id ? row.id : '';
      if (!id) return this.$message.info('缺少员工标识');
      http.delete(`/system/employees/${encodeURIComponent(id)}`).then(() => {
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
          this.$message.warning('请先选择要删除的员工');
          return;
        }
        
        const ids = this.selection.map(r => Number(r.id)).filter(id => Number.isInteger(id) && id > 0);
        if (ids.length === 0) {
          this.$message.error('选择的员工数据无效');
          return;
        }
        
        // 显示详细的确认信息
        const employeeNames = this.selection.map(x => `${x.name}(${x.employeeNo})`).join('、');
        await this.$confirm(
          `确定要删除以下 ${ids.length} 个员工吗？
${employeeNames}

删除后不可恢复，请谨慎操作！`, 
          '批量删除确认', 
          { 
            type: 'warning',
            confirmButtonText: '确定删除',
            cancelButtonText: '取消',
            dangerouslyUseHTMLString: false
          }
        );
        
        console.log('批量删除员工，IDs:', ids);
        await http.post('/system/employees/batch-delete', { ids });
        this.$message.success(`已成功删除 ${ids.length} 个员工`);
        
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
    toggleEnable(row, toEnable) {
      const id = row && row.id ? row.id : '';
      if (!id) return this.$message.info('缺少员工标识');
      http.patch(`/system/employees/${encodeURIComponent(id)}/enable`, { enabled: toEnable }).then(() => {
        this.$message.success(toEnable ? '已设置为在职' : '已设置为离职');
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
    onPageSizeChange(sz) {
      this.page.size = sz;
      this.page.index = 1;
      this.fetch();
    },
    async fetch() {
      this.loading = true;
      this.rows = [];
      try {
        const params = {
          // 广泛兼容多种分页参数命名
          page: this.page.index,
          size: this.page.size,
          pageNum: this.page.index,
          pageSize: this.page.size,
          current: this.page.index,
          limit: this.page.size,
          employeeNo: this.query.employeeNo || undefined,
          name: this.query.name || undefined,
          department: this.query.department || undefined,
          position: this.query.position || undefined,
          phone: this.query.phone || undefined,
          status: this.query.status || undefined,
          allEmployees: this.query.allEmployees ? true : undefined
        };
        const res = await http.get('/system/employees', { params });
        console.log('员工API响应:', res);
        
        const parsed = this.normalizePageData(res);
        const list = parsed.list || [];
        this.page.total = parsed.total;

        // 若后端未做分页，前端做兜底分页切片
        const viewList = this.shouldClientPage(list, this.page.total) ? this.pageSlice(list) : list;

        // 越界页码校正：避免出现空白页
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

        console.log('员工最终列表数据:', viewList);
        this.rows = (viewList || []).map(x => ({
          id: x.id || '',
          createdAt: x.createdAt || x.created_at || '',
          employeeNo: x.employeeNo || '',
          name: x.name || '',
          gender: x.gender === 'female' ? '女' : '男',
          department: x.department || '',
          position: x.position || '',
          phone: x.phone || '',
          email: x.email || '',
          hireDate: x.hireDate || '',
          salary: x.salary || '',
          status: x.status || 'active'
        }));
      } catch (e) {
        console.error('员工数据加载失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '员工数据加载失败');
      } finally {
        this.loading = false;
      }
    },
    resetCreateForm() {
      this.createForm = {
        employeeNo: '',
        name: '',
        gender: 'male',
        department: '',
        position: '',
        phone: '',
        email: '',
        hireDate: '',
        salary: '',
        address: '',
        emergencyContact: '',
        emergencyPhone: '',
        remark: ''
      };
    },
    onCreateDialogClose() {
      this.$refs.createForm && this.$refs.createForm.resetFields();
    },
    async onSaveCreate() {
      try {
        await this.$refs.createForm.validate();
        this.createDialog.loading = true;
        
        const formData = { ...this.createForm };
        
        await http.post('/system/employees', formData);
        this.$message.success('员工创建成功');
        
        this.createDialog.visible = false;
        this.resetCreateForm();
        this.fetch();
      } catch (error) {
        console.error('保存员工失败:', error);
        this.$message.error(error?.response?.data?.message || error.message || '保存失败');
      } finally {
        this.createDialog.loading = false;
      }
    }
  }
};
</script>

<style scoped>
.employees-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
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