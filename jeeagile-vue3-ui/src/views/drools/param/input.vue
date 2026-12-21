<template>
  <div>
    <el-input v-if="modelField.fieldType === DroolsFieldType.String" clearable
              :model-value="modelValue" @update:model-value="handlerInput">
      <template #append><slot name="button" /></template>
    </el-input>
    <el-input-number v-if="modelField.fieldType === DroolsFieldType.int" controls-position="right" precision="0"
                     :model-value="modelValue" @update:model-value="handlerInput">
      <template #append><slot name="button" /></template>
    </el-input-number>

    <el-input-number v-if="modelField.fieldType === DroolsFieldType.Integer" controls-position="right" precision="0"
                     :model-value="modelValue" @update:model-value="handlerInput">
      <template #append><slot name="button" /></template>
    </el-input-number>

    <el-input-number v-if="modelField.fieldType === DroolsFieldType.BigDecimal"
                     controls-position="right" :model-value="modelValue" @update:model-value="handlerInput">
      <template #append><slot name="button" /></template>
    </el-input-number>

    <el-input-number v-if="modelField.fieldType === DroolsFieldType.Double" controls-position="right"
                     :model-value="modelValue" @update:model-value="handlerInput">
      <template #append><slot name="button" /></template>
    </el-input-number>

    <el-input-number v-if="modelField.fieldType === DroolsFieldType.Float" controls-position="right"
                     :model-value="modelValue" @update:model-value="handlerInput">
      <template #append><slot name="button" /></template>
    </el-input-number>

    <el-date-picker v-if="modelField.fieldType === DroolsFieldType.Date" type="date" placeholder="请选择日期" value-format="YYYY-MM-DD"
                     :model-value="modelValue" @update:model-value="handlerInput">
      <template #append><slot name="button" /></template>
    </el-date-picker>
    <el-date-picker v-if="modelField.fieldType === DroolsFieldType.LocalDate" type="date" placeholder="请选择日期" value-format="YYYY-MM-DD"
                    :model-value="modelValue" @update:model-value="handlerInput">
      <template #append><slot name="button" /></template>
    </el-date-picker>
    <el-date-picker v-if="modelField.fieldType === DroolsFieldType.LocalDateTime" type="date" placeholder="请选择日期" value-format="YYYY-MM-DD HH:mm:ss"
                    :model-value="modelValue" @update:model-value="handlerInput">
      <template #append><slot name="button" /></template>
    </el-date-picker>

    <el-switch :model-value="modelValue" v-if="modelField.fieldType === DroolsFieldType.Boolean" @update:model-value="handlerInput">
      <template #append><slot name="button" /></template>
    </el-switch>
  </div>
</template>

<script>

export default {
  name: 'Input',
  emits: ['update:modelValue'],
  props: {
    modelField: {
      type: Object,
      required: true
    },
    modelValue: {
      type: [String, Number, Date, Object, Array, Boolean]
    }
  },
  data() {
    return {}
  },
  methods: {
    handlerInput(value) {
      this.$emit('update:modelValue', value)
    }
  }
}
</script>
<style lang='scss'>
</style>
