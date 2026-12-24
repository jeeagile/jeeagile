<template>
  <div class="message-item" :class="isUser ? 'is-user' : 'is-assistant'">
    <!-- 用户消息 -->
    <div v-if="isUser" class="message-row user-row">
      <div class="message-main">
        <div class="user-bubble">{{ message.messageContent }}</div>
        <div v-if="canCopy" class="message-actions user-actions">
          <el-button link size="small" icon="el-icon-document-copy" @click="handleCopy">复制</el-button>
        </div>
      </div>
      <div class="message-avatar user-avatar">我</div>
    </div>
    <!-- 助手消息 -->
    <div v-else class="message-row assistant-row">
      <div class="message-avatar assistant-avatar">
        <i class="el-icon-magic-stick"/>
      </div>
      <div class="message-main">
        <div class="assistant-header">
          <span class="assistant-name">AI 助手</span>
          <el-tag v-if="displayRoute" size="small" type="info" effect="plain">{{ routeLabel }}</el-tag>
          <el-tag v-if="displayFallback" size="small" type="warning" effect="plain">降级回复</el-tag>
          <el-tag v-if="isStopped" size="small" type="warning" effect="plain">已停止</el-tag>
          <el-tag v-if="isError" size="small" type="danger" effect="plain">失败</el-tag>
        </div>
        <div v-if="streaming" class="streaming-indicator">
          <i class="el-icon-loading"/>
          <span>{{ streamingText }}</span>
        </div>
        <div v-if="message.reasoningContent" class="reasoning-block">
          <div class="reasoning-header" @click="reasoningExpanded = !reasoningExpanded">
            <i class="el-icon-cpu"/>
            <span class="reasoning-title">思考过程</span>
            <span class="reasoning-size">{{ message.reasoningContent.length }} 字</span>
            <i class="expand-icon" :class="reasoningExpanded ? 'el-icon-arrow-up' : 'el-icon-arrow-down'"/>
          </div>
          <div v-show="reasoningExpanded" class="reasoning-content">{{ message.reasoningContent }}</div>
        </div>
        <div v-if="displayToolCalls.length" class="tool-call-list">
          <tool-call-card
            v-for="(call, idx) in displayToolCalls"
            :key="call.callId || ('tool-' + idx)"
            :call="call"
          />
        </div>
        <div v-if="renderedHtml" class="message-content markdown-body" v-html="renderedHtml"/>
        <div v-else-if="streaming" class="message-placeholder">正在生成回复...</div>
        <refs-panel v-if="displayRefs.length" :refs="displayRefs"/>
        <div v-if="errorText" class="message-error">
          <i class="el-icon-warning"/>
          <span>{{ errorText }}</span>
        </div>
        <div v-if="!streaming" class="message-footer">
          <div class="footer-meta">
            <span v-if="tokensText" class="footer-item">{{ tokensText }}</span>
            <span v-if="latencyText" class="footer-item">耗时 {{ latencyText }}</span>
            <span v-if="message.model" class="footer-item">模型 {{ message.model }}</span>
            <span v-if="displayTraceId" class="footer-item">Trace {{ displayTraceId }}</span>
          </div>
          <div class="message-actions assistant-actions">
            <el-button v-if="canCopy" link size="small" icon="el-icon-document-copy" @click="handleCopy">复制</el-button>
            <el-button v-if="canRegenerate" link size="small" icon="el-icon-refresh-right" @click="handleRegenerate">
              重新生成
            </el-button>
            <el-button
              v-if="canFeedback" link size="small" class="feedback-btn"
              :class="{ 'is-feedback-active': message.feedback === 'like' }"
              @click="handleFeedback('like')"
            >
              赞
            </el-button>
            <el-button
              v-if="canFeedback" link size="small" class="feedback-btn"
              :class="{ 'is-feedback-active': message.feedback === 'dislike' }"
              @click="handleFeedback('dislike')"
            >
              踩
            </el-button>
            <el-button v-if="canDelete" link size="small" icon="el-icon-delete" @click="handleDelete">删除</el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { renderMarkdown } from '@/utils/markdown'
import ToolCallCard from './ToolCallCard'
import RefsPanel from './RefsPanel'

const ROUTE_LABELS = {
  chat: '普通对话',
  rag: '知识库检索',
  agent: '智能体'
}

export default {
  name: 'MessageItem',
  components: { ToolCallCard, RefsPanel },
  props: {
    message: {
      type: Object,
      required: true
    },
    streaming: {
      type: Boolean,
      default: false
    },
    isLastAssistant: {
      type: Boolean,
      default: false
    }
  },
  emits: ['regenerate', 'feedback', 'delete'],
  data() {
    return {
      renderedHtml: '',
      renderTimer: null,
      lastRenderAt: 0,
      reasoningExpanded: false
    }
  },
  computed: {
    isUser() {
      return this.message.messageRole === 'user'
    },
    contentText() {
      return this.message.messageContent || ''
    },
    parsedMeta() {
      const raw = this.message.messageMeta
      if (!raw) return {}
      if (typeof raw === 'object') return raw
      try {
        const obj = JSON.parse(raw)
        return obj && typeof obj === 'object' ? obj : {}
      } catch (e) {
        return {}
      }
    },
    displayRefs() {
      if (Array.isArray(this.message.refs) && this.message.refs.length) return this.message.refs
      return Array.isArray(this.parsedMeta.refs) ? this.parsedMeta.refs : []
    },
    displayToolCalls() {
      if (Array.isArray(this.message.toolCalls) && this.message.toolCalls.length) return this.message.toolCalls
      return Array.isArray(this.parsedMeta.toolCalls) ? this.parsedMeta.toolCalls : []
    },
    displayRoute() {
      return this.message.route || this.parsedMeta.route || ''
    },
    displayFallback() {
      if (this.message.fallback !== undefined) return !!this.message.fallback
      return !!this.parsedMeta.fallback
    },
    displayTraceId() {
      return this.message.traceId || this.parsedMeta.traceId || ''
    },
    routeLabel() {
      const route = this.displayRoute
      return ROUTE_LABELS[route] || route
    },
    status() {
      return this.message.messageStatus || ''
    },
    isStopped() {
      return this.status === 'stopped'
    },
    isError() {
      return this.status === 'error'
    },
    errorText() {
      if (this.message.errorMsg) return this.message.errorMsg
      return this.isError ? '对话处理失败' : ''
    },
    streamingText() {
      if (this.message.phase) return this.message.phase
      if (this.displayToolCalls.length) return '工具调用中...'
      return '生成中...'
    },
    tokensText() {
      const prompt = this.message.tokensPrompt
      const completion = this.message.tokensCompletion
      const hasPrompt = prompt !== undefined && prompt !== null
      const hasCompletion = completion !== undefined && completion !== null
      if (!hasPrompt && !hasCompletion) return ''
      const p = hasPrompt ? prompt : 0
      const c = hasCompletion ? completion : 0
      return 'Tokens ' + p + ' + ' + c + ' = ' + (p + c)
    },
    latencyText() {
      const latency = this.message.latencyMs
      if (latency === undefined || latency === null) return ''
      if (latency >= 1000) return (latency / 1000).toFixed(2) + ' s'
      return latency + ' ms'
    },
    canCopy() {
      return !this.streaming && !!this.contentText
    },
    canFeedback() {
      return !this.isUser && !this.streaming && !!this.message.id
    },
    canRegenerate() {
      return !this.isUser && !this.streaming && this.isLastAssistant && !!this.message.id
    },
    canDelete() {
      return !this.isUser && !this.streaming && !!this.message.id
    }
  },
  watch: {
    contentText() {
      this.scheduleRender()
    },
    streaming(val) {
      if (!val) {
        this.flushRender()
      }
    }
  },
  created() {
    this.flushRender()
  },
  beforeUnmount() {
    if (this.renderTimer) {
      clearTimeout(this.renderTimer)
      this.renderTimer = null
    }
  },
  methods: {
    scheduleRender() {
      if (!this.streaming) {
        this.flushRender()
        return
      }
      const interval = 80
      const now = Date.now()
      const elapsed = now - this.lastRenderAt
      if (elapsed >= interval) {
        this.flushRender()
        return
      }
      if (this.renderTimer) return
      this.renderTimer = setTimeout(() => {
        this.renderTimer = null
        this.flushRender()
      }, interval - elapsed)
    },
    flushRender() {
      if (this.renderTimer) {
        clearTimeout(this.renderTimer)
        this.renderTimer = null
      }
      this.lastRenderAt = Date.now()
      this.renderedHtml = renderMarkdown(this.contentText)
    },
    handleCopy() {
      const text = this.contentText
      if (!text) return
      const onSuccess = () => {
        this.messageSuccess('已复制到剪贴板')
      }
      const onFail = () => {
        this.messageError('复制失败')
      }
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(onSuccess, onFail)
        return
      }
      try {
        const textarea = document.createElement('textarea')
        textarea.value = text
        textarea.style.position = 'fixed'
        textarea.style.opacity = '0'
        document.body.appendChild(textarea)
        textarea.select()
        const ok = document.execCommand('copy')
        document.body.removeChild(textarea)
        if (ok) {
          onSuccess()
        } else {
          onFail()
        }
      } catch (e) {
        onFail()
      }
    },
    handleRegenerate() {
      this.$emit('regenerate', this.message)
    },
    handleFeedback(value) {
      this.$emit('feedback', { message: this.message, value })
    },
    handleDelete() {
      this.$confirm('确认删除该消息吗？', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.$emit('delete', this.message)
      }).catch(() => { /* 用户取消 */ })
    }
  }
}
</script>

<style lang="scss" scoped>
.message-item {
  margin-bottom: 16px;

  .message-row {
    display: flex;
    align-items: flex-start;
  }

  .message-avatar {
    width: 32px;
    height: 32px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    font-size: 13px;
    font-weight: 600;
    color: #fff;
  }

  .message-main {
    max-width: calc(100% - 44px);
    min-width: 0;
  }

  /* 用户消息 */
  &.is-user {
    .user-row {
      justify-content: flex-end;
    }

    .user-avatar {
      background: #409eff;
      margin-left: 10px;
    }

    .user-bubble {
      background: #409eff;
      color: #fff;
      border-radius: 10px 2px 10px 10px;
      padding: 10px 14px;
      font-size: 14px;
      line-height: 1.6;
      white-space: pre-wrap;
      word-break: break-word;
    }

    .user-actions {
      justify-content: flex-end;
    }
  }

  /* 助手消息 */
  &.is-assistant {
    .assistant-avatar {
      background: linear-gradient(135deg, #409eff, #6c8cff);
      margin-right: 10px;
    }

    .assistant-header {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 6px;
      margin-bottom: 6px;
    }

    .assistant-name {
      font-size: 13px;
      font-weight: 600;
      color: #303133;
    }

    .message-main {
      flex: 1;
      background: #fff;
      border: 1px solid #ebeef5;
      border-radius: 2px 10px 10px 10px;
      padding: 10px 14px;
      max-width: calc(100% - 44px);
    }
  }

  .streaming-indicator {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    color: #409eff;
    margin-bottom: 6px;
  }

  .message-placeholder {
    font-size: 13px;
    color: #909399;
  }

  .reasoning-block {
    margin-bottom: 8px;
    border: 1px solid #ebeef5;
    border-radius: 6px;
    background: #fafafa;

    .reasoning-header {
      display: flex;
      align-items: center;
      gap: 4px;
      padding: 6px 10px;
      font-size: 12px;
      color: #909399;
      cursor: pointer;
    }

    .reasoning-title {
      font-weight: 600;
    }

    .reasoning-size {
      font-size: 11px;
    }

    .expand-icon {
      margin-left: auto;
    }

    .reasoning-content {
      padding: 0 10px 8px;
      font-size: 12px;
      line-height: 1.6;
      color: #606266;
      white-space: pre-wrap;
      word-break: break-word;
      max-height: 240px;
      overflow: auto;
    }
  }

  .tool-call-list {
    margin-bottom: 8px;
  }

  .message-content {
    font-size: 14px;
    line-height: 1.7;
    color: #303133;
    word-break: break-word;

    :deep(p) {
      margin: 0 0 8px;
    }

    :deep(p:last-child) {
      margin-bottom: 0;
    }

    :deep(pre) {
      margin: 8px 0;
      padding: 10px 12px;
      border-radius: 6px;
      overflow: auto;
      background: #282c34;
    }

    :deep(code) {
      font-family: Menlo, Monaco, Consolas, 'Courier New', monospace;
      font-size: 13px;
    }

    :deep(:not(pre) > code) {
      background: #f0f2f5;
      color: #c7254e;
      padding: 1px 4px;
      border-radius: 3px;
    }

    :deep(pre code) {
      background: transparent;
      color: inherit;
    }

    :deep(ul),
    :deep(ol) {
      padding-left: 20px;
      margin: 6px 0;
    }

    :deep(blockquote) {
      margin: 8px 0;
      padding: 4px 10px;
      border-left: 3px solid #dcdfe6;
      color: #606266;
      background: #f8f9fb;
    }

    :deep(table) {
      border-collapse: collapse;
      margin: 8px 0;
    }

    :deep(th),
    :deep(td) {
      border: 1px solid #dcdfe6;
      padding: 4px 8px;
    }

    :deep(a) {
      color: #409eff;
    }
  }

  .message-error {
    display: flex;
    align-items: flex-start;
    gap: 4px;
    margin-top: 8px;
    padding: 6px 10px;
    border-radius: 4px;
    background: #fef0f0;
    color: #f56c6c;
    font-size: 12px;
    line-height: 1.5;
    word-break: break-all;
  }

  .message-footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 8px;
  }

  .footer-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
  }

  .footer-item {
    font-size: 11px;
    color: #909399;
  }

  .message-actions {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 2px;

    .el-button {
      margin-left: 0;
      font-size: 12px;
    }

    .feedback-btn.is-feedback-active {
      color: #409eff !important;
      font-weight: 600;
    }
  }

  .user-actions {
    margin-top: 4px;
  }
}
</style>
