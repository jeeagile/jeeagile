<template>
  <div class="chat-input" @keydown="handleKeydown">
    <el-input
      :model-value="modelValue"
      type="textarea"
      :autosize="{ minRows: 2, maxRows: 6 }"
      resize="none"
      :disabled="disabled"
      placeholder="请输入消息内容，Enter 发送，Shift+Enter 换行"
      @update:model-value="handleInput"
    />
    <div class="chat-input-actions">
      <span class="chat-input-tip">Enter 发送，Shift+Enter 换行</span>
      <el-button v-if="streaming" type="danger" icon="el-icon-video-pause" @click="handleStop">停止</el-button>
      <el-button v-else type="primary" icon="el-icon-position" :disabled="disabled || !canSend" @click="handleSend">
        发送
      </el-button>
    </div>
  </div>
</template>

<script>
export default {
  name: 'ChatInput',
  props: {
    modelValue: {
      type: String,
      default: ''
    },
    streaming: {
      type: Boolean,
      default: false
    },
    disabled: {
      type: Boolean,
      default: false
    }
  },
  emits: ['update:modelValue', 'send', 'stop'],
  computed: {
    canSend() {
      return !!(this.modelValue && this.modelValue.trim())
    }
  },
  methods: {
    handleInput(value) {
      this.$emit('update:modelValue', value)
    },
    handleKeydown(event) {
      if (!event || event.key !== 'Enter') return
      if (!event.target || event.target.tagName !== 'TEXTAREA') return
      if (event.shiftKey || event.isComposing || event.keyCode === 229) return
      event.preventDefault()
      if (this.streaming || this.disabled) return
      this.handleSend()
    },
    handleSend() {
      if (!this.canSend) return
      this.$emit('send', this.modelValue.trim())
    },
    handleStop() {
      this.$emit('stop')
    }
  }
}
</script>

<style lang="scss" scoped>
.chat-input {
  padding: 10px 16px 12px;
  background: #fff;
  border-top: 1px solid #ebeef5;

  .chat-input-actions {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: 8px;
  }

  .chat-input-tip {
    font-size: 12px;
    color: #909399;
  }
}
</style>
