<template>
  <div class="code-editor-container" :style="{ width: toCss(width), height: toCss(height) }">
    <VAceEditor
      class="code-editor-main"
      :value="value"
      :lang="lang"
      :theme="theme"
      :options="mergedOptions"
      :readonly="readonly"
      @init="handleInit"
      @update:value="handleInput"
    />
  </div>
</template>

<script>
  /**
   * 代码编辑器
   * API：value / @input / @init / lang / theme / options / width / height
   */
  import { VAceEditor } from 'vue3-ace-editor'
  import './ace'

  export default {
    name: 'CodeEditor',
    components: { VAceEditor },
    props: {
      value: {
        type: String,
        default: ''
      },
      lang: {
        type: String,
        default: 'text'
      },
      theme: {
        type: String,
        default: 'chrome'
      },
      options: {
        type: Object,
        default: () => ({})
      },
      readonly: {
        type: Boolean,
        default: false
      },
      width: {
        type: [String, Number],
        default: '100%'
      },
      height: {
        type: [String, Number],
        default: '300px'
      }
    },
    emits: ['input', 'init'],
    computed: {
      mergedOptions() {
        return {
          enableBasicAutocompletion: true,
          enableSnippets: true,
          enableLiveAutocompletion: true,
          ...this.options
        }
      }
    },
    methods: {
      toCss(value) {
        return typeof value === 'number' ? `${value}px` : value
      },
      handleInit(editor) {
        this.$emit('init', editor)
      },
      handleInput(content) {
        this.$emit('input', content)
      }
    }
  }
</script>

<style lang="scss" scoped>
  .code-editor-container {
    position: relative;
    overflow: hidden;

    .code-editor-main {
      width: 100%;
      height: 100%;
    }
  }
</style>
