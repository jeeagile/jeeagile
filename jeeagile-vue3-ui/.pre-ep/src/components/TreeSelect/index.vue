<template>
  <el-tree-select
    v-model="innerValue"
    :data="treeData"
    :props="treeProps"
    node-key="value"
    :placeholder="placeholder"
    :multiple="multiple"
    :show-checkbox="multiple"
    :check-strictly="!multiple"
    :clearable="clearable"
    :disabled="disabled"
    :filterable="filterable"
    :render-after-expand="false"
    v-bind="$attrs"
  >
    <template #default="{ data }">
      <span>{{ data.label }}{{ showCount && data.children ? '（' + data.children.length + '）' : '' }}</span>
    </template>
  </el-tree-select>
</template>

<script>
  /**
   * 树形下拉选择器
   * API：v-model / options / normalizer / show-count / placeholder
   */
  export default {
    name: 'TreeSelect',
    inheritAttrs: false,
    props: {
      modelValue: {
        type: [Number, String, Array, Object],
        default: undefined
      },
      // 原始树数据
      options: {
        type: Array,
        default: () => []
      },
      // 节点字段映射，返回 { id, label, children }
      normalizer: {
        type: Function,
        default: null
      },
      // 是否在标签后显示子节点数量
      showCount: {
        type: Boolean,
        default: false
      },
      placeholder: {
        type: String,
        default: '请选择'
      },
      multiple: {
        type: Boolean,
        default: false
      },
      clearable: {
        type: Boolean,
        default: true
      },
      disabled: {
        type: Boolean,
        default: false
      },
      filterable: {
        type: Boolean,
        default: true
      }
    },
    emits: ['update:modelValue'],
    computed: {
      innerValue: {
        get() {
          return this.modelValue
        },
        set(value) {
          this.$emit('update:modelValue', value)
        }
      },
      treeProps() {
        return { label: 'label', children: 'children' }
      },
      treeData() {
        return this.formatNodes(this.options)
      }
    },
    methods: {
      formatNodes(nodeList) {
        if (!Array.isArray(nodeList)) return []
        return nodeList.map((node) => {
          const item = this.normalizer ? this.normalizer(node) : node
          const children = item && item.children ? this.formatNodes(item.children) : null
          return {
            value: item.id,
            label: item.label,
            children: children && children.length ? children : undefined
          }
        })
      }
    }
  }
</script>
