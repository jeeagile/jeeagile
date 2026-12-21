<template>
  <el-config-provider :locale="zhCn" :size="elSize">
    <div id="app">
      <router-view/>
    </div>
  </el-config-provider>
</template>

<script>
  import { ElConfigProvider } from 'element-plus'
  import zhCnLocale from 'element-plus/es/locale/lang/zh-cn'

  export default {
    name: 'App',
    components: { ElConfigProvider },
    data() {
      return {
        zhCn: zhCnLocale
      }
    },
    computed: {
      /** 全局组件尺寸，由 SizeSelect 写入 store（app/size） */
      elSize() {
        return this.$store.getters.size || 'default'
      }
    }
  }
</script>
