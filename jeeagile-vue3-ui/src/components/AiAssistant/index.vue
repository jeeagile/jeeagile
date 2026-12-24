<template>
  <div v-if="canUseAssistant" class="ai-assistant-root">
    <Teleport to="body">
      <div
        ref="robotRef"
        class="ai-assistant-robot"
        :class="{ 'is-dragging': robotDragging }"
        :style="robotStyle"
        role="button"
        tabindex="0"
        aria-label="打开 JeeAgile 智能助手"
        title="JeeAgile 智能助手"
        @pointerdown="handleRobotPointerDown"
        @keydown.enter.prevent="openDrawer"
        @keydown.space.prevent="openDrawer"
      >
        <span class="ai-assistant-robot__bubble">JeeAgile 智能助手</span>
        <span class="ai-assistant-robot__halo" />
        <span class="ai-assistant-robot__shadow" />
        <span class="ai-assistant-robot__ring">
          <span class="ai-assistant-robot__ring-beam" />
        </span>
        <span class="ai-assistant-robot__float">
          <img class="ai-assistant-robot__img" :src="robotImage" alt="" draggable="false">
        </span>
      </div>
    </Teleport>

    <el-drawer
      v-model="visible"
      class="ai-assistant-drawer"
      size="560px"
      append-to-body
      :destroy-on-close="false"
      @opened="scrollToBottom"
    >
      <template #header>
        <div class="assistant-header">
          <div class="assistant-header-avatar">
            <img class="assistant-avatar-img" :src="robotImage" alt="" draggable="false">
          </div>
          <div class="assistant-header-meta">
            <div class="assistant-header-title">JeeAgile 智能助手</div>
            <div class="assistant-header-sub">对话式办理 · 表单填写 · 确认提交</div>
          </div>
          <el-button class="assistant-reset-btn" text size="small" :disabled="submitting" @click="handleReset">
            <el-icon><el-icon-refresh-left /></el-icon>
            <span>重新开始</span>
          </el-button>
        </div>
      </template>

      <div class="assistant-body">
        <div ref="scrollRef" class="assistant-messages">
          <!-- 欢迎区 + 快捷入口 -->
          <div v-if="!messages.length" class="assistant-welcome">
            <div class="welcome-title">你好，我是 JeeAgile 智能助手</div>
            <div class="welcome-desc">
              支持通过自然语言发起业务办理。请输入您的需求（例如「新增一个用户」），系统将自动识别意图并生成对应表单，核对信息并确认提交后即可完成办理；您也可以选择下方快捷入口快速开始。
            </div>
            <div v-if="formLoading" class="quick-loading">正在加载快捷入口…</div>
            <div v-else-if="forms.length" class="quick-grid">
              <div
                v-for="form in forms"
                :key="form.code"
                class="quick-card"
                :class="{ 'is-disabled': !form.allowed }"
                @click="handleQuickStart(form)"
              >
                <div class="quick-card-head">
                  <span class="quick-card-title">{{ form.title }}</span>
                  <el-tag v-if="!form.allowed" size="small" type="info" effect="plain">无权限</el-tag>
                </div>
                <div class="quick-card-desc">{{ form.description || form.hint }}</div>
                <div class="quick-card-question">“{{ form.quickQuestion }}”</div>
              </div>
            </div>
            <div v-else class="quick-empty">暂无可用快捷入口，可直接输入需求开始对话。</div>
          </div>

          <!-- 消息列表 -->
          <div v-for="msg in messages" :key="msg.id" class="assistant-msg" :class="'is-' + msg.role">
            <div v-if="msg.role === 'assistant'" class="msg-avatar">
              <img class="assistant-avatar-img" :src="robotImage" alt="" draggable="false">
            </div>
            <div class="msg-content">
              <div v-if="msg.interaction || msg.result" class="msg-steps-wrap">
                <div v-if="msg.steps && msg.steps.length" class="msg-steps">
                  <span
                    v-for="(step, index) in msg.steps"
                    :key="step.key"
                    class="msg-step"
                    :class="'is-' + step.status"
                  >
                    <span class="msg-step-index">{{ index + 1 }}</span>
                    <span>{{ step.label }}</span>
                  </span>
                </div>
              </div>
              <div v-if="msg.text" class="msg-bubble">
                <div v-if="msg.role === 'assistant'" class="msg-md" v-html="renderMd(msg.text)" />
                <template v-else>{{ msg.text }}</template>
              </div>
              <assistant-interaction
                v-if="msg.interaction"
                :interaction="msg.interaction"
                :submitting="submitting && msg.id === activeCardMessageId"
                :readonly="msg.readonly"
                class="msg-card"
                @submit="values => handleCardSubmit(msg, values)"
                @revise="handleCardRevise(msg)"
                @cancel="handleCardCancel(msg)"
              />
              <div v-if="msg.result" class="msg-result">
                <div class="msg-result-info">
                  <el-icon class="msg-result-icon"><el-icon-circle-check /></el-icon>
                  <span>操作已成功提交</span>
                </div>
                <el-button
                  v-if="msg.result.redirectPath"
                  type="primary"
                  link
                  size="small"
                  @click="handleGoResult(msg.result)"
                >
                  前往「{{ msg.result.redirectLabel || '查看' }}」
                </el-button>
              </div>
            </div>
            <div v-if="msg.role === 'user'" class="msg-avatar is-user">我</div>
          </div>

          <!-- 处理中 -->
          <div v-if="submitting" class="assistant-msg is-assistant">
            <div class="msg-avatar">
              <img class="assistant-avatar-img" :src="robotImage" alt="" draggable="false">
            </div>
            <div class="msg-bubble assistant-typing">
              <span />
              <span />
              <span />
            </div>
          </div>
        </div>

        <!-- 快捷办理条（有对话且当前无进行中任务时） -->
        <div v-if="messages.length && !isRunActive && forms.length" class="assistant-quick-bar">
          <span class="quick-bar-label">快捷办理</span>
          <el-tag
            v-for="form in forms"
            :key="form.code"
            class="quick-bar-tag"
            :class="{ 'is-disabled': !form.allowed }"
            size="small"
            effect="plain"
            @click="handleQuickStart(form)"
          >
            {{ form.title }}
          </el-tag>
        </div>

        <!-- 输入区 -->
        <div class="assistant-input">
          <el-input
            v-model="inputText"
            type="textarea"
            :autosize="{ minRows: 2, maxRows: 5 }"
            resize="none"
            :disabled="submitting"
            :placeholder="inputPlaceholder"
            @keydown="handleKeydown"
          />
          <div class="assistant-input-actions">
            <span class="input-tip">Enter 发送，Shift+Enter 换行</span>
            <el-button
              type="primary"
              size="small"
              :loading="submitting"
              :disabled="!inputText.trim()"
              @click="handleSend"
            >
              发送
            </el-button>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script>
import { mapGetters } from 'vuex'
import { ElMessage } from 'element-plus'
import AssistantInteraction from './AssistantInteraction'
import { aiAssistantVisible } from '@/utils/aiAssistant'
import { renderMarkdown } from '@/utils/markdown'
import { getUuid } from '@/utils/agile'
import robotImage from '@/assets/images/ai/ai-robot-blue.png'
import {
  listAiInteractiveForms,
  startAiInteractive,
  respondAiInteractive,
  messageAiInteractive,
  reviseAiInteractive,
  cancelAiInteractive
} from '@/api/ai/interactive'

const ROBOT_STORAGE_KEY = 'jeeagile:ai-assistant-robot-position'
const ROBOT_DRAG_THRESHOLD = 4
const ROBOT_VIEWPORT_GAP = 8

export default {
  name: 'AiAssistant',
  components: { AssistantInteraction },
  data() {
    return {
      forms: [],
      formsLoaded: false,
      formLoading: false,
      messages: [],
      inputText: '',
      submitting: false,
      activeRunId: '',
      activeStatus: '',
      activeTitle: '',
      activeInteractionId: '',
      activeInteractionKind: '',
      activeCardMessageId: '',
      confirmKeys: {},
      localSeq: 0,
      robotImage,
      robotDragging: false,
      robotPosition: null,
      robotPointer: {
        pointerId: null,
        startX: 0,
        startY: 0,
        originX: 0,
        originY: 0,
        moved: false
      }
    }
  },
  computed: {
    ...mapGetters(['userPerm']),
    visible: {
      get() {
        return aiAssistantVisible.value
      },
      set(val) {
        aiAssistantVisible.value = val
      }
    },
    canUseAssistant() {
      const perms = this.userPerm || []
      return perms.includes('*:*:*') || perms.includes('ai:chat:chat')
    },
    isRunActive() {
      return !!this.activeRunId && this.activeStatus === 'waiting_input'
    },
    inputPlaceholder() {
      if (this.submitting) return '助手正在处理，请稍候…'
      if (this.isRunActive) {
        if (this.activeInteractionKind === 'confirm') {
          return '回复「确认」提交、「取消」放弃，或直接描述要修改的字段（如：邮箱改为 test@example.com）'
        }
        return '继续用自然语言补充或修改信息，例如：部门为研发部，角色为开发'
      }
      return '描述你想办理的业务，例如：帮我新增一个用户'
    },
    robotStyle() {
      if (!this.robotPosition) {
        return { right: '24px', bottom: '96px' }
      }
      return { left: `${this.robotPosition.x}px`, top: `${this.robotPosition.y}px` }
    }
  },
  watch: {
    visible(val) {
      if (val) {
        this.ensureForms()
        this.scrollToBottom()
      }
    }
  },
  mounted() {
    this.restoreRobotPosition()
    window.addEventListener('resize', this.handleRobotResize)
  },
  beforeUnmount() {
    window.removeEventListener('resize', this.handleRobotResize)
    this.cleanupRobotPointerListeners()
  },
  methods: {
    openDrawer() {
      this.visible = true
    },
    clampRobotPosition(x, y) {
      const el = this.$refs.robotRef
      const width = (el && el.offsetWidth) || 96
      const height = (el && el.offsetHeight) || 120
      const maxX = Math.max(ROBOT_VIEWPORT_GAP, window.innerWidth - width - ROBOT_VIEWPORT_GAP)
      const maxY = Math.max(ROBOT_VIEWPORT_GAP, window.innerHeight - height - ROBOT_VIEWPORT_GAP)
      return {
        x: Math.min(Math.max(x, ROBOT_VIEWPORT_GAP), maxX),
        y: Math.min(Math.max(y, ROBOT_VIEWPORT_GAP), maxY)
      }
    },
    restoreRobotPosition() {
      try {
        const raw = window.localStorage.getItem(ROBOT_STORAGE_KEY)
        if (!raw) return
        const parsed = JSON.parse(raw)
        if (Number.isFinite(parsed && parsed.x) && Number.isFinite(parsed && parsed.y)) {
          this.robotPosition = this.clampRobotPosition(parsed.x, parsed.y)
        }
      } catch (e) {
        // 忽略损坏的本地存储
      }
    },
    persistRobotPosition() {
      if (!this.robotPosition) return
      try {
        window.localStorage.setItem(ROBOT_STORAGE_KEY, JSON.stringify(this.robotPosition))
      } catch (e) {
        // 忽略存储异常（隐私模式/配额不足）
      }
    },
    handleRobotPointerDown(event) {
      if (event.button !== undefined && event.button !== 0) return
      const el = this.$refs.robotRef
      if (!el) return
      const rect = el.getBoundingClientRect()
      // 从 right/bottom 初始定位切换为 left/top，保证拖动无跳动
      this.robotPosition = this.clampRobotPosition(rect.left, rect.top)
      this.robotPointer.pointerId = event.pointerId
      this.robotPointer.startX = event.clientX
      this.robotPointer.startY = event.clientY
      this.robotPointer.originX = rect.left
      this.robotPointer.originY = rect.top
      this.robotPointer.moved = false
      this.robotDragging = true
      if (el.setPointerCapture) {
        try {
          el.setPointerCapture(event.pointerId)
        } catch (e) {
          // 指针已释放等场景下忽略捕获失败
        }
      }
      window.addEventListener('pointermove', this.handleRobotPointerMove)
      window.addEventListener('pointerup', this.handleRobotPointerUp)
      window.addEventListener('pointercancel', this.handleRobotPointerCancel)
    },
    handleRobotPointerMove(event) {
      if (!this.robotDragging || event.pointerId !== this.robotPointer.pointerId) return
      const deltaX = event.clientX - this.robotPointer.startX
      const deltaY = event.clientY - this.robotPointer.startY
      if (Math.abs(deltaX) > ROBOT_DRAG_THRESHOLD || Math.abs(deltaY) > ROBOT_DRAG_THRESHOLD) {
        this.robotPointer.moved = true
      }
      if (!this.robotPointer.moved) return
      this.robotPosition = this.clampRobotPosition(this.robotPointer.originX + deltaX, this.robotPointer.originY + deltaY)
    },
    finishRobotDrag(event, allowClick) {
      if (event.pointerId !== this.robotPointer.pointerId) return
      const el = this.$refs.robotRef
      if (el && el.hasPointerCapture && el.hasPointerCapture(event.pointerId)) {
        el.releasePointerCapture(event.pointerId)
      }
      this.cleanupRobotPointerListeners()
      const wasMoved = this.robotPointer.moved
      this.robotDragging = false
      this.robotPointer.pointerId = null
      this.robotPointer.moved = false
      if (wasMoved) {
        this.persistRobotPosition()
      } else if (allowClick) {
        this.openDrawer()
      }
    },
    handleRobotPointerUp(event) {
      this.finishRobotDrag(event, true)
    },
    handleRobotPointerCancel(event) {
      this.finishRobotDrag(event, false)
    },
    cleanupRobotPointerListeners() {
      window.removeEventListener('pointermove', this.handleRobotPointerMove)
      window.removeEventListener('pointerup', this.handleRobotPointerUp)
      window.removeEventListener('pointercancel', this.handleRobotPointerCancel)
    },
    handleRobotResize() {
      if (this.robotPosition) {
        this.robotPosition = this.clampRobotPosition(this.robotPosition.x, this.robotPosition.y)
      }
    },
    renderMd(text) {
      return renderMarkdown(text)
    },
    scrollToBottom() {
      this.$nextTick(() => {
        const el = this.$refs.scrollRef
        if (el) {
          el.scrollTop = el.scrollHeight
        }
      })
    },
    async ensureForms() {
      if (this.formsLoaded || this.formLoading || !this.canUseAssistant) return
      this.formLoading = true
      try {
        const data = await listAiInteractiveForms()
        this.forms = (data && data.forms) || []
        this.formsLoaded = true
      } catch (e) {
        // 加载失败不阻断使用，仍可直接输入自然语言办理
      } finally {
        this.formLoading = false
      }
    },
    pushMessage(payload) {
      this.localSeq += 1
      this.messages.push({
        id: `assistant-msg-${this.localSeq}`,
        role: payload.role,
        text: payload.text || '',
        interaction: payload.interaction || null,
        steps: payload.steps || [],
        result: payload.result || null,
        readonly: false
      })
      return this.messages[this.messages.length - 1]
    },
    markInteractionsReadonly() {
      this.messages.forEach(msg => {
        if (msg.interaction) {
          msg.readonly = true
        }
      })
    },
    findInteractionMessage(runId, interactionId) {
      for (let i = this.messages.length - 1; i >= 0; i--) {
        const msg = this.messages[i]
        const ins = msg.interaction
        if (msg.role === 'assistant' && ins && !msg.readonly && ins.runId === runId && ins.interactionId === interactionId) {
          return msg
        }
      }
      return null
    },
    applyActiveRun(resp) {
      const ins = resp.interaction || null
      this.activeRunId = resp.runId || ''
      this.activeStatus = resp.status || ''
      this.activeTitle = resp.title || ''
      this.activeInteractionId = ins ? ins.interactionId || '' : ''
      this.activeInteractionKind = ins ? ins.kind || '' : ''
    },
    clearActiveRun() {
      this.activeRunId = ''
      this.activeStatus = ''
      this.activeTitle = ''
      this.activeInteractionId = ''
      this.activeInteractionKind = ''
      this.activeCardMessageId = ''
    },
    applyResponse(resp) {
      if (!resp) return
      const status = resp.status || ''
      const reply = (resp.reply || '').trim()
      const interaction = resp.interaction || null
      if (status === 'waiting_input' && interaction) {
        const sameCard = interaction.interactionId &&
          interaction.interactionId === this.activeInteractionId &&
          resp.runId === this.activeRunId
        if (sameCard) {
          const target = this.findInteractionMessage(resp.runId, interaction.interactionId)
          if (target) {
            target.interaction = interaction
            if (resp.steps && resp.steps.length) {
              target.steps = resp.steps
            }
            if (reply && reply !== (resp.error || interaction.error || '')) {
              this.pushMessage({ role: 'assistant', text: reply })
            }
            this.applyActiveRun(resp)
            return
          }
        }
        this.markInteractionsReadonly()
        this.pushMessage({ role: 'assistant', text: reply, interaction, steps: resp.steps || [] })
        this.applyActiveRun(resp)
        return
      }
      if (status === 'completed') {
        this.markInteractionsReadonly()
        const emptyData = {}
        const defaultResult = { redirectPath: '', redirectLabel: '', data: emptyData }
        this.pushMessage({
          role: 'assistant',
          text: reply,
          steps: resp.steps || [],
          result: resp.result || defaultResult
        })
        this.clearActiveRun()
        return
      }
      if (status === 'cancelled') {
        this.markInteractionsReadonly()
        if (reply) {
          this.pushMessage({ role: 'assistant', text: reply })
        }
        this.clearActiveRun()
        return
      }
      if (reply) {
        this.pushMessage({ role: 'assistant', text: reply })
      }
    },
    async dispatchRequest(apiCall) {
      if (this.submitting) return
      this.submitting = true
      this.scrollToBottom()
      try {
        const resp = await apiCall()
        this.applyResponse(resp)
      } catch (err) {
        if (!err || err.code !== 403) {
          const message = (err && err.message) || '请稍后重试'
          this.pushMessage({ role: 'assistant', text: `请求未成功：${message}` })
        }
      } finally {
        this.submitting = false
        this.activeCardMessageId = ''
        this.scrollToBottom()
      }
    },
    handleKeydown(event) {
      if (event.key !== 'Enter' || event.shiftKey || event.isComposing) return
      event.preventDefault()
      this.handleSend()
    },
    handleSend() {
      const text = this.inputText.trim()
      if (!text || this.submitting || !this.canUseAssistant) return
      this.inputText = ''
      this.pushMessage({ role: 'user', text })
      if (this.isRunActive) {
        const runId = this.activeRunId
        this.dispatchRequest(() => messageAiInteractive({ runId, message: text }))
      } else {
        this.dispatchRequest(() => startAiInteractive({ message: text }))
      }
    },
    async handleQuickStart(form) {
      if (this.submitting) return
      if (!form) return
      if (!form.allowed) {
        ElMessage.warning('当前账号暂无该操作权限')
        return
      }
      this.submitting = true
      try {
        if (this.isRunActive && this.activeRunId) {
          try {
            const cancelResp = await cancelAiInteractive({ runId: this.activeRunId })
            if (cancelResp) {
              this.applyResponse(cancelResp)
            }
          } catch (e) {
            // 取消失败不阻断新任务发起
          }
        }
        this.pushMessage({ role: 'user', text: form.quickQuestion || `帮我${form.title}` })
        const resp = await startAiInteractive({ formCode: form.code })
        this.applyResponse(resp)
      } catch (err) {
        if (!err || err.code !== 403) {
          const message = (err && err.message) || '请稍后重试'
          this.pushMessage({ role: 'assistant', text: `请求未成功：${message}` })
        }
      } finally {
        this.submitting = false
        this.activeCardMessageId = ''
        this.scrollToBottom()
      }
    },
    handleCardSubmit(msg, values) {
      if (this.submitting || !msg || msg.readonly || !msg.interaction) return
      const ins = msg.interaction
      let idempotencyKey = null
      if (ins.kind === 'confirm' && values && values.confirmed === '确认继续') {
        idempotencyKey = this.confirmKeys[ins.interactionId]
        if (!idempotencyKey) {
          idempotencyKey = getUuid()
          this.confirmKeys[ins.interactionId] = idempotencyKey
        }
      }
      this.activeCardMessageId = msg.id
      const payload = {
        runId: ins.runId,
        interactionId: ins.interactionId,
        values: values || {},
        idempotencyKey
      }
      this.dispatchRequest(() => respondAiInteractive(payload))
    },
    handleCardRevise(msg) {
      if (this.submitting || !msg || msg.readonly || !msg.interaction) return
      this.activeCardMessageId = msg.id
      const runId = msg.interaction.runId
      this.dispatchRequest(() => reviseAiInteractive({ runId }))
    },
    handleCardCancel(msg) {
      if (this.submitting || !msg || msg.readonly || !msg.interaction) return
      this.activeCardMessageId = msg.id
      const runId = msg.interaction.runId
      this.dispatchRequest(() => cancelAiInteractive({ runId }))
    },
    async handleReset() {
      if (this.submitting) return
      if (this.isRunActive && this.activeRunId) {
        this.submitting = true
        try {
          await cancelAiInteractive({ runId: this.activeRunId })
        } catch (e) {
          // 忽略取消失败，直接重置本地会话
        } finally {
          this.submitting = false
        }
      }
      this.messages = []
      this.inputText = ''
      this.confirmKeys = {}
      this.clearActiveRun()
      this.scrollToBottom()
    },
    handleGoResult(result) {
      const path = result && result.redirectPath
      if (!path) return
      this.visible = false
      const currentPath = this.$route && this.$route.path
      if (currentPath === path) {
        window.location.reload()
      } else {
        this.$router.push(path).catch(() => {
          // 忽略重复导航等跳转失败
        })
      }
    }
  }
}
</script>

<style lang="scss">
.ai-assistant-drawer {
  .el-drawer__header {
    margin-bottom: 0;
    padding: 12px 16px;
    border-bottom: 1px solid #ebeef5;
    color: inherit;
  }

  .el-drawer__body {
    padding: 0;
    overflow: hidden;
  }
}
</style>

<style lang="scss" scoped>
.ai-assistant-robot {
  position: fixed;
  z-index: 1900;
  width: 96px;
  height: 120px;
  cursor: grab;
  outline: none;
  touch-action: none;
  user-select: none;
  -webkit-user-select: none;
  animation: ai-assistant-robot-enter 0.45s cubic-bezier(0.34, 1.56, 0.64, 1) both;

  &.is-dragging {
    cursor: grabbing;
  }

  &:focus-visible {
    border-radius: 16px;
    box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.65);
  }
}

.ai-assistant-robot__bubble {
  position: absolute;
  left: 50%;
  bottom: calc(100% + 2px);
  z-index: 2;
  padding: 5px 12px;
  border: 1px solid transparent;
  border-radius: 999px;
  background:
    linear-gradient(rgba(8, 15, 31, 0.94), rgba(8, 15, 31, 0.94)) padding-box,
    linear-gradient(120deg, rgba(34, 211, 238, 0.9), rgba(139, 92, 246, 0.9)) border-box;
  box-shadow: 0 8px 24px rgba(8, 15, 31, 0.32), 0 0 14px rgba(34, 211, 238, 0.25);
  color: #e0f2fe;
  font-size: 12px;
  font-weight: 600;
  line-height: 18px;
  letter-spacing: 0.02em;
  white-space: nowrap;
  opacity: 0;
  pointer-events: none;
  transform: translate(-50%, 6px) scale(0.92);
  transition: opacity 0.22s ease, transform 0.22s ease;

  &::before {
    display: inline-block;
    width: 6px;
    height: 6px;
    margin-right: 6px;
    border-radius: 50%;
    background: #22d3ee;
    box-shadow: 0 0 8px #22d3ee;
    vertical-align: 1px;
    content: '';
    animation: ai-assistant-robot-dot 1.8s ease-in-out infinite;
  }

  &::after {
    position: absolute;
    left: 50%;
    bottom: -4px;
    width: 8px;
    height: 8px;
    margin-left: -4px;
    background: rgba(8, 15, 31, 0.94);
    content: '';
    transform: rotate(45deg);
  }
}

.ai-assistant-robot:hover .ai-assistant-robot__bubble,
.ai-assistant-robot:focus-visible .ai-assistant-robot__bubble {
  opacity: 1;
  transform: translate(-50%, 0) scale(1);
}

.ai-assistant-robot.is-dragging .ai-assistant-robot__bubble {
  opacity: 0;
}

.ai-assistant-robot__halo {
  position: absolute;
  top: 46%;
  left: 50%;
  width: 112px;
  height: 112px;
  margin: -56px 0 0 -56px;
  border-radius: 50%;
  background:
    radial-gradient(circle at 42% 40%, rgba(34, 211, 238, 0.32) 0%, rgba(34, 211, 238, 0) 56%),
    radial-gradient(circle at 60% 62%, rgba(139, 92, 246, 0.28) 0%, rgba(139, 92, 246, 0) 60%);
  filter: blur(2px);
  pointer-events: none;
  animation: ai-assistant-robot-halo 3.4s ease-in-out infinite;
}

.ai-assistant-robot__float {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  pointer-events: none;
  transform-origin: 50% 70%;
  animation: ai-assistant-robot-float 3.4s ease-in-out infinite;
  will-change: transform;
}

.ai-assistant-robot__img {
  display: block;
  height: 112px;
  width: auto;
  pointer-events: none;
  filter: drop-shadow(0 10px 16px rgba(34, 211, 238, 0.28)) drop-shadow(0 0 10px rgba(139, 92, 246, 0.22));
  transition: transform 0.3s ease, filter 0.3s ease;
}

.ai-assistant-robot:hover .ai-assistant-robot__img {
  filter: drop-shadow(0 12px 20px rgba(34, 211, 238, 0.42)) drop-shadow(0 0 16px rgba(139, 92, 246, 0.36));
  transform: scale(1.06) rotate(-2deg);
}

.ai-assistant-robot__shadow {
  position: absolute;
  left: 50%;
  bottom: 0;
  width: 54px;
  height: 10px;
  margin-left: -27px;
  border-radius: 50%;
  background: radial-gradient(
    ellipse at center,
    rgba(15, 23, 42, 0.3) 0%,
    rgba(15, 23, 42, 0.12) 45%,
    rgba(15, 23, 42, 0) 72%
  );
  filter: blur(1px);
  pointer-events: none;
  animation: ai-assistant-robot-shadow 3.4s ease-in-out infinite;
}

.ai-assistant-robot__ring {
  position: absolute;
  left: 50%;
  bottom: -28px;
  width: 74px;
  height: 74px;
  margin-left: -37px;
  pointer-events: none;
  transform: rotateX(74deg);
  filter: drop-shadow(0 0 6px rgba(34, 211, 238, 0.55));
  animation: ai-assistant-robot-ring-pulse 3.4s ease-in-out infinite;
}

.ai-assistant-robot__ring-beam {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  background: conic-gradient(
    from 0deg,
    rgba(34, 211, 238, 0) 0deg,
    rgba(34, 211, 238, 0.95) 70deg,
    rgba(139, 92, 246, 0.9) 150deg,
    rgba(34, 211, 238, 0) 230deg,
    rgba(34, 211, 238, 0) 360deg
  );
  -webkit-mask: radial-gradient(closest-side, transparent 76%, #000 79%, #000 100%);
  mask: radial-gradient(closest-side, transparent 76%, #000 79%, #000 100%);
  animation: ai-assistant-robot-ring-spin 4.6s linear infinite;
}

.ai-assistant-robot.is-dragging .ai-assistant-robot__float,
.ai-assistant-robot.is-dragging .ai-assistant-robot__shadow,
.ai-assistant-robot.is-dragging .ai-assistant-robot__halo,
.ai-assistant-robot.is-dragging .ai-assistant-robot__ring,
.ai-assistant-robot.is-dragging .ai-assistant-robot__ring-beam {
  animation-play-state: paused;
}

@keyframes ai-assistant-robot-enter {
  from {
    opacity: 0;
    transform: translateY(14px) scale(0.6);
  }

  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

@keyframes ai-assistant-robot-float {
  0%,
  100% {
    transform: translateY(0) rotate(-1.6deg);
  }

  50% {
    transform: translateY(-9px) rotate(1.6deg);
  }
}

@keyframes ai-assistant-robot-shadow {
  0%,
  100% {
    opacity: 0.9;
    transform: scaleX(1);
  }

  50% {
    opacity: 0.55;
    transform: scaleX(0.72);
  }
}

@keyframes ai-assistant-robot-halo {
  0%,
  100% {
    opacity: 0.75;
    transform: scale(1);
  }

  50% {
    opacity: 1;
    transform: scale(1.12);
  }
}

@keyframes ai-assistant-robot-ring-spin {
  from {
    transform: rotate(0deg);
  }

  to {
    transform: rotate(360deg);
  }
}

@keyframes ai-assistant-robot-ring-pulse {
  0%,
  100% {
    opacity: 0.72;
  }

  50% {
    opacity: 1;
  }
}

@keyframes ai-assistant-robot-dot {
  0%,
  100% {
    opacity: 0.45;
    transform: scale(0.85);
  }

  50% {
    opacity: 1;
    transform: scale(1);
  }
}

@media (prefers-reduced-motion: reduce) {
  .ai-assistant-robot,
  .ai-assistant-robot__float,
  .ai-assistant-robot__shadow,
  .ai-assistant-robot__halo,
  .ai-assistant-robot__ring,
  .ai-assistant-robot__ring-beam,
  .ai-assistant-robot__bubble::before {
    animation: none;
  }
}

.assistant-header {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 10px;
}

.assistant-header-avatar {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  overflow: hidden;
  border-radius: 50%;
  background: radial-gradient(circle at 30% 25%, #f4f9ff 0%, #e8f1ff 48%, #efe9ff 100%);
  box-shadow: inset 0 0 0 1px rgba(64, 158, 255, 0.22);
}

.assistant-avatar-img {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 120.6%;
  max-width: none;
  height: auto;
  pointer-events: none;
  user-select: none;
  transform: translate(-53.2%, -34.2%);
}

.assistant-header-meta {
  flex: 1;
  min-width: 0;
}

.assistant-header-title {
  font-size: 15px;
  font-weight: 600;
  line-height: 20px;
  color: #303133;
}

.assistant-header-sub {
  font-size: 12px;
  line-height: 16px;
  color: #909399;
}

.assistant-reset-btn {
  flex-shrink: 0;
  color: #909399;
}

.assistant-body {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  background: #f6f8fb;
}

.assistant-messages {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px;
}

.assistant-welcome {
  padding: 8px 4px;
}

.welcome-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}

.welcome-desc {
  font-size: 13px;
  line-height: 1.7;
  color: #606266;
  margin-bottom: 14px;
}

.quick-loading,
.quick-empty {
  font-size: 12px;
  color: #909399;
  padding: 12px 0;
}

.quick-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 10px;
}

.quick-card {
  padding: 12px;
  border: 1px solid #e4e7ed;
  border-radius: 10px;
  background: #fff;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s;

  &:hover {
    border-color: #409eff;
    box-shadow: 0 2px 10px rgba(64, 158, 255, 0.12);
  }

  &.is-disabled {
    opacity: 0.6;
    cursor: not-allowed;

    &:hover {
      border-color: #e4e7ed;
      box-shadow: none;
    }
  }
}

.quick-card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}

.quick-card-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.quick-card-desc {
  font-size: 12px;
  line-height: 1.6;
  color: #606266;
}

.quick-card-question {
  margin-top: 6px;
  font-size: 12px;
  color: #409eff;
}

.assistant-msg {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 14px;

  &.is-user {
    flex-direction: row-reverse;
  }
}

.msg-avatar {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  overflow: hidden;
  border-radius: 50%;
  background: radial-gradient(circle at 30% 25%, #f4f9ff 0%, #e8f1ff 48%, #efe9ff 100%);
  box-shadow: inset 0 0 0 1px rgba(64, 158, 255, 0.22);

  &.is-user {
    font-size: 12px;
    color: #fff;
    background: #909399;
    box-shadow: none;
  }
}

.msg-content {
  display: flex;
  flex-direction: column;
  min-width: 0;
  max-width: calc(100% - 40px);
}

.is-user .msg-content {
  align-items: flex-end;
}

.msg-bubble {
  max-width: 100%;
  padding: 9px 12px;
  border-radius: 10px;
  font-size: 13px;
  line-height: 1.65;
  word-break: break-word;
  background: #fff;
  color: #303133;
  border: 1px solid #ebeef5;
  box-shadow: 0 1px 3px rgba(0, 21, 41, 0.04);
}

.is-user .msg-bubble {
  background: #409eff;
  border-color: #409eff;
  color: #fff;
  white-space: pre-wrap;
}

.msg-md {
  :deep(p) {
    margin: 0 0 6px;

    &:last-child {
      margin-bottom: 0;
    }
  }

  :deep(ul),
  :deep(ol) {
    margin: 4px 0;
    padding-left: 18px;
  }

  :deep(code) {
    padding: 1px 4px;
    border-radius: 4px;
    background: #f1f3f5;
    font-size: 12px;
  }

  :deep(pre) {
    margin: 6px 0;
    padding: 8px;
    border-radius: 6px;
    overflow-x: auto;
    background: #f1f3f5;
  }
}

.msg-steps-wrap {
  margin-bottom: 6px;
}

.msg-steps {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
}

.msg-step {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 8px 2px 4px;
  border-radius: 10px;
  font-size: 12px;
  line-height: 18px;
  color: #909399;
  background: #eef1f5;

  .msg-step-index {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 14px;
    height: 14px;
    border-radius: 50%;
    font-size: 10px;
    color: #fff;
    background: #c0c4cc;
  }

  &.is-active {
    color: #409eff;
    background: #ecf5ff;

    .msg-step-index {
      background: #409eff;
    }
  }

  &.is-done {
    color: #67c23a;
    background: #f0f9eb;

    .msg-step-index {
      background: #67c23a;
    }
  }
}

.msg-card {
  width: 100%;
  margin-top: 0;
}

.msg-result {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  width: 100%;
  margin-top: 6px;
  padding: 8px 10px;
  border-radius: 8px;
  background: #f0f9eb;
  border: 1px solid #e1f3d8;
  font-size: 13px;
  color: #67c23a;
}

.msg-result-info {
  display: flex;
  align-items: center;
  gap: 6px;
}

.msg-result-icon {
  font-size: 16px;
}

.assistant-typing {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 12px 14px;

  span {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: #c0c4cc;
    animation: assistant-typing-bounce 1.2s infinite ease-in-out;

    &:nth-child(2) {
      animation-delay: 0.15s;
    }

    &:nth-child(3) {
      animation-delay: 0.3s;
    }
  }
}

@keyframes assistant-typing-bounce {
  0%,
  60%,
  100% {
    transform: translateY(0);
    opacity: 0.5;
  }

  30% {
    transform: translateY(-4px);
    opacity: 1;
  }
}

.assistant-quick-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border-top: 1px solid #ebeef5;
  background: #fff;
}

.quick-bar-label {
  font-size: 12px;
  color: #909399;
}

.quick-bar-tag {
  cursor: pointer;

  &.is-disabled {
    opacity: 0.55;
    cursor: not-allowed;
  }
}

.assistant-input {
  padding: 10px 16px 12px;
  background: #fff;
  border-top: 1px solid #ebeef5;
}

.assistant-input-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}

.input-tip {
  font-size: 12px;
  color: #c0c4cc;
}
</style>
