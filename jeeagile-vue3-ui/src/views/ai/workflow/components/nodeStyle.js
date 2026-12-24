/**
 * 工作流节点类型展示样式（颜色 / 短标签 / 中文名）
 */
const NODE_STYLES = {
  start: { color: '#67c23a', short: '始', label: '开始' },
  end: { color: '#909399', short: '终', label: '结束' },
  llm: { color: '#409eff', short: 'LLM', label: '大模型' },
  code: { color: '#8e44ad', short: '代码', label: '代码' },
  condition: { color: '#e6a23c', short: '分支', label: '条件分支' },
  knowledge_retrieve: { color: '#13c2c2', short: '知识', label: '知识库检索' },
  agent: { color: '#2f54eb', short: '智能', label: '智能体' },
  tool: { color: '#eb2f96', short: '工具', label: '工具' },
  http: { color: '#fa541c', short: 'HTTP', label: 'HTTP 请求' }
}

export function getNodeStyle(type) {
  return NODE_STYLES[type] || { color: '#409eff', short: '?', label: type || '节点' }
}

export default NODE_STYLES
