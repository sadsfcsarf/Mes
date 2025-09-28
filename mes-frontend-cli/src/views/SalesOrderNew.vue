<template>
  <div class="sales-order-new">
    <el-card class="toolbar" shadow="never">
      <div class="toolbar-inner">
        <div class="title">新建销售订单</div>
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
          <!-- 行1：订单编号 / 备注 -->
          <el-row :gutter="16" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="订单编号" prop="orderNo">
                <el-input v-model="form.orderNo" placeholder="不输入则自动生成" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="备注" prop="remark">
                <el-input v-model="form.remark" type="textarea" :rows="3" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 行2：客户 / 销售员 （已修改为输入框） -->
          <el-row :gutter="16" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="客户" prop="customerId" required>
                <el-input v-model="form.customerId" placeholder="请输入客户名称" class="w-full" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="销售员" prop="salesId" required>
                <el-input v-model="form.salesId" placeholder="请输入销售员名称" class="w-full" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 行3：客户订单号 / 上传附件 -->
          <el-row :gutter="16" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="客户订单号" prop="customerPo">
                <el-input v-model="form.customerPo" />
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

          <!-- 行4：交付日期 / 下单日期 -->
          <el-row :gutter="16" class="form-row">
            <el-col :md="12" :sm="24">
              <el-form-item label="交付日期" prop="deliveryDate" required>
                <el-date-picker v-model="form.deliveryDate" type="date" value-format="yyyy-MM-dd" class="w-full" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="下单日期" prop="orderDate" required>
                <el-date-picker v-model="form.orderDate" type="date" value-format="yyyy-MM-dd" class="w-full" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 订单明细区块1 -->
        <div class="section dotted">
          <div class="section-header">
            <span class="section-title">订单明细</span>
            <div class="section-actions">
              <el-button type="primary" plain icon="el-icon-plus" @click="addItem('items')">添加物料</el-button>
              <el-button plain icon="el-icon-files" @click="pickFromBom('items')">从BOM中选择</el-button>
            </div>
          </div>
          <el-table :data="form.items" size="small" border>
            <el-table-column type="index" label="序号" width="60" />
            <el-table-column prop="materialCode" label="物料编号" width="140">
              <template slot-scope="scope">
                <el-input v-model="scope.row.materialCode" />
              </template>
            </el-table-column>
            <el-table-column prop="materialName" label="物料名称" width="140">
              <template slot-scope="scope">
                <el-input v-model="scope.row.materialName" />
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
            <el-table-column prop="unit" label="单位" width="90">
              <template slot-scope="scope">
                <el-input v-model="scope.row.unit" />
              </template>
            </el-table-column>
            <el-table-column prop="qty" label="数量" width="100">
              <template slot-scope="scope">
                <el-input-number v-model="scope.row.qty" :min="0" @change="recalc(scope.row)" />
              </template>
            </el-table-column>
            <el-table-column prop="currency" label="币种" width="100">
              <template slot-scope="scope">
                <el-select v-model="scope.row.currency" class="w-full">
                  <el-option label="RMB" value="RMB" />
                  <el-option label="USD" value="USD" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column prop="price" label="单价" width="120">
              <template slot-scope="scope">
                <el-input-number v-model="scope.row.price" :min="0" :precision="2" @change="recalc(scope.row)" />
              </template>
            </el-table-column>
            <el-table-column prop="amountExcl" label="未税金额" width="120">
              <template slot-scope="scope">
                <span>{{ fmt(scope.row.amountExcl) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="taxRate" label="税率" width="100">
              <template slot-scope="scope">
                <el-input-number v-model="scope.row.taxRate" :min="0" :max="100" :precision="0" @change="recalc(scope.row)" />
              </template>
            </el-table-column>
            <el-table-column prop="taxAmount" label="税额" width="120">
              <template slot-scope="scope">
                <span>{{ fmt(scope.row.taxAmount) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="totalAmount" label="合计金额" width="140">
              <template slot-scope="scope">
                <span>{{ fmt(scope.row.totalAmount) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100">
              <template slot-scope="scope">
                <el-button type="text" @click="removeItem('items', scope.$index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="table-summary">
            <span>合计：未税 {{ fmt(sumField(form.items,'amountExcl')) }}，税额 {{ fmt(sumField(form.items,'taxAmount')) }}，合计 {{ fmt(sumField(form.items,'totalAmount')) }}</span>
          </div>
        </div>

        <!-- 订单明细区块2（与截图一致的第二块） -->
        <div class="section dotted">
          <div class="section-header">
            <span class="section-title">订单明细（区块2）</span>
            <div class="section-actions">
              <el-button type="primary" plain icon="el-icon-plus" @click="addItem('items2')">添加物料</el-button>
              <el-button plain icon="el-icon-files" @click="pickFromBom('items2')">从BOM中选择</el-button>
            </div>
          </div>
          <el-table :data="form.items2" size="small" border>
            <el-table-column type="index" label="序号" width="60" />
            <el-table-column prop="materialCode" label="物料编号" width="140">
              <template slot-scope="scope"><el-input v-model="scope.row.materialCode" /></template>
            </el-table-column>
            <el-table-column prop="materialName" label="物料名称" width="140">
              <template slot-scope="scope"><el-input v-model="scope.row.materialName" /></template>
            </el-table-column>
            <el-table-column prop="model" label="物料型号" width="140">
              <template slot-scope="scope"><el-input v-model="scope.row.model" /></template>
            </el-table-column>
            <el-table-column prop="category" label="物料分类" width="120">
              <template slot-scope="scope"><el-input v-model="scope.row.category" /></template>
            </el-table-column>
            <el-table-column prop="spec" label="规格/尺寸" width="120">
              <template slot-scope="scope"><el-input v-model="scope.row.spec" /></template>
            </el-table-column>
            <el-table-column prop="unit" label="单位" width="90">
              <template slot-scope="scope"><el-input v-model="scope.row.unit" /></template>
            </el-table-column>
            <el-table-column prop="qty" label="数量" width="100">
              <template slot-scope="scope"><el-input-number v-model="scope.row.qty" :min="0" @change="recalc(scope.row)" /></template>
            </el-table-column>
            <el-table-column prop="currency" label="币种" width="100">
              <template slot-scope="scope"><el-select v-model="scope.row.currency" class="w-full"><el-option label="RMB" value="RMB" /><el-option label="USD" value="USD" /></el-select></template>
            </el-table-column>
            <el-table-column prop="price" label="单价" width="120">
              <template slot-scope="scope"><el-input-number v-model="scope.row.price" :min="0" :precision="2" @change="recalc(scope.row)" /></template>
            </el-table-column>
            <el-table-column prop="amountExcl" label="未税金额" width="120">
              <template slot-scope="scope"><span>{{ fmt(scope.row.amountExcl) }}</span></template>
            </el-table-column>
            <el-table-column prop="taxRate" label="税率" width="100">
              <template slot-scope="scope"><el-input-number v-model="scope.row.taxRate" :min="0" :max="100" :precision="0" @change="recalc(scope.row)" /></template>
            </el-table-column>
            <el-table-column prop="taxAmount" label="税额" width="120">
              <template slot-scope="scope"><span>{{ fmt(scope.row.taxAmount) }}</span></template>
            </el-table-column>
            <el-table-column prop="totalAmount" label="合计金额" width="140">
              <template slot-scope="scope"><span>{{ fmt(scope.row.totalAmount) }}</span></template>
            </el-table-column>
            <el-table-column label="操作" width="100">
              <template slot-scope="scope">
                <el-button type="text" @click="removeItem('items2', scope.$index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="table-summary">
            <span>合计：未税 {{ fmt(sumField(form.items2,'amountExcl')) }}，税额 {{ fmt(sumField(form.items2,'taxAmount')) }}，合计 {{ fmt(sumField(form.items2,'totalAmount')) }}</span>
          </div>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'SalesOrderNew',
  data() {
    return {
      saving: false,
      fileList: [],
      form: {
        orderNo: '',
        customerId: '',
        salesId: '',
        customerPo: '',
        orderDate: '',
        deliveryDate: '',
        remark: '',
        attachments: [],
        items: [],
        items2: []
      },
      rules: {
        customerId: [{ required: true, message: '请输入客户名称' }],
        salesId: [{ required: true, message: '请输入销售员名称' }],
        orderDate: [{ required: true, message: '请选择下单日期' }],
        deliveryDate: [{ required: true, message: '请选择交付日期' }]
      }
    };
  },
  created() {
    // 不再需要加载客户和销售员数据
  },
  methods: {
    dummyRequest(req) {
      // 如需直传，请替换为后端直传逻辑
      req.onSuccess({ url: 'mock-url' }, req.file);
    },
    onUploadSuccess(resp, file, fileList) {
      // 标记上传成功并刷新列表与附件数组
      file.status = 'success';
      this.fileList = fileList;
      const url = (resp && resp.url) || file.url || '';
      this.form.attachments = this.fileList.map(f => ({ name: f.name, url: f.url || url }));
    },
    onUploadRemove(file, fileList) {
      this.fileList = fileList;
      this.form.attachments = this.fileList.map(f => ({ name: f.name, url: f.url }));
    },
    fmt(n) {
      const v = Number(n || 0);
      return v.toFixed(2);
    },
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
    sumField(list, field) {
      return (list || []).reduce((s, it) => s + Number(it[field] || 0), 0).toFixed(2);
    },
    onSubmit() {
      this.$refs.formRef.validate(async valid => {
        if (!valid) return;
        this.saving = true;
        try {
          const payload = Object.assign({}, this.form);
          await http.post('/sales/orders', payload);
          this.$message.success('提交成功');
          this.$router.push('/sales/orders');
        } catch (e) {
          console.error('提交订单失败', e);
          this.$message.error(e?.response?.data?.message || e.message || '提交失败');
        } finally {
          this.saving = false;
        }
      });
    }
  }
};
</script>

<style scoped>
.sales-order-new { color: #1f2d3d; }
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
</style>