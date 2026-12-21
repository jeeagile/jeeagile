import ECharts from 'vue-echarts'
import echarts from './echartsCore'
import VeLine from '@/components/Echarts/VeLine'

/**
 * echarts 图表组件全局注册
 * v-chart：通用图表组件，用法 <v-chart :option="option" autoresize />
 * ve-line：折线图组件，接收 { columns, rows } 数据与 extend 配置
 */
export default {
  install(app) {
    app.component('VChart', ECharts)
    app.component('v-chart', ECharts)
    app.component('VeLine', VeLine)
    app.component('ve-line', VeLine)
  }
}

export { echarts }
