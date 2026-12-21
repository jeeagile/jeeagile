import { h, resolveDynamicComponent, resolveDirective, withDirectives } from 'vue'
import Tinymce from '../tinymce'
import { deepClone } from '../utils/index'
import { normalizeDateFormat } from '@/utils/dateFormat'

const componentChild = {}
/**
 * 将./slots中的文件挂载到对象componentChild上
 * 文件名为key，对应JSON配置中的__config__.tag
 * 文件内容为value，解析JSON配置中的__slot__
 */
const slotsModules = import.meta.glob('./slots/*.jsx', { eager: true })
Object.keys(slotsModules).forEach(path => {
  const tag = path.replace(/^\.\/slots\/(.+)\.\w+$/, '$1')
  componentChild[tag] = slotsModules[path].default
})

// 表单配置中的内部属性，不需要渲染到组件标签上
const INNER_KEYS = ['__config__', '__slot__', '__methods__', 'nativeOn', 'directives']
// 日期类组件的格式属性，需转换历史配置中的令牌
const DATE_FORMAT_KEYS = ['format', 'value-format', 'valueFormat']

function toArray(content) {
  if (content === null || content === undefined) return []
  return Array.isArray(content) ? content : [content]
}

function toEventKey(event) {
  return 'on' + event.charAt(0).toUpperCase() + event.slice(1)
}

function vModel(props, config, vm) {
  props.modelValue = config.defaultValue
  props['onUpdate:modelValue'] = val => {
    vm.$emit('input', val)
    vm.$emit('update:modelValue', val)
  }
}

/**
 * 将字符串类型的事件配置（on: { click: 'methodName' }）转换为事件处理函数
 */
function emitEvents(onMap, props, vm) {
  Object.keys(onMap || {}).forEach(event => {
    const handler = onMap[event]
    props[toEventKey(event)] = typeof handler === 'string'
      ? (...args) => vm.$emit(handler, ...args)
      : handler
  })
}

function buildProps(confClone, props, vm) {
  Object.keys(confClone).forEach(key => {
    const val = confClone[key]
    if (INNER_KEYS.includes(key)) return
    if (key === '__vModel__') {
      vModel(props, confClone.__config__, vm)
    } else if (key === 'on') {
      emitEvents(val, props, vm)
    } else if (DATE_FORMAT_KEYS.includes(key) && typeof val === 'string') {
      props[key] = normalizeDateFormat(val)
    } else {
      props[key] = val
    }
  })
}

/**
 * slots文件夹中的文件返回 { 具名插槽名: 插槽函数 }，逐个挂到插槽对象上
 */
function buildSlots(confClone, slots, vm) {
  const childObjs = componentChild[confClone.__config__.tag]
  if (childObjs) {
    Object.keys(childObjs).forEach(key => {
      if (confClone.__slot__ && confClone.__slot__[key]) {
        const generated = childObjs[key](confClone, key) || {}
        Object.keys(generated).forEach(name => {
          if (name === 'default' && slots.default) {
            const inner = slots.default
            slots.default = () => [...inner(), ...toArray(generated.default())]
          } else {
            slots[name] = generated[name]
          }
        })
      }
    })
  }
  return slots
}

export default {
  name: 'BaseRender',
  // conf 之外的属性（事件监听）由 render 内部处理，不再透传到根节点，避免与 $emit 重复触发
  inheritAttrs: false,
  components: { Tinymce },
  props: {
    conf: {
      type: Object,
      required: true
    }
  },
  emits: ['input', 'update:modelValue'],
  render() {
    const confClone = deepClone(this.conf)
    const props = {}
    const slots = {}
    const directives = Array.isArray(confClone.directives) ? confClone.directives : []

    // 外部传入的默认插槽内容
    if (this.$slots.default) {
      slots.default = () => this.$slots.default()
    }

    // 如果slots文件夹存在与当前tag同名的文件，则执行文件中的代码
    buildSlots(confClone, slots, this)

    // 将json表单配置转化为render可以识别的props（含事件）
    buildProps(confClone, props, this)

    const hasSlot = Object.keys(slots).length > 0
    let vnode = h(resolveDynamicComponent(this.conf.__config__.tag), props, hasSlot ? slots : undefined)
    if (directives.length) {
      const resolved = directives
        .map(item => {
          const dir = resolveDirective(item.name)
          return dir ? [dir, item.value, item.arg, item.modifiers] : null
        })
        .filter(item => item !== null)
      if (resolved.length) {
        vnode = withDirectives(vnode, resolved)
      }
    }
    return vnode
  }
}
