<template>
  <div class="employee-new-page">
    <el-card class="toolbar" shadow="never">
      <div class="toolbar-inner">
        <div class="title">新建员工</div>
        <div class="actions">
          <el-button @click="$router.back()">取消</el-button>
          <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
        </div>
      </div>
    </el-card>

    <el-card class="form-card" shadow="hover">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="120px" class="form-root">
        <!-- 基本信息 -->
        <div class="section">
          <div class="section-header">
            <span class="section-title">基本信息</span>
          </div>
          <el-row :gutter="16">
            <!-- 行1：员工编号 / 姓名 -->
            <el-col :md="12" :sm="24">
              <el-form-item label="员工编号" prop="employeeNo">
                <el-input v-model="form.employeeNo" placeholder="不输入则自动生成" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="姓名" prop="name" required>
                <el-input v-model="form.name" />
              </el-form-item>
            </el-col>

            <!-- 行2：性别 / 手机号 -->
            <el-col :md="12" :sm="24">
              <el-form-item label="性别" prop="gender">
                <el-radio-group v-model="form.gender">
                  <el-radio label="male">男</el-radio>
                  <el-radio label="female">女</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="手机号" prop="phone" required>
                <el-input v-model="form.phone" />
              </el-form-item>
            </el-col>

            <!-- 行3：邮箱 / 部门 -->
            <el-col :md="12" :sm="24">
              <el-form-item label="邮箱" prop="email">
                <el-input v-model="form.email" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="部门" prop="department">
                <el-input v-model="form.department" />
              </el-form-item>
            </el-col>

            <!-- 行4：职位 / 入职日期 -->
            <el-col :md="12" :sm="24">
              <el-form-item label="职位" prop="position">
                <el-input v-model="form.position" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="入职日期" prop="hireDate">
                <el-date-picker v-model="form.hireDate" type="date" value-format="yyyy-MM-dd" class="w-full" />
              </el-form-item>
            </el-col>

            <!-- 行5：薪资 / 状态 -->
            <el-col :md="12" :sm="24">
              <el-form-item label="薪资" prop="salary">
                <el-input v-model="form.salary" type="number" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="状态" prop="status">
                <el-select v-model="form.status" placeholder="请选择" class="w-full">
                  <el-option label="在职" value="active" />
                  <el-option label="离职" value="resigned" />
                  <el-option label="停职" value="suspended" />
                </el-select>
              </el-form-item>
            </el-col>

            <!-- 行6：直属上级 / 备注 -->
            <el-col :md="12" :sm="24">
              <el-form-item label="直属上级" prop="manager">
                <el-input v-model="form.manager" />
              </el-form-item>
            </el-col>
            <el-col :md="12" :sm="24">
              <el-form-item label="备注" prop="remark">
                <el-input v-model="form.remark" type="textarea" :rows="2" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'EmployeeNew',
  metaInfo: { title: '新建员工' },
  data() {
    return {
      saving: false,
      form: {
        employeeNo: '',
        name: '',
        gender: 'male',
        phone: '',
        email: '',
        department: '',
        position: '',
        hireDate: '',
        salary: '',
        status: 'active',
        manager: '',
        remark: ''
      },
      rules: {
        name: [{ required: true, message: '请输入姓名' }],
        phone: [{ required: true, message: '请输入手机号' }]
      }
    };
  },
  methods: {
    onSave() {
      this.$refs.formRef.validate(async valid => {
        if (!valid) return;
        this.saving = true;
        try {
          // 构造符合后端接口要求的数据结构
          const payload = {
            employeeNo: this.form.employeeNo,
            name: this.form.name,
            gender: this.form.gender,
            phone: this.form.phone,
            email: this.form.email,
            department: this.form.department,
            position: this.form.position,
            hireDate: this.form.hireDate,
            salary: this.form.salary,
            status: this.form.status,
            manager: this.form.manager,
            remark: this.form.remark
          };
          
          await http.post('/system/employees', payload);
          this.$message.success('保存成功');
          this.$router.push('/system/employees');
        } catch(e) {
          console.error('保存员工失败', e);
          this.$message.error(e?.response?.data?.message || e.message || '保存失败');
        } finally {
          this.saving = false;
        }
      });
    }
  }
};
</script>

<style scoped>
.employee-new-page { color: #1f2d3d; }
.toolbar { margin-bottom: 12px; }
.toolbar-inner { display: flex; align-items: center; justify-content: space-between; }
.title { font-weight: 600; color: #344054; }
.actions { display: flex; gap: 8px; }
.form-card { margin-top: 8px; }
.section { margin-bottom: 12px; }
.section-header { display: flex; align-items: center; justify-content: space-between; margin: 8px 0 12px; }
.section-title { font-weight: 600; color: #344054; }
.w-full { width: 100%; }
.info-row { margin-bottom: 4px; }
</style>