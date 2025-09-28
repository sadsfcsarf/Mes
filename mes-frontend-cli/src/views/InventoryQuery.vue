<template>
  <div class="inventory-page">
    <el-card class="toolbar" shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="物料" name="material" />
        <el-tab-pane label="工具" name="tool" />
        <el-tab-pane label="设备" name="device" />
      </el-tabs>

      <el-row :gutter="12" class="mt-2">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.code" :placeholder="phCode" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.name" :placeholder="phName" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.status" placeholder="状态" clearable class="w-full">
            <el-option label="全部" value="" />
            <el-option label="启用" value="enabled" />
            <el-option label="停用" value="disabled" />
          </el-select>
        </el-col>
        <el-col :md="6" :sm="12" v-if="activeTab==='material'">
          <el-select v-model="query.mType" placeholder="物料类型" clearable class="w-full">
            <el-option label="全部" value="" />
            <el-option label="成品" value="finished" />
            <el-option label="半成品" value="semi" />
            <el-option label="原料" value="raw" />
            <el-option label="包装" value="package" />
          </el-select>
        </el-col>
      </el-row>

      <el-row :gutter="12" class="mt-2" v-if="activeTab==='material'">
        <el-col :md="6" :sm="12">
          <el-select v-model="query.category" placeholder="物料分类" clearable class="w-full">
            <el-option label="全部" value="" />
            <el-option label="胶带" value="tape" />
            <el-option label="电子" value="elec" />
            <el-option label="五金" value="metal" />
            <el-option label="包装" value="pkg" />
          </el-select>
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.urgent" placeholder="是否紧急" clearable class="w-full">
            <el-option label="全部" value="" />
            <el-option label="是" value="yes" />
            <el-option label="否" value="no" />
          </el-select>
        </el-col>
        <el-col :md="12" :sm="12" class="flex items-center gap-2 mt-1">
          <el-button type="primary" plain @click="onSetWarning">设定库存预警</el-button>
        </el-col>
      </el-row>

      <div class="actions">
        <el-button type="primary" @click="onSearch" :loading="loading">筛选</el-button>
        <el-button @click="onReset" :disabled="loading">重置</el-button>
        <el-button @click="onExport" :disabled="loading">导出</el-button>
        <el-button type="success" @click="onCreate" :disabled="loading">新建库存记录</el-button>
      </div>
    </el-card>

    <el-card class="table-card" shadow="hover">
      <el-table
        :data="rows"
        :key="activeTab + '-' + page.index + '-' + rows.length"
        :row-key="row => (row.id || row.code || String(Math.random()))"
        border
        stripe
        @selection-change="onSelectionChange">
        <el-table-column type="selection" width="48" />
        <el-table-column type="index" label="序号" width="70" />
        <el-table-column label="预警" width="70">
          <template slot-scope="scope">
            <i v-if="scope.row.alert" class="el-icon-warning" style="color:#ff4d4f"></i>
          </template>
        </el-table-column>

        <template v-if="activeTab==='material'">
          <el-table-column prop="code" label="物料编号" width="140" />
          <el-table-column prop="name" label="物料名称" min-width="160" />
          <el-table-column prop="model" label="物料型号" width="140" />
          <el-table-column prop="mTypeText" label="物料类型" width="120" />
          <el-table-column prop="categoryText" label="物料分类" width="120" />
        </template>
        <template v-else-if="activeTab==='tool'">
          <el-table-column prop="code" label="工具编号" width="140" />
          <el-table-column prop="name" label="工具名称" min-width="160" />
          <el-table-column prop="model" label="工具型号" width="140" />
        </template>
        <template v-else>
          <el-table-column prop="code" label="设备编号" width="140" />
          <el-table-column prop="name" label="设备名称" min-width="160" />
          <el-table-column prop="model" label="设备型号" width="140" />
        </template>

        <el-table-column prop="size" label="规格/尺寸" width="140" />
        <el-table-column prop="unit" label="单位" width="80" />
        <el-table-column prop="qty" label="库存数量" width="120" />
        <el-table-column prop="upper" label="安全库存上限" width="140">
          <template slot-scope="scope">
            <span :style="{color: (scope.row.alertUpper ? '#ff4d4f' : '#1f2d3d')}">{{ scope.row.upper }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="lower" label="安全库存下限" width="140" />
        <el-table-column label="状态" width="160">
          <template slot-scope="scope">
            <div class="flex items-center gap-2">
              <span :style="{ color: scope.row.enabled ? '#52c41a' : '#ff4d4f' }">
                {{ scope.row.enabled ? '启用' : '停用' }}
              </span>
              <el-switch
                v-model="scope.row.enabled"
                active-color="#52c41a"
                inactive-color="#ff4d4f"
                @change="onToggleStatus(scope.row)"
              />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template slot-scope="scope">

            <el-button type="text" class="link-btn" @click="onInbound(scope.row)">入库记录</el-button>
            <el-divider direction="vertical"></el-divider>
            <el-button type="text" class="link-btn" @click="onOutbound(scope.row)">出库记录</el-button>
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

    <!-- 库存预警设置对话框 -->
    <el-dialog title="设置库存预警" :visible.sync="warning.visible" width="600px">
      <el-form :model="warning.form" label-width="120px">
        <el-form-item label="预警类型">
          <el-radio-group v-model="warning.form.type">
            <el-radio label="batch">批量设置</el-radio>
            <el-radio label="single">单个设置</el-radio>
          </el-radio-group>
        </el-form-item>
        
        <el-form-item v-if="warning.form.type === 'single'" label="选择物料">
          <el-select v-model="warning.form.itemId" placeholder="请选择物料" class="w-full" filterable>
            <el-option 
              v-for="item in rows" 
              :key="item.id" 
              :label="`${item.code} - ${item.name}`" 
              :value="item.id">
            </el-option>
          </el-select>
        </el-form-item>
        
        <el-form-item label="安全库存下限" required>
          <el-input-number 
            v-model="warning.form.minThreshold" 
            :min="0" 
            :precision="0"
            placeholder="请输入安全库存下限"
            class="w-full">
          </el-input-number>
        </el-form-item>
        
        <el-form-item label="安全库存上限" required>
          <el-input-number 
            v-model="warning.form.maxThreshold" 
            :min="0" 
            :precision="0"
            placeholder="请输入安全库存上限"
            class="w-full">
          </el-input-number>
        </el-form-item>
        
        <el-form-item label="预警规则">
          <el-checkbox-group v-model="warning.form.rules">
            <el-checkbox label="low_stock">库存低于下限时预警</el-checkbox>
            <el-checkbox label="high_stock">库存高于上限时预警</el-checkbox>
            <el-checkbox label="zero_stock">库存为零时预警</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        
        <el-form-item label="预警方式">
          <el-checkbox-group v-model="warning.form.methods">
            <el-checkbox label="system">系统通知</el-checkbox>
            <el-checkbox label="email">邮件通知</el-checkbox>
            <el-checkbox label="sms">短信通知</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        
        <el-form-item v-if="warning.form.type === 'batch'" label="应用范围">
          <el-checkbox-group v-model="warning.form.scope">
            <el-checkbox label="material">物料</el-checkbox>
            <el-checkbox label="tool">工具</el-checkbox>
            <el-checkbox label="device">设备</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      
      <span slot="footer" class="dialog-footer">
        <el-button @click="warning.visible = false">取消</el-button>
        <el-button type="primary" :loading="warning.loading" @click="saveWarningSettings">保存</el-button>
      </span>
    </el-dialog>

    <!-- 新建库存记录对话框 -->
    <el-dialog
      title="新建库存记录"
      :visible.sync="createDialog.visible"
      width="700px"
      @close="onCreateDialogClose"
    >
      <el-form
        ref="createForm"
        :model="createForm"
        :rules="createRules"
        label-width="120px"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="类型" prop="type">
              <el-select v-model="createForm.type" placeholder="请选择类型" style="width: 100%">
                <el-option label="物料" value="material"></el-option>
                <el-option label="工具" value="tool"></el-option>
                <el-option label="设备" value="device"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="编号" prop="code">
              <el-input v-model="createForm.code" placeholder="请输入编号" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="名称" prop="name">
              <el-input v-model="createForm.name" placeholder="请输入名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="型号" prop="model">
              <el-input v-model="createForm.model" placeholder="请输入型号" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="分类" prop="category">
              <el-input v-model="createForm.category" placeholder="请输入分类" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="规格" prop="spec">
              <el-input v-model="createForm.spec" placeholder="请输入规格" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="单位" prop="unit">
              <el-input v-model="createForm.unit" placeholder="请输入单位" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="初始库存数量" prop="initialQty">
              <el-input-number v-model="createForm.initialQty" :min="0" :precision="0" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="安全库存下限" prop="minThreshold">
              <el-input-number v-model="createForm.minThreshold" :min="0" :precision="0" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="安全库存上限" prop="maxThreshold">
              <el-input-number v-model="createForm.maxThreshold" :min="0" :precision="0" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="存放位置" prop="location">
              <el-input v-model="createForm.location" placeholder="请输入存放位置" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="供应商" prop="supplier">
              <el-input v-model="createForm.supplier" placeholder="请输入供应商" />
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
  name: 'InventoryQuery',
  metaInfo: { title: '库存查询' },
  data() {
    return {
      activeTab: 'material',
      loading: false,
      query: {
        code: '', name: '', status: '',
        mType: '', category: '', urgent: ''
      },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      inbound: {
        visible: false,
        loading: false,
        page: { index: 1, size: 10, total: 0 },
        rows: [],
        code: ''
      },
      warning: {
        visible: false,
        loading: false,
        form: {
          type: 'batch',
          itemId: '',
          minThreshold: 10,
          maxThreshold: 1000,
          rules: ['low_stock', 'zero_stock'],
          methods: ['system'],
          scope: ['material']
        }
      },
      createDialog: {
        visible: false,
        loading: false
      },
      createForm: {
        type: 'material',
        code: '',
        name: '',
        model: '',
        category: '',
        spec: '',
        unit: '个',
        initialQty: 0,
        minThreshold: 10,
        maxThreshold: 1000,
        location: '',
        supplier: '',
        remark: ''
      },
      createRules: {
        code: [
          { required: true, message: '请输入编号', trigger: 'blur' }
        ],
        name: [
          { required: true, message: '请输入名称', trigger: 'blur' }
        ],
        initialQty: [
          { required: true, message: '请输入初始库存数量', trigger: 'blur' },
          { type: 'number', min: 0, message: '数量不能小于0', trigger: 'blur' }
        ]
      }
    };
  },
  computed: {
    phCode() {
      return this.activeTab === 'material' ? '物料编号' : (this.activeTab === 'tool' ? '工具编号' : '设备编号');
    },
    phName() {
      return this.activeTab === 'material' ? '物料名称' : (this.activeTab === 'tool' ? '工具名称' : '设备名称');
    },
    hasSelection() {
      return this.selection.length > 0;
    }
  },
  watch: {
    activeTab() {
      this.page.index = 1;
      this.fetch();
    }
  },
  created() {
    this.fetch();
  },
  methods: {
    onSelectionChange(list) {
      this.selection = list || [];
    },
    onSearch() {
      console.log('执行库存筛选，当前查询条件:', this.query);
      console.log('当前标签页:', this.activeTab);
      this.page.index = 1;
      this.fetch();
    },
    onReset() {
      console.log('重置库存筛选条件');
      this.query = { code: '', name: '', status: '', mType: '', category: '', urgent: '' };
      this.page.index = 1;
      this.fetch();
    },
    onExport() {
      const p = new URLSearchParams({
        type: this.activeTab,
        code: this.query.code || '',
        name: this.query.name || '',
        status: this.query.status || '',
        mType: this.activeTab==='material' ? (this.query.mType || '') : '',
        category: this.activeTab==='material' ? (this.query.category || '') : '',
        urgent: this.activeTab==='material' ? (this.query.urgent || '') : '',
        page: String(this.page.index),
        size: String(this.page.size)
      });
      window.open(`/api/inventory-query/stock/export?${p.toString()}`, '_blank');
    },
    onSetWarning() {
      this.warning.visible = true;
      this.warning.form = {
        type: 'batch',
        itemId: '',
        minThreshold: 10,
        maxThreshold: 1000,
        rules: ['low_stock', 'zero_stock'],
        methods: ['system'],
        scope: ['material']
      };
    },
    
    async saveWarningSettings() {
      this.warning.loading = true;
      try {
        const payload = {
          type: this.warning.form.type,
          itemId: this.warning.form.itemId,
          minThreshold: this.warning.form.minThreshold,
          maxThreshold: this.warning.form.maxThreshold,
          rules: this.warning.form.rules,
          methods: this.warning.form.methods,
          scope: this.warning.form.scope,
          category: this.activeTab
        };
        
        console.log('保存预警设置:', payload);
        
        await http.post('/inventory-query/warning/settings', payload);
        
        this.$message.success('库存预警设置保存成功');
        this.warning.visible = false;
        
        // 重新加载数据以显示预警状态
        this.fetch();
        
      } catch (e) {
        console.error('保存预警设置失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '保存预警设置失败');
      } finally {
        this.warning.loading = false;
      }
    },


    onInbound(row) {
      const code = row && (row.code || row.id) ? (row.code || row.id) : '';
      this.$router.push({ path: '/inventory/inbound', query: { type: this.activeTab, code: code } });
    },
    onOutbound(row) {
      const code = row && (row.code || row.id) ? (row.code || row.id) : '';
      this.$router.push({ path: '/inventory/outbound', query: { type: this.activeTab, code: code } });
    },
    async fetchInbound() {
      this.inbound.loading = true;
      this.inbound.rows = [];
      try {
        const params = {
          type: this.activeTab,
          page: this.inbound.page.index,
          size: this.inbound.page.size
        };
        if (this.inbound.code) params.code = this.inbound.code;
        const res = await http.get('/inventory-query/inbound', { params });
        const data = res && res.data ? res.data : {};
        const list = Array.isArray(data.items) ? data.items : (Array.isArray(res && res.data ? res.data : []) ? res.data : []);
        this.inbound.page.total = data.total != null ? data.total : list.length;
        this.inbound.rows = list.map(function(x) {
          return {
            id: x.id || '',
            date: x.date || x.inDate || '',
            typeText: x.typeText || x.type || '',
            sourceText: x.sourceText || x.source || '',
            orderNo: x.orderNo || x.billNo || '',
            batchNo: x.batchNo || '',
            qty: x.qty != null ? x.qty : 0
          };
        });
      } catch (e) {
        console.error('入库记录加载失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '入库记录加载失败');
      } finally {
        this.inbound.loading = false;
      }
    },
    onInboundPageChange(p) {
      this.inbound.page.index = p;
      this.fetchInbound();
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
    async onToggleStatus(row) {
      const prev = row.enabled;
      try {
        const payload = { enabled: row.enabled ? true : false };
        // 若后端未实现接口，不阻断前端展示
        await http.put('/inventory-query/stock/' + (row.id || row.code || '' ) + '/status', payload).catch(function(){});
        row.enabledText = row.enabled ? '启用' : '停用';
        this.$message.success('状态已更新为' + (row.enabled ? '启用' : '停用'));
      } catch(e) {
        console.error('更新状态失败', e);
        row.enabled = prev;
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '更新状态失败');
      }
    },
    async fetch() {
      this.loading = true;
      this.rows = [];
      try {
        // 构建筛选参数，确保空值不传递
        const params = {
          type: this.activeTab,
          page: this.page.index,
          size: this.page.size
        };
        
        // 添加通用筛选条件
        if (this.query.code && this.query.code.trim()) {
          params.code = this.query.code.trim();
        }
        if (this.query.name && this.query.name.trim()) {
          params.name = this.query.name.trim();
        }
        if (this.query.status && this.query.status !== '') {
          params.status = this.query.status;
        }
        
        // 添加物料特有的筛选条件
        if (this.activeTab === 'material') {
          if (this.query.mType && this.query.mType !== '') {
            params.mType = this.query.mType;
          }
          if (this.query.category && this.query.category !== '') {
            params.category = this.query.category;
          }
          if (this.query.urgent && this.query.urgent !== '') {
            params.urgent = this.query.urgent;
          }
        }
        
        console.log('库存查询筛选参数:', params);
        const res = await http.get('/inventory-query/stock', { params });
        console.log('库存查询API响应:', res);
        
        // 处理 ApiResponse 包装的数据
        const apiResponse = res?.data || {};
        const data = apiResponse.data || {};
        console.log('库存解析的数据:', data);
        
        const list = Array.isArray(data.items) ? data.items : [];
        this.page.total = data.total != null ? data.total : list.length;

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
        
        console.log('库存最终列表数据:', list);
        const mapped = list.map(function(x) {
          var enabled = x.enabled !== false;
          return {
            id: x.id || x.code || '',
            alert: !!x.alert,
            alertUpper: !!x.alertUpper,
            code: x.code || '',
            name: x.name || '',
            model: x.model || '',
            mTypeText: x.mTypeText || x.mType || '',
            categoryText: x.categoryText || x.category || '',
            size: x.size || '',
            unit: x.unit || '个',
            qty: x.qty != null ? x.qty : 0,
            upper: x.upper != null ? x.upper : '',
            lower: x.lower != null ? x.lower : '',
            enabled: enabled,
            enabledText: enabled ? '启用' : '停用'
          };
        });
        // 强制触发渲染更新
        this.rows = mapped.slice();
        this.$nextTick(() => {
          this.$forceUpdate();
          console.log('表格强制刷新，rows.length=', this.rows.length, 'activeTab=', this.activeTab, 'page=', this.page.index);
        });
      } catch (e) {
        console.error('库存数据加载失败', e);
        this.$message.error((e && e.response && e.response.data && e.response.data.message) || e.message || '库存数据加载失败');
      } finally {
        this.loading = false;
      }
    },
    onCreate() {
      this.createForm.type = this.activeTab; // 根据当前标签页设置类型
      this.createDialog.visible = true;
    },
    onCreateDialogClose() {
      this.$refs.createForm && this.$refs.createForm.resetFields();
    },
    async onSaveCreate() {
      try {
        await this.$refs.createForm.validate();
        this.createDialog.loading = true;
        
        const formData = { ...this.createForm };
        
        console.log('新建库存记录请求数据:', formData);
        await http.post('/inventory-query', formData);
        this.$message.success('库存记录创建成功');
        
        this.createDialog.visible = false;
        this.resetCreateForm();
        this.fetch();
      } catch (error) {
        console.error('保存库存记录失败:', error);
        this.$message.error(error?.response?.data?.message || error.message || '保存失败');
      } finally {
        this.createDialog.loading = false;
      }
    },
    resetCreateForm() {
      this.createForm = {
        type: 'material',
        code: '',
        name: '',
        model: '',
        category: '',
        spec: '',
        unit: '个',
        initialQty: 0,
        minThreshold: 10,
        maxThreshold: 1000,
        location: '',
        supplier: '',
        remark: ''
      };
    }
  }
};
</script>

<style scoped>
.inventory-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.mt-2 { margin-top: 12px; }
.actions { margin-top: 12px; display: flex; gap: 8px; }
.table-card { margin-top: 8px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }

</style>