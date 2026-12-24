import { aiGet, aiPost } from '@/utils/aiRequest'

// 交互式表单可能触发大模型字段抽取/通用问答，需要较长的超时时间
const INTERACTIVE_TIMEOUT = 60000

/**
 * 查询交互式表单快捷入口列表
 */
export const listAiInteractiveForms = () => aiGet('/agent/interactive/forms')

/**
 * 发起交互任务（支持自然语言意图识别或显式 formCode）
 */
export const startAiInteractive = data => aiPost('/agent/interactive/start', data, { timeoutMs: INTERACTIVE_TIMEOUT })

/**
 * 提交表单/确认卡片（确认提交携带 idempotencyKey 保证幂等）
 */
export const respondAiInteractive = data => aiPost('/agent/interactive/respond', data, { timeoutMs: INTERACTIVE_TIMEOUT })

/**
 * 在当前交互任务中发送自然语言补充/修改/确认/取消指令
 */
export const messageAiInteractive = data => aiPost('/agent/interactive/message', data, { timeoutMs: INTERACTIVE_TIMEOUT })

/**
 * 确认阶段返回填写步骤
 */
export const reviseAiInteractive = data => aiPost('/agent/interactive/revise', data, { timeoutMs: INTERACTIVE_TIMEOUT })

/**
 * 取消当前交互任务
 */
export const cancelAiInteractive = data => aiPost('/agent/interactive/cancel', data, { timeoutMs: INTERACTIVE_TIMEOUT })

/**
 * 查询交互任务当前状态
 */
export const getAiInteractiveRun = runId => aiGet(`/agent/interactive/run/${runId}`)
