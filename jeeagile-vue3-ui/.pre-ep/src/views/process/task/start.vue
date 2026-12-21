<template>
  <div class="app-container">
    <div v-if="selectProcess">
      <el-form :model="queryParam" ref="queryForm" :inline="true" v-show="showSearch" label-width="80px">
        <el-form-item label="流程编码" prop="processCode">
          <el-input v-model="queryParam.queryCond.processCode" placeholder="请输入流程编码" clearable size="small"
                    @keyup.enter="handleQuery"/>
        </el-form-item>
        <el-form-item label="流程名称" prop="processName">
          <el-input v-model="queryParam.queryCond.processName" placeholder="请输入流程名称" clearable size="small"
                    @keyup.enter="handleQuery"/>
        </el-form-item>
        <el-form-item label="表单名称" prop="processName">
          <el-input v-model="queryParam.queryCond.formName" placeholder="请输入表单名称" clearable size="small"
                    @keyup.enter="handleQuery"/>
        </el-form-item>
        <el-form-item>
          <el-button class="el-button--cyan" icon="el-icon-search" size="small" @click="handleQuery">搜索</el-button>
          <el-button icon="el-icon-refresh" size="small" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-row :gutter="10" class="mb8">
        <right-toolbar v-model:showSearch="showSearch" @queryTable="getProcessDefinitionList"></right-toolbar>
      </el-row>

      <el-table v-loading="loading" :data="processList">
        <el-table-column label="流程编码" align="center" prop="processCode"/>
        <el-table-column label="流程名称" align="center" prop="processName" :show-overflow-tooltip="true"/>
        <el-table-column label="表单名称" align="center" prop="formName" :show-overflow-tooltip="true"/>
        <el-table-column label="流程版本" align="center" prop="processVersion">
          <template #default="scope">
            <span>v{{scope.row.processVersion}}</span>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" align="center" prop="deploymentTime" width="180px"/>
        <el-table-column label="操作" width="450px" align="center" class-name="small-padding">
          <template #default="scope">
            <el-button size="small" type="text" icon="el-icon-view" @click="handleFormView(scope.row)">
              表单预览
            </el-button>
            <el-button size="small" type="text" icon="el-icon-view" @click="handleProcessView(scope.row)">
              流程预览
            </el-button>
            <el-button size="small" type="text" icon="el-icon-plus" @click="handleStartProcess(scope.row)">
              发起流程
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <!-- 分页 -->
      <pagination v-show="queryParam.pageTotal>0" :total-page="queryParam.pageTotal"
                  v-model:current-page="queryParam.currentPage" v-model:limit="queryParam.pageSize"
                  @pagination="getProcessDefinitionList"/>

      <!-- 流程模型图的预览 -->
      <el-dialog title="流程图" v-model="openProcessView" width="600px" height="350px" append-to-body>
        <process-view key="designer" v-model="processXml" style="height: 300px"/>
      </el-dialog>
      <!-- 表单预览 -->
      <el-dialog title="表单预览" v-model="openFormView" width="650px" append-to-body>
        <div class="test-form" v-if="processDefinition.formType === this.ProcessFormType.PROCESS_FORM">
          <process-form-parser :key="new Date().getTime()" :form-conf="parserForm"/>
        </div>
        <div class="test-form" v-if="processDefinition.formType === this.ProcessFormType.ONLINE_FORM">
          <online-form-parser :key="new Date().getTime()" :page-id="processDefinition.pageId"
                              :process-id="processDefinition.id" :page-type="OnlinePageType.FLOW"/>
        </div>
      </el-dialog>

    </div>
    <div v-else>
      <el-card class="box-card">
        <template #header><div class="clearfix">
          <span><el-icon><el-icon-document /></el-icon>  {{ processDefinition.formName }}</span>
          <el-button style="float: right;" type="primary" size="small" @click="selectProcess = true">选择其它流程</el-button>
        </div></template>
        <el-col :span="16" :offset="6">
          <div v-if="processDefinition.formType === this.ProcessFormType.PROCESS_FORM">
            <process-form-parser :key="new Date().getTime()" :form-conf="parserForm" @submit="submitProcessForm"/>
          </div>
          <div class="test-form" v-if="processDefinition.formType === this.ProcessFormType.ONLINE_FORM">
            <online-form-parser ref="onlineForm" :key="new Date().getTime()" :page-id="processDefinition.pageId"
                                :process-id="processDefinition.processId" :page-type="OnlinePageType.FLOW"/>
            <div style="height: 45px">
              <el-button style="float: right;" type="primary" size="small" @click="submitOnlineForm">提交</el-button>
            </div>
          </div>
        </el-col>
      </el-card>
      <el-card class="box-card" style="margin-top: 10px">
        <template #header><div class="clearfix">
          <span><el-icon><el-icon-picture-outline /></el-icon>  {{ processDefinition.processName }} </span>
        </div></template>
        <process-view key="designer" v-model="processXml" style="height:450px"/>
      </el-card>
    </div>
  </div>
</template>

<script>
  import {
    selectMainVersionProcess,
    detailProcessDefinition
  } from '@/api/process/definition'
  import { startProcess } from '@/api/process/order'
  import ProcessFormParser from '@/components/FormDesigner/parser/Parser'
  import OnlineFormParser from '../../online/index'

  export default {
    name: 'Start',
    components: { ProcessFormParser, OnlineFormParser },
    data() {
      return {
        // 遮罩层
        loading: true,
        // 选择流程
        selectProcess: true,
        // 显示搜索条件
        showSearch: true,
        // 流程列表
        processList: [],
        openProcessView: false,
        processXml: undefined,
        openFormView: false,
        parserForm: {
          fields: []
        },
        processDefinition: {},
        // 查询参数
        queryParam: {
          pageTotal: 0,
          pageSize: 10,
          currentPage: 1,
          queryCond: {
            processCode: undefined,
            processName: undefined,
            formName: undefined
          }
        }
      }
    },
    created() {
      this.getProcessDefinitionList()
    },
    methods: {
      /** 查询流程表单列表 */
      getProcessDefinitionList() {
        selectMainVersionProcess(this.queryParam).then(response => {
            this.queryParam.pageTotal = (response.data && response.data.pageTotal) || 0
            this.processList = (response.data && response.data.records) || []
            this.loading = false
          }
        )
      },
      /** 流程查看 */
      handleProcessView(row) {
        this.openProcessView = false
        detailProcessDefinition(row.id).then(response => {
            this.$nextTick(() => {
              this.processXml = response.data.processXml
              this.openProcessView = true
            })
          }
        )
      },
      /** 表单查看 */
      handleFormView(row) {
        this.openFormView = false
        detailProcessDefinition(row.id).then(response => {
          this.$nextTick(() => {
            this.processDefinition = response.data
            if (response.data.formType === this.ProcessFormType.PROCESS_FORM) {
              if (response.data.formConf && response.data.formFields) {
                let formConf = JSON.parse(response.data.formConf)
                formConf.formBtns = false
                this.parserForm = {
                  fields: JSON.parse(response.data.formFields),
                  ...formConf
                }
              }
            }
            if (response.data.formType === this.ProcessFormType.ONLINE_FORM) {

            }
            this.openFormView = true
          })
        })
      },
      /** 流程发起 */
      handleStartProcess(row) {
        this.parserForm = undefined
        this.processXml = undefined
        detailProcessDefinition(row.id).then(response => {
          this.processDefinition = response.data
          this.$nextTick(() => {
            if (response.data.formType === this.ProcessFormType.PROCESS_FORM) {
              if (response.data.formConf && response.data.formFields) {
                this.parserForm = {
                  fields: JSON.parse(response.data.formFields),
                  ...JSON.parse(response.data.formConf)
                }
              }
            }
            this.processXml = response.data.processXml
            this.selectProcess = false
          })
        })
      },
      /** 提交流程表单 */
      submitProcessForm(formData) {
        startProcess({ processDefinitionId: this.processDefinition.id, orderData: formData }).then(response => {
            this.messageSuccess('业务流程《' + this.processDefinition.processName + '》发起成功')
            this.selectProcess = true
          }
        )
      },
      /** 提交在线表单 */
      submitOnlineForm() {
        this.$refs.onlineForm.getFormPageData().then(formData => {
          startProcess({ processDefinitionId: this.processDefinition.id, orderData: formData }).then(response => {
              this.messageSuccess('业务流程《' + this.processDefinition.processName + '》发起成功')
              this.selectProcess = true
            }
          )
        })
      },
      /** 搜索按钮操作 */
      handleQuery() {
        this.queryParam.pageNum = 1
        this.getProcessDefinitionList()
      },
      /** 重置按钮操作 */
      resetQuery() {
        this.resetForm('queryForm')
        this.handleQuery()
      }
    }
  }
</script>
