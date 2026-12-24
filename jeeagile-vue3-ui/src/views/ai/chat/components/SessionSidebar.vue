<template>
  <div class="session-sidebar">
    <div class="sidebar-header">
      <el-button class="el-button--cyan" type="primary" icon="el-icon-plus" size="small" @click="handleCreate">
        新建对话
      </el-button>
    </div>
    <div v-loading="loading" class="session-list">
      <div v-if="!sessions.length && !loading" class="session-empty">暂无会话</div>
      <div
        v-for="item in sessions"
        :key="item.id"
        class="session-item"
        :class="{ 'is-active': item.id === activeSessionId }"
        @click="handleSelect(item)"
      >
        <div class="session-info">
          <div class="session-title" :title="item.sessionTitle">{{ item.sessionTitle || '新对话' }}</div>
          <div class="session-time">{{ formatTime(item.updateTime || item.createTime) }}</div>
        </div>
        <div class="session-actions" @click.stop>
          <el-button link size="small" icon="el-icon-edit" title="重命名" @click="handleRename(item)"/>
          <el-button link size="small" icon="el-icon-delete" title="删除" @click="handleDelete(item)"/>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { ElMessageBox } from 'element-plus'

export default {
  name: 'SessionSidebar',
  props: {
    sessions: {
      type: Array,
      default: () => []
    },
    activeSessionId: {
      type: String,
      default: ''
    },
    loading: {
      type: Boolean,
      default: false
    }
  },
  emits: ['select', 'create', 'rename', 'delete'],
  methods: {
    handleCreate() {
      this.$emit('create')
    },
    handleSelect(item) {
      if (item && item.id && item.id !== this.activeSessionId) {
        this.$emit('select', item.id)
      }
    },
    handleRename(item) {
      ElMessageBox.prompt('请输入新的会话标题', '重命名会话', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputValue: item.sessionTitle || '',
        inputValidator: (value) => {
          if (!value || !value.trim()) {
            return '会话标题不能为空'
          }
          if (value.trim().length > 200) {
            return '会话标题长度不能超过200个字符'
          }
          return true
        }
      }).then(({ value }) => {
        this.$emit('rename', { id: item.id, sessionTitle: value.trim() })
      }).catch(() => { /* 用户取消 */ })
    },
    handleDelete(item) {
      const title = item.sessionTitle || '新对话'
      ElMessageBox.confirm('确认删除会话《' + title + '》吗？删除后会话消息不可恢复。', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.$emit('delete', item)
      }).catch(() => { /* 用户取消 */ })
    },
    formatTime(value) {
      if (!value) return ''
      let date
      if (value instanceof Date) {
        date = value
      } else if (typeof value === 'number') {
        date = new Date(value)
      } else {
        date = new Date(String(value).replace(/-/g, '/'))
      }
      if (isNaN(date.getTime())) return String(value)
      const pad = n => (n < 10 ? '0' + n : '' + n)
      return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate()) +
        ' ' + pad(date.getHours()) + ':' + pad(date.getMinutes())
    }
  }
}
</script>

<style lang="scss" scoped>
.session-sidebar {
  display: flex;
  flex-direction: column;
  width: 260px;
  height: 100%;
  flex-shrink: 0;
  border-right: 1px solid #ebeef5;
  background: #f8f9fb;

  .sidebar-header {
    padding: 12px;
    border-bottom: 1px solid #ebeef5;

    .el-button {
      width: 100%;
    }
  }

  .session-list {
    flex: 1;
    min-height: 120px;
    overflow-y: auto;
    padding: 8px;
  }

  .session-empty {
    color: #909399;
    font-size: 13px;
    text-align: center;
    padding: 24px 0;
  }

  .session-item {
    display: flex;
    align-items: center;
    padding: 8px 10px;
    margin-bottom: 4px;
    border-radius: 6px;
    cursor: pointer;
    transition: background-color 0.2s;

    &:hover {
      background: #eef1f6;

      .session-actions {
        display: flex;
      }
    }

    &.is-active {
      background: #e6f0ff;
    }

    .session-info {
      flex: 1;
      min-width: 0;
    }

    .session-title {
      font-size: 13px;
      color: #303133;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .session-time {
      font-size: 11px;
      color: #909399;
      margin-top: 2px;
    }

    .session-actions {
      display: none;
      align-items: center;
      margin-left: 4px;

      .el-button {
        margin-left: 2px;
        padding: 2px;
      }
    }
  }
}
</style>
