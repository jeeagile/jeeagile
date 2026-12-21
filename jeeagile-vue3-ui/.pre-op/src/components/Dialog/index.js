import { h, render, createVNode, reactive } from 'vue'
import { ElDialog } from 'element-plus'
import { getAppContext } from '@/utils/appInstance'

/**
  * 弹出层组件
 *
  * 用法：
 *   this.$dialog.show(title, component, options, params).then(data => ...)
 * options: { area: '450px' | ['800px', '600px'], offset: '100px', ... }
 * 弹窗内组件通过 this.observer.cancel(isSuccess, data) 关闭并回传数据
 */

const instances = new Set()

function resolveArea(area) {
  if (area == null) return { width: '600px', height: null }
  if (Array.isArray(area)) return { width: area[0] || '600px', height: area[1] || null }
  return { width: area, height: null }
}

const AgileDialog = {
  name: 'AgileDialog',
  props: {
    title: { type: String, default: '' },
    dialogOptions: { type: Object, default: () => ({}) },
    contentComponent: { type: [Object, Function], required: true },
    contentParams: { type: Object, default: () => ({}) },
    observer: { type: Object, required: true },
    model: { type: Object, required: true }
  },
  setup(props) {
    const { width, height } = resolveArea(props.dialogOptions.area)
    const top = props.dialogOptions.offset || '15vh'
    const bodyStyle = height ? { height: `calc(${height} - 110px)`, overflow: 'auto', padding: '10px 20px' } : {}

    // 兼容未声明 observer prop 的业务组件：直接写入实例上下文
    const setContentRef = (vm) => {
      if (vm && vm.$ && vm.$.ctx && vm.$.ctx.observer == null) {
        vm.$.ctx.observer = props.observer
      }
    }

    return () =>
      h(
        ElDialog,
        {
          modelValue: props.model.visible,
          'onUpdate:modelValue': (value) => {
            props.model.visible = value
            if (!value) props.observer.cancel(false)
          },
          title: props.title,
          width,
          top,
          appendToBody: true,
          closeOnClickModal: false,
          destroyOnClose: true,
          draggable: true
        },
        {
          default: () => [
            h('div', { style: bodyStyle }, [
              h(props.contentComponent, {
                ...props.contentParams,
                observer: props.observer,
                ref: setContentRef
              })
            ])
          ]
        }
      )
  }
}

class Dialog {
  /**
   * 关闭指定弹窗
   */
  static close(index) {
    const item = Array.from(instances)[index]
    if (item) item.observer.cancel(false)
  }

  /**
   * 关闭所有弹窗
   */
  static closeAll() {
    Array.from(instances).forEach((item) => item.observer.cancel(false))
  }

  /**
   * 打开弹窗
   * @param title 标题
   * @param component 内容组件
   * @param options 弹窗设置（area/offset）
   * @param params 内容组件参数
   */
  static show(title, component, options = {}, params = {}) {
    return new Promise((resolve, reject) => {
      const container = document.createElement('div')
      document.body.appendChild(container)
      const model = reactive({ visible: true })
      let settled = false

      const observer = {
        cancel(isSuccess = false, data = undefined) {
          if (settled) return
          settled = true
          if (isSuccess) resolve(data)
          else reject()
          model.visible = false
          setTimeout(() => {
            render(null, container)
            container.remove()
            instances.delete(record)
          }, 350)
        },
        index: Array.from(instances).length
      }
      const record = { observer, container }
      instances.add(record)

      const vnode = createVNode(AgileDialog, {
        title,
        dialogOptions: options,
        contentComponent: component,
        contentParams: params,
        observer,
        model
      })
      vnode.appContext = getAppContext()
      render(vnode, container)
    })
  }
}

export default Dialog
