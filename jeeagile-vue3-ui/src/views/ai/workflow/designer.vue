<template>
  <div class="designer-page">
    <div class="designer-header">
      <div class="designer-header-left">
        <el-button icon="el-icon-back" size="small" @click="goBack">返回</el-button>
        <span class="designer-title">{{ workflowInfo.workflowName || '工作流设计' }}</span>
        <el-tag v-if="workflowInfo.workflowCode" size="small" type="info">
          {{ workflowInfo.workflowCode }}
        </el-tag>
        <el-tag :type="AiWorkflowStatus.getTag(workflowInfo.workflowStatus || '0')" size="small">
          {{ AiWorkflowStatus.getLabel(workflowInfo.workflowStatus || '0') }}
        </el-tag>
        <span v-if="workflowInfo.releaseVersion != null" class="designer-meta">
          版本 v{{ workflowInfo.releaseVersion }}
        </span>
        <span class="designer-meta">节点 {{ nodes.length }} 个 / 连线 {{ edges.length }} 条</span>
      </div>
      <div class="designer-header-right">
        <el-button
          size="small" icon="el-icon-check" :loading="validating" :disabled="loading"
          @click="handleValidate"
        >
          校验
        </el-button>
        <el-button
          type="primary" size="small" icon="el-icon-document-checked" :loading="saving"
          :disabled="loading" @click="handleSaveDraft" v-hasPerm="['ai:workflow:design']"
        >
          保存草稿
        </el-button>
        <el-button
          type="success" size="small" icon="el-icon-upload2" :loading="releasing"
          :disabled="loading || saving" @click="handleRelease" v-hasPerm="['ai:workflow:release']"
        >
          发布
        </el-button>
        <el-button
          type="warning" size="small" icon="el-icon-caret-right" :disabled="loading"
          @click="handleOpenRunDialog" v-hasPerm="['ai:workflow:run']"
        >
          运行
        </el-button>
      </div>
    </div>

    <div v-loading="loading" class="designer-body">
      <node-panel :node-types="nodeTypes" @add-node="handleAddNode"/>
      <div ref="canvasRef" class="designer-canvas" @dragover.prevent @drop.prevent="handleDrop">
        <VueFlow
          :node-types="nodeTypesMap" :delete-key-code="deleteKeyCode" :fit-view-on-init="false"
          :min-zoom="0.2" :max-zoom="2" @connect="handleConnect" @node-click="handleNodeClick"
          @pane-click="handlePaneClick" @nodes-change="handleNodesChange"
        >
          <Background :gap="16" pattern-color="#dcdfe6"/>
          <Controls position="bottom-left"/>
          <MiniMap :node-color="getMiniMapNodeColor" position="bottom-right"/>
        </VueFlow>
      </div>
      <node-config
        v-if="selectedNode" :key="selectedNode.id" :node="selectedNode" :node-options="nodeOptions"
        :node-types="nodeTypes" :options="options" @update-data="handleNodeDataChange"
        @delete-node="handleDeleteNode"
      />
      <div v-else class="designer-empty-config">
        <el-empty description="选择画布中的节点以编辑属性" :image-size="80"/>
      </div>
    </div>

    <!-- 运行工作流对话框 -->
    <el-dialog
      :title="'运行工作流' + (runForm.workflowName ? ' - ' + runForm.workflowName : '')"
      v-model="openRunDialog" width="640px" append-to-body
    >
      <el-form :model="runForm" label-width="90px">
        <el-form-item label="运行模式">
          <el-radio-group v-model="runForm.mode">
            <el-radio v-for="item in AiRunMode.getList()" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio>
          </el-radio-group>
          <div class="run-mode-tip">草稿模式运行前会自动保存当前画布；发布模式运行已发布版本。</div>
        </el-form-item>
        <el-form-item label="运行入参">
          <el-input
            v-model="runForm.input" type="textarea" :rows="5"
            placeholder="可选，JSON 对象，如 {&quot;question&quot;:&quot;你好&quot;}"
          />
        </el-form-item>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" :loading="runSubmitting" @click="submitRunForm">开始运行</el-button>
        <el-button @click="openRunDialog = false">取 消</el-button>
      </div></template>
    </el-dialog>

    <!-- 运行进度/结果对话框 -->
    <el-dialog
      :title="'运行详情' + (runCurrent && runCurrent.runId ? ' - ' + runCurrent.runId : '')"
      v-model="openRunProgress" width="880px" append-to-body :close-on-click-modal="false"
      @close="handleRunProgressClose"
    >
      <div style="min-height: 120px">
        <el-alert
          v-if="runError" :title="runError" type="error" :closable="false" show-icon
          style="margin-bottom: 12px"
        />
        <template v-if="runCurrent">
          <div class="run-info-row">
            <span class="run-info-label">运行状态：</span>
            <el-tag :type="AiRunStatus.getTag(runCurrent.status)">
              {{ AiRunStatus.getLabel(runCurrent.status) || runCurrent.status || '-' }}
            </el-tag>
            <span v-if="runCurrent.status === 'running'" class="run-polling-tip">（自动刷新中）</span>
          </div>
          <div class="run-info-row">
            <span class="run-info-label">运行模式：</span>
            {{ AiRunMode.getLabel(runCurrent.mode) || runCurrent.mode || '-' }}
          </div>
          <div class="run-info-row">
            <span class="run-info-label">耗时：</span>
            {{ runCurrent.durationMs != null ? runCurrent.durationMs + ' ms' : '-' }}
            <span class="run-info-label" style="margin-left: 24px">Token：</span>
            输入 {{ runCurrent.tokensPrompt != null ? runCurrent.tokensPrompt : 0 }} / 输出
            {{ runCurrent.tokensCompletion != null ? runCurrent.tokensCompletion : 0 }}
          </div>
          <div v-if="runCurrent.error" class="run-info-row error-row">
            <span class="run-info-label">错误信息：</span>{{ runCurrent.error }}
          </div>
          <div v-if="runCurrent.nodes && runCurrent.nodes.length" style="margin-top: 12px">
            <div class="run-info-label" style="margin-bottom: 6px">节点执行情况：</div>
            <el-table :data="runCurrent.nodes" size="small" border>
              <el-table-column label="节点名称" prop="nodeName" min-width="120" :show-overflow-tooltip="true"/>
              <el-table-column label="节点ID" prop="nodeId" min-width="110" :show-overflow-tooltip="true"/>
              <el-table-column label="节点类型" prop="nodeType" width="110" align="center"/>
              <el-table-column label="状态" width="90" align="center">
                <template #default="scope">
                  <el-tag size="small" :type="AiNodeRunStatus.getTag(scope.row.nodeStatus)">
                    {{ AiNodeRunStatus.getLabel(scope.row.nodeStatus) || scope.row.nodeStatus || '-' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="耗时(ms)" prop="durationMs" width="90" align="center"/>
              <el-table-column label="错误信息" prop="errorMsg" min-width="150" :show-overflow-tooltip="true"/>
            </el-table>
          </div>
          <template v-if="runCurrent.status !== 'running'">
            <div class="run-info-label" style="margin: 12px 0 6px">运行输出：</div>
            <pre class="run-output">{{ formatOutput(runCurrent.output) }}</pre>
          </template>
        </template>
        <div v-else class="run-info-row">正在加载运行信息...</div>
      </div>
      <template #footer><div class="dialog-footer">
        <el-button
          v-if="runCurrent && runCurrent.status === 'running'" type="warning"
          :loading="runCanceling" @click="handleCancelRun"
        >
          取消运行
        </el-button>
        <el-button type="primary" @click="openRunProgress = false">关 闭</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, markRaw, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useStore } from 'vuex'
import { ElMessage, ElMessageBox } from 'element-plus'
import { VueFlow, MarkerType, useVueFlow } from '@vue-flow/core'
import { Background } from '@vue-flow/background'
import { Controls } from '@vue-flow/controls'
import { MiniMap } from '@vue-flow/minimap'
import '@vue-flow/core/dist/style.css'
import '@vue-flow/core/dist/theme-default.css'
import '@vue-flow/controls/dist/style.css'
import '@vue-flow/minimap/dist/style.css'
import FlowNode from './components/FlowNode.vue'
import NodePanel from './components/NodePanel.vue'
import NodeConfig from './components/NodeConfig.vue'
import { getNodeStyle } from './components/nodeStyle'
import { AiNodeRunStatus, AiRunMode, AiRunStatus, AiWorkflowStatus } from '@/components/AgileDict/ai'
import {
  cancelAiWorkflowRun,
  flowAiWorkflowToYaml,
  getAiWorkflowDraft,
  getAiWorkflowRun,
  getAiWorkflowNodeTypes,
  parseAiWorkflowYaml,
  releaseAiWorkflow,
  runAiWorkflow,
  saveAiWorkflowDraft
} from '@/api/ai/workflow'
import { selectAiAgentOptions } from '@/api/ai/agent'
import { selectAiKnowledgeOptions } from '@/api/ai/knowledge'
import { selectAiModelOptions } from '@/api/ai/model'
import { selectAiToolOptions } from '@/api/ai/tool'

defineOptions({ name: 'AiWorkflowDesigner' })

const FALLBACK_NODE_TYPES = [
  { type: 'start', name: '开始', description: '工作流入口，将运行输入写入上下文 input' },
  { type: 'end', name: '结束', description: '工作流出口，渲染 output 模板作为运行输出' },
  { type: 'llm', name: '大模型', description: '渲染 prompt 后调用大模型生成文本' },
  { type: 'code', name: '代码', description: '在受限沙箱中执行 Python 片段' },
  { type: 'condition', name: '条件分支', description: '按条件路由到不同分支' },
  { type: 'knowledge_retrieve', name: '知识库检索', description: '在指定知识库中做向量检索' },
  { type: 'agent', name: '智能体', description: '调用同租户已启用的智能体' },
  { type: 'tool', name: '工具', description: '调用同租户已启用的工具' },
  { type: 'http', name: 'HTTP 请求', description: '发起 HTTP 请求' }
]

const KNOWN_NODE_TYPES = FALLBACK_NODE_TYPES.map(item => item.type)
const deleteKeyCode = ['Backspace', 'Delete']
const FIT_VIEW_DELAY = 200
const RUN_POLL_FAST_MS = 30000

const route = useRoute()
const router = useRouter()
const store = useStore()
const workflowId = String((route.params && route.params.workflowId) || '')

const {
  nodes,
  edges,
  addNodes,
  addEdges,
  setNodes,
  setEdges,
  removeNodes,
  updateNodeData,
  fitView,
  screenToFlowCoordinate
} = useVueFlow()

const nodeTypesMap = {}
FALLBACK_NODE_TYPES.forEach(item => {
  nodeTypesMap[item.type] = markRaw(FlowNode)
})
nodeTypesMap.default = markRaw(FlowNode)

const canvasRef = ref(null)
const loading = ref(true)
const saving = ref(false)
const validating = ref(false)
const releasing = ref(false)
const workflowInfo = ref({})
const nodeTypes = ref([])
const options = reactive({ models: [], agents: [], knowledges: [], tools: [] })
const selectedNodeId = ref('')

const runForm = reactive({ workflowId: '', workflowName: '', mode: 'draft', input: '' })
const openRunDialog = ref(false)
const runSubmitting = ref(false)
const openRunProgress = ref(false)
const currentRunId = ref('')
const runCurrent = ref(null)
const runError = ref('')
const runCanceling = ref(false)

let fitViewTimer = null
let runPollTimer = null
let runPollStart = 0

const selectedNode = computed(() => {
  const id = selectedNodeId.value
  if (!id) {
    return null
  }
  return nodes.value.find(node => node.id === id) || null
})

const nodeOptions = computed(() => nodes.value
  .filter(node => node.id !== selectedNodeId.value)
  .map(node => ({
    id: node.id,
    name: (node.data && node.data.name) || getNodeStyle(nodeTypeOf(node)).label,
    nodeType: nodeTypeOf(node)
  })))

function nodeTypeOf(node) {
  return (node && node.data && node.data.nodeType) || (node && node.type) || ''
}

function hasPerm(flag) {
  const permList = (store.getters && store.getters.userPerm) || []
  return permList.some(permission => permission === '*:*:*' || permission === flag)
}

function toNumber(value, fallback) {
  const num = Number(value)
  return Number.isFinite(num) ? num : fallback
}

function buildFlowEdge(source, target) {
  return {
    id: 'e-' + source + '-' + target,
    source,
    target,
    type: 'smoothstep',
    markerEnd: MarkerType.ArrowClosed
  }
}

function getMiniMapNodeColor(node) {
  return getNodeStyle(nodeTypeOf(node)).color
}

function createNodeData(type) {
  const base = { nodeType: type }
  switch (type) {
    case 'end':
      return { ...base, output: '' }
    case 'llm':
      return { ...base, model: '', system: '', prompt: '' }
    case 'code':
      return { ...base, code: '' }
    case 'condition':
      return { ...base, conditions: [], default: '' }
    case 'knowledge_retrieve':
      return { ...base, knowledgeId: '', query: '', topK: 5, scoreThreshold: 0.5 }
    case 'agent':
      return { ...base, agentId: '', input: '', model: '' }
    case 'tool':
      return { ...base, toolId: '', args: '' }
    case 'http':
      return { ...base, method: 'GET', url: '', headers: '', body: '', timeoutMs: 30000 }
    default:
      return base
  }
}

function nextNodeId(type) {
  const prefix = type.replace(/_/g, '-')
  const used = new Set(nodes.value.map(node => node.id))
  let index = 1
  let id = prefix + '-' + index
  while (used.has(id)) {
    index += 1
    id = prefix + '-' + index
  }
  return id
}

function nextNodeName(type) {
  const meta = nodeTypes.value.find(item => item.type === type)
  const baseName = (meta && meta.name) || getNodeStyle(type).label
  const used = new Set(nodes.value.map(node => node.data && node.data.name))
  let index = 1
  let name = baseName + index
  while (used.has(name)) {
    index += 1
    name = baseName + index
  }
  return name
}

function addFlowNode(type, position) {
  const node = {
    id: nextNodeId(type),
    type,
    position: { x: Math.round(position.x), y: Math.round(position.y) },
    data: { ...createNodeData(type), name: nextNodeName(type) }
  }
  addNodes([node])
  selectedNodeId.value = node.id
  return node
}

function handleAddNode(type) {
  if (!type || !KNOWN_NODE_TYPES.includes(type)) {
    return
  }
  const rect = canvasRef.value ? canvasRef.value.getBoundingClientRect() : null
  let center = { x: 240 + (nodes.value.length % 5) * 30, y: 160 + (nodes.value.length % 5) * 20 }
  if (rect) {
    center = screenToFlowCoordinate({ x: rect.left + rect.width / 2, y: rect.top + rect.height / 2 })
  }
  const offset = (nodes.value.length % 5) * 24
  addFlowNode(type, { x: center.x - 95 + offset, y: center.y - 30 + offset })
}

function handleDrop(event) {
  const transfer = event.dataTransfer
  let type = ''
  if (transfer) {
    type = transfer.getData('application/vueflow-node-type') || transfer.getData('text/plain')
  }
  if (!type || !KNOWN_NODE_TYPES.includes(type)) {
    return
  }
  const position = screenToFlowCoordinate({ x: event.clientX, y: event.clientY })
  addFlowNode(type, { x: position.x - 95, y: position.y - 30 })
}

function handleNodeClick(event) {
  if (event && event.node && event.node.id) {
    selectedNodeId.value = event.node.id
  }
}

function handlePaneClick() {
  selectedNodeId.value = ''
}

function collectConditionTargets(data, selfId) {
  const targets = []
  if (!data) {
    return targets
  }
  const conditions = Array.isArray(data.conditions) ? data.conditions : []
  conditions.forEach(item => {
    if (item && item.target && item.target !== selfId) {
      targets.push(item.target)
    }
  })
  if (data.default && data.default !== selfId) {
    targets.push(data.default)
  }
  return Array.from(new Set(targets))
}

function wouldCreateCycle(source, target) {
  const adjacency = new Map()
  const pushEdge = (from, to) => {
    if (!from || !to) {
      return
    }
    if (!adjacency.has(from)) {
      adjacency.set(from, [])
    }
    adjacency.get(from).push(to)
  }
  edges.value.forEach(edge => {
    if (edge.source === source) {
      return
    }
    pushEdge(edge.source, edge.target)
  })
  nodes.value.forEach(node => {
    if (node.id === source || nodeTypeOf(node) !== 'condition') {
      return
    }
    collectConditionTargets(node.data, node.id).forEach(item => pushEdge(node.id, item))
  })
  const visited = new Set([target])
  const queue = [target]
  while (queue.length) {
    const current = queue.shift()
    const nextList = adjacency.get(current) || []
    for (let i = 0; i < nextList.length; i += 1) {
      const next = nextList[i]
      if (next === source) {
        return true
      }
      if (!visited.has(next)) {
        visited.add(next)
        queue.push(next)
      }
    }
  }
  return false
}

function handleConnect(connection) {
  if (!connection || !connection.source || !connection.target) {
    return
  }
  const source = connection.source
  const target = connection.target
  if (source === target) {
    ElMessage.warning('不能连接到自身节点')
    return
  }
  const sourceNode = nodes.value.find(node => node.id === source)
  const targetNode = nodes.value.find(node => node.id === target)
  if (!sourceNode || !targetNode) {
    return
  }
  const sourceType = nodeTypeOf(sourceNode)
  const targetType = nodeTypeOf(targetNode)
  if (sourceType === 'end') {
    ElMessage.warning('结束节点不能作为连线起点')
    return
  }
  if (targetType === 'start') {
    ElMessage.warning('开始节点不能作为连线终点')
    return
  }
  if (sourceType === 'condition') {
    ElMessage.warning('条件分支的出口请在右侧属性面板配置条件目标')
    return
  }
  if (edges.value.some(edge => edge.source === source && edge.target === target)) {
    ElMessage.warning('两节点之间已存在连线')
    return
  }
  if (wouldCreateCycle(source, target)) {
    ElMessage.warning('该连线会形成环路，已阻止')
    return
  }
  addEdges([buildFlowEdge(source, target)])
}

function syncConditionEdges(conditionId, data) {
  const validIds = new Set(nodes.value.map(node => node.id))
  const targets = collectConditionTargets(data, conditionId).filter(id => validIds.has(id))
  const keptEdges = edges.value
    .filter(edge => edge.source !== conditionId)
    .map(edge => ({
      id: edge.id,
      source: edge.source,
      target: edge.target,
      type: edge.type || 'smoothstep',
      markerEnd: edge.markerEnd || MarkerType.ArrowClosed
    }))
  const conditionEdges = targets.map(target => buildFlowEdge(conditionId, target))
  setEdges([...keptEdges, ...conditionEdges])
}

function cleanConditionReferences(deletedId) {
  const affected = nodes.value.filter(node => node.id !== deletedId && nodeTypeOf(node) === 'condition')
  affected.forEach(node => {
    const data = node.data || {}
    let changed = false
    let nextConditions = data.conditions
    if (Array.isArray(data.conditions)) {
      const filtered = data.conditions.filter(item => item && item.target !== deletedId)
      if (filtered.length !== data.conditions.length) {
        nextConditions = filtered
        changed = true
      }
    }
    let nextDefault = data.default
    if (data.default === deletedId) {
      nextDefault = ''
      changed = true
    }
    if (!changed) {
      return
    }
    const nextData = { ...data }
    if (nextConditions !== undefined) {
      nextData.conditions = nextConditions
    }
    if (nextDefault !== data.default) {
      nextData.default = nextDefault
    }
    updateNodeData(node.id, nextData, { replace: true })
    syncConditionEdges(node.id, nextData)
  })
}

function handleNodeDataChange(patch) {
  const node = selectedNode.value
  if (!node || !patch) {
    return
  }
  const currentData = node.data || {}
  const nextData = { ...currentData, ...patch }
  Object.keys(nextData).forEach(key => {
    if (nextData[key] === undefined) {
      delete nextData[key]
    }
  })
  const isCondition = nodeTypeOf(node) === 'condition'
  const conditionChanged = isCondition && (
    Object.prototype.hasOwnProperty.call(patch, 'conditions') ||
    Object.prototype.hasOwnProperty.call(patch, 'default')
  )
  if (conditionChanged) {
    const targets = collectConditionTargets(nextData, node.id)
    for (let i = 0; i < targets.length; i += 1) {
      const target = targets[i]
      if (!nodes.value.some(item => item.id === target)) {
        continue
      }
      if (wouldCreateCycle(node.id, target)) {
        ElMessage.warning('该条件目标会形成环路，已阻止')
        return
      }
    }
  }
  updateNodeData(node.id, nextData, { replace: true })
  if (conditionChanged) {
    syncConditionEdges(node.id, nextData)
  }
}

function handleDeleteNode() {
  const node = selectedNode.value
  if (!node) {
    return
  }
  const nodeId = node.id
  selectedNodeId.value = ''
  removeNodes([nodeId])
  cleanConditionReferences(nodeId)
}

function handleNodesChange(changes) {
  if (!Array.isArray(changes)) {
    return
  }
  const removedIds = changes
    .filter(change => change && change.type === 'remove' && change.id)
    .map(change => change.id)
  if (!removedIds.length) {
    return
  }
  removedIds.forEach(id => {
    if (selectedNodeId.value === id) {
      selectedNodeId.value = ''
    }
    cleanConditionReferences(id)
  })
}

function parseLayout(raw) {
  if (!raw) {
    return {}
  }
  let value = raw
  if (typeof raw === 'string') {
    try {
      value = JSON.parse(raw)
    } catch (e) {
      return {}
    }
  }
  return value && typeof value === 'object' ? value : {}
}

function buildFlowNode(raw, layout) {
  const id = raw.id
  const type = raw.type || 'llm'
  const pos = (layout && layout[id]) || { x: 120, y: 100 }
  const data = { ...raw, nodeType: type }
  delete data.id
  delete data.type
  if (!data.name) {
    const meta = nodeTypes.value.find(item => item.type === type)
    data.name = (meta && meta.name) || getNodeStyle(type).label
  }
  return {
    id,
    type,
    position: { x: toNumber(pos.x, 0), y: toNumber(pos.y, 0) },
    data
  }
}

function applyDefinition(rawNodes, rawEdges, layout) {
  const flowNodes = rawNodes.map(raw => buildFlowNode(raw, layout))
  const validIds = new Set(flowNodes.map(node => node.id))
  const flowEdges = []
  const seen = new Set()
  const appendEdge = (source, target) => {
    if (!source || !target || !validIds.has(source) || !validIds.has(target) || source === target) {
      return
    }
    const key = source + '->' + target
    if (seen.has(key)) {
      return
    }
    seen.add(key)
    flowEdges.push(buildFlowEdge(source, target))
  }
  rawEdges.forEach(edge => {
    if (edge) {
      appendEdge(edge.source, edge.target)
    }
  })
  flowNodes.forEach(node => {
    if (node.type !== 'condition') {
      return
    }
    collectConditionTargets(node.data, node.id).forEach(target => appendEdge(node.id, target))
  })
  setNodes(flowNodes)
  setEdges(flowEdges)
}

function applyDefaultFlow() {
  setNodes([
    { id: 'start-1', type: 'start', position: { x: 120, y: 160 }, data: { nodeType: 'start', name: '开始' }},
    { id: 'end-1', type: 'end', position: { x: 480, y: 160 }, data: { nodeType: 'end', name: '结束', output: '' }}
  ])
  setEdges([buildFlowEdge('start-1', 'end-1')])
}

function clearFitViewTimer() {
  if (fitViewTimer) {
    clearTimeout(fitViewTimer)
    fitViewTimer = null
  }
}

function scheduleFitView() {
  clearFitViewTimer()
  nextTick(() => {
    fitViewTimer = setTimeout(() => {
      fitViewTimer = null
      fitView({ padding: 0.2 })
    }, FIT_VIEW_DELAY)
  })
}

async function loadMeta() {
  try {
    const data = await getAiWorkflowNodeTypes()
    nodeTypes.value = Array.isArray(data) && data.length ? data : FALLBACK_NODE_TYPES
  } catch (e) {
    nodeTypes.value = FALLBACK_NODE_TYPES
  }
}

async function loadOptions() {
  const loadOne = async (request, key, payload) => {
    try {
      const response = await request(payload || {})
      if (response && response.code === '0000') {
        options[key] = Array.isArray(response.data) ? response.data : []
      }
    } catch (e) {
      // 下拉选项加载失败不阻断设计器
    }
  }
  await Promise.all([
    loadOne(selectAiModelOptions, 'models', { modelType: 'chat' }),
    loadOne(selectAiAgentOptions, 'agents'),
    loadOne(selectAiKnowledgeOptions, 'knowledges'),
    loadOne(selectAiToolOptions, 'tools')
  ])
}

async function loadDraft() {
  if (!workflowId) {
    loading.value = false
    ElMessage.warning('缺少工作流ID')
    return
  }
  loading.value = true
  try {
    const response = await getAiWorkflowDraft(workflowId)
    if (!response || response.code !== '0000') {
      return
    }
    const data = response.data || {}
    workflowInfo.value = data.workflow || {}
    const draftDefinition = data.draftDefinition
    const draftLayout = parseLayout(data.draftLayout)
    if (draftDefinition && String(draftDefinition).trim() !== '') {
      try {
        const parsed = await parseAiWorkflowYaml({ yaml: draftDefinition })
        const rawNodes = parsed && Array.isArray(parsed.nodes) ? parsed.nodes : []
        const rawEdges = parsed && Array.isArray(parsed.edges) ? parsed.edges : []
        const layout = { ...((parsed && parsed.layout) || {}) }
        Object.keys(draftLayout).forEach(id => {
          layout[id] = draftLayout[id]
        })
        if (rawNodes.length) {
          applyDefinition(rawNodes, rawEdges, layout)
        } else {
          applyDefaultFlow()
        }
      } catch (e) {
        ElMessage.warning('草稿解析失败，已加载空白画布')
        applyDefaultFlow()
      }
    } else {
      applyDefaultFlow()
    }
    scheduleFitView()
  } catch (e) {
    // 错误提示由请求层统一处理
  } finally {
    loading.value = false
  }
}

function parseMaybeJson(value) {
  if (typeof value !== 'string') {
    return value
  }
  const text = value.trim()
  if (!text) {
    return value
  }
  try {
    return JSON.parse(text)
  } catch (e) {
    return value
  }
}

function buildFlowPayload() {
  const flowNodes = nodes.value.map(node => {
    const rawData = node.data || {}
    const data = {}
    Object.keys(rawData).forEach(key => {
      if (key === 'nodeType') {
        return
      }
      const value = rawData[key]
      if (value === undefined || value === null) {
        return
      }
      if (typeof value === 'string' && value.trim() === '') {
        return
      }
      if (key === 'conditions') {
        if (Array.isArray(value) && value.length) {
          const items = value
            .filter(item => item && (String(item.expression || '').trim() !== '' || String(item.target || '').trim() !== ''))
            .map(item => ({ expression: item.expression || '', target: item.target || '' }))
          if (items.length) {
            data.conditions = items
          }
        }
        return
      }
      if (key === 'args' || key === 'headers' || key === 'body') {
        data[key] = parseMaybeJson(value)
        return
      }
      data[key] = value
    })
    return {
      id: node.id,
      type: nodeTypeOf(node),
      position: {
        x: Math.round((node.position && node.position.x) || 0),
        y: Math.round((node.position && node.position.y) || 0)
      },
      data
    }
  })
  const flowEdges = edges.value.map(edge => ({ source: edge.source, target: edge.target }))
  return {
    code: workflowInfo.value.workflowCode || 'workflow',
    name: workflowInfo.value.workflowName || workflowInfo.value.workflowCode || 'workflow',
    nodes: flowNodes,
    edges: flowEdges
  }
}

async function handleValidate() {
  if (!nodes.value.length) {
    ElMessage.warning('工作流至少需要一个节点')
    return
  }
  validating.value = true
  try {
    await flowAiWorkflowToYaml(buildFlowPayload())
    ElMessage.success('工作流校验通过')
  } catch (e) {
    // 校验失败信息由请求层统一提示
  } finally {
    validating.value = false
  }
}

function buildLocalLayout() {
  const layout = {}
  nodes.value.forEach(node => {
    layout[node.id] = {
      x: Math.round((node.position && node.position.x) || 0),
      y: Math.round((node.position && node.position.y) || 0)
    }
  })
  return layout
}

async function handleSaveDraft() {
  if (saving.value) {
    return false
  }
  if (!nodes.value.length) {
    ElMessage.warning('工作流至少需要一个节点')
    return false
  }
  saving.value = true
  try {
    const yamlResult = await flowAiWorkflowToYaml(buildFlowPayload())
    const draftDefinition = (yamlResult && yamlResult.yaml) || ''
    const layout = (yamlResult && yamlResult.layout) || buildLocalLayout()
    const saveRes = await saveAiWorkflowDraft(workflowId, {
      draftDefinition,
      draftLayout: JSON.stringify(layout)
    })
    if (saveRes && saveRes.code === '0000') {
      ElMessage.success('草稿保存成功')
      return true
    }
    return false
  } catch (e) {
    return false
  } finally {
    saving.value = false
  }
}

async function handleRelease() {
  try {
    await ElMessageBox.confirm(
      '确认发布工作流「' + (workflowInfo.value.workflowName || '') + '」吗？发布前将自动保存当前草稿，并生成新版本。',
      '警告',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  releasing.value = true
  try {
    const saved = await handleSaveDraft()
    if (!saved) {
      return
    }
    const releaseRes = await releaseAiWorkflow(workflowId)
    if (releaseRes && releaseRes.code === '0000') {
      const data = releaseRes.data || {}
      workflowInfo.value = { ...workflowInfo.value, ...data }
      const versionText = data.releaseVersion != null ? '，当前版本 v' + data.releaseVersion : ''
      ElMessage.success('发布成功' + versionText)
    }
  } catch (e) {
    // 错误提示由请求层统一处理
  } finally {
    releasing.value = false
  }
}

function handleOpenRunDialog() {
  runForm.workflowId = workflowId
  runForm.workflowName = workflowInfo.value.workflowName || ''
  runForm.mode = workflowInfo.value.workflowStatus === '1' ? 'release' : 'draft'
  runForm.input = ''
  openRunDialog.value = true
}

async function submitRunForm() {
  if (!runForm.workflowId) {
    ElMessage.warning('请选择工作流')
    return
  }
  let parsedInput = {}
  const inputText = runForm.input
  if (inputText && inputText.trim() !== '') {
    try {
      parsedInput = JSON.parse(inputText)
    } catch (e) {
      ElMessage.warning('运行入参必须是合法的 JSON 对象')
      return
    }
  }
  runSubmitting.value = true
  try {
    if (runForm.mode === 'draft' && hasPerm('ai:workflow:design')) {
      const saved = await handleSaveDraft()
      if (!saved) {
        return
      }
    }
    const result = await runAiWorkflow({
      workflowId: runForm.workflowId,
      mode: runForm.mode,
      input: parsedInput
    })
    openRunDialog.value = false
    if (!result || !result.runId) {
      ElMessage.error('运行接口未返回 runId')
      return
    }
    openRunProgressDialog(result.runId)
  } catch (e) {
    // 错误提示由请求层统一处理
  } finally {
    runSubmitting.value = false
  }
}

function openRunProgressDialog(runId) {
  clearRunPoll()
  currentRunId.value = runId
  runCurrent.value = { runId, status: 'running', mode: runForm.mode }
  runError.value = ''
  runCanceling.value = false
  runPollStart = Date.now()
  openRunProgress.value = true
  pollRun()
}

async function pollRun() {
  if (!currentRunId.value) {
    return
  }
  const runId = currentRunId.value
  try {
    const result = await getAiWorkflowRun(runId)
    if (runId !== currentRunId.value) {
      return
    }
    runCurrent.value = result || runCurrent.value
    runError.value = ''
    if (runCurrent.value && runCurrent.value.status && runCurrent.value.status !== 'running') {
      clearRunPoll()
    } else {
      scheduleRunPoll()
    }
  } catch (err) {
    if (runId !== currentRunId.value) {
      return
    }
    runError.value = (err && err.message) || '查询运行结果失败'
    clearRunPoll()
  }
}

function scheduleRunPoll() {
  clearRunPoll()
  const elapsed = Date.now() - runPollStart
  const delay = elapsed < RUN_POLL_FAST_MS ? 1000 : 2000
  runPollTimer = setTimeout(() => {
    runPollTimer = null
    pollRun()
  }, delay)
}

function clearRunPoll() {
  if (runPollTimer) {
    clearTimeout(runPollTimer)
    runPollTimer = null
  }
}

async function handleCancelRun() {
  if (!currentRunId.value || runCanceling.value) {
    return
  }
  runCanceling.value = true
  try {
    await cancelAiWorkflowRun(currentRunId.value)
    runCanceling.value = false
    ElMessage.success('已提交取消请求')
    pollRun()
  } catch (e) {
    runCanceling.value = false
  }
}

function handleRunProgressClose() {
  clearRunPoll()
  currentRunId.value = ''
  runCurrent.value = null
  runError.value = ''
}

function formatOutput(value) {
  if (value == null || value === '') {
    return '（无输出）'
  }
  if (typeof value === 'string') {
    return value
  }
  try {
    return JSON.stringify(value, null, 2)
  } catch (e) {
    return String(value)
  }
}

function goBack() {
  let canBackList = false
  try {
    const resolved = router.resolve('/ai/workflow')
    canBackList = !!(resolved && resolved.matched && resolved.matched.length > 0)
  } catch (e) {
    canBackList = false
  }
  if (canBackList) {
    router.push('/ai/workflow')
  } else {
    router.back()
  }
}

onMounted(async () => {
  await loadMeta()
  loadOptions()
  await loadDraft()
})

onBeforeUnmount(() => {
  clearFitViewTimer()
  clearRunPoll()
  currentRunId.value = ''
})
</script>

<style lang="scss" scoped>
.designer-page {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  background: #ffffff;
  border-radius: 4px;
  overflow: hidden;
}

.designer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  padding: 8px 12px;
  border-bottom: 1px solid #ebeef5;
  background: #ffffff;
  flex-shrink: 0;
}

.designer-header-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.designer-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.designer-meta {
  font-size: 12px;
  color: #909399;
  white-space: nowrap;
}

.designer-header-right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;

  .el-button + .el-button {
    margin-left: 0;
  }
}

.designer-body {
  display: flex;
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.designer-canvas {
  position: relative;
  flex: 1;
  min-width: 0;
  height: 100%;
  background: #f5f7fa;
}

.designer-empty-config {
  width: 330px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-left: 1px solid #ebeef5;
  background: #ffffff;
}

.run-mode-tip {
  margin-top: 4px;
  width: 100%;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}

.run-info-row {
  margin-bottom: 8px;
  line-height: 24px;
  word-break: break-all;

  .run-info-label {
    color: #606266;
    margin-right: 4px;
  }

  .run-polling-tip {
    color: #909399;
    font-size: 12px;
    margin-left: 8px;
  }
}

.error-row {
  color: #f56c6c;
}

.run-output {
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 10px 12px;
  margin: 0;
  max-height: 280px;
  overflow: auto;
  white-space: pre-wrap;
  word-break: break-all;
  font-size: 12px;
  line-height: 1.6;
}
</style>
