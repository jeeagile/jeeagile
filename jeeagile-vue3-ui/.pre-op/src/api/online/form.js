import { postApi } from '@/utils/axios'

/**
 * 查询表单列表
 */
export const selectOnlineFormPage = data => postApi('/online/form/page', data)

/**
 * 查看表单配置
 */
export const detailOnlineForm = formId => postApi('/online/form/detail', formId)

/**
 * 新增表单配置
 */
export const addOnlineForm = data => postApi('/online/form/add', data)

/**
 * 修改表单配置
 */
export const updateOnlineForm = data => postApi('/online/form/update', data)

/**
 * 删除表单配置
 */
export const deleteOnlineForm = data => postApi('/online/form/delete', data)

/**
 * 修改发布状态
 */
export const publishOnlineForm = data => postApi('/online/form/publish', data)

/**
 * 修改表单状态
 */
export const changeOnlineFormStatus = data => postApi('/online/form/changeStatus', data)

/**
 * 加载表单
 */
export const renderOnlineFormPage = data => postApi('/online/form/render', data)

/**
 * 表单页面列表
 */
export const selectOnlineFormPageList = data => postApi('/online/form/selectOnlineFormPageList', data)

/**
 * 查询在线流程表单
 */
export const selectOnlineProcessFormList = data => postApi('/online/form/selectOnlineProcessFormList', data)

/**
 * 导出在线表单
 */
export const exportOnlineForm = data => postApi('/online/form/export', data, { responseType: 'blob' })
