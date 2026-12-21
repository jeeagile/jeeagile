/**
 * 图标全局注册
 * 1. PascalCase 原名（Search、ArrowLeft ...）
 * 2. 自动派生的 `el-icon-xxx-yyy` 名称（Search -> el-icon-search）
 * 3. LEGACY_ALIAS 中声明的别名映射
 */
import * as ElIcons from '@element-plus/icons-vue'

const LEGACY_ALIAS = {
  'el-icon-bank-card': 'CreditCard',
  'el-icon-c-scale-to-original': 'FullScreen',
  'el-icon-circle-plus-outline': 'CirclePlus',
  'el-icon-date': 'Calendar',
  'el-icon-edit-outline': 'EditPen',
  'el-icon-guide': 'Guide',
  'el-icon-mobile': 'Cellphone',
  'el-icon-open': 'FolderOpened',
  'el-icon-picture-outline': 'Picture',
  'el-icon-question': 'QuestionFilled',
  'el-icon-remove-outline': 'Remove',
  'el-icon-s-check': 'Finished',
  'el-icon-s-custom': 'UserFilled',
  'el-icon-s-data': 'DataLine',
  'el-icon-s-fold': 'Fold',
  'el-icon-s-operation': 'Operation',
  'el-icon-s-unfold': 'Expand',
  'el-icon-thumb': 'Pointer',
  'el-icon-time': 'Timer',
  'el-icon-turn-off': 'SwitchButton',
  'el-icon-upload2': 'UploadFilled'
}

function toKebab(name) {
  return 'el-icon-' + name
    .replace(/([A-Z]+)([A-Z][a-z])/g, '$1-$2')
    .replace(/([a-z0-9])([A-Z])/g, '$1-$2')
    .toLowerCase()
}

export default {
  install(app) {
    Object.entries(ElIcons).forEach(([name, component]) => {
      app.component(name, component)
      app.component(toKebab(name), component)
    })
    Object.entries(LEGACY_ALIAS).forEach(([legacy, name]) => {
      const component = ElIcons[name]
      if (component) app.component(legacy, component)
      else console.warn(`[icons] 未找到 Element Plus 图标: ${name}（旧名称 ${legacy}）`)
    })
  }
}
