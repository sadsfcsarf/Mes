<template>
  <div>
    <el-card shadow="hover" v-loading="loading">
      <div slot="header" class="panel-header">
        <span>通知</span>
        <el-button type="text" @click="load">重新加载</el-button>
      </div>
      <el-alert v-if="error" type="error" :closable="false" :title="error" class="mb-2" />
      <template v-if="!loading && list.length">
        <el-timeline>
          <el-timeline-item v-for="n in list" :key="n.id" :timestamp="n.time" :type="mapNoticeType(n.level)">
            <div class="notice-line" :class="{ read: n.read }">
              <span class="msg">{{ n.msg }}</span>
              <span class="actions">
                <el-link type="primary" @click="open(n)" :underline="false">查看详情</el-link>
                <el-divider direction="vertical"></el-divider>
                <el-link @click="markRead(n)" :underline="false" :disabled="n.read">标记已读</el-link>
              </span>
            </div>
          </el-timeline-item>
        </el-timeline>
      </template>
      <el-empty v-else-if="!loading && list.length === 0" description="暂无通知" />
    </el-card>
  </div>
</template>

<script>
import http from '../services/http';

export default {
  name: 'Notifications',
  metaInfo: { title: '通知' },
  data() {
    return {
      loading: false,
      error: '',
      list: []
    };
  },
  created() {
    this.load();
  },
  methods: {
    mapNoticeType(level) {
      if (level === 'error' || level === 'danger') return 'danger';
      if (level === 'warning') return 'warning';
      if (level === 'success') return 'success';
      return 'info';
    },
    async load() {
      this.loading = true;
      this.error = '';
      this.list = [];
      try {
        const res = await http.get('/notifications');
        const data = res?.data?.data || [];
        this.list = Array.isArray(data) ? data.map(n => ({
          id: n.id != null ? n.id : (n.time + '-' + (n.msg || '').slice(0,10)),
          time: n.time || '',
          level: n.level || 'info',
          msg: n.msg || '',
          read: !!n.read,
          link: n.link || ''
        })) : [];
      } catch (e) {
        this.error = e?.response?.data?.message || e.message || '通知加载失败';
      } finally {
        this.loading = false;
      }
    },
    markRead(n) {
      if (!n || n.read) return;
      n.read = true;
      const id = n.id;
      if (id != null) {
        http.patch(`/notifications/${id}/read`).then(() => {
          this.$message.success('已标记为已读');
        }).catch(e => {
          console.error('标记已读失败', e);
          this.$message.error('标记已读失败');
          n.read = false;
        });
      }
    },
    open(n) {
      if (n && n.link) {
        this.$router.push(n.link);
      } else {
        this.$message.info('暂无详情链接');
      }
    }
  }
};
</script>

<style scoped>
.panel-header { display: flex; align-items: center; justify-content: space-between; }
.notice-line { display: flex; align-items: center; justify-content: space-between; }
.notice-line .msg { color: #1f2d3d; }
.notice-line.read .msg { color: #98a2b3; }
.notice-line .actions { display: flex; align-items: center; gap: 8px; }
.mb-2 { margin-bottom: 8px; }
</style>