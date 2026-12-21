<template>
  <el-form-item :label="widgetConfig.showName" :prop="widgetConfig.variableName">
    <el-input v-if="widgetConfig.widgetType === OnlineWidgetType.Input"
              class="filter-item" clearable
              :type="widgetConfig.type"
              :autosize="{minRows: widgetConfig.minRows || 1, maxRows: widgetConfig.maxRows || 1}"
              :disabled="widgetConfig.disabled"
              :model-value="modelValue" @update:model-value="handlerWidgetInput"
              :placeholder="widgetConfig.placeholder"
    />
    <el-input-number v-if="widgetConfig.widgetType === OnlineWidgetType.NumberInput"
                     class="filter-item" clearable
                     :disabled="widgetConfig.disabled"
                     :min="widgetConfig.min"
                     :max="widgetConfig.max"
                     :step="widgetConfig.step"
                     :precision="widgetConfig.precision"
                     :controls="widgetConfig.controlVisible === 1"
                     :controls-position="widgetConfig.controlPosition === 1 ? 'right' : undefined"
                     :model-value="modelValue" @update:model-value="handlerWidgetInput"
                     :placeholder="widgetConfig.placeholder"
    />
    <el-select v-if="widgetConfig.widgetType === OnlineWidgetType.Select"
               class="filter-item" clearable filterable
               :disabled="widgetConfig.disabled"
               :model-value="modelValue" @update:model-value="handlerWidgetInput"
               :placeholder="widgetConfig.placeholder"
               :loading="dropdownWidget.loading"
               @visible-change="dropdownWidget.onVisibleChange"
               @change="handlerWidgetChange"
    >
      <el-option v-for="item in dropdownWidget.dropdownList" :key="item.dictValue" :value="item.dictValue" :label="item.dictLabel"/>
    </el-select>
    <el-cascader v-if="widgetConfig.widgetType === OnlineWidgetType.Cascader"
                 class="filter-item" filterable
                 :options="dropdownWidget.dropdownList"
                 :model-value="cascaderValue" @update:model-value="handlerWidgetInput"
                 :clearable="true" :show-all-levels="false"
                 :placeholder="widgetConfig.placeholder"
                 :props="{value: 'id', label: 'name', checkStrictly: true}"
                 @visible-change="(isShow) => dropdownWidget.onVisibleChange(isShow).catch(e => {})"
                 @change="handlerWidgetChange"
    />
    <el-date-picker v-if="widgetConfig.widgetType === OnlineWidgetType.DateRange"
                    class="filter-item" :model-value="modelValue" @update:model-value="handlerWidgetInput"
                    :clearable="true" :allowTypes="['day']" align="left"
                    range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期"
                    format="YYYY-MM-DD" value-format="YYYY-MM-DD HH:mm:ss"
    />
    <input-number-range v-if="widgetConfig.widgetType === OnlineWidgetType.NumberRange"
                        class="filter-item" :model-value="modelValue" @update:model-value="handlerWidgetInput"
                        :clearable="true" startPlaceholder="最小值" endPlaceholder="最大值"/>
  </el-form-item>
</template>

<script>
  import { DropdownWidget } from '../util/widget'
  import { getOnlineDictData } from '../util'

  export default {
    name: 'CustomFilterWidget',
    emits: ['update:modelValue', 'change'],
    props: {
      widgetConfig: {
        type: Object,
        required: true
      },
      dictList: {
        type: Object,
        default: () => {
        }
      },
      modelValue: {
        type: [String, Number, Date, Object, Array]
      },
      dropdownParam: {
        type: Function
      }
    },
    inject: ['preview'],
    data() {
      return {
        cascaderValue: [],
        dropdownWidget: (this.widgetConfig.widgetType === this.OnlineWidgetType.Select || this.widgetConfig.widgetType === this.OnlineWidgetType.Cascader)
          ? new DropdownWidget(this.loadDropdownData, this.widgetConfig.widgetType === this.OnlineWidgetType.Cascader) : undefined
      }
    },
    methods: {
      reset() {
        this.handlerWidgetInput(undefined)
        this.cascaderValue = []
        if (this.dropdownWidget) this.dropdownWidget.dirty = true
      },
      handlerWidgetInput(value) {
        if (this.widgetConfig.widgetType === this.OnlineWidgetType.Cascader) {
          if (Array.isArray(value) && value.length > 0) {
            this.cascaderValue = value
            this.$emit('update:modelValue', value[value.length - 1], this.widgetConfig)
          } else {
            this.$emit('update:modelValue', undefined, this.widgetConfig)
          }
        } else {
          this.$emit('update:modelValue', value, this.widgetConfig)
        }
      },
      handlerWidgetChange(value) {
        this.$emit('change', value)
      },
      loadDropdownData() {
        if (this.preview()) {
          return Promise.resolve([])
        }
        return new Promise((resolve, reject) => {
          if (this.widgetConfig.onlineColumn != null && this.widgetConfig.onlineColumn.onlineDict != null) {
            let dropdownParam = {}
            let onlineDict = this.widgetConfig.onlineColumn.onlineDict
            if (onlineDict.dictType === this.OnlineDictType.TABLE) {
              dropdownParam = this.getDropdownParams ? this.getDropdownParams(this.widgetConfig) : {}
            }
            if (dropdownParam == null) {
              resolve([])
            } else {
              getOnlineDictData(this, onlineDict, dropdownParam).then(res => {
                resolve(res)
              }).catch(e => {
                reject(e)
              })
            }
          } else {
            reject()
          }
        })
      },
      getDropdownImpl() {
        return this.dropdownWidget
      },
      onVisibleChange() {
        if (this.dropdownWidget) {
          this.dropdownWidget.onVisibleChange(true).then(res => {
            // 级联组件获取下拉数据
            if (this.widgetConfig.widgetType === this.OnlineWidgetType.Cascader) {
              this.cascaderValue = this.findTreeNodePath(res, this.modelValue, 'dictValue')
            }
          })
        }
      }
    }
  }
</script>
<style lang='scss'>
  .input-item {
    width: 100% !important;
  }
</style>
