import { h } from 'vue'
import hljs from 'highlight.js/lib/core'
import xml from 'highlight.js/lib/languages/xml'
import json from 'highlight.js/lib/languages/json'
import javascript from 'highlight.js/lib/languages/javascript'
import 'highlight.js/styles/atom-one-dark-reasonable.css'

/**
 * 代码高亮组件，用法 <highlightjs :language="previewType" :code="previewCode"/>
 */
hljs.registerLanguage('xml', xml)
hljs.registerLanguage('json', json)
hljs.registerLanguage('javascript', javascript)

const Highlightjs = {
  name: 'Highlightjs',
  props: {
    language: {
      type: String,
      default: ''
    },
    code: {
      type: String,
      default: ''
    }
  },
  computed: {
    highlighted() {
      const value = this.code == null ? '' : String(this.code)
      if (this.language && hljs.getLanguage(this.language)) {
        return hljs.highlight(value, { language: this.language, ignoreIllegals: true }).value
      }
      // 未注册的语言直接转义输出
      return value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    }
  },
  render() {
    return h('pre', { class: 'hljs' }, [
      h('code', { class: `hljs language-${this.language}`, innerHTML: this.highlighted })
    ])
  }
}

export default {
  install(app) {
    app.component('Highlightjs', Highlightjs)
    app.component('highlightjs', Highlightjs)
  }
}

export { hljs, Highlightjs }
