<template>
  <div>
    <el-popover v-model:visible="cronPopover">
      <cron :cron-value="cronValue" @change="changeCron" @close="cronPopover=false"></cron>
      <template #reference><el-input @click="cronPopover=true" v-model="cronValue" placeholder="请输入定时策略"></el-input></template>
    </el-popover>
  </div>
</template>

<script>
  import Cron from './index.vue'

  export default {
    name: 'CronInput',
    emits: ['update:modelValue'],
    props: {
      modelValue: {
        type: String,
        default: '* * * * * ? *'
      }
    },
    components: {
      Cron
    },
    data() {
      return {
        cronPopover: false,
        cronValue: this.modelValue
      }
    },
    methods: {
      changeCron(val) {
        this.cronValue = val
        this.$emit('update:modelValue', this.cronValue)
      },
      setCron(newValue) {
        if (!newValue || newValue.trim().length < 11) {
          this.$message.error('格式错误')
          return
        }
        this.cronValue = newValue
      }
    },
    watch: {
      modelValue(val) {
        this.setCron(val)
      }
    },
    created() {
      this.setCron(this.modelValue)
      this.$emit('update:modelValue', this.cronValue)
    }
  }
</script>
