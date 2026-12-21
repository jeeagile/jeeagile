import { AgileBaseDict } from './index'

export const ProcessDeploymentStatus = new AgileBaseDict('发布状态', [
  {
    value: '1',
    label: '已发布',
    symbol: 'PUBLISHED'
  },
  {
    value: '2',
    label: '未发布',
    symbol: 'UNPUBLISHED'
  }
])
export const ProcessOrderStatus = new AgileBaseDict('工单状态', [
  {
    value: '01',
    label: '已提交',
    symbol: 'SUBMITTED'
  },
  {
    value: '02',
    label: '审批中',
    symbol: 'APPROVAL'
  },
  {
    value: '03',
    label: '已拒绝',
    symbol: 'REJECTED'
  },
  {
    value: '04',
    label: '已完成',
    symbol: 'FINISHED'
  },
  {
    value: '05',
    label: '已终止',
    symbol: 'STOPPED'
  },
  {
    value: '06',
    label: '已撤销',
    symbol: 'CANCEL'
  }
])
export const ProcessFormType = new AgileBaseDict('表单类型', [
  {
    value: '01',
    label: '流程表单',
    symbol: 'PROCESS_FORM'
  },
  {
    value: '02',
    label: '业务表单',
    symbol: 'BUSINESS_FORM'
  },
  {
    value: '03',
    label: '在线表单',
    symbol: 'ONLINE_FORM'
  }
])
