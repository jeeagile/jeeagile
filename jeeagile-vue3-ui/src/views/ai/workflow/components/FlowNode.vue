<template>
  <div class="flow-node" :class="{ 'is-selected': selected }" :style="{ '--node-color': styleInfo.color }">
    <Handle v-if="showTarget" type="target" :position="Position.Left" class="flow-node-handle"/>
    <div class="flow-node-head">
      <span class="flow-node-badge">{{ styleInfo.short }}</span>
      <span class="flow-node-type">{{ styleInfo.label }}</span>
    </div>
    <div class="flow-node-name" :title="nodeName">{{ nodeName }}</div>
    <div v-if="nodeSummary" class="flow-node-summary" :title="nodeSummary">{{ nodeSummary }}</div>
    <Handle v-if="showSource" type="source" :position="Position.Right" class="flow-node-handle"/>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Handle, Position } from '@vue-flow/core'
import { getNodeStyle } from './nodeStyle'

defineOptions({ inheritAttrs: false })

const props = defineProps({
  id: { type: String, default: '' },
  type: { type: String, default: '' },
  data: { type: Object, default: () => ({}) },
  selected: { type: Boolean, default: false }
})

const nodeType = computed(() => (props.data && props.data.nodeType) || props.type || '')
const styleInfo = computed(() => getNodeStyle(nodeType.value))
const nodeName = computed(() => (props.data && props.data.name) || styleInfo.value.label || nodeType.value)
const showTarget = computed(() => nodeType.value !== 'start')
const showSource = computed(() => nodeType.value !== 'end')

const nodeSummary = computed(() => {
  const d = props.data || {}
  switch (nodeType.value) {
    case 'start':
      return '运行输入 → input'
    case 'end':
      return d.output ? '输出 ' + String(d.output) : '默认输出'
    case 'llm':
      return d.prompt ? String(d.prompt) : '未配置 prompt'
    case 'code':
      return d.code ? String(d.code).split('\n')[0] : '未配置代码'
    case 'condition': {
      const count = Array.isArray(d.conditions) ? d.conditions.length : 0
      return count + ' 个条件 / 默认 ' + (d.default || '未设置')
    }
    case 'knowledge_retrieve':
      return d.knowledgeId ? '知识库 ' + d.knowledgeId : '未选择知识库'
    case 'agent':
      return d.agentId ? '智能体 ' + d.agentId : '未选择智能体'
    case 'tool':
      return d.toolId ? '工具 ' + d.toolId : '未选择工具'
    case 'http':
      return (d.method || 'GET') + ' ' + (d.url || '未配置 URL')
    default:
      return ''
  }
})
</script>

<style scoped>
.flow-node {
  position: relative;
  width: 190px;
  padding: 8px 10px;
  border-radius: 8px;
  border: 1px solid #dcdfe6;
  background: #ffffff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  font-size: 12px;
  color: #303133;
  transition: border-color 0.15s, box-shadow 0.15s;
}

.flow-node.is-selected {
  border-color: var(--node-color, #409eff);
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.25);
}

.flow-node-head {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 4px;
}

.flow-node-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 26px;
  height: 18px;
  padding: 0 4px;
  border-radius: 4px;
  background: var(--node-color, #409eff);
  color: #ffffff;
  font-size: 11px;
  line-height: 18px;
}

.flow-node-type {
  color: #606266;
  font-size: 11px;
}

.flow-node-name {
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.flow-node-summary {
  margin-top: 3px;
  color: #909399;
  font-size: 11px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.flow-node-handle {
  width: 8px;
  height: 8px;
  background: #ffffff;
  border: 2px solid var(--node-color, #409eff);
}
</style>
