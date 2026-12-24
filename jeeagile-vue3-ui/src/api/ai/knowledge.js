import { postApi } from '@/utils/axios'
import { aiPost, AI_TIMEOUTS } from '@/utils/aiRequest'

/**
 * 分页查询 AI 知识库
 */
export const selectAiKnowledgePage = data => postApi('/ai/knowledge/page', data)

/**
 * 查询 AI 知识库下拉选项
 */
export const selectAiKnowledgeOptions = data => postApi('/ai/knowledge/options', data)

/**
 * 查看 AI 知识库详情
 */
export const detailAiKnowledge = data => postApi('/ai/knowledge/detail', data)

/**
 * 新增 AI 知识库
 */
export const addAiKnowledge = data => postApi('/ai/knowledge/add', data)

/**
 * 修改 AI 知识库
 */
export const updateAiKnowledge = data => postApi('/ai/knowledge/update', data)

/**
 * 删除 AI 知识库
 */
export const deleteAiKnowledge = data => postApi('/ai/knowledge/delete', data)

/**
 * 知识库检索测试（Python /knowledge/search，超时 60s）
 */
export const searchAiKnowledge = data => aiPost('/knowledge/search', data, { timeoutMs: AI_TIMEOUTS.knowledgeSearch })

/**
 * 删除知识库向量（Python /knowledge/vectors/delete）
 */
export const deleteAiKnowledgeVectors = data => aiPost('/knowledge/vectors/delete', data)
