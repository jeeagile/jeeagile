<template>
  <div class="tool-call-card" :class="{ 'is-error': status === 'error', 'is-running': status === 'running' }">
    <div class="tool-header" @click="expanded = !expanded">
      <i class="el-icon-s-operation tool-icon"/>
      <span class="tool-name" :title="title">{{ title }}</span>
      <el-tag v-if="call.toolType" size="small" effect="plain" :type="AiToolType.getTag(call.toolType)">
        {{ AiToolType.getLabel(call.toolType) || call.toolType }}
      </el-tag>
      <el-tag v-if="call.serverCode" size="small" type="info" effect="plain">{{ call.serverCode }}</el-tag>
      <el-tag size="small" :type="statusTag">{{ statusLabel }}</el-tag>
      <span v-if="call.latencyMs" class="tool-latency">{{ latencyText }}</span>
      <i class="expand-icon" :class="expanded ? 'el-icon-arrow-up' : 'el-icon-arrow-down'"/>
    </div>
    <div v-if="call.error" class="tool-error">{{ call.error }}</div>
    <div v-if="expanded" class="tool-body">
      <div class="tool-section">
        <div class="tool-section-title">调用参数</div>
        <pre class="tool-pre">{{ argsText || '无' }}</pre>
      </div>
      <div v-if="hasOutput" class="tool-section">
        <div class="tool-section-title">调用结果</div>
        <pre class="tool-pre">{{ outputText }}</pre>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'ToolCallCard',
  props: {
    call: {
      type: Object,
      required: true
    }
  },
  data() {
    return {
      expanded: false
    }
  },
  computed: {
    status() {
      if (this.call.status) return this.call.status
      if (this.call.error) return 'error'
      if (this.call.output !== undefined && this.call.output !== null) return 'success'
      return 'running'
    },
    statusTag() {
      if (this.status === 'success') return 'success'
      if (this.status === 'error') return 'danger'
      if (this.status === 'running') return 'warning'
      return 'info'
    },
    statusLabel() {
      if (this.status === 'success') return '成功'
      if (this.status === 'error') return '失败'
      if (this.status === 'running') return '调用中'
      return this.status
    },
    title() {
      return this.call.toolName || this.call.toolCode || this.call.toolId || this.call.callId || '工具调用'
    },
    argsText() {
      return this.stringify(this.call.args)
    },
    outputText() {
      return this.stringify(this.call.output)
    },
    hasOutput() {
      return this.call.output !== undefined && this.call.output !== null && this.call.output !== ''
    },
    latencyText() {
      return this.call.latencyMs + ' ms'
    }
  },
  methods: {
    stringify(value) {
      if (value === undefined || value === null) return ''
      if (typeof value === 'string') return value
      try {
        return JSON.stringify(value, null, 2)
      } catch (e) {
        return String(value)
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.tool-call-card {
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  background: #fafafa;
  margin-bottom: 8px;
  overflow: hidden;

  &.is-running {
    border-color: #f3d19e;
    background: #fdf6ec;
  }

  &.is-error {
    border-color: #fbc4c4;
    background: #fef0f0;
  }

  .tool-header {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px;
    padding: 6px 10px;
    cursor: pointer;
    font-size: 12px;
    color: #606266;
  }

  .tool-icon {
    color: #409eff;
  }

  .tool-name {
    font-weight: 600;
    color: #303133;
    max-width: 260px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .tool-latency {
    color: #909399;
    font-size: 12px;
  }

  .expand-icon {
    margin-left: auto;
    color: #909399;
  }

  .tool-error {
    padding: 0 10px 8px;
    font-size: 12px;
    color: #f56c6c;
    word-break: break-all;
  }

  .tool-body {
    padding: 0 10px 10px;
  }

  .tool-section {
    margin-top: 6px;
  }

  .tool-section-title {
    font-size: 12px;
    color: #909399;
    margin-bottom: 4px;
  }

  .tool-pre {
    margin: 0;
    padding: 8px;
    max-height: 220px;
    overflow: auto;
    background: #fff;
    border: 1px solid #ebeef5;
    border-radius: 4px;
    font-size: 12px;
    line-height: 1.6;
    white-space: pre-wrap;
    word-break: break-all;
    color: #303133;
  }
}
</style>
