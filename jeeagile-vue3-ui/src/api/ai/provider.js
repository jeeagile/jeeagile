import { postApi } from '@/utils/axios'

/**
 * 分页查询 AI 模型供应商
 */
export const selectAiProviderPage = data => postApi('/ai/provider/page', data)

/**
 * 查询 AI 模型供应商列表
 */
export const selectAiProviderList = data => postApi('/ai/provider/list', data)

/**
 * 查询 AI 模型供应商下拉选项
 */
export const selectAiProviderOptions = data => postApi('/ai/provider/options', data)

/**
 * 查看 AI 模型供应商详情
 */
export const detailAiProvider = data => postApi('/ai/provider/detail', data)

/**
 * 新增 AI 模型供应商
 */
export const addAiProvider = data => postApi('/ai/provider/add', data)

/**
 * 修改 AI 模型供应商
 */
export const updateAiProvider = data => postApi('/ai/provider/update', data)

/**
 * 删除 AI 模型供应商
 */
export const deleteAiProvider = data => postApi('/ai/provider/delete', data)
