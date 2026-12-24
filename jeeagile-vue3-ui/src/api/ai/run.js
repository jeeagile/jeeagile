import { postApi, getApi } from '@/utils/axios'

/**
 * 分页查询 AI 工作流执行日志
 */
export const selectAiRunPage = data => postApi('/ai/run/page', data)

/**
 * 查看 AI 工作流执行日志详情
 */
export const detailAiRun = runId => getApi(`/ai/run/${runId}`)

/**
 * 查询 AI 工作流执行节点日志
 */
export const selectAiRunNodeList = runId => getApi(`/ai/run/${runId}/nodes`)
