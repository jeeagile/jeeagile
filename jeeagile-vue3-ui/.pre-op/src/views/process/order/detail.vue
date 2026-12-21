<template>
  <div class="app-container">
    <el-tabs v-model="activeName" @tab-click="handleClick">
      <el-tab-pane label="表单信息" name="formInfo">
        <process-form-parser :key="new Date().getTime()" :form-conf="parserForm" :form-data="formData"
                             v-if="processInstances.formType === ProcessFormType.PROCESS_FORM && fromParser"/>
        <online-form-parser ref="onlineForm" :key="new Date().getTime()" :page-id="processInstances.pageId"
                            :process-id="processInstances.id" :read-only="true" :page-type="OnlinePageType.FLOW"
                            :page-data="processInstances.pageData"
                            v-if="processInstances.formType === ProcessFormType.ONLINE_FORM && fromParser"/>
      </el-tab-pane>
      <el-tab-pane label="流程视图" name="processView">
        <div v-if="openProcessView">
          <process-view key="designer" v-model="processXml" :high-line-data="highLineData"
                        style="height: 500px"/>
        </div>
      </el-tab-pane>
      <el-tab-pane label="流转信息" name="flowInfo">
        <el-table v-loading="loading" :data="flowInfoList">
          <el-table-column label="执行环节" align="center" prop="activityName" :show-overflow-tooltip="true"/>
          <el-table-column label="执行人" align="center" prop="assigneeName" :show-overflow-tooltip="true"/>
          <el-table-column label="开始时间" width="180" align="center" prop="startTime"/>
          <el-table-column label="结束时间" width="180" align="center" prop="endTime"/>
          <el-table-column label="办理状态" align="center" prop="status"/>
          <el-table-column label="审批意见" align="center" prop="message"/>
          <el-table-column label="任务历时" align="center" prop="durationTime"/>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script>
  import ProcessFormParser from '@/components/FormDesigner/parser/Parser'
  import OnlineFormParser from '../../online/index'
  import {
    detailProcessOrder,
    detailProcessHistory
  } from '@/api/process/order'

  export default {
    name: 'DetailOrder',
    components: {
      ProcessFormParser,
      OnlineFormParser
    },
    data() {
      return {
        loading: true,
        fromParser: true,
        processInstances: {},
        activeName: 'formInfo',
        formView: false,
        parserForm: undefined,
        formData: undefined,
        processXml: undefined,
        openProcessView: false,
        flowInfoList: [],
        highLineData: undefined
      }
    },
    created() {
      const orderId = this.$route.params && this.$route.params.orderId
      this.getProcessOrderInfo(orderId)
    },
    methods: {
      getProcessOrderInfo(orderId) {
        this.activeName = 'formInfo'
        detailProcessOrder(orderId).then(response => {
          this.$nextTick(() => {
            this.processInstances = response.data
            if (this.processInstances.formType === this.ProcessFormType.PROCESS_FORM) { // 流程表单
              if (this.processInstances.formConf && this.processInstances.formFields) {
                let formConf = JSON.parse(this.processInstances.formConf)
                formConf.formBtns = false
                formConf.disabled = true
                this.parserForm = {
                  fields: JSON.parse(this.processInstances.formFields),
                  ...formConf
                }
                this.fillFormData(this.parserForm, JSON.parse(this.processInstances.formData))
              }
            }
            if (this.processInstances.formType === this.ProcessFormType.ONLINE_FORM) {

            }
          })
        })
      },
      fillFormData(form, data) {
        form.fields.forEach(item => {
          const val = data[item.__vModel__]
          if (val) {
            item.__config__.defaultValue = val
          }
        })
      },
      handleClick(tab, event) {
        this.openProcessView = false
        this.fromParser = false
        if (tab.name == 'formInfo') {
          this.fromParser = true
        }
        if (tab.name == 'processView') {
          this.processXml = this.processInstances.processXml
          this.highLineData = this.processInstances.highLineData
          this.openProcessView = true
        }
        if (tab.name == 'flowInfo' && this.flowInfoList.length === 0) {
          this.loading = true
          detailProcessHistory(this.processInstances.id).then(response => {
            this.$nextTick(() => {
              this.flowInfoList = response.data
              this.loading = false
            })
          })
        }
      }
    }
  }
</script>
