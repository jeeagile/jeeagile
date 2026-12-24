import { postApi, getApi } from '@/utils/axios'
import { aiPost } from '@/utils/aiRequest'

/**
 * 分页查询 AI 文档
 */
export const selectAiDocumentPage = data => postApi('/ai/document/page', data)

/**
 * 查看 AI 文档详情
 */
export const detailAiDocument = id => getApi(`/ai/document/${id}`)

/**
 * 分页查询 AI 文档分片
 */
export const selectAiDocumentChunkPage = data => postApi('/ai/document/chunks', data)

/**
 * 上传 AI 文档（提交 FormData）
 * axios 全局默认 Content-Type 为 JSON，会将 FormData 序列化为 JSON 字符串；
 * 此处覆写 transformRequest 并清除 Content-Type，保持 FormData 原样提交，
 * 由浏览器自动生成 multipart/form-data 的 boundary
 */
export const uploadAiDocument = data => postApi('/ai/document/upload', data, {
  transformRequest: [payload => payload],
  headers: { 'Content-Type': false }
})

/**
 * 重新解析 AI 文档
 */
export const retryAiDocument = id => postApi(`/ai/document/${id}/retry`)

/**
 * 删除 AI 文档
 */
export const deleteAiDocument = id => postApi('/ai/document/delete', id)

/**
 * 触发文档解析入库（Python /knowledge/documents/ingest）
 */
export const triggerAiDocumentIngest = data => aiPost('/knowledge/documents/ingest', data)

/**
 * 删除文档向量（Python /knowledge/vectors/delete）
 */
export const deleteAiDocumentVectors = data => aiPost('/knowledge/vectors/delete', data)
