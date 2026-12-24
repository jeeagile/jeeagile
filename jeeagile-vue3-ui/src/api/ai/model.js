import { postApi } from '@/utils/axios'
import { aiPost, AI_TIMEOUTS } from '@/utils/aiRequest'

/**
 * 分页查询 AI 模型
 */
export const selectAiModelPage = data => postApi('/ai/model/page', data)

/**
 * 查询 AI 模型下拉选项（支持 modelType 过滤）
 */
export const selectAiModelOptions = data => postApi('/ai/model/options', data)

/**
 * 查看 AI 模型详情
 */
export const detailAiModel = data => postApi('/ai/model/detail', data)

/**
 * 新增 AI 模型
 */
export const addAiModel = data => postApi('/ai/model/add', data)

/**
 * 修改 AI 模型
 */
export const updateAiModel = data => postApi('/ai/model/update', data)

/**
 * 删除 AI 模型
 */
export const deleteAiModel = data => postApi('/ai/model/delete', data)

/**
 * 设为默认模型
 */
export const setDefaultAiModel = id => postApi(`/ai/model/${id}/setDefault`)

/**
 * 测试模型连接（Python /llm/test，超时 300s）
 */
export const testAiModel = data => aiPost('/llm/test', data, { timeoutMs: AI_TIMEOUTS.llmTest })
