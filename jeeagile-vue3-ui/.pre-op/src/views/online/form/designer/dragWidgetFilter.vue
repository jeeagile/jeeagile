<script>
  import { h, resolveComponent } from 'vue'
  import Draggable from 'vuedraggable'

  export default {
    name: 'DragWidgetFilter',
    components: {
      Draggable
    },
    props: {
      // 传入 list 时查询条件行渲染为可拖拽容器，否则仅作为普通布局容器
      list: {
        type: Array,
        default: null
      },
      itemKey: {
        type: [String, Function],
        default: 'id'
      }
    },
    render() {
      const ElRow = resolveComponent('el-row')
      const ElCol = resolveComponent('el-col')
      let filterRow
      if (this.list) {
        // item 插槽需返回单个元素 vnode，这里直接转发父级的 item 插槽函数
        filterRow = h(Draggable, {
          class: 'flex-box',
          list: this.list,
          itemKey: this.itemKey,
          group: 'componentsGroup',
          draggable: '.draggable-item'
        }, {
          item: slotProps => (this.$slots.item ? this.$slots.item(slotProps) : [])
        })
      } else {
        filterRow = h('div', { class: 'flex-box' }, this.$slots.default ? this.$slots.default() : [])
      }
      const renderSlot = name => (this.$slots[name] ? this.$slots[name]() : [])
      return h('div', [
        h(ElRow, null, { default: () => [filterRow] }),
        h(ElRow, null, {
          default: () => [
            h(ElCol, { span: 12, align: 'left' }, { default: () => renderSlot('operator') }),
            h(ElCol, { span: 12, align: 'right' }, { default: () => renderSlot('search') })
          ]
        })
      ])
    }
  }
</script>

<style scoped>
  .flex-box {
    display: flex;
    flex-wrap: wrap;
  }
</style>
