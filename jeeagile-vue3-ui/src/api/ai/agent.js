import { postApi } from '@/utils/axios'
import { aiPost, AI_TIMEOUTS } from '@/utils/aiRequest'

/**
 * 分页查询 AI 智能体
 */
export const selectAiAgentPage = data => postApi('/ai/agent/page', data)

/**
 * 查询 AI 智能体下拉选项
 */
export const selectAiAgentOptions = data => postApi('/ai/agent/options', data)

/**
 * 查看 AI 智能体详情
 */
export const detailAiAgent = data => postApi('/ai/agent/detail', data)

/**
 * 新增 AI 智能体
 */
export const addAiAgent = data => postApi('/ai/agent/add', data)

/**
 * 修改 AI 智能体
 */
export const updateAiAgent = data => postApi('/ai/agent/update', data)

/**
 * 删除 AI 智能体
 */
export const deleteAiAgent = data => postApi('/ai/agent/delete', data)

/**
 * 试运行智能体（Python /agent/invoke，超时 930s）
 */
export const invokeAiAgent = data => aiPost('/agent/invoke', data, { timeoutMs: AI_TIMEOUTS.chatSync })

/**
 * 校验智能体配置（Python /agent/validate）
 */
export const validateAiAgent = data => aiPost('/agent/validate', data)
