<script>
  /**
   * 数字滚动组件
   * API：startVal / endVal / decimals / duration(毫秒) / prefix / suffix / separator / autoplay
   */
  import CountUp from 'vue-countup-v3'

  export default {
    name: 'CountTo',
    components: { CountUp },
    props: {
      startVal: {
        type: [Number, String],
        default: 0
      },
      endVal: {
        type: [Number, String],
        required: true
      },
      decimals: {
        type: Number,
        default: 0
      },
      // 动画时长，单位毫秒
      duration: {
        type: Number,
        default: 2000
      },
      prefix: {
        type: String,
        default: ''
      },
      suffix: {
        type: String,
        default: ''
      },
      separator: {
        type: String,
        default: ','
      },
      autoplay: {
        type: Boolean,
        default: true
      },
      useEasing: {
        type: Boolean,
        default: true
      },
      useGrouping: {
        type: Boolean,
        default: true
      }
    },
    emits: ['mountedCallback', 'callback'],
    computed: {
      countDuration() {
        // vue-countup-v3 的 duration 以秒为单位
        return this.duration / 1000
      },
      countOptions() {
        return {
          prefix: this.prefix,
          suffix: this.suffix,
          separator: this.separator,
          useEasing: this.useEasing,
          useGrouping: this.useGrouping,
          onCompleteCallback: () => this.$emit('callback')
        }
      }
    },
    mounted() {
      this.$emit('mountedCallback')
    }
  }
</script>

<template>
  <count-up
    ref="counter"
    :start-val="startVal"
    :end-val="endVal"
    :duration="countDuration"
    :decimal-places="decimals"
    :autoplay="autoplay"
    :options="countOptions"
  />
</template>
