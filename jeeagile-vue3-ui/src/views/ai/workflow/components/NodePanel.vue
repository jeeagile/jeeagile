<template>
  <div class="node-panel">
    <div class="node-panel-title">节点类型</div>
    <div class="node-panel-tip">拖拽或点击节点添加到画布</div>
    <div
      v-for="item in nodeTypes" :key="item.type" class="node-panel-item" draggable="true"
      :title="item.description" @dragstart="handleDragStart($event, item)" @click="$emit('add-node', item.type)"
    >
      <span class="node-panel-dot" :style="{ backgroundColor: getNodeStyle(item.type).color }"/>
      <div class="node-panel-item-info">
        <div class="node-panel-item-name">{{ item.name }}</div>
        <div class="node-panel-item-desc">{{ item.description }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { getNodeStyle } from './nodeStyle'

defineProps({
  nodeTypes: { type: Array, default: () => [] }
})

defineEmits(['add-node'])

function handleDragStart(event, item) {
  if (!event.dataTransfer) {
    return
  }
  event.dataTransfer.setData('application/vueflow-node-type', item.type)
  event.dataTransfer.setData('text/plain', item.type)
  event.dataTransfer.effectAllowed = 'move'
}
</script>

<style scoped>
.node-panel {
  width: 220px;
  flex-shrink: 0;
  height: 100%;
  overflow-y: auto;
  padding: 12px;
  border-right: 1px solid #ebeef5;
  background: #ffffff;
  box-sizing: border-box;
}

.node-panel-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.node-panel-tip {
  margin: 4px 0 10px;
  font-size: 12px;
  color: #909399;
}

.node-panel-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 8px;
  margin-bottom: 8px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
}

.node-panel-item:hover {
  border-color: #c6e2ff;
  background: #f5f7fa;
}

.node-panel-dot {
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  margin-top: 4px;
  border-radius: 50%;
}

.node-panel-item-info {
  min-width: 0;
}

.node-panel-item-name {
  font-size: 13px;
  color: #303133;
  line-height: 18px;
}

.node-panel-item-desc {
  margin-top: 2px;
  font-size: 11px;
  color: #909399;
  line-height: 16px;
  word-break: break-all;
}
</style>
