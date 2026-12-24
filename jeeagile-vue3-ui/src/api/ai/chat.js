import { postApi, getApi } from '@/utils/axios'
import { createAiSse as createSse } from '@/utils/sse'

/**
 * 查询会话列表
 */
export const selectAiChatSessionList = () => getApi('/ai/chat/session/list')

/**
 * 新增会话（{sessionTitle}）
 */
export const addAiChatSession = data => postApi('/ai/chat/session/add', data)

/**
 * 重命名会话（{id, sessionTitle}）
 */
export const renameAiChatSession = data => postApi('/ai/chat/session/rename', data)

/**
 * 删除会话（{id}）
 */
export const deleteAiChatSession = data => postApi('/ai/chat/session/delete', data)

/**
 * 查询会话消息列表（{sessionId, limit=50, beforeId?}）
 */
export const selectAiChatMessageList = data => getApi('/ai/chat/message/list', {
  limit: 50,
  ...data
})

/**
 * 消息反馈（{id, feedback}）
 */
export const feedbackAiChatMessage = data => postApi('/ai/chat/message/feedback', data)

/**
 * 删除消息（{id}）
 */
export const deleteAiChatMessage = data => postApi('/ai/chat/message/delete', data)

/**
 * 创建对话 SSE 连接（Python：/chat/stream）
 */
export const createAiSse = (path, options = {}) => createSse({ path, ...options })
