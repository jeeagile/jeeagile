<template>
  <div class="node-config">
    <div class="node-config-header">
      <span class="node-config-title">节点属性</span>
      <el-tag size="small" effect="dark" :color="styleInfo.color" class="node-config-tag">
        {{ styleInfo.label }}
      </el-tag>
    </div>
    <el-form label-position="top" size="small" class="node-config-form">
      <el-form-item label="节点 ID">
        <el-input :model-value="node.id" disabled/>
      </el-form-item>
      <el-form-item label="节点名称">
        <el-input
          :model-value="data.name || ''" placeholder="请输入节点名称" :maxlength="100"
          @update:model-value="val => update('name', val)"
        />
      </el-form-item>

      <!-- 开始 -->
      <template v-if="nodeType === 'start'">
        <div class="node-config-hint">
          工作流入口，将运行入参写入上下文 <code>input</code>，下游可通过
          <code v-pre>{{ input.xxx }}</code> 引用。
        </div>
      </template>

      <!-- 结束 -->
      <template v-else-if="nodeType === 'end'">
        <el-form-item label="输出模板">
          <el-input
            type="textarea" :rows="3" :model-value="data.output || ''"
            placeholder="结果：{{ input.question }}" @update:model-value="val => update('output', val)"
          />
        </el-form-item>
        <div class="node-config-hint">留空时自动取最后一个节点的输出作为运行结果。</div>
      </template>

      <!-- 大模型 -->
      <template v-else-if="nodeType === 'llm'">
        <el-form-item label="模型（留空使用默认模型）">
          <el-select
            :model-value="data.model || undefined" clearable filterable placeholder="默认模型"
            style="width: 100%" @update:model-value="val => update('model', val || '')"
          >
            <el-option
              v-for="item in options.models" :key="item.id"
              :label="item.name + '（' + item.code + '）'" :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="系统提示词（模板）">
          <el-input
            type="textarea" :rows="3" :model-value="data.system || ''"
            placeholder="可选，如：你是{{ input.role }}助手"
            @update:model-value="val => update('system', val)"
          />
        </el-form-item>
        <el-form-item label="提示词（模板，必填）">
          <el-input
            type="textarea" :rows="4" :model-value="data.prompt || ''"
            placeholder="如：请回答：{{ input.question }}"
            @update:model-value="val => update('prompt', val)"
          />
        </el-form-item>
        <el-form-item label="温度（0~2）">
          <el-input-number
            :model-value="data.temperature" :min="0" :max="2" :step="0.1" :precision="1"
            controls-position="right" style="width: 100%"
            @change="val => updateNumber('temperature', val)"
          />
        </el-form-item>
        <el-form-item label="最大输出 tokens">
          <el-input-number
            :model-value="data.maxTokens" :min="1" :step="100"
            controls-position="right" style="width: 100%"
            @change="val => updateNumber('maxTokens', val)"
          />
        </el-form-item>
      </template>

      <!-- 代码 -->
      <template v-else-if="nodeType === 'code'">
        <el-form-item label="Python 代码（向 result 赋值）">
          <el-input
            type="textarea" :rows="9" class="code-textarea" :model-value="data.code || ''"
            placeholder="result = ctx[&quot;input&quot;][&quot;x&quot;] * 2"
            @update:model-value="val => update('code', val)"
          />
        </el-form-item>
        <div class="node-config-hint">
          通过 <code>ctx["input"]</code> 或 <code>ctx["节点ID"]</code> 读取上下文；禁止 import、while、async 及下划线属性；结果写入 <code>result</code> 变量。
        </div>
      </template>

      <!-- 条件分支 -->
      <template v-else-if="nodeType === 'condition'">
        <el-form-item label="条件分支">
          <div class="condition-list">
            <div v-for="(cond, idx) in conditions" :key="idx" class="condition-item">
              <el-input
                :model-value="cond.expression || ''" placeholder="表达式，如 {{ input.score }}"
                @update:model-value="val => updateCondition(idx, 'expression', val)"
              />
              <div class="condition-row">
                <el-select
                  :model-value="cond.target || undefined" placeholder="命中后跳转节点" style="flex: 1"
                  @update:model-value="val => updateCondition(idx, 'target', val)"
                >
                  <el-option
                    v-for="item in nodeOptions" :key="item.id"
                    :label="item.name + '（' + item.id + '）'" :value="item.id"
                  />
                </el-select>
                <el-button type="danger" link icon="el-icon-delete" @click="removeCondition(idx)"/>
              </div>
            </div>
            <el-button type="primary" plain icon="el-icon-plus" @click="addCondition">添加条件</el-button>
          </div>
        </el-form-item>
        <el-form-item label="默认分支（无命中时跳转）">
          <el-select
            :model-value="data.default || undefined" placeholder="请选择默认分支目标节点"
            style="width: 100%" @update:model-value="val => update('default', val)"
          >
            <el-option
              v-for="item in nodeOptions" :key="item.id"
              :label="item.name + '（' + item.id + '）'" :value="item.id"
            />
          </el-select>
        </el-form-item>
        <div class="node-config-hint">
          表达式渲染结果非空且不为 false/0/no/off/null 时视为命中；分支跳转由目标节点配置决定，画布连线会自动同步。
        </div>
      </template>

      <!-- 知识库检索 -->
      <template v-else-if="nodeType === 'knowledge_retrieve'">
        <el-form-item label="知识库（必选）">
          <el-select
            :model-value="data.knowledgeId || undefined" filterable placeholder="请选择知识库"
            style="width: 100%" @update:model-value="val => update('knowledgeId', val)"
          >
            <el-option
              v-for="item in options.knowledges" :key="item.id"
              :label="item.name + '（' + item.code + '）'" :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="检索问题（模板，留空自动取输入问题）">
          <el-input
            :model-value="data.query || ''" placeholder="如：{{ input.question }}"
            @update:model-value="val => update('query', val)"
          />
        </el-form-item>
        <el-form-item label="TopK">
          <el-input-number
            :model-value="data.topK" :min="1" :max="20" controls-position="right" style="width: 100%"
            @change="val => updateNumber('topK', val)"
          />
        </el-form-item>
        <el-form-item label="相似度阈值（0~1）">
          <el-input-number
            :model-value="data.scoreThreshold" :min="0" :max="1" :step="0.05" :precision="2"
            controls-position="right" style="width: 100%"
            @change="val => updateNumber('scoreThreshold', val)"
          />
        </el-form-item>
      </template>

      <!-- 智能体 -->
      <template v-else-if="nodeType === 'agent'">
        <el-form-item label="智能体（必选）">
          <el-select
            :model-value="data.agentId || undefined" filterable placeholder="请选择智能体"
            style="width: 100%" @update:model-value="val => update('agentId', val)"
          >
            <el-option
              v-for="item in options.agents" :key="item.id"
              :label="item.name + '（' + item.code + '）'" :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="输入（模板，留空自动取输入问题）">
          <el-input
            type="textarea" :rows="3" :model-value="data.input || ''"
            placeholder="如：{{ input.question }}" @update:model-value="val => update('input', val)"
          />
        </el-form-item>
        <el-form-item label="模型（可选，覆盖智能体默认模型）">
          <el-select
            :model-value="data.model || undefined" clearable filterable placeholder="默认模型"
            style="width: 100%" @update:model-value="val => update('model', val || '')"
          >
            <el-option
              v-for="item in options.models" :key="item.id"
              :label="item.name + '（' + item.code + '）'" :value="item.id"
            />
          </el-select>
        </el-form-item>
      </template>

      <!-- 工具 -->
      <template v-else-if="nodeType === 'tool'">
        <el-form-item label="工具（必选）">
          <el-select
            :model-value="data.toolId || undefined" filterable placeholder="请选择工具"
            style="width: 100%" @update:model-value="val => update('toolId', val)"
          >
            <el-option
              v-for="item in options.tools" :key="item.id"
              :label="item.name + '（' + item.code + '）'" :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="调用参数（JSON 对象，支持模板）">
          <el-input
            type="textarea" :rows="4" :model-value="data.args || ''"
            placeholder="{&quot;city&quot;: &quot;{{ input.city }}&quot;}"
            @update:model-value="val => update('args', val)"
          />
        </el-form-item>
      </template>

      <!-- HTTP 请求 -->
      <template v-else-if="nodeType === 'http'">
        <el-form-item label="请求方法">
          <el-select
            :model-value="data.method || 'GET'" style="width: 100%"
            @update:model-value="val => update('method', val)"
          >
            <el-option v-for="item in httpMethods" :key="item" :label="item" :value="item"/>
          </el-select>
        </el-form-item>
        <el-form-item label="URL（支持模板，必填）">
          <el-input
            :model-value="data.url || ''" placeholder="https://example.com/api?q={{ input.q }}"
            @update:model-value="val => update('url', val)"
          />
        </el-form-item>
        <el-form-item label="请求头（JSON 对象，可选）">
          <el-input
            type="textarea" :rows="3" :model-value="data.headers || ''"
            placeholder="{&quot;Authorization&quot;: &quot;Bearer xxx&quot;}"
            @update:model-value="val => update('headers', val)"
          />
        </el-form-item>
        <el-form-item label="请求体（JSON 或文本模板，可选）">
          <el-input
            type="textarea" :rows="4" :model-value="data.body || ''"
            placeholder="{&quot;question&quot;: &quot;{{ input.question }}&quot;}"
            @update:model-value="val => update('body', val)"
          />
        </el-form-item>
        <el-form-item label="超时（毫秒，1000~120000）">
          <el-input-number
            :model-value="data.timeoutMs" :min="1000" :max="120000" :step="1000"
            controls-position="right" style="width: 100%"
            @change="val => updateNumber('timeoutMs', val)"
          />
        </el-form-item>
      </template>

      <el-alert
        v-else type="info" :closable="false" show-icon
        :title="'未知节点类型：' + (nodeType || '-')"
      />
    </el-form>

    <div class="node-config-meta">
      <div v-if="meta.description" class="node-config-desc">{{ meta.description }}</div>
      <div v-if="meta.outputs && meta.outputs.length" class="node-config-io">
        输出变量：<code>{{ node.id }}.xxx</code>（{{ meta.outputs.join('、') }}）
      </div>
      <div v-if="meta.inputs && meta.inputs.length" class="node-config-io">
        配置项：{{ meta.inputs.join('、') }}
      </div>
    </div>
    <div class="node-config-footer">
      <el-button type="danger" plain size="small" icon="el-icon-delete" @click="$emit('delete-node')">
        删除节点
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { getNodeStyle } from './nodeStyle'

const props = defineProps({
  node: { type: Object, required: true },
  nodeOptions: { type: Array, default: () => [] },
  nodeTypes: { type: Array, default: () => [] },
  options: {
    type: Object,
    default: () => ({ models: [], agents: [], knowledges: [], tools: [] })
  }
})

const emit = defineEmits(['update-data', 'delete-node'])

const httpMethods = ['GET', 'POST', 'PUT', 'DELETE', 'PATCH']

const data = computed(() => props.node.data || {})
const nodeType = computed(() => data.value.nodeType || props.node.type || '')
const styleInfo = computed(() => getNodeStyle(nodeType.value))
const meta = computed(() => {
  const found = props.nodeTypes.find(item => item.type === nodeType.value)
  return found || { type: nodeType.value, name: nodeType.value, description: '', inputs: [], outputs: [] }
})
const conditions = computed(() => (Array.isArray(data.value.conditions) ? data.value.conditions : []))

function update(key, value) {
  emit('update-data', { [key]: value })
}

function updateNumber(key, value) {
  if (value === null || value === undefined || value === '' || Number.isNaN(value)) {
    emit('update-data', { [key]: undefined })
    return
  }
  emit('update-data', { [key]: value })
}

function updateCondition(index, key, value) {
  const next = conditions.value.map((item, idx) => {
    const copy = { ...(item || {}) }
    if (idx === index) {
      copy[key] = value
    }
    return copy
  })
  update('conditions', next)
}

function addCondition() {
  const firstTarget = props.nodeOptions.length ? props.nodeOptions[0].id : ''
  const next = conditions.value.map(item => ({ ...(item || {}) }))
  next.push({ expression: '', target: firstTarget })
  update('conditions', next)
}

function removeCondition(index) {
  const next = conditions.value
    .filter((item, idx) => idx !== index)
    .map(item => ({ ...(item || {}) }))
  update('conditions', next)
}
</script>

<style scoped>
.node-config {
  width: 330px;
  flex-shrink: 0;
  height: 100%;
  overflow-y: auto;
  padding: 12px 14px;
  border-left: 1px solid #ebeef5;
  background: #ffffff;
  box-sizing: border-box;
}

.node-config-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.node-config-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.node-config-tag {
  border: none;
}

.node-config-form :deep(.el-form-item) {
  margin-bottom: 12px;
}

.node-config-form :deep(.el-form-item__label) {
  padding-bottom: 2px;
  line-height: 20px;
  font-size: 12px;
  color: #606266;
}

.code-textarea :deep(.el-textarea__inner) {
  font-family: Menlo, Consolas, monospace;
  font-size: 12px;
  line-height: 1.5;
}

.condition-list {
  width: 100%;
}

.condition-item {
  padding: 8px;
  margin-bottom: 8px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafafa;
}

.condition-row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 6px;
}

.node-config-hint {
  margin-bottom: 10px;
  padding: 8px 10px;
  border-radius: 4px;
  background: #f4f4f5;
  color: #909399;
  font-size: 12px;
  line-height: 1.6;
  word-break: break-all;
}

.node-config-hint code {
  color: #e6a23c;
  font-family: Menlo, Consolas, monospace;
}

.node-config-meta {
  padding: 8px 10px;
  margin-top: 4px;
  border-radius: 4px;
  background: #f5f7fa;
  color: #909399;
  font-size: 12px;
  line-height: 1.6;
  word-break: break-all;
}

.node-config-desc {
  color: #606266;
}

.node-config-io {
  margin-top: 4px;
}

.node-config-io code {
  color: #409eff;
  font-family: Menlo, Consolas, monospace;
}

.node-config-footer {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid #ebeef5;
  text-align: center;
}
</style>
