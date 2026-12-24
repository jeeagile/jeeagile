import { postApi } from '@/utils/axios'
import { aiPost, AI_TIMEOUTS } from '@/utils/aiRequest'

/**
 * 分页查询 MCP 服务
 */
export const selectAiMcpServerPage = data => postApi('/ai/mcp/server/page', data)

/**
 * 查看 MCP 服务详情
 */
export const detailAiMcpServer = data => postApi('/ai/mcp/server/detail', data)

/**
 * 新增 MCP 服务
 */
export const addAiMcpServer = data => postApi('/ai/mcp/server/add', data)

/**
 * 修改 MCP 服务
 */
export const updateAiMcpServer = data => postApi('/ai/mcp/server/update', data)

/**
 * 删除 MCP 服务
 */
export const deleteAiMcpServer = data => postApi('/ai/mcp/server/delete', data)

/**
 * 保存 MCP 同步工具（Java POST /ai/mcp/server/{id}/syncTools）
 */
export const saveAiMcpServerTools = (id, tools) => postApi(`/ai/mcp/server/${id}/syncTools`, { tools })

/**
 * 测试 MCP 服务连接（Python /tools/mcp/test，超时 130s）
 */
export const testAiMcpServer = data => aiPost('/tools/mcp/test', data, { timeoutMs: AI_TIMEOUTS.toolTest })

/**
 * 发现 MCP 服务工具（Python /tools/mcp/sync，超时 130s）
 */
export const discoverAiMcpServerTools = data => aiPost('/tools/mcp/sync', data, { timeoutMs: AI_TIMEOUTS.toolTest })

/**
 * 试调用 MCP 工具（Python /tools/mcp/call，超时 130s）
 */
export const callAiMcpTool = data => aiPost('/tools/mcp/call', data, { timeoutMs: AI_TIMEOUTS.toolTest })
