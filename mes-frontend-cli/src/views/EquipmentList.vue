<template>
  <div class="equipment-page">
    <el-card class="toolbar" shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="工具" name="tools" />
        <el-tab-pane label="设备" name="devices" />
      </el-tabs>

      <el-row :gutter="12" class="mt-2" v-if="activeTab === 'tools'">
        <el-col :md="6" :sm="12">
          <el-input v-model="query.code" placeholder="工具编号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.name" placeholder="工具名称" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.status" placeholder="状态" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="启用" value="enabled"></el-option>
            <el-option label="停用" value="disabled"></el-option>
          </el-select>
        </el-col>
        <el-col :md="6" :sm="12" class="actions">
          <el-button type="primary" @click="onSearch" :loading="loading">筛选</el-button>
          <el-button @click="onReset" :disabled="loading">重置</el-button>
        </el-col>
      </el-row>
      <el-row :gutter="12" class="mt-2" v-else>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.code" placeholder="设备编号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.name" placeholder="设备名称" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.model" placeholder="设备型号" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.line" placeholder="所在工位/产线" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-input v-model="query.owner" placeholder="负责人" clearable />
        </el-col>
        <el-col :md="6" :sm="12">
          <el-select v-model="query.status" placeholder="状态" clearable class="w-full">
            <el-option label="全部" value=""></el-option>
            <el-option label="启用" value="enabled"></el-option>
            <el-option label="停用" value="disabled"></el-option>
          </el-select>
        </el-col>
        <el-col :md="6" :sm="12" class="actions">
          <el-button type="primary" @click="onSearch" :loading="loading">筛选</el-button>
          <el-button @click="onReset" :disabled="loading">重置</el-button>
        </el-col>
      </el-row>
    </el-card>

    <el-card class="table-card" shadow="hover" v-loading="loading">
      <div class="table-actions">
        <el-button type="primary" icon="el-icon-plus" @click="onCreate">新建</el-button>
      </div>

      <el-table :data="rows" border stripe @selection-change="onSelectionChange">
        <el-table-column type="selection" width="48"></el-table-column>
        <el-table-column type="index" label="序号" width="80"></el-table-column>

        <template v-if="activeTab === 'tools'">
          <el-table-column prop="code" label="工具编号" width="120"></el-table-column>
          <el-table-column prop="name" label="工具名称" min-width="160"></el-table-column>
          <el-table-column prop="model" label="工具型号" width="120"></el-table-column>
          <el-table-column prop="size" label="规格/尺寸" width="140"></el-table-column>
          <el-table-column prop="enabled" label="状态" width="140" align="center">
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
        </template>

        <template v-else>
          <el-table-column prop="code" label="设备编号" width="120"></el-table-column>
          <el-table-column prop="name" label="设备名称" min-width="160"></el-table-column>
          <el-table-column prop="model" label="设备型号" width="120"></el-table-column>
          <el-table-column prop="size" label="规格/尺寸" width="140"></el-table-column>
          <el-table-column prop="line" label="所在工位/产线" min-width="140"></el-table-column>
          <el-table-column prop="owner" label="负责人" width="120"></el-table-column>
          <el-table-column prop="enabled" label="状态" width="140" align="center">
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
        </template>

        <el-table-column label="操作" width="200" fixed="right">
          <template slot-scope="scope">
            <el-link :underline="false" @click="onUsage(scope.row)">使用记录</el-link>
            <el-divider direction="vertical"></el-divider>
            <el-link type="primary" :underline="false" @click="onView(scope.row)">查看编辑</el-link>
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

    <!-- 新建工具/设备弹窗 -->
    <el-dialog :title="activeTab==='tools' ? '新建工具' : '新建设备'" :visible.sync="create.visible" width="560px">
      <el-form :model="create.form" label-width="120px">
        <el-form-item :label="activeTab==='tools' ? '工具编号' : '设备编号'" required>
          <el-input v-model="create.form.code" />
        </el-form-item>
        <el-form-item :label="activeTab==='tools' ? '工具名称' : '设备名称'" required>
          <el-input v-model="create.form.name" />
        </el-form-item>
        <el-form-item :label="activeTab==='tools' ? '工具型号' : '设备型号'">
          <el-input v-model="create.form.model" />
        </el-form-item>
        <el-form-item label="规格/尺寸">
          <el-input v-model="create.form.size" />
        </el-form-item>

        <template v-if="activeTab==='devices'">
          <el-form-item label="所在工位/产线">
            <el-input v-model="create.form.line" />
          </el-form-item>
          <el-form-item label="负责人">
            <el-input v-model="create.form.owner" />
          </el-form-item>
        </template>

        <el-form-item label="状态" required>
          <el-select v-model="create.form.enabled" class="w-full">
            <el-option :value="true" label="启用" />
            <el-option :value="false" label="停用" />
          </el-select>
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="create.visible=false">取消</el-button>
        <el-button type="primary" :loading="create.loading" @click="saveCreate">保存</el-button>
      </span>
    </el-dialog>

    <!-- 编辑弹窗 -->
    <el-dialog title="编辑" :visible.sync="edit.visible" width="600px" :close-on-click-modal="false">
      <el-form :model="edit.form" label-width="120px">
        <el-form-item label="编码" required>
          <el-input v-model="edit.form.code" :disabled="true" placeholder="编码不可修改" />
        </el-form-item>
        <el-form-item label="名称" required>
          <el-input v-model="edit.form.name" />
        </el-form-item>
        <el-form-item label="型号/规格">
          <el-input v-model="edit.form.model" />
        </el-form-item>
        <el-form-item label="尺寸/规格">
          <el-input v-model="edit.form.size" />
        </el-form-item>

        <template v-if="activeTab==='devices'">
          <el-form-item label="所在工位/产线">
            <el-input v-model="edit.form.line" />
          </el-form-item>
          <el-form-item label="负责人">
            <el-input v-model="edit.form.owner" />
          </el-form-item>
        </template>

        <el-form-item label="状态" required>
          <el-select v-model="edit.form.enabled" class="w-full">
            <el-option :value="true" label="启用" />
            <el-option :value="false" label="停用" />
          </el-select>
        </el-form-item>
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
  name: 'EquipmentList',
  metaInfo: { title: '工具设备列表' },
  data() {
    return {
      activeTab: 'tools',
      loading: false,
      query: { code: '', name: '', status: '', model: '', line: '', owner: '' },
      page: { index: 1, size: 10, total: 0 },
      rows: [],
      selection: [],
      create: { visible: false, loading: false, form: { code:'', name:'', model:'', size:'', line:'', owner:'', enabled:true } },
      edit: { visible: false, loading: false, form: { id:'', code:'', name:'', model:'', size:'', line:'', owner:'', enabled:true } }
    };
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
  computed: {
    hasSelection() {
      return this.selection.length > 0;
    }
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
    onCreate() {
      this.create.visible = true;
    },
    saveCreate() {
      this.create.loading = true;
      const payload = Object.assign({}, this.create.form);
      const base = this.activeTab === 'tools' ? '/equipment/tools' : '/equipment/devices';
      http.post(base, payload).then(() => {
        this.$message.success('保存成功');
        this.create.visible = false;
        this.create.loading = false;
        this.fetch();
      }).catch(e => {
        this.create.loading = false;
        console.error('保存失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '保存失败');
      });
    },
    saveEdit() {
      if (!this.edit.form.id) {
        this.$message.error('缺少记录标识');
        return;
      }
      
      this.edit.loading = true;
      const payload = Object.assign({}, this.edit.form);
      const base = this.activeTab === 'tools' ? '/equipment/tools' : '/equipment/devices';
      
      http.put(`${base}/${encodeURIComponent(this.edit.form.id)}`, payload).then(() => {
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
    onUsage(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少标识');
      this.$message(`使用记录：${id}`);
      // 如需跳转：this.$router.push({ path: `/equipment/usage/${encodeURIComponent(id)}`, query: { tab: this.activeTab } })
    },
    onView(row) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少标识');
      
      // 填充编辑表单数据
      this.edit.form = {
        id: row.id || row.code || '',
        code: row.code || '',
        name: row.name || '',
        model: row.model || '',
        size: row.size || '',
        line: row.line || '',
        owner: row.owner || '',
        enabled: row.enabled !== false
      };
      
      this.edit.visible = true;
    },
    onSelectionChange(list) {
      this.selection = list || [];
    },
    onPageChange(p) {
      this.page.index = p;
      this.fetch();
    },
    toggleEnable(row, toEnable) {
      const id = row && (row.id || row.code) ? (row.id || row.code) : '';
      if (!id) return this.$message.info('缺少标识');
      const base = this.activeTab === 'tools' ? '/equipment/tools' : '/equipment/devices';
      http.patch(`${base}/${encodeURIComponent(id)}/enable`, { enabled: toEnable }).then(() => {
        this.$message.success(toEnable ? '已启用' : '已停用');
        this.fetch();
      }).catch(e => {
        console.error('状态切换失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '状态切换失败');
      });
    },
    async fetch() {
      this.loading = true;
      this.rows = [];
      try {
        const base = this.activeTab === 'tools' ? '/equipment/tools' : '/equipment/devices';
        const params = {
          page: this.page.index,
          size: this.page.size,
          code: this.query.code || undefined,
          name: this.query.name || undefined,
          status: this.query.status || undefined,
          model: this.activeTab === 'devices' ? (this.query.model || undefined) : undefined,
          line: this.activeTab === 'devices' ? (this.query.line || undefined) : undefined,
          owner: this.activeTab === 'devices' ? (this.query.owner || undefined) : undefined
        };
        const res = await http.get(base, { params });
        // 处理后端返回的数据格式：{ success: true, data: { total: 8, items: [...] } }
        const responseData = res?.data || {};
        const data = responseData.data || responseData; // 兼容不同的响应格式
        const list = Array.isArray(data.items) ? data.items : (Array.isArray(data) ? data : []);
        this.page.total = data.total != null ? data.total : list.length;
        this.rows = list.map(x => {
          const enabled = x.enabled !== false;
          const common = {
            id: x.id || x.code || '',
            code: x.code || '',
            name: x.name || '',
            model: x.model || 'DM-01',
            size: x.size || '100*1000',
            enabled,
            enabledText: enabled ? '启用' : '停用'
          };
          if (this.activeTab === 'devices') {
            return {
              ...common,
              line: x.line || x.station || '',
              owner: x.owner || x.manager || ''
            };
          }
          return common;
        });
      } catch (e) {
        console.error('设备列表加载失败', e);
        this.$message.error(e?.response?.data?.message || e.message || '设备列表加载失败');
      } finally {
        this.loading = false;
      }
    }
  }
};
</script>

<style scoped>
.equipment-page { color: #1f2d3d; }
.mt-2 { margin-top: 12px; }
.toolbar { margin-bottom: 12px; }
.actions { display: flex; gap: 8px; justify-content: flex-start; }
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