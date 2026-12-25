<template>
  <el-dropdown trigger="click" @command="handleSetSize">
    <div class="size-select-trigger">
      <svg-icon class-name="size-icon" icon-class="size"/>
    </div>
    <template #dropdown><el-dropdown-menu>
      <el-dropdown-item v-for="item of sizeOptions" :key="item.value" :disabled="size===item.value" :command="item.value">
        {{ item.label }}
      </el-dropdown-item>
    </el-dropdown-menu></template>
  </el-dropdown>
</template>

<script>
  export default {
    data() {
      return {
        sizeOptions: [
          { label: 'Default', value: 'default' },
          { label: 'Small', value: 'small' },
          { label: 'Large', value: 'large' }
        ]
      }
    },
    computed: {
      size() {
        return this.$store.getters.size
      }
    },
    methods: {
      handleSetSize(size) {
        // 全局尺寸由 App.vue 的 el-config-provider 统一控制
        this.$store.dispatch('app/setSize', size)
        this.refreshView()
        this.$message({
          message: 'Switch Size Success',
          type: 'success'
        })
      },
      refreshView() {
        this.$store.dispatch('tagsView/delAllCachedViews', this.$route)

        const { fullPath } = this.$route

        this.$nextTick(() => {
          this.$router.replace({
            path: '/Redirect' + fullPath
          }).catch(() => {})
        })
      }
    }

  }
</script>

<style scoped>
  .size-select-trigger {
    display: flex;
    align-items: center;
    height: 100%;
  }
</style>
