<template>
  <div class="app-container ai-chat-page">
    <div class="chat-layout">
      <session-sidebar
        :sessions="sessions"
        :active-session-id="activeSessionId"
        :loading="sessionLoading"
        @select="switchSession"
        @create="handleCreateSession"
        @rename="handleRenameSession"
        @delete="handleDeleteSession"
      />
      <div class="chat-main">
        <div class="chat-toolbar">
          <div class="toolbar-title" :title="currentSessionTitle">{{ currentSessionTitle }}</div>
          <div class="toolbar-selects">
            <el-select
              v-model="selectedModelId" placeholder="模型" clearable size="small"
              class="toolbar-select" :disabled="streaming"
            >
              <el-option v-for="item in modelOptions" :key="item.id" :label="item.name" :value="item.id"/>
            </el-select>
            <el-select
              v-model="selectedAgentId" placeholder="智能体" clearable size="small"
              class="toolbar-select" :disabled="streaming"
            >
              <el-option v-for="item in agentOptions" :key="item.id" :label="item.name" :value="item.id"/>
            </el-select>
            <el-select
              v-model="selectedKnowledgeId" placeholder="知识库" clearable size="small"
              class="toolbar-select" :disabled="streaming"
            >
              <el-option v-for="item in knowledgeOptions" :key="item.id" :label="item.name" :value="item.id"/>
            </el-select>
          </div>
        </div>

        <div ref="messageScroll" v-loading="messageLoading" class="chat-messages" @scroll="handleScroll">
          <div v-if="hasMore" class="load-more-wrap">
            <el-button size="small" :loading="loadingMore" :disabled="streaming" @click="loadMore">
              加载更早消息
            </el-button>
          </div>
          <div v-if="!messages.length && !messageLoading" class="chat-empty">
            <i class="el-icon-chat-dot-round chat-empty-icon"/>
            <div class="chat-empty-title">开始新的对话</div>
            <div class="chat-empty-tip">选择模型、智能体或知识库后输入问题，Enter 发送，Shift+Enter 换行</div>
          </div>
          <message-item
            v-for="item in messages"
            :key="item.localKey || item.id"
            :message="item"
            :streaming="item.streaming === true"
            :is-last-assistant="!!item.localKey && item.localKey === lastAssistantKey"
            @regenerate="handleRegenerate"
            @feedback="handleFeedback"
            @delete="handleDeleteMessage"
          />
        </div>

        <chat-input
          v-model="inputText"
          :streaming="streaming"
          :disabled="messageLoading || creatingSession"
          @send="handleSend"
          @stop="handleStop"
        />
      </div>
    </div>
  </div>
</template>

<script>
import SessionSidebar from './components/SessionSidebar'
import MessageItem from './components/MessageItem'
import ChatInput from './components/ChatInput'
import {
  selectAiChatSessionList,
  addAiChatSession,
  renameAiChatSession,
  deleteAiChatSession,
  selectAiChatMessageList,
  feedbackAiChatMessage,
  deleteAiChatMessage,
  createAiSse
} from '@/api/ai/chat'
import { selectAiModelOptions } from '@/api/ai/model'
import { selectAiAgentOptions } from '@/api/ai/agent'
import { selectAiKnowledgeOptions } from '@/api/ai/knowledge'

const STREAM_PATH = '/chat/stream'
const STOP_CONFIRM_MAX_RETRY = 4
const STOP_CONFIRM_DELAY = 350

export default {
  name: 'AiChat',
  components: { SessionSidebar, MessageItem, ChatInput },
  beforeRouteLeave(to, from, next) {
    this.abortActiveStream()
    this.clearTimers()
    next()
  },
  data() {
    return {
      // 左侧会话
      sessions: [],
      sessionLoading: false,
      activeSessionId: '',
      // 消息列表
      messages: [],
      messageLoading: false,
      loadingMore: false,
      hasMore: false,
      messageLimit: 50,
      sessionLoadSeq: 0,
      localSeq: 0,
      // 输入
      inputText: '',
      creatingSession: false,
      // 顶部选项
      modelOptions: [],
      agentOptions: [],
      knowledgeOptions: [],
      selectedModelId: '',
      selectedAgentId: '',
      selectedKnowledgeId: '',
      // 流式状态
      streaming: false,
      streamSeq: 0,
      activeStream: null,
      autoScroll: true,
      scrollTimer: null,
      stopRetryTimer: null
    }
  },
  computed: {
    currentSessionTitle() {
      if (!this.activeSessionId) return '新对话'
      const session = this.sessions.find(item => item.id === this.activeSessionId)
      return (session && session.sessionTitle) || '新对话'
    },
    lastAssistantKey() {
      for (let i = this.messages.length - 1; i >= 0; i--) {
        if (this.messages[i].messageRole === 'assistant') {
          return this.messages[i].localKey || this.messages[i].id || ''
        }
      }
      return ''
    }
  },
  created() {
    this.loadOptions()
    this.loadSessions(true)
  },
  deactivated() {
    this.abortActiveStream()
    this.clearTimers()
  },
  beforeUnmount() {
    this.abortActiveStream()
    this.clearTimers()
  },
  methods: {
    nextLocalSeq() {
      this.localSeq += 1
      return this.localSeq
    },
    nextLocalKey(prefix) {
      return prefix + '-' + this.nextLocalSeq() + '-' + Date.now()
    },
    loadOptions() {
      selectAiModelOptions({ modelType: 'chat' }).then(response => {
        if (response && response.code === '0000') {
          this.modelOptions = Array.isArray(response.data) ? response.data : []
        }
      })
      selectAiAgentOptions().then(response => {
        if (response && response.code === '0000') {
          this.agentOptions = Array.isArray(response.data) ? response.data : []
        }
      })
      selectAiKnowledgeOptions().then(response => {
        if (response && response.code === '0000') {
          this.knowledgeOptions = Array.isArray(response.data) ? response.data : []
        }
      })
    },
    loadSessions(autoSelect) {
      this.sessionLoading = true
      return selectAiChatSessionList().then(response => {
        if (response && response.code === '0000') {
          this.sessions = Array.isArray(response.data) ? response.data : []
        }
        this.sessionLoading = false
        const exists = this.sessions.some(item => item.id === this.activeSessionId)
        if (this.activeSessionId && !exists) {
          this.sessionLoadSeq += 1
          this.activeSessionId = ''
          this.messages = []
          this.hasMore = false
          this.messageLoading = false
        }
        if (autoSelect && !this.activeSessionId && this.sessions.length && !this.streaming) {
          this.switchSession(this.sessions[0].id)
        }
      })
    },
    switchSession(sessionId) {
      if (!sessionId || sessionId === this.activeSessionId) return
      if (this.streaming || this.activeStream) {
        this.abortActiveStream()
      }
      this.clearStopRetry()
      this.sessionLoadSeq += 1
      this.activeSessionId = sessionId
      this.messages = []
      this.hasMore = false
      this.autoScroll = true
      this.loadMessages()
    },
    handleCreateSession() {
      if (this.streaming || this.activeStream) {
        this.abortActiveStream()
      }
      this.clearStopRetry()
      this.sessionLoadSeq += 1
      this.activeSessionId = ''
      this.messages = []
      this.hasMore = false
      this.messageLoading = false
      this.inputText = ''
      this.autoScroll = true
    },
    loadMessages() {
      const sessionId = this.activeSessionId
      if (!sessionId) return
      const seq = ++this.sessionLoadSeq
      this.messageLoading = true
      selectAiChatMessageList({ sessionId, limit: this.messageLimit }).then(response => {
        if (seq !== this.sessionLoadSeq || sessionId !== this.activeSessionId) return
        this.messageLoading = false
        if (response && response.code === '0000') {
          const list = Array.isArray(response.data) ? response.data : []
          this.messages = list.map(item => this.normalizeMessage(item))
          this.hasMore = list.length >= this.messageLimit
          this.autoScroll = true
          this.scrollToBottom()
        } else {
          this.messages = []
          this.hasMore = false
        }
      })
    },
    loadMore() {
      if (this.loadingMore || this.streaming || !this.hasMore || !this.activeSessionId) return
      const first = this.messages.find(item => !!item.id)
      if (!first) {
        this.hasMore = false
        return
      }
      const sessionId = this.activeSessionId
      const beforeId = first.id
      this.loadingMore = true
      selectAiChatMessageList({ sessionId, limit: this.messageLimit, beforeId }).then(response => {
        this.loadingMore = false
        if (sessionId !== this.activeSessionId) return
        if (!response || response.code !== '0000') return
        const list = Array.isArray(response.data) ? response.data : []
        const scrollEl = this.$refs.messageScroll
        const oldHeight = scrollEl ? scrollEl.scrollHeight : 0
        const oldTop = scrollEl ? scrollEl.scrollTop : 0
        if (!list.length) {
          this.hasMore = false
          return
        }
        const existingIds = new Set(this.messages.map(item => item.id).filter(id => !!id))
        const normalized = list.map(item => this.normalizeMessage(item))
          .filter(item => !existingIds.has(item.id))
        if (normalized.length) {
          this.messages = normalized.concat(this.messages)
        }
        const newFirstId = list[0].id
        if (list.length < this.messageLimit || newFirstId === beforeId) {
          this.hasMore = false
        }
        this.$nextTick(() => {
          const el = this.$refs.messageScroll
          if (el) el.scrollTop = el.scrollHeight - oldHeight + oldTop
        })
      })
    },
    parseMeta(raw) {
      if (!raw) return {}
      if (typeof raw === 'object') return raw
      try {
        const parsed = JSON.parse(raw)
        return parsed && typeof parsed === 'object' ? parsed : {}
      } catch (e) {
        return {}
      }
    },
    normalizeMessage(item) {
      const meta = this.parseMeta(item.messageMeta)
      return {
        localKey: item.id || this.nextLocalKey('m'),
        id: item.id || '',
        sessionId: item.sessionId || '',
        messageRole: item.messageRole || '',
        messageContent: item.messageContent || '',
        reasoningContent: item.reasoningContent || '',
        modelId: item.modelId || '',
        tokensPrompt: item.tokensPrompt,
        tokensCompletion: item.tokensCompletion,
        latencyMs: item.latencyMs,
        messageStatus: item.messageStatus || '',
        errorMsg: item.errorMsg || '',
        feedback: item.feedback || null,
        requestId: item.requestId || '',
        messageMeta: item.messageMeta || '',
        createTime: item.createTime,
        route: meta.route || '',
        fallback: !!meta.fallback,
        traceId: meta.traceId || '',
        refs: Array.isArray(meta.refs) ? meta.refs : [],
        toolCalls: Array.isArray(meta.toolCalls) ? meta.toolCalls : [],
        model: '',
        intent: meta.intent || '',
        streaming: false,
        phase: ''
      }
    },
    createAssistantPlaceholder() {
      return {
        localKey: this.nextLocalKey('a'),
        id: '',
        sessionId: this.activeSessionId,
        messageRole: 'assistant',
        messageContent: '',
        reasoningContent: '',
        modelId: '',
        tokensPrompt: undefined,
        tokensCompletion: undefined,
        latencyMs: undefined,
        messageStatus: '',
        errorMsg: '',
        feedback: null,
        requestId: '',
        messageMeta: '',
        route: '',
        fallback: false,
        traceId: '',
        refs: [],
        toolCalls: [],
        model: '',
        intent: '',
        streaming: true,
        phase: ''
      }
    },
    createUserMessage(content) {
      return {
        localKey: this.nextLocalKey('u'),
        id: '',
        sessionId: this.activeSessionId,
        messageRole: 'user',
        messageContent: content,
        messageStatus: 'success',
        feedback: null,
        streaming: false,
        phase: ''
      }
    },
    buildBaseline() {
      const dbMessages = this.messages.filter(item => !!item.id)
      let lastAssistantId = ''
      for (let i = dbMessages.length - 1; i >= 0; i--) {
        if (dbMessages[i].messageRole === 'assistant') {
          lastAssistantId = dbMessages[i].id
          break
        }
      }
      return { count: dbMessages.length, lastAssistantId }
    },
    cloneMessage(message) {
      try {
        return JSON.parse(JSON.stringify(message))
      } catch (e) {
        return Object.assign({}, message)
      }
    },
    findMessageByKey(key) {
      if (!key) return null
      const found = this.messages.find(item => (item.localKey || item.id) === key)
      return found || null
    },
    getActiveStream(streamId) {
      const stream = this.activeStream
      if (!stream) return null
      if (streamId !== undefined && stream.id !== streamId) return null
      return stream
    },
    handleSend(text) {
      const content = (text || '').trim()
      if (!content) return
      if (this.streaming || this.activeStream) {
        this.messageWarning('当前会话正在生成回复，请等待完成或先停止生成')
        return
      }
      if (this.messageLoading || this.creatingSession) return
      this.inputText = ''
      const sessionId = this.activeSessionId
      if (!sessionId) {
        this.createSessionAndSend(content)
        return
      }
      this.sendMessage(sessionId, content)
    },
    createSessionAndSend(content) {
      this.creatingSession = true
      const sessionTitle = content.slice(0, 20)
      addAiChatSession({ sessionTitle }).then(response => {
        this.creatingSession = false
        if (response && response.code === '0000' && response.data) {
          const data = response.data
          const newId = typeof data === 'string' ? data : data.id
          if (newId) {
            this.activeSessionId = newId
            this.loadSessions(false)
            this.sendMessage(newId, content)
            return
          }
        }
        this.inputText = content
      })
    },
    sendMessage(sessionId, content) {
      const baseline = this.buildBaseline()
      const userMessage = this.createUserMessage(content)
      const assistantMessage = this.createAssistantPlaceholder()
      this.messages.push(userMessage)
      this.messages.push(assistantMessage)
      this.autoScroll = true
      this.scrollToBottom()
      this.startStream({
        sessionId,
        body: {
          sessionId,
          message: content,
          modelId: this.selectedModelId || undefined,
          agentId: this.selectedAgentId || undefined,
          knowledgeId: this.selectedKnowledgeId || undefined,
          regenerate: false
        },
        targetKey: assistantMessage.localKey,
        regenerate: false,
        baseline,
        backupMessage: null
      })
    },
    findLastUserMessage() {
      for (let i = this.messages.length - 1; i >= 0; i--) {
        if (this.messages[i].messageRole === 'user') return this.messages[i]
      }
      return null
    },
    handleRegenerate(message) {
      if (!message || this.streaming || this.activeStream || this.messageLoading) return
      const sessionId = this.activeSessionId
      if (!sessionId) return
      const lastUser = this.findLastUserMessage()
      if (!lastUser || !lastUser.messageContent) {
        this.messageWarning('没有可重新生成的消息')
        return
      }
      let lastAssistantIndex = -1
      for (let i = this.messages.length - 1; i >= 0; i--) {
        if (this.messages[i].messageRole === 'assistant') {
          lastAssistantIndex = i
          break
        }
      }
      if (lastAssistantIndex === -1) return
      const baseline = this.buildBaseline()
      const backupMessage = this.cloneMessage(this.messages[lastAssistantIndex])
      const assistantMessage = this.createAssistantPlaceholder()
      this.messages.splice(lastAssistantIndex, 1, assistantMessage)
      this.autoScroll = true
      this.scrollToBottom()
      this.startStream({
        sessionId,
        body: {
          sessionId,
          message: lastUser.messageContent,
          modelId: this.selectedModelId || undefined,
          agentId: this.selectedAgentId || undefined,
          knowledgeId: this.selectedKnowledgeId || undefined,
          regenerate: true
        },
        targetKey: assistantMessage.localKey,
        regenerate: true,
        baseline,
        backupMessage
      })
    },
    startStream(options) {
      this.clearStopRetry()
      const streamId = ++this.streamSeq
      this.streaming = true
      this.activeStream = {
        id: streamId,
        sessionId: options.sessionId,
        targetKey: options.targetKey,
        regenerate: !!options.regenerate,
        baseline: options.baseline || { count: 0, lastAssistantId: '' },
        backupMessage: options.backupMessage || null,
        finalReceived: false,
        sseError: null,
        httpError: null,
        receivedEvent: false,
        handle: null
      }
      const stream = this.activeStream
      stream.handle = createAiSse(STREAM_PATH, {
        body: options.body,
        onEvent: (event, data) => this.handleStreamEvent(streamId, event, data),
        onError: err => this.handleStreamError(streamId, err),
        onDone: () => this.handleStreamDone(streamId)
      })
    },
    handleStreamEvent(streamId, event, data) {
      const stream = this.getActiveStream(streamId)
      if (!stream) return
      stream.receivedEvent = true
      const msg = this.findMessageByKey(stream.targetKey)
      const payload = data && typeof data === 'object' ? data : {}
      if (!msg) {
        if (event === 'final') {
          stream.finalReceived = true
        } else if (event === 'error') {
          stream.sseError = { code: payload.code, message: payload.message || '对话处理失败' }
        }
        return
      }
      switch (event) {
        case 'thinking':
          msg.phase = payload.message || '正在分析请求...'
          break
        case 'plan':
          msg.intent = payload.intent || 'chat'
          msg.route = payload.route || ''
          msg.phase = ''
          break
        case 'reasoning':
          if (payload.delta) {
            msg.reasoningContent = (msg.reasoningContent || '') + payload.delta
          }
          break
        case 'delta':
          if (payload.delta) {
            msg.messageContent = (msg.messageContent || '') + payload.delta
            msg.phase = ''
            this.scheduleAutoScroll()
          }
          break
        case 'tool_call':
          this.appendToolCall(msg, payload)
          this.scheduleAutoScroll()
          break
        case 'tool_result':
          this.mergeToolResult(msg, payload)
          this.scheduleAutoScroll()
          break
        case 'artifact':
          if (payload.type === 'refs' && Array.isArray(payload.data)) {
            msg.refs = payload.data
          }
          break
        case 'usage':
          if (payload.promptTokens !== undefined) msg.tokensPrompt = payload.promptTokens
          if (payload.completionTokens !== undefined) msg.tokensCompletion = payload.completionTokens
          if (payload.model) msg.model = payload.model
          break
        case 'final':
          stream.finalReceived = true
          this.applyFinal(msg, payload)
          break
        case 'error':
          stream.sseError = { code: payload.code, message: payload.message || '对话处理失败' }
          msg.messageStatus = 'error'
          msg.errorMsg = payload.message || '对话处理失败'
          msg.phase = ''
          break
        case 'done':
          msg.phase = ''
          break
        case 'heartbeat':
          break
        default:
          break
      }
    },
    appendToolCall(msg, data) {
      if (!Array.isArray(msg.toolCalls)) msg.toolCalls = []
      const entry = {
        callId: data.callId || '',
        toolId: data.toolId || '',
        toolCode: data.toolCode || '',
        toolName: data.toolName || '',
        toolType: data.toolType || '',
        serverCode: data.serverCode || '',
        args: data.args,
        status: 'running'
      }
      msg.toolCalls.push(entry)
      msg.phase = '正在调用工具：' + (entry.toolName || entry.toolCode || entry.callId || '')
    },
    mergeToolResult(msg, data) {
      if (!Array.isArray(msg.toolCalls)) msg.toolCalls = []
      const callId = data.callId || ''
      let target = null
      for (let i = msg.toolCalls.length - 1; i >= 0; i--) {
        if (callId && msg.toolCalls[i].callId === callId) {
          target = msg.toolCalls[i]
          break
        }
      }
      if (!target) {
        target = {
          callId,
          toolId: '',
          toolCode: '',
          toolName: '',
          toolType: '',
          serverCode: '',
          args: undefined
        }
        msg.toolCalls.push(target)
      }
      if (data.toolId && !target.toolId) target.toolId = data.toolId
      if (data.toolCode && !target.toolCode) target.toolCode = data.toolCode
      target.status = data.status || (data.error ? 'error' : 'success')
      target.output = data.output
      if (data.error) target.error = data.error
      target.latencyMs = data.latencyMs || 0
    },
    applyFinal(msg, data) {
      if (data.messageId) msg.id = data.messageId
      if (data.requestId) msg.requestId = data.requestId
      if (data.model) msg.model = data.model
      if (data.promptTokens !== undefined) msg.tokensPrompt = data.promptTokens
      if (data.completionTokens !== undefined) msg.tokensCompletion = data.completionTokens
      if (data.latencyMs !== undefined) msg.latencyMs = data.latencyMs
      msg.fallback = !!data.fallback
      if (data.route) msg.route = data.route
      msg.messageStatus = 'success'
      msg.streaming = false
      msg.phase = ''
    },
    handleStreamError(streamId, err) {
      const stream = this.getActiveStream(streamId)
      if (!stream) return
      const code = err ? err.code : 'NETWORK'
      const message = (err && err.message) || 'AI服务暂不可用'
      stream.httpError = { code, message }
      const msg = this.findMessageByKey(stream.targetKey)
      if (msg) {
        msg.messageStatus = 'error'
        msg.errorMsg = message
        msg.streaming = false
        msg.phase = ''
      }
      if (code !== 401 && code !== 403) {
        this.messageError(message)
      }
    },
    handleStreamDone(streamId) {
      const stream = this.getActiveStream(streamId)
      if (!stream) return
      this.activeStream = null
      this.streaming = false
      const sessionId = stream.sessionId
      const msg = this.findMessageByKey(stream.targetKey)
      if (msg) {
        msg.streaming = false
        msg.phase = ''
      }
      if (stream.httpError) {
        if (stream.regenerate && !stream.receivedEvent && stream.backupMessage) {
          this.restoreRegenerateBackup(stream)
          return
        }
        if (stream.receivedEvent && stream.httpError.code === 'NETWORK') {
          this.confirmStreamResult(sessionId, stream, 0)
        }
        return
      }
      if (stream.sseError) {
        this.confirmStreamResult(sessionId, stream, 0)
        return
      }
      if (stream.finalReceived) {
        // 成功后仅刷新会话列表，本地消息不重拉
        this.loadSessions(false)
        return
      }
      if (msg) {
        msg.messageStatus = 'error'
        msg.errorMsg = '连接中断，请重试'
      }
      this.confirmStreamResult(sessionId, stream, 0)
    },
    restoreRegenerateBackup(stream) {
      const index = this.messages.findIndex(item => item.localKey === stream.targetKey)
      if (index !== -1 && stream.backupMessage) {
        this.messages.splice(index, 1, stream.backupMessage)
      }
    },
    hasStreamResult(list, stream) {
      if (!list.length) return false
      const last = list[list.length - 1]
      if (last.messageRole !== 'assistant' || !last.id) return false
      const baseline = stream.baseline || { count: 0, lastAssistantId: '' }
      if (stream.regenerate) {
        return last.id !== baseline.lastAssistantId || list.length > baseline.count
      }
      return list.length > baseline.count
    },
    confirmStreamResult(sessionId, stream, attempt) {
      this.clearStopRetry()
      if (this.activeSessionId !== sessionId || this.streaming || this.creatingSession) return
      selectAiChatMessageList({ sessionId, limit: this.messageLimit }).then(response => {
        if (this.activeSessionId !== sessionId || this.streaming || this.creatingSession) return
        const hasList = response && response.code === '0000' && Array.isArray(response.data)
        const list = hasList ? response.data : null
        if (list && this.hasStreamResult(list, stream)) {
          this.messages = list.map(item => this.normalizeMessage(item))
          this.hasMore = list.length >= this.messageLimit
          this.autoScroll = true
          this.scrollToBottom()
          this.loadSessions(false)
          return
        }
        if (attempt < STOP_CONFIRM_MAX_RETRY) {
          this.stopRetryTimer = setTimeout(() => {
            this.stopRetryTimer = null
            this.confirmStreamResult(sessionId, stream, attempt + 1)
          }, STOP_CONFIRM_DELAY)
          return
        }
        this.loadSessions(false)
      })
    },
    handleStop() {
      const stream = this.getActiveStream()
      if (!stream) return
      const sessionId = stream.sessionId
      const msg = this.findMessageByKey(stream.targetKey)
      if (msg) {
        msg.streaming = false
        msg.phase = ''
        msg.messageStatus = 'stopped'
      }
      this.activeStream = null
      this.streaming = false
      if (stream.handle) {
        try {
          stream.handle.abort()
        } catch (e) {
          // 忽略中断异常
        }
      }
      this.confirmStreamResult(sessionId, stream, 0)
    },
    abortActiveStream() {
      const stream = this.activeStream
      this.activeStream = null
      this.streaming = false
      if (stream && stream.handle) {
        try {
          stream.handle.abort()
        } catch (e) {
          // 忽略中断异常
        }
      }
      this.clearStopRetry()
    },
    clearStopRetry() {
      if (this.stopRetryTimer) {
        clearTimeout(this.stopRetryTimer)
        this.stopRetryTimer = null
      }
    },
    clearTimers() {
      this.clearStopRetry()
      if (this.scrollTimer) {
        clearTimeout(this.scrollTimer)
        this.scrollTimer = null
      }
    },
    handleScroll() {
      const el = this.$refs.messageScroll
      if (!el) return
      this.autoScroll = el.scrollHeight - el.scrollTop - el.clientHeight < 80
    },
    scheduleAutoScroll() {
      if (!this.autoScroll) return
      if (this.scrollTimer) return
      this.scrollTimer = setTimeout(() => {
        this.scrollTimer = null
        this.scrollToBottom()
      }, 60)
    },
    scrollToBottom() {
      this.$nextTick(() => {
        const el = this.$refs.messageScroll
        if (el) el.scrollTop = el.scrollHeight
      })
    },
    handleRenameSession(data) {
      if (!data || !data.id) return
      renameAiChatSession({ id: data.id, sessionTitle: data.sessionTitle }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('会话重命名成功')
          const target = this.sessions.find(item => item.id === data.id)
          if (target) target.sessionTitle = data.sessionTitle
        }
      })
    },
    handleDeleteSession(session) {
      if (!session || !session.id) return
      const deletingActive = session.id === this.activeSessionId
      if (deletingActive && (this.streaming || this.activeStream)) {
        this.abortActiveStream()
      }
      deleteAiChatSession({ id: session.id }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('会话删除成功')
          if (deletingActive) {
            this.clearStopRetry()
            this.sessionLoadSeq += 1
            this.activeSessionId = ''
            this.messages = []
            this.hasMore = false
            this.messageLoading = false
          }
          this.loadSessions(deletingActive)
        }
      })
    },
    handleFeedback(payload) {
      if (!payload || !payload.message || !payload.message.id) return
      const message = payload.message
      const next = message.feedback === payload.value ? null : payload.value
      feedbackAiChatMessage({ id: message.id, feedback: next }).then(response => {
        if (response && response.code === '0000') {
          message.feedback = next
          if (next === 'like') {
            this.messageSuccess('感谢您的认可')
          } else if (next === 'dislike') {
            this.messageSuccess('已记录您的反馈')
          } else {
            this.messageSuccess('已取消反馈')
          }
        }
      })
    },
    handleDeleteMessage(message) {
      if (!message || !message.id) return
      deleteAiChatMessage({ id: message.id }).then(response => {
        if (response && response.code === '0000') {
          const index = this.messages.findIndex(item => item.id === message.id)
          if (index !== -1) this.messages.splice(index, 1)
          this.messageSuccess('消息删除成功')
        }
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.ai-chat-page {
  padding: 12px;
  height: calc(100vh - 84px);
  min-height: 520px;
  box-sizing: border-box;
  background: #fff;

  .chat-layout {
    display: flex;
    height: 100%;
    border: 1px solid #ebeef5;
    border-radius: 8px;
    overflow: hidden;
    background: #fff;
  }

  .chat-main {
    flex: 1;
    min-width: 0;
    height: 100%;
    display: flex;
    flex-direction: column;
  }

  .chat-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 10px 16px;
    border-bottom: 1px solid #ebeef5;
    background: #fff;
    flex-shrink: 0;

    .toolbar-title {
      font-size: 14px;
      font-weight: 600;
      color: #303133;
      max-width: 320px;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .toolbar-selects {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 8px;
    }

    .toolbar-select {
      width: 132px;
    }
  }

  .chat-messages {
    flex: 1;
    overflow-y: auto;
    padding: 16px 20px;
    background: #f6f8fb;
  }

  .load-more-wrap {
    text-align: center;
    margin-bottom: 12px;
  }

  .chat-empty {
    height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    color: #909399;

    .chat-empty-icon {
      font-size: 44px;
      color: #c0c4cc;
      margin-bottom: 12px;
    }

    .chat-empty-title {
      font-size: 16px;
      color: #606266;
      margin-bottom: 6px;
    }

    .chat-empty-tip {
      font-size: 12px;
    }
  }
}
</style>
