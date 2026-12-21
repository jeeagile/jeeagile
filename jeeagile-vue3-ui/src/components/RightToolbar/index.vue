<template>
  <div class="top-right-btn">
    <el-row>
      <el-tooltip class="item" effect="dark" :content="showSearch ? '隐藏搜索' : '显示搜索'" placement="top">
        <el-button size="small" circle icon="el-icon-search" @click="toggleSearch()"/>
      </el-tooltip>
      <el-tooltip class="item" effect="dark" content="刷新" placement="top">
        <el-button size="small" circle icon="el-icon-refresh" @click="refresh()"/>
      </el-tooltip>
    </el-row>
  </div>
</template>
<script>
  export default {
    name: 'RightToolbar',
    emits: ['update:showSearch', 'queryTable'],
    data() {
      return {}
    },
    props: {
      showSearch: {
        type: Boolean,
        default: true
      }
    },

    methods: {
      toggleSearch() {
        this.$emit('update:showSearch', !this.showSearch)
      },
      // 刷新
      refresh() {
        this.$emit('queryTable')
      }
    }
  }
</script>
