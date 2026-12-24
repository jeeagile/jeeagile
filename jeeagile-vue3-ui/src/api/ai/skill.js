import { postApi } from '@/utils/axios'

/**
 * 分页查询 AI 技能
 */
export const selectAiSkillPage = data => postApi('/ai/skill/page', data)

/**
 * 查询 AI 技能下拉选项
 */
export const selectAiSkillOptions = data => postApi('/ai/skill/options', data)

/**
 * 查看 AI 技能详情
 */
export const detailAiSkill = data => postApi('/ai/skill/detail', data)

/**
 * 新增 AI 技能
 */
export const addAiSkill = data => postApi('/ai/skill/add', data)

/**
 * 修改 AI 技能
 */
export const updateAiSkill = data => postApi('/ai/skill/update', data)

/**
 * 删除 AI 技能
 */
export const deleteAiSkill = data => postApi('/ai/skill/delete', data)
