import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import Cookies from 'js-cookie'
import 'normalize.css/normalize.css'

import App from './App.vue'
import router from './router'
import store from './store'
import { setAppInstance } from '@/utils/appInstance'

import '@/assets/styles/index.scss'
import '@/assets/styles/agile.scss'
import '@/assets/styles/process/index.scss'
import installSvgIcon from '@/assets/icons'

import 'bpmn-js/dist/assets/diagram-js.css'
import 'bpmn-js/dist/assets/bpmn-font/css/bpmn.css'
import 'bpmn-js/dist/assets/bpmn-font/css/bpmn-codes.css'
import 'bpmn-js/dist/assets/bpmn-font/css/bpmn-embedded.css'
import 'bpmn-js-token-simulation/assets/css/bpmn-js-token-simulation.css'
import 'diagram-js-minimap/assets/diagram-js-minimap.css'
import 'bpmn-js-bpmnlint/dist/assets/css/bpmn-js-bpmnlint.css'

import Pagination from '@/components/Pagination'
import RightToolbar from '@/components/RightToolbar'
import TreeSelect from '@/components/TreeSelect'
import ProcessDesigner from '@/components/ProcessDesigner/ProcessDesigner'
import ProcessView from '@/components/ProcessDesigner/ProcessView'
import InputNumberRange from '@/components/InputNumberRange'
import Dialog from '@/components/Dialog'

import Directive from '@/directive'
import installIcons from '@/plugins/icons'
import installEcharts from '@/plugins/echarts'
import installHighlight from '@/plugins/highlight'

import { getSysConfig, getSysConfigValue, getSysDictData, getSysDictDataList } from '@/api/system/common'
import { handleDictLabel, handleTree, resetForm, toCamelCase, getUuid, findTreeNodePath } from '@/utils/agile'

import { AgileBaseDict } from '@/components/AgileDict'
import * as StaticDictCommon from '@/components/AgileDict'
import * as StaticDictSystem from '@/components/AgileDict/system'
import * as StaticDictOnline from '@/components/AgileDict/online'
import * as StaticDictProcess from '@/components/AgileDict/process'
import * as StaticDictDrools from '@/components/AgileDict/drools'
import * as StaticDictAi from '@/components/AgileDict/ai'

const app = createApp(App)
setAppInstance(app)

const elSize = (size) => (size === 'medium' || size == null ? 'default' : size === 'mini' ? 'small' : size)

app.use(store)
app.use(router)
app.use(ElementPlus, { locale: zhCn, size: elSize(Cookies.get('size')) })
app.use(Directive)
app.use(installIcons)
app.use(installEcharts)
app.use(installHighlight)
installSvgIcon(app)

// 全局组件
app.component('Pagination', Pagination)
app.component('RightToolbar', RightToolbar)
app.component('TreeSelect', TreeSelect)
app.component('ProcessDesigner', ProcessDesigner)
app.component('ProcessView', ProcessView)
app.component('InputNumberRange', InputNumberRange)

// 全局方法
const globalProperties = app.config.globalProperties
globalProperties.resetForm = resetForm
globalProperties.handleTree = handleTree
globalProperties.handleDictLabel = handleDictLabel
globalProperties.getSysDictData = getSysDictData
globalProperties.getSysDictDataList = getSysDictDataList
globalProperties.getSysConfig = getSysConfig
globalProperties.getSysConfigValue = getSysConfigValue
globalProperties.uuid = getUuid
globalProperties.toCamelCase = toCamelCase
globalProperties.findTreeNodePath = findTreeNodePath
globalProperties.$dialog = Dialog

globalProperties.messageSuccess = function (message) {
  this.$message({ showClose: true, message: message, type: 'success' })
}

globalProperties.messageWarning = function (message) {
  this.$message({ showClose: true, message: message, type: 'warning' })
}

globalProperties.messageError = function (message) {
  this.$message({ showClose: true, message: message, type: 'error' })
}

globalProperties.messageInfo = function (message) {
  this.$message.info(message)
}

// 静态字典实例注册
;[StaticDictCommon, StaticDictSystem, StaticDictOnline, StaticDictProcess, StaticDictDrools, StaticDictAi].forEach((dictModule) => {
  Object.entries(dictModule).forEach(([name, value]) => {
    if (value instanceof AgileBaseDict) globalProperties[name] = value
  })
})

app.mount('#app')
