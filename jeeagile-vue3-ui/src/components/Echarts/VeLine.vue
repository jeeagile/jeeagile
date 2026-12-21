<template>
  <div ref="chartEl" class="ve-line" :style="chartStyle"></div>
</template>

<script>
  import { markRaw } from 'vue'
  import echarts from '@/plugins/echartsCore'

  /**
   * 折线图组件
   * data: { columns: ['维度', '指标1', ...], rows: [{ ... }] }
   * extend: echarts option 的覆盖配置，series 支持对象（作用于全部系列）或数组
   */
  export default {
    name: 'VeLine',

    props: {
      data: {
        type: Object,
        default: () => ({ columns: [], rows: [] })
      },
      extend: {
        type: Object,
        default: () => ({})
      },
      height: {
        type: [String, Number],
        default: '300px'
      },
      width: {
        type: [String, Number],
        default: '100%'
      }
    },

    emits: ['ready', 'changed'],

    data() {
      return {
        // markRaw 避免 echarts 实例被响应式代理
        chart: null
      }
    },

    computed: {
      chartStyle() {
        return { height: this.toCss(this.height), width: this.toCss(this.width) }
      },
      /** 供外部以 $refs.xxx.echarts 的方式访问底层 echarts 实例 */
      echarts() {
        return this.chart
      },
      option() {
        return this.buildOption()
      }
    },

    watch: {
      option: {
        deep: true,
        handler(value) {
          if (this.chart) {
            this.chart.setOption(value, true)
            this.$emit('changed', value)
          }
        }
      }
    },

    mounted() {
      this.chart = markRaw(echarts.init(this.$refs.chartEl))
      this.chart.setOption(this.option, true)
      this.$emit('ready', this.chart)
      this.$_resizeHandler = () => this.resize()
      window.addEventListener('resize', this.$_resizeHandler)
    },

    beforeUnmount() {
      window.removeEventListener('resize', this.$_resizeHandler)
      if (this.chart) {
        this.chart.dispose()
        this.chart = null
      }
    },

    methods: {
      toCss(value) {
        return typeof value === 'number' ? `${value}px` : value
      },

      resize() {
        if (this.chart) this.chart.resize()
      },

      buildOption() {
        const columns = (this.data && this.data.columns) || []
        const rows = (this.data && this.data.rows) || []
        const dimension = columns[0]
        const measures = columns.slice(1)
        const option = {
          tooltip: { trigger: 'axis' },
          legend: { show: measures.length > 1, data: measures },
          grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
          xAxis: { type: 'category', boundaryGap: false, data: rows.map((row) => row[dimension]) },
          yAxis: { type: 'value' },
          series: measures.map((name) => ({
            name: name,
            type: 'line',
            data: rows.map((row) => row[name])
          }))
        }
        return this.mergeExtend(option, this.extend)
      },

      /** extend：同名 key 深合并，series 为对象时应用到每个系列 */
      mergeExtend(option, extend) {
        if (!extend || typeof extend !== 'object') return option
        Object.keys(extend).forEach((key) => {
          if (key === 'series') {
            const seriesExtend = extend.series
            if (Array.isArray(seriesExtend)) {
              seriesExtend.forEach((item, index) => {
                if (option.series[index]) {
                  option.series[index] = this.deepMerge(option.series[index], item)
                }
              })
            } else {
              option.series = option.series.map((item) => this.deepMerge(item, seriesExtend))
            }
          } else if (Array.isArray(extend[key])) {
            option[key] = extend[key]
          } else {
            option[key] = this.deepMerge(option[key] || {}, extend[key])
          }
        })
        return option
      },

      deepMerge(target, source) {
        if (!source || typeof source !== 'object') return target
        const result = { ...target }
        Object.keys(source).forEach((key) => {
          const value = source[key]
          if (value && typeof value === 'object' && !Array.isArray(value)) {
            result[key] = this.deepMerge(result[key] || {}, value)
          } else {
            result[key] = value
          }
        })
        return result
      }
    }
  }
</script>

<style scoped>
  .ve-line {
    display: inline-block;
    position: relative;
  }
</style>
