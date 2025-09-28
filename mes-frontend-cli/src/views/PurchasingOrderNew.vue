<template>
  <div class="po-new">
    <el-card class="toolbar" shadow="never">
      <div class="toolbar-inner">
        <div class="title">新建采购订单</div>
        <div class="actions">
          <el-button @click="$router.back()">取消</el-button>
          <el-button type="primary" :loading="saving" @click="onSubmit">提交并保存</el-button>
        </div>
      </div>
    </el-card>

    <el-card class="form-card" shadow="hover">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="120px">
        <!-- 基本信息 -->
        <div class="section">
          <div class="section-header">
            <span class="section-title">基本信息</span>
          </div>

          <!-- 行1：采购编号 / 备注 -->
          <el-row :gutter="16" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="采购编号" prop="orderNo">
                <el-input v-model="form.orderNo" placeholder="不输入则自动生成" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="备注" prop="remark">
                <el-input v-model="form.remark" type="textarea" :rows="3" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 行2：供应商 / 采购员 -->
          <el-row :gutter="16" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="供应商" prop="supplierId" required>
                <el-input v-model="form.supplierId" placeholder="请输入供应商" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="采购员" prop="buyerId" required>
                <el-input v-model="form.buyerId" placeholder="请输入采购员" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 行3：采购订单号 / 上传附件 -->
          <el-row :gutter="16" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="采购订单号" prop="supplierPo">
                <el-input v-model="form.supplierPo" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <div class="upload-wrap">
                <div class="upload-label">上传附件</div>
                <div class="upload-controls">
                  <el-upload
                    class="upload"
                    action="/api/files/upload"
                    :file-list="fileList"
                    :on-success="onUploadSuccess"
                    :on-remove="onUploadRemove"
                    :limit="5"
                    :auto-upload="true"
                    :http-request="dummyRequest"
                  >
                    <el-button>点击上传</el-button>
                  </el-upload>
                  <span class="tip">文件大小不超过5M</span>
                </div>
                <ul class="file-list">
                  <li v-for="f in fileList" :key="f.uid || f.name" class="file-item">
                    <i v-if="f.status==='success'" class="el-icon-circle-check success-icon"></i>
                    <i v-else class="el-icon-document"></i>
                    <span class="name">{{ f.name }}</span>
                    <el-button type="text" class="remove" @click="onUploadRemove(f, fileList)">x</el-button>
                  </li>
                </ul>
              </div>
            </el-col>
          </el-row>

          <!-- 行4：交付日期 / 采购日期 -->
          <el-row :gutter="16" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="交付日期" prop="deliveryDate" required>
                <el-date-picker v-model="form.deliveryDate" type="date" value-format="yyyy-MM-dd" class="w-full" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="采购日期" prop="orderDate" required>
                <el-date-picker v-model="form.orderDate" type="date" value-format="yyyy-MM-dd" class="w-full" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 采购明细区块1 -->
        <div class="section dotted">
          <div class="section-header">
            <span class="section-title">采购明细</span>
            <div class="section-actions">
              <el-button type="primary" plain icon="el-icon-plus" @click="addItem('items')">添加物料</el-button>
              <el-button plain icon="el-icon-search" @click="openMaterialSelector('items')">选择物料</el-button>
            </div>
          </div>
          <div class="table-wrap">
          <el-table ref="itemsTable" :data="form.items" size="small" border :fit="false">
            <el-table-column type="index" label="序号" width="60" />
            <el-table-column prop="materialCode" label="物料编号" width="140">
              <template slot-scope="scope">
                <el-input v-model="scope.row.materialCode" placeholder="输入或选择" />
              </template>
            </el-table-column>
            <el-table-column prop="materialName" label="物料名称" width="140">
              <template slot-scope="scope">
                <el-input v-model="scope.row.materialName" placeholder="输入或选择" />
              </template>
            </el-table-column>
            <el-table-column prop="model" label="物料型号" width="140">
              <template slot-scope="scope">
                <el-input v-model="scope.row.model" />
              </template>
            </el-table-column>
            <el-table-column prop="category" label="物料分类" width="120">
              <template slot-scope="scope">
                <el-input v-model="scope.row.category" />
              </template>
            </el-table-column>
            <el-table-column prop="spec" label="规格/尺寸" width="120">
              <template slot-scope="scope">
                <el-input v-model="scope.row.spec" />
              </template>
            </el-table-column>
            <el-table-column prop="unit" label="单位" width="80" align="center">
              <template slot-scope="scope">
                <el-input v-model="scope.row.unit" />
              </template>
            </el-table-column>
            <el-table-column prop="qty" label="数量" width="90" align="center">
              <template slot-scope="scope">
                <el-input-number v-model="scope.row.qty" :min="0" @change="recalc(scope.row)" />
              </template>
            </el-table-column>
            <el-table-column prop="currency" label="币种" width="80" align="center">
              <template slot-scope="scope">
                <el-select v-model="scope.row.currency" class="w-full">
                  <el-option label="RMB" value="RMB" />
                  <el-option label="USD" value="USD" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column prop="price" label="单价" width="100" align="right">
              <template slot-scope="scope">
                <el-input-number v-model="scope.row.price" :min="0" :precision="2" @change="recalc(scope.row)" />
              </template>
            </el-table-column>
            <el-table-column prop="amountExcl" label="未税金额" width="110" align="right">
              <template slot-scope="scope">
                <span>{{ fmt(scope.row.amountExcl) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="taxRate" label="税率" width="80" align="center">
              <template slot-scope="scope">
                <el-input-number v-model="scope.row.taxRate" :min="0" :max="100" :precision="0" @change="recalc(scope.row)" />
              </template>
            </el-table-column>
            <el-table-column prop="taxAmount" label="税额" width="110" align="right">
              <template slot-scope="scope">
                <span>{{ fmt(scope.row.taxAmount) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="totalAmount" label="合计金额" width="120" align="right">
              <template slot-scope="scope">
                <span>{{ fmt(scope.row.totalAmount) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" align="center">
              <template slot-scope="scope">
                <el-button type="text" @click="removeItem('items', scope.$index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          </div>
          <div class="table-summary">
            <span>合计：未税 {{ fmt(sumField(form.items,'amountExcl')) }}，税额 {{ fmt(sumField(form.items,'taxAmount')) }}，合计 {{ fmt(sumField(form.items,'totalAmount')) }}</span>
          </div>
        </div>

        <!-- 采购明细区块2 -->
        <div class="section dotted">
          <div class="section-header">
            <span class="section-title">采购明细（区块2）</span>
            <div class="section-actions">
              <el-button type="primary" plain icon="el-icon-plus" @click="addItem('items2')">添加物料</el-button>
              <el-button plain icon="el-icon-search" @click="openMaterialSelector('items2')">选择物料</el-button>
            </div>
          </div>
          <div class="table-wrap">
          <el-table ref="items2Table" :data="form.items2" size="small" border :fit="false">
            <el-table-column type="index" label="序号" width="60" />
            <el-table-column prop="materialCode" label="物料编号" width="140">
              <template slot-scope="scope">
                <el-input v-model="scope.row.materialCode" placeholder="输入或选择" />
              </template>
            </el-table-column>
            <el-table-column prop="materialName" label="物料名称" width="140">
              <template slot-scope="scope">
                <el-input v-model="scope.row.materialName" placeholder="输入或选择" />
              </template>
            </el-table-column>
            <el-table-column prop="model" label="物料型号" width="140">
              <template slot-scope="scope">
                <el-input v-model="scope.row.model" />
              </template>
            </el-table-column>
            <el-table-column prop="category" label="物料分类" width="120">
              <template slot-scope="scope">
                <el-input v-model="scope.row.category" />
              </template>
            </el-table-column>
            <el-table-column prop="spec" label="规格/尺寸" width="120">
              <template slot-scope="scope">
                <el-input v-model="scope.row.spec" />
              </template>
            </el-table-column>
            <el-table-column prop="unit" label="单位" width="80" align="center">
              <template slot-scope="scope">
                <el-input v-model="scope.row.unit" />
              </template>
            </el-table-column>
            <el-table-column prop="qty" label="数量" width="90" align="center">
              <template slot-scope="scope">
                <el-input-number v-model="scope.row.qty" :min="0" @change="recalc(scope.row)" />
              </template>
            </el-table-column>
            <el-table-column prop="currency" label="币种" width="80" align="center">
              <template slot-scope="scope">
                <el-select v-model="scope.row.currency" class="w-full">
                  <el-option label="RMB" value="RMB" />
                  <el-option label="USD" value="USD" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column prop="price" label="单价" width="100" align="right">
              <template slot-scope="scope">
                <el-input-number v-model="scope.row.price" :min="0" :precision="2" @change="recalc(scope.row)" />
              </template>
            </el-table-column>
            <el-table-column prop="amountExcl" label="未税金额" width="110" align="right">
              <template slot-scope="scope">
                <span>{{ fmt(scope.row.amountExcl) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="taxRate" label="税率" width="80" align="center">
              <template slot-scope="scope">
                <el-input-number v-model="scope.row.taxRate" :min="0" :max="100" :precision="0" @change="recalc(scope.row)" />
              </template>
            </el-table-column>
            <el-table-column prop="taxAmount" label="税额" width="110" align="right">
              <template slot-scope="scope">
                <span>{{ fmt(scope.row.taxAmount) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="totalAmount" label="合计金额" width="120" align="right">
              <template slot-scope="scope">
                <span>{{ fmt(scope.row.totalAmount) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" align="center">
              <template slot-scope="scope">
                <el-button type="text" @click="removeItem('items2', scope.$index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          </div>
          <div class="table-summary">
            <span>合计：未税 {{ fmt(sumField(form.items2,'amountExcl')) }}，税额 {{ fmt(sumField(form.items2,'taxAmount')) }}，合计 {{ fmt(sumField(form.items2,'totalAmount')) }}</span>
          </div>
        </div>
      </el-form>
    </el-card>

    <!-- 物料选择对话框 -->
    <el-dialog title="选择物料" :visible.sync="materialSelector.visible" width="80%" :before-close="handleMaterialSelectorClose">
      <div class="material-selector">
        <div class="selector-toolbar">
          <el-input v-model="materialSelector.query.code" placeholder="物料编号" style="width: 150px;" />
          <el-input v-model="materialSelector.query.name" placeholder="物料名称" style="width: 150px; margin-left: 10px;" />
          <el-button type="primary" icon="el-icon-search" @click="searchMaterials" style="margin-left: 10px;">搜索</el-button>
        </div>
        <el-table :data="materialSelector.list" border @selection-change="handleMaterialSelectionChange" ref="materialTable">
          <el-table-column type="selection" width="55" />
          <el-table-column prop="code" label="物料编号" width="150" />
          <el-table-column prop="name" label="物料名称" width="150" />
          <el-table-column prop="model" label="型号" width="120" />
          <el-table-column prop="category" label="分类" width="120" />
          <el-table-column prop="spec" label="规格" width="120" />
          <el-table-column prop="unit" label="单位" width="80" />
          <el-table-column prop="price" label="参考单价" width="100" />
        </el-table>
        <div class="selector-footer">
          <el-pagination
            @size-change="handleMaterialSizeChange"
            @current-change="handleMaterialCurrentChange"
            :current-page="materialSelector.page.index"
            :page-sizes="[10, 20, 50]"
            :page-size="materialSelector.page.size"
            layout="total, sizes, prev, pager, next, jumper"
            :total="materialSelector.page.total">
          </el-pagination>
        </div>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="handleMaterialSelectorClose">取 消</el-button>
        <el-button type="primary" @click="confirmMaterialSelection">确 定</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'PurchasingOrderNew',
  data() {
    return {
      saving: false,
      suppliers: [],
      buyers: [],
      fileList: [],
      // 物料选择器
      materialSelector: {
        visible: false,
        target: 'items', // 目标明细项（items或items2）
        list: [],
        loading: false,
        query: {
          code: '',
          name: ''
        },
        page: {
          index: 1,
          size: 10,
          total: 0
        },
        selectedRows: []
      },
      form: {
        orderNo: '',
        supplierId: '',
        buyerId: '',
        supplierPo: '',
        orderDate: '',
        deliveryDate: '',
        remark: '',
        attachments: [],
        items: [
          {
            materialCode: '',
            materialName: '',
            model: '',
            category: '',
            spec: '',
            unit: '',
            qty: 0,
            currency: 'RMB',
            price: 0,
            taxRate: 13,
            amountExcl: 0,
            taxAmount: 0,
            totalAmount: 0
          }
        ],
        items2: []
      },
      rules: {
        supplierId: [{ required: true, message: '请选择供应商' }],
        buyerId: [{ required: true, message: '请选择采购员' }],
        orderDate: [{ required: true, message: '请选择采购日期' }],
        deliveryDate: [{ required: true, message: '请选择交付日期' }]
      }
    };
  },
  created() {
    this.loadBase();
    // 初始化时添加一个空的明细项
    if (this.form.items.length === 0) {
      this.addItem('items');
    }
  },
  mounted() {
    this.$nextTick(() => {
      this.$refs.itemsTable && this.$refs.itemsTable.doLayout();
      this.$refs.items2Table && this.$refs.items2Table.doLayout();
    });
  },
  methods: {
    loadBase() {
      Promise.all([
        http.get('/partners/suppliers/simple'),
        http.get('/system/employees/buyers')
      ])
      .then(([s, b]) => {
        this.suppliers = s.data?.items || s.data || [];
        this.buyers = b.data || [];
      })
      .catch(e => {
        console.error('基础数据加载失败', e);
        this.$message.error('基础数据加载失败');
      });
    },
    dummyRequest(req) { req.onSuccess({ url: 'mock-url' }, req.file); },
    onUploadSuccess(resp, file, fileList) {
      file.status = 'success';
      this.fileList = fileList;
      const url = (resp && resp.url) || file.url || '';
      this.form.attachments = this.fileList.map(f => ({ name: f.name, url: f.url || url }));
    },
    onUploadRemove(file, fileList) {
      this.fileList = fileList;
      this.form.attachments = this.fileList.map(f => ({ name: f.name, url: f.url }));
    },
    fmt(n) { return Number(n || 0).toFixed(2); },
    addItem(key) {
      this.form[key].push({
        materialCode: '',
        materialName: '',
        model: '',
        category: '',
        spec: '',
        unit: '',
        qty: 0,
        currency: 'RMB',
        price: 0,
        taxRate: 13,
        amountExcl: 0,
        taxAmount: 0,
        totalAmount: 0
      });
    },
    removeItem(key, idx) { 
      if (this.form[key].length <= 1) {
        this.$message.warning('至少保留一项');
        return;
      }
      this.form[key].splice(idx, 1); 
    },
    recalc(row) {
      const qty = Number(row.qty || 0);
      const price = Number(row.price || 0);
      const rate = Number(row.taxRate || 0) / 100;
      row.amountExcl = qty * price;
      row.taxAmount = row.amountExcl * rate;
      row.totalAmount = row.amountExcl + row.taxAmount;
    },
    sumField(list, field) { return (list || []).reduce((s, it) => s + Number(it[field] || 0), 0).toFixed(2); },
    onSubmit() {
      this.$refs.formRef.validate(async valid => {
        if (!valid) return;
        
        // 验证至少有一个明细项
        if (this.form.items.length === 0 && this.form.items2.length === 0) {
          this.$message.warning('请至少添加一个采购明细项');
          return;
        }
        
        // 验证明细项是否填写完整
        let hasValidItem = false;
        const allItems = [...this.form.items, ...this.form.items2];
        for (let item of allItems) {
          if (item.materialCode && item.materialName) {
            hasValidItem = true;
            break;
          }
        }
        
        if (!hasValidItem) {
          this.$message.warning('请至少填写一个完整的采购明细项（物料编号和物料名称）');
          return;
        }
        
        this.saving = true;
        try {
          const payload = Object.assign({}, this.form);
          // 转换供应商ID和采购员ID为字符串类型
          if (payload.supplierId) {
            payload.supplierId = String(payload.supplierId);
          }
          if (payload.buyerId) {
            payload.buyerId = String(payload.buyerId);
          }
          await http.post('/purchasing/orders', payload);
          this.$message.success('提交成功');
          this.$router.push('/purchasing/orders');
        } catch(e) {
          console.error('提交采购订单失败', e);
          this.$message.error(e?.response?.data?.message || e.message || '提交失败');
        } finally {
          this.saving = false;
        }
      });
    },
    // 打开物料选择器
    openMaterialSelector(target) {
      this.materialSelector.target = target;
      this.materialSelector.visible = true;
      this.searchMaterials();
    },
    // 搜索物料
    searchMaterials() {
      this.materialSelector.loading = true;
      const params = {
        page: this.materialSelector.page.index,
        size: this.materialSelector.page.size,
        code: this.materialSelector.query.code,
        name: this.materialSelector.query.name
      };
      
      http.get('/basic/materials', { params })
        .then(res => {
          const data = res.data || {};
          this.materialSelector.list = data.items || [];
          this.materialSelector.page.total = data.total || 0;
        })
        .catch(e => {
          console.error('物料搜索失败', e);
          this.$message.error('物料搜索失败: ' + (e.response?.data?.message || e.message));
        })
        .finally(() => {
          this.materialSelector.loading = false;
        });
    },
    // 物料选择变更
    handleMaterialSelectionChange(selection) {
      this.materialSelector.selectedRows = selection;
    },
    // 确认物料选择
    confirmMaterialSelection() {
      if (this.materialSelector.selectedRows.length === 0) {
        this.$message.warning('请至少选择一个物料');
        return;
      }
      
      // 将选中的物料添加到目标明细项中
      const target = this.materialSelector.target;
      for (let material of this.materialSelector.selectedRows) {
        this.form[target].push({
          materialCode: material.code,
          materialName: material.name,
          model: material.model,
          category: material.category,
          spec: material.spec,
          unit: material.unit,
          qty: 1,
          currency: 'RMB',
          price: material.price || 0,
          taxRate: 13,
          amountExcl: material.price || 0,
          taxAmount: (material.price || 0) * 0.13,
          totalAmount: (material.price || 0) * 1.13
        });
      }
      
      this.$message.success(`成功添加 ${this.materialSelector.selectedRows.length} 个物料`);
      this.handleMaterialSelectorClose();
    },
    // 关闭物料选择器
    handleMaterialSelectorClose() {
      this.materialSelector.visible = false;
      this.materialSelector.selectedRows = [];
      this.materialSelector.query = { code: '', name: '' };
    },
    // 物料分页相关方法
    handleMaterialSizeChange(val) {
      this.materialSelector.page.size = val;
      this.searchMaterials();
    },
    handleMaterialCurrentChange(val) {
      this.materialSelector.page.index = val;
      this.searchMaterials();
    }
  }
};
</script>

<style scoped>
.po-new { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.toolbar-inner { display: flex; align-items: center; justify-content: space-between; }
.title { font-weight: 600; color: #344054; }
.actions { display: flex; gap: 8px; }
.form-card { margin-top: 8px; }
.section { margin-bottom: 16px; }
.section-header { display: flex; align-items: center; justify-content: space-between; margin: 8px 0 12px; }
.section-title { font-weight: 600; color: #344054; }
.section-actions { display: flex; gap: 8px; }
.w-full { width: 100%; }
.dotted { border: 1px dashed #ddd; padding: 8px; }
.table-summary { display: flex; justify-content: flex-end; padding: 8px 0; color: #344054; }

/* 让表格在窄屏下可以横向滚动，避免列被裁切 */
.table-wrap { overflow-x: auto; }
.table-wrap > .el-table { width: max-content; min-width: 100%; }
.table-wrap ::-webkit-scrollbar { height: 10px; }
.table-wrap ::-webkit-scrollbar-thumb { background: #cfd8e3; border-radius: 6px; }
.table-wrap ::-webkit-scrollbar-track { background: #f5f7fa; }

.form-row { margin-bottom: 12px; }
.form-row:last-child { margin-bottom: 0; }

.upload-wrap { display: flex; gap: 8px; align-items: flex-start; }
.upload-label { width: 120px; line-height: 32px; color: #606266; }
.upload-controls { display: flex; align-items: center; gap: 8px; }
.tip { color: #9aa4b2; }
.file-list { list-style: none; padding: 0; margin: 8px 0 0; }
.file-item { display: flex; align-items: center; gap: 8px; height: 28px; }
.success-icon { color: #1fb141; }
.name { flex: 1; }
.remove { color: #f56c6c; }

/* 物料选择器样式 */
.material-selector { padding: 10px 0; }
.selector-toolbar { margin-bottom: 15px; display: flex; align-items: center; }
.selector-footer { margin-top: 15px; display: flex; justify-content: flex-end; }
</style>