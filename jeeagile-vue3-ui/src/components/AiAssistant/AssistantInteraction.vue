<template>
  <div class="assistant-interaction" :class="{ 'is-readonly': readonly }">
    <div class="interaction-head">
      <div class="interaction-title">
        <el-icon><el-icon-tickets /></el-icon>
        <span>{{ interaction.title || '信息填写' }}</span>
      </div>
      <el-tag v-if="isConfirm" size="small" type="warning" effect="light">待确认</el-tag>
      <el-tag v-else size="small" type="primary" effect="light">信息填写</el-tag>
    </div>

    <!-- 表单卡片 -->
    <template v-if="isForm">
      <div v-if="interaction.description" class="interaction-desc">{{ interaction.description }}</div>
      <el-form
        :model="formModel"
        label-position="top"
        size="small"
        class="interaction-form"
        @submit.prevent
      >
        <el-form-item
          v-for="field in fields"
          :key="field.key"
          :label="field.label"
          :prop="field.key"
          :required="field.required"
          :error="fieldErrors[field.key]"
        >
          <el-input
            v-if="field.type === 'text'"
            v-model="formModel[field.key]"
            :maxlength="field.maxLength"
            :placeholder="field.placeholder || '请输入'"
            :disabled="disabled"
            clearable
          />
          <el-input
            v-else-if="field.type === 'textarea'"
            v-model="formModel[field.key]"
            type="textarea"
            :rows="2"
            :maxlength="field.maxLength"
            show-word-limit
            :placeholder="field.placeholder || '请输入'"
            :disabled="disabled"
          />
          <el-input-number
            v-else-if="field.type === 'number'"
            v-model="formModel[field.key]"
            :min="field.min"
            :max="field.max"
            :value-on-clear="null"
            controls-position="right"
            :placeholder="field.placeholder || '请输入数字'"
            :disabled="disabled"
            class="interaction-number"
          />
          <el-select
            v-else-if="field.type === 'select'"
            v-model="formModel[field.key]"
            :placeholder="field.placeholder || '请选择'"
            :disabled="disabled"
            clearable
            class="interaction-full"
          >
            <el-option
              v-for="option in field.options || []"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
          <el-select
            v-else-if="field.type === 'multiselect'"
            v-model="formModel[field.key]"
            multiple
            collapse-tags
            collapse-tags-tooltip
            :placeholder="field.placeholder || '请选择（可多选）'"
            :disabled="disabled"
            clearable
            class="interaction-full"
          >
            <el-option
              v-for="option in field.options || []"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
          <el-radio-group
            v-else-if="field.type === 'radio'"
            v-model="formModel[field.key]"
            :disabled="disabled"
          >
            <el-radio
              v-for="option in field.options || []"
              :key="option.value"
              :value="option.value"
            >{{ option.label }}</el-radio>
          </el-radio-group>
          <el-checkbox
            v-else-if="field.type === 'checkbox'"
            v-model="formModel[field.key]"
            :disabled="disabled"
          >{{ field.placeholder || '是' }}</el-checkbox>
          <el-date-picker
            v-else-if="field.type === 'date'"
            v-model="formModel[field.key]"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="field.placeholder || '请选择日期'"
            :disabled="disabled"
            class="interaction-full"
          />
          <div v-if="field.help" class="field-help">{{ field.help }}</div>
        </el-form-item>
      </el-form>
    </template>

    <!-- 确认卡片 -->
    <template v-else-if="isConfirm">
      <div v-if="interaction.description" class="interaction-desc">{{ interaction.description }}</div>
      <div class="confirm-summary">
        <div v-for="item in summaryList" :key="item.key" class="summary-row">
          <span class="summary-label">{{ item.label }}</span>
          <span class="summary-value">{{ item.value }}</span>
        </div>
        <div v-if="!summaryList.length" class="summary-empty">暂无摘要信息</div>
      </div>
    </template>

    <div v-if="interaction.error" class="interaction-error">
      <el-icon><el-icon-warning /></el-icon>
      <span>{{ interaction.error }}</span>
    </div>

    <div v-if="!readonly" class="interaction-actions">
      <template v-if="isForm">
        <el-button type="primary" size="small" :loading="submitting" @click="handleFormSubmit">提交</el-button>
        <el-button size="small" :disabled="submitting" @click="$emit('cancel')">取消</el-button>
      </template>
      <template v-else-if="isConfirm">
        <el-button type="primary" size="small" :loading="submitting" @click="handleConfirm">确认继续</el-button>
        <el-button size="small" :disabled="submitting" @click="$emit('revise')">返回修改</el-button>
        <el-button size="small" :disabled="submitting" @click="$emit('cancel')">取消</el-button>
      </template>
    </div>
    <div v-else class="interaction-readonly-tip">该卡片已失效，请以最新对话内容为准</div>
  </div>
</template>

<script>
const DATE_RE = /^\d{4}-\d{2}-\d{2}$/

export default {
  name: 'AssistantInteraction',
  props: {
    interaction: {
      type: Object,
      required: true
    },
    submitting: {
      type: Boolean,
      default: false
    },
    readonly: {
      type: Boolean,
      default: false
    }
  },
  emits: ['submit', 'revise', 'cancel'],
  data() {
    return {
      formModel: {},
      fieldErrors: {}
    }
  },
  computed: {
    kind() {
      return this.interaction.kind || 'form'
    },
    isForm() {
      return this.kind === 'form'
    },
    isConfirm() {
      return this.kind === 'confirm'
    },
    fields() {
      const schema = this.interaction.schema || {}
      return Array.isArray(schema.fields) ? schema.fields : []
    },
    summaryList() {
      return Array.isArray(this.interaction.summary) ? this.interaction.summary : []
    },
    disabled() {
      return this.readonly || this.submitting
    }
  },
  watch: {
    'interaction.interactionId': {
      immediate: true,
      handler(val) {
        if (val) {
          this.resetModel()
        }
      }
    },
    formModel: {
      deep: true,
      handler() {
        if (Object.keys(this.fieldErrors).length) {
          this.fieldErrors = {}
        }
      }
    }
  },
  methods: {
    resetModel() {
      const model = {}
      const initial = this.interaction.initialValues || {}
      this.fields.forEach(field => {
        const value = initial[field.key]
        if (field.type === 'multiselect') {
          model[field.key] = Array.isArray(value) ? value.slice() : []
        } else if (field.type === 'checkbox') {
          model[field.key] = value === undefined || value === null ? false : !!value
        } else if (field.type === 'number') {
          if (value === undefined || value === null || value === '') {
            model[field.key] = undefined
          } else {
            const num = Number(value)
            model[field.key] = Number.isFinite(num) ? num : undefined
          }
        } else if (value === undefined || value === null) {
          model[field.key] = ''
        } else {
          model[field.key] = String(value)
        }
      })
      this.formModel = model
      this.fieldErrors = {}
    },
    isEmptyValue(value) {
      if (value === undefined || value === null) return true
      if (typeof value === 'string') return value.trim() === ''
      if (Array.isArray(value)) return value.length === 0
      return false
    },
    requiredMessage(field) {
      if (field.type === 'checkbox') return `请勾选「${field.label}」`
      if (field.type === 'select' || field.type === 'radio' || field.type === 'multiselect' || field.type === 'date') {
        return `请选择「${field.label}」`
      }
      return `请填写「${field.label}」`
    },
    validateModel() {
      const errors = {}
      this.fields.forEach(field => {
        const value = this.formModel[field.key]
        if (this.isEmptyValue(value)) {
          if (field.required) {
            errors[field.key] = this.requiredMessage(field)
          }
          return
        }
        if (field.type === 'text' || field.type === 'textarea') {
          const text = String(value)
          if (field.maxLength && text.length > Number(field.maxLength)) {
            errors[field.key] = `「${field.label}」长度不能超过 ${Number(field.maxLength)} 个字符`
            return
          }
          if (field.pattern) {
            try {
              if (!new RegExp(field.pattern).test(text)) {
                errors[field.key] = `「${field.label}」格式不正确`
              }
            } catch (e) {
              // 忽略无效正则，交由服务端做最终校验
            }
          }
        } else if (field.type === 'number') {
          if (typeof value !== 'number' || !Number.isInteger(value)) {
            errors[field.key] = `「${field.label}」必须为整数`
            return
          }
          if (field.min !== undefined && field.min !== null && value < Number(field.min)) {
            errors[field.key] = `「${field.label}」不能小于 ${Number(field.min)}`
          } else if (field.max !== undefined && field.max !== null && value > Number(field.max)) {
            errors[field.key] = `「${field.label}」不能大于 ${Number(field.max)}`
          }
        } else if (field.type === 'select' || field.type === 'radio') {
          const options = field.options || []
          if (options.length && !options.some(option => String(option.value) === String(value))) {
            errors[field.key] = `「${field.label}」的选项值不合法`
          }
        } else if (field.type === 'multiselect') {
          const options = field.options || []
          const list = Array.isArray(value) ? value : []
          if (options.length && list.some(item => !options.some(option => String(option.value) === String(item)))) {
            errors[field.key] = `「${field.label}」的选项值不合法`
          }
        } else if (field.type === 'date') {
          if (typeof value !== 'string' || !DATE_RE.test(value)) {
            errors[field.key] = `「${field.label}」日期格式应为 YYYY-MM-DD`
          }
        }
      })
      return errors
    },
    handleFormSubmit() {
      if (this.disabled) return
      const errors = this.validateModel()
      if (Object.keys(errors).length) {
        this.fieldErrors = errors
        return
      }
      const values = {}
      this.fields.forEach(field => {
        const raw = this.formModel[field.key]
        if (field.type === 'multiselect') {
          values[field.key] = Array.isArray(raw) ? raw.slice() : []
        } else if (field.type === 'checkbox') {
          values[field.key] = !!raw
        } else if (field.type === 'number') {
          values[field.key] = raw === undefined || raw === null || raw === '' ? '' : raw
        } else {
          values[field.key] = raw === undefined || raw === null ? '' : raw
        }
      })
      this.$emit('submit', values)
    },
    handleConfirm() {
      if (this.disabled) return
      this.$emit('submit', { confirmed: '确认继续' })
    }
  }
}
</script>

<style lang="scss" scoped>
.assistant-interaction {
  border: 1px solid #e4e7ed;
  border-radius: 10px;
  padding: 12px 12px 10px;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.04);

  &.is-readonly {
    background: #fafafa;
    opacity: 0.78;
  }
}

.interaction-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.interaction-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.interaction-desc {
  font-size: 12px;
  line-height: 1.6;
  color: #909399;
  margin-bottom: 10px;
}

.interaction-form {
  :deep(.el-form-item) {
    margin-bottom: 12px;
  }

  :deep(.el-form-item__label) {
    padding-bottom: 4px;
    font-size: 12px;
    line-height: 18px;
    color: #606266;
  }
}

.interaction-full {
  width: 100%;
}

.interaction-number {
  width: 100%;
}

.field-help {
  width: 100%;
  margin-top: 2px;
  font-size: 12px;
  line-height: 16px;
  color: #909399;
}

.confirm-summary {
  border-radius: 8px;
  background: #f5f7fa;
  padding: 4px 10px;
  margin-bottom: 4px;
}

.summary-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 7px 0;
  font-size: 13px;
  line-height: 1.5;
  border-bottom: 1px dashed #e4e7ed;

  &:last-child {
    border-bottom: none;
  }
}

.summary-label {
  flex: 0 0 88px;
  color: #909399;
}

.summary-value {
  flex: 1;
  color: #303133;
  word-break: break-all;
}

.summary-empty {
  padding: 10px 0;
  font-size: 12px;
  color: #909399;
  text-align: center;
}

.interaction-error {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin-top: 8px;
  padding: 7px 10px;
  border-radius: 6px;
  background: #fef0f0;
  color: #f56c6c;
  font-size: 12px;
  line-height: 1.5;
  word-break: break-all;

  .el-icon {
    margin-top: 2px;
    flex-shrink: 0;
  }
}

.interaction-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 10px;
}

.interaction-readonly-tip {
  margin-top: 8px;
  font-size: 12px;
  color: #c0c4cc;
  text-align: right;
}
</style>
