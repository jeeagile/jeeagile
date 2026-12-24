import { AgileBaseDict } from './index'

export const AiProviderType = new AgileBaseDict('AI供应商类型', [
  {
    value: 'openai',
    label: 'OpenAI',
    symbol: 'OPENAI',
    tag: 'primary'
  },
  {
    value: 'deepseek',
    label: 'DeepSeek',
    symbol: 'DEEPSEEK',
    tag: 'primary'
  },
  {
    value: 'zhipu',
    label: '智谱AI',
    symbol: 'ZHIPU',
    tag: 'primary'
  },
  {
    value: 'qwen',
    label: '通义千问',
    symbol: 'QWEN',
    tag: 'primary'
  },
  {
    value: 'minimax',
    label: 'MiniMax',
    symbol: 'MINIMAX',
    tag: 'primary'
  },
  {
    value: 'volc',
    label: '火山方舟',
    symbol: 'VOLC',
    tag: 'primary'
  },
  {
    value: 'ollama',
    label: 'Ollama',
    symbol: 'OLLAMA',
    tag: 'info'
  },
  {
    value: 'custom',
    label: '自定义',
    symbol: 'CUSTOM',
    tag: 'info'
  }
])

export const AiModelType = new AgileBaseDict('AI模型类型', [
  {
    value: 'chat',
    label: '对话模型',
    symbol: 'CHAT',
    tag: 'primary'
  },
  {
    value: 'embedding',
    label: '向量模型',
    symbol: 'EMBEDDING',
    tag: 'success'
  },
  {
    value: 'rerank',
    label: '重排模型',
    symbol: 'RERANK',
    tag: 'warning'
  }
])

export const AiAgentType = new AgileBaseDict('AI智能体类型', [
  {
    value: 'react',
    label: 'ReAct',
    symbol: 'REACT',
    tag: 'primary'
  },
  {
    value: 'supervisor',
    label: 'Supervisor',
    symbol: 'SUPERVISOR',
    tag: 'success'
  },
  {
    value: 'workflow',
    label: '工作流',
    symbol: 'WORKFLOW',
    tag: 'warning'
  }
])

export const AiToolType = new AgileBaseDict('AI工具类型', [
  {
    value: 'local',
    label: '内置',
    symbol: 'LOCAL',
    tag: 'success'
  },
  {
    value: 'http',
    label: 'HTTP',
    symbol: 'HTTP',
    tag: 'primary'
  },
  {
    value: 'mcp',
    label: 'MCP',
    symbol: 'MCP',
    tag: 'warning'
  }
])

export const AiMcpTransport = new AgileBaseDict('MCP传输方式', [
  {
    value: 'streamable_http',
    label: 'Streamable HTTP',
    symbol: 'STREAMABLE_HTTP',
    tag: 'primary'
  },
  {
    value: 'sse',
    label: 'SSE',
    symbol: 'SSE',
    tag: 'success'
  },
  {
    value: 'stdio',
    label: 'stdio',
    symbol: 'STDIO',
    tag: 'warning'
  },
  {
    value: 'builtin',
    label: '内置服务',
    symbol: 'BUILTIN',
    tag: 'info'
  }
])

export const AiMcpHealth = new AgileBaseDict('MCP健康状态', [
  {
    value: 'unknown',
    label: '未知',
    symbol: 'UNKNOWN',
    tag: 'info'
  },
  {
    value: 'healthy',
    label: '健康',
    symbol: 'HEALTHY',
    tag: 'success'
  },
  {
    value: 'unhealthy',
    label: '异常',
    symbol: 'UNHEALTHY',
    tag: 'danger'
  }
])

export const AiDocumentStatus = new AgileBaseDict('AI文档状态', [
  {
    value: 'pending',
    label: '待解析',
    symbol: 'PENDING',
    tag: 'info'
  },
  {
    value: 'processing',
    label: '解析中',
    symbol: 'PROCESSING',
    tag: 'warning'
  },
  {
    value: 'success',
    label: '成功',
    symbol: 'SUCCESS',
    tag: 'success'
  },
  {
    value: 'fail',
    label: '失败',
    symbol: 'FAIL',
    tag: 'danger'
  }
])

export const AiMessageRole = new AgileBaseDict('AI消息角色', [
  {
    value: 'user',
    label: '用户',
    symbol: 'USER',
    tag: 'primary'
  },
  {
    value: 'assistant',
    label: '助手',
    symbol: 'ASSISTANT',
    tag: 'success'
  },
  {
    value: 'system',
    label: '系统',
    symbol: 'SYSTEM',
    tag: 'info'
  },
  {
    value: 'tool',
    label: '工具',
    symbol: 'TOOL',
    tag: 'warning'
  }
])

export const AiMessageStatus = new AgileBaseDict('AI消息状态', [
  {
    value: 'success',
    label: '成功',
    symbol: 'SUCCESS',
    tag: 'success'
  },
  {
    value: 'error',
    label: '失败',
    symbol: 'ERROR',
    tag: 'danger'
  },
  {
    value: 'stopped',
    label: '已停止',
    symbol: 'STOPPED',
    tag: 'warning'
  }
])

export const AiFeedback = new AgileBaseDict('AI消息反馈', [
  {
    value: 'like',
    label: '赞',
    symbol: 'LIKE',
    tag: 'success'
  },
  {
    value: 'dislike',
    label: '踩',
    symbol: 'DISLIKE',
    tag: 'danger'
  }
])

export const AiWorkflowStatus = new AgileBaseDict('AI工作流状态', [
  {
    value: '0',
    label: '草稿',
    symbol: 'DRAFT',
    tag: 'info'
  },
  {
    value: '1',
    label: '已发布',
    symbol: 'RELEASED',
    tag: 'success'
  },
  {
    value: '2',
    label: '停用',
    symbol: 'DISABLED',
    tag: 'danger'
  }
])

export const AiRunStatus = new AgileBaseDict('AI运行状态', [
  {
    value: 'running',
    label: '运行中',
    symbol: 'RUNNING',
    tag: 'warning'
  },
  {
    value: 'success',
    label: '成功',
    symbol: 'SUCCESS',
    tag: 'success'
  },
  {
    value: 'fail',
    label: '失败',
    symbol: 'FAIL',
    tag: 'danger'
  }
])

export const AiNodeRunStatus = new AgileBaseDict('AI节点运行状态', [
  {
    value: 'running',
    label: '运行中',
    symbol: 'RUNNING',
    tag: 'warning'
  },
  {
    value: 'success',
    label: '成功',
    symbol: 'SUCCESS',
    tag: 'success'
  },
  {
    value: 'fail',
    label: '失败',
    symbol: 'FAIL',
    tag: 'danger'
  },
  {
    value: 'skip',
    label: '跳过',
    symbol: 'SKIP',
    tag: 'info'
  }
])

export const AiRunMode = new AgileBaseDict('AI运行模式', [
  {
    value: 'draft',
    label: '草稿',
    symbol: 'DRAFT',
    tag: 'info'
  },
  {
    value: 'release',
    label: '已发布',
    symbol: 'RELEASE',
    tag: 'success'
  }
])
