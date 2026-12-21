<script lang="jsx">
import draggable from 'vuedraggable'
import render from '../render/render'

function getListeners(vm) {
  const listeners = {}
  Object.keys(vm.$attrs).forEach(key => {
    const value = vm.$attrs[key]
    if (key.startsWith('on') && typeof value === 'function') {
      listeners[key.charAt(2).toLowerCase() + key.slice(3)] = value
    }
  })
  return listeners
}

/**
 * 拖拽列表项的唯一标识，取组件配置中的唯一字段
 */
function itemKey(element) {
  const config = (element && element.__config__) || {}
  return config.formId || config.renderKey || config.tag
}

const components = {
  itemBtns(h, currentItem, index, list) {
    const { copyItem, deleteItem } = getListeners(this)
    return [
      <span class="drawing-item-copy" title="复制" onClick={event => {
        copyItem(currentItem, list); event.stopPropagation()
      }}>
        <el-icon><el-icon-copy-document /></el-icon>
      </span>,
      <span class="drawing-item-delete" title="删除" onClick={event => {
        deleteItem(index, list); event.stopPropagation()
      }}>
        <el-icon><el-icon-delete /></el-icon>
      </span>
    ]
  }
}

const layouts = {
  colFormItem(h, currentItem, index, list) {
    const { activeItem } = getListeners(this)
    const config = currentItem.__config__
    const child = renderChildren.apply(this, arguments)
    let className = this.activeId === config.formId ? 'drawing-item active-from-item' : 'drawing-item'
    if (this.formConf.unFocusedComponentBorder) className += ' unfocus-bordered'
    let labelWidth = config.labelWidth ? `${config.labelWidth}px` : null
    if (config.showLabel === false) labelWidth = '0'
    return (
      <el-col span={config.span} class={className}
        onClick={event => { activeItem(currentItem); event.stopPropagation() }}>
        <el-form-item label-width={labelWidth}
          label={config.showLabel ? config.label : ''} required={config.required}>
          <render key={config.renderKey} conf={currentItem} onInput={event => {
            config.defaultValue = event
          }}>
            {child}
          </render>
        </el-form-item>
        {components.itemBtns.apply(this, arguments)}
      </el-col>
    )
  },
  rowFormItem(h, currentItem, index, list) {
    const { activeItem } = getListeners(this)
    const config = currentItem.__config__
    const className = this.activeId === config.formId
      ? 'drawing-row-item active-from-item'
      : 'drawing-row-item'
    const children = config.children || []
    const isFlex = currentItem.type === 'flex'
    const dragWrapper = (
      <draggable
        list={children}
        item-key={itemKey}
        animation={340}
        group="componentsGroup"
        class="drag-wrapper"
        tag={isFlex ? 'el-row' : 'div'}
        componentData={isFlex ? { justify: currentItem.justify, align: currentItem.align } : null}
        v-slots={{
          item: ({ element, index: i }) => [renderItem.call(this, h, element, i, children)]
        }}
      />
    )
    return (
      <el-col span={config.span}>
        <el-row gutter={config.gutter} class={className}
          onClick={event => { activeItem(currentItem); event.stopPropagation() }}>
          <span class="component-name">{config.componentName}</span>
          {dragWrapper}
          {components.itemBtns.apply(this, arguments)}
        </el-row>
      </el-col>
    )
  },
  raw(h, currentItem, index, list) {
    const config = currentItem.__config__
    const child = renderChildren.apply(this, arguments)
    return <render key={config.renderKey} conf={currentItem} onInput={event => {
      config.defaultValue = event
    }}>
      {child}
    </render>
  }
}

function renderItem(h, currentItem, index, list) {
  const layout = layouts[currentItem.__config__.layout]
  if (layout) {
    return layout.call(this, h, currentItem, index, list)
  }
  return layoutIsNotFound.call(this)
}

function renderChildren(h, currentItem, index, list) {
  const config = currentItem.__config__
  if (!Array.isArray(config.children)) return null
  return config.children.map((el, i) => renderItem.call(this, h, el, i, config.children))
}

function layoutIsNotFound() {
  throw new Error(`没有与${this.currentItem.__config__.layout}匹配的layout`)
}

export default {
  name: 'DraggableItem',
  inheritAttrs: false,
  components: {
    render,
    draggable
  },
  props: [
    'currentItem',
    'index',
    'drawingList',
    'activeId',
    'formConf'
  ],
  render(h) {
    const layout = layouts[this.currentItem.__config__.layout]

    if (layout) {
      return layout.call(this, h, this.currentItem, this.index, this.drawingList)
    }
    return layoutIsNotFound.call(this)
  }
}
</script>
