import { postApi } from '@/utils/axios'
import { aiPost, AI_TIMEOUTS } from '@/utils/aiRequest'

/**
 * 分页查询 AI 工具
 */
export const selectAiToolPage = data => postApi('/ai/tool/page', data)

/**
 * 查询 AI 工具下拉选项
 */
export const selectAiToolOptions = data => postApi('/ai/tool/options', data)

/**
 * 查看 AI 工具详情
 */
export const detailAiTool = data => postApi('/ai/tool/detail', data)

/**
 * 新增 AI 工具
 */
export const addAiTool = data => postApi('/ai/tool/add', data)

/**
 * 修改 AI 工具
 */
export const updateAiTool = data => postApi('/ai/tool/update', data)

/**
 * 删除 AI 工具
 */
export const deleteAiTool = data => postApi('/ai/tool/delete', data)

/**
 * 测试工具（Python /tools/test，超时 130s）
 */
export const testAiTool = data => aiPost('/tools/test', data, { timeoutMs: AI_TIMEOUTS.toolTest })
