import { postApi, getApi } from '@/utils/axios'
import { aiGet, aiPost } from '@/utils/aiRequest'

/**
 * 分页查询 AI 工作流
 */
export const selectAiWorkflowPage = data => postApi('/ai/workflow/page', data)

/**
 * 查询 AI 工作流下拉选项
 */
export const selectAiWorkflowOptions = data => postApi('/ai/workflow/options', data)

/**
 * 查看 AI 工作流详情
 */
export const detailAiWorkflow = data => postApi('/ai/workflow/detail', data)

/**
 * 新增 AI 工作流
 */
export const addAiWorkflow = data => postApi('/ai/workflow/add', data)

/**
 * 修改 AI 工作流
 */
export const updateAiWorkflow = data => postApi('/ai/workflow/update', data)

/**
 * 删除 AI 工作流
 */
export const deleteAiWorkflow = data => postApi('/ai/workflow/delete', data)

/**
 * 获取工作流草稿（GET /ai/workflow/{id}/draft）
 */
export const getAiWorkflowDraft = id => getApi(`/ai/workflow/${id}/draft`)

/**
 * 保存工作流草稿（POST /ai/workflow/{id}/draft）
 */
export const saveAiWorkflowDraft = (id, data) => postApi(`/ai/workflow/${id}/draft`, data)

/**
 * 保存工作流画布布局（POST /ai/workflow/{id}/layout）
 */
export const saveAiWorkflowLayout = (id, data) => postApi(`/ai/workflow/${id}/layout`, data)

/**
 * 发布工作流（POST /ai/workflow/{id}/release）
 */
export const releaseAiWorkflow = id => postApi(`/ai/workflow/${id}/release`)

/**
 * 获取工作流节点类型（Python /workflow/nodeTypes）
 */
export const getAiWorkflowNodeTypes = () => aiGet('/workflow/nodeTypes')

/**
 * 解析工作流 YAML（Python /workflow/parse）
 */
export const parseAiWorkflowYaml = data => aiPost('/workflow/parse', data)

/**
 * 工作流画布转 YAML（Python /workflow/flowToYaml）
 */
export const flowAiWorkflowToYaml = data => aiPost('/workflow/flowToYaml', data)

/**
 * 校验工作流 YAML（Python /workflow/validate）
 */
export const validateAiWorkflow = data => aiPost('/workflow/validate', data)

/**
 * 异步运行工作流（Python /workflow/run，立即返回 runId）
 */
export const runAiWorkflow = data => aiPost('/workflow/run', data)

/**
 * 查询工作流运行结果（Python /workflow/run/{runId}）
 */
export const getAiWorkflowRun = runId => aiGet(`/workflow/run/${runId}`)

/**
 * 取消工作流运行（Python /workflow/run/{runId}/cancel）
 */
export const cancelAiWorkflowRun = runId => aiPost(`/workflow/run/${runId}/cancel`)
