<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParam" :inline="true" label-width="80px">
      <el-form-item label="流程名称" prop="workflowName">
        <el-input
          v-model="queryParam.queryCond.workflowName" placeholder="请输入流程名称" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="流程编码" prop="workflowCode">
        <el-input
          v-model="queryParam.queryCond.workflowCode" placeholder="请输入流程编码" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="workflowStatus">
        <el-select v-model="queryParam.queryCond.workflowStatus" placeholder="请选择状态" clearable size="small">
          <el-option
            v-for="item in AiWorkflowStatus.getList()" :key="item.value" :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button class="el-button--cyan" icon="el-icon-search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary" icon="el-icon-plus" size="small" @click="handleAdd"
          v-hasPerm="['ai:workflow:add']"
        >
          新增
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success" icon="el-icon-edit" size="small" :disabled="single" @click="handleUpdate"
          v-hasPerm="['ai:workflow:update']"
        >
          修改
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger" icon="el-icon-delete" size="small" :disabled="single" @click="handleDelete"
          v-hasPerm="['ai:workflow:delete']"
        >
          删除
        </el-button>
      </el-col>
      <right-toolbar v-model:show-search="showSearch" @query-table="getWorkflowList"/>
    </el-row>

    <el-table v-loading="loading" :data="workflowList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="流程名称" align="center" prop="workflowName" :show-overflow-tooltip="true"/>
      <el-table-column label="流程编码" align="center" prop="workflowCode" :show-overflow-tooltip="true"/>
      <el-table-column label="状态" align="center" width="90">
        <template #default="scope">
          <el-tag :type="AiWorkflowStatus.getTag(scope.row.workflowStatus)">
            {{ AiWorkflowStatus.getLabel(scope.row.workflowStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="发布版本" align="center" width="90">
        <template #default="scope">
          <span>{{ scope.row.releaseVersion != null ? 'v' + scope.row.releaseVersion : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="草稿" align="center" width="70">
        <template #default="scope">
          <el-tag size="small" :type="scope.row.draftDefinition ? 'success' : 'info'">
            {{ scope.row.draftDefinition ? '有' : '无' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="排序" align="center" prop="sort" width="70"/>
      <el-table-column label="流程描述" align="center" prop="workflowDesc" :show-overflow-tooltip="true"/>
      <el-table-column label="操作" align="center" class-name="small-padding table-operation" min-width="350px">
        <template #default="scope">
          <el-button
            size="small" link icon="el-icon-edit" @click="handleUpdate(scope.row)"
            v-hasPerm="['ai:workflow:update']"
          >
            编辑
          </el-button>
          <el-button
            size="small" link icon="el-icon-setting" @click="handleDesign(scope.row)"
            v-hasPerm="['ai:workflow:design']"
          >
            设计
          </el-button>
          <el-button
            size="small" link icon="el-icon-upload2" :loading="releasingId === scope.row.id"
            @click="handleRelease(scope.row)" v-hasPerm="['ai:workflow:release']"
          >
            发布
          </el-button>
          <el-button
            size="small" link icon="el-icon-caret-right" @click="handleRun(scope.row)"
            v-hasPerm="['ai:workflow:run']"
          >
            运行
          </el-button>
          <el-button
            size="small" link icon="el-icon-document" @click="handleRunLog(scope.row)"
            v-hasPerm="['ai:run:page']"
          >
            日志
          </el-button>
          <el-button
            size="small" link icon="el-icon-delete" @click="handleDelete(scope.row)"
            v-hasPerm="['ai:workflow:delete']"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <pagination
      v-show="queryParam.pageTotal>0" :total-page="queryParam.pageTotal"
      v-model:current-page="queryParam.currentPage" v-model:limit="queryParam.pageSize"
      @pagination="getWorkflowList"
    />

    <!-- 添加或修改AI工作流对话框 -->
    <el-dialog :title="dialogTitle" v-model="openDialog" width="640px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="流程名称" prop="workflowName">
              <el-input v-model="form.workflowName" placeholder="请输入流程名称"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="流程编码" prop="workflowCode">
              <el-input v-model="form.workflowCode" placeholder="请输入流程编码，如 qa_flow"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="workflowStatus">
              <el-radio-group v-model="form.workflowStatus">
                <el-radio v-for="item in AiWorkflowStatus.getList()" :key="item.value" :value="item.value">
                  {{ item.label }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序" prop="sort">
              <el-input-number
                v-model="form.sort" :min="0" :max="9999" controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="流程描述" prop="workflowDesc">
          <el-input v-model="form.workflowDesc" type="textarea" :rows="3" placeholder="请输入流程描述"/>
        </el-form-item>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div></template>
    </el-dialog>

    <!-- 运行工作流对话框 -->
    <el-dialog
      :title="'运行工作流' + (runForm.workflowName ? ' - ' + runForm.workflowName : '')"
      v-model="openRunDialog" width="640px" append-to-body
    >
      <el-form :model="runForm" label-width="90px">
        <el-form-item label="运行模式">
          <el-radio-group v-model="runForm.mode">
            <el-radio v-for="item in AiRunMode.getList()" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="运行入参">
          <el-input
            v-model="runForm.input" type="textarea" :rows="5"
            placeholder="可选，JSON 对象，如 {&quot;question&quot;:&quot;你好&quot;}"
          />
        </el-form-item>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" :loading="runSubmitting" @click="submitRunForm">开始运行</el-button>
        <el-button @click="openRunDialog = false">取 消</el-button>
      </div></template>
    </el-dialog>

    <!-- 运行进度/结果对话框 -->
    <el-dialog
      :title="'运行详情' + (runCurrent && runCurrent.runId ? ' - ' + runCurrent.runId : '')"
      v-model="openRunProgress" width="880px" append-to-body :close-on-click-modal="false"
      @close="handleRunProgressClose"
    >
      <div style="min-height: 120px">
        <el-alert
          v-if="runError" :title="runError" type="error" :closable="false" show-icon
          style="margin-bottom: 12px"
        />
        <template v-if="runCurrent">
          <div class="run-info-row">
            <span class="run-info-label">运行状态：</span>
            <el-tag :type="AiRunStatus.getTag(runCurrent.status)">
              {{ AiRunStatus.getLabel(runCurrent.status) || runCurrent.status || '-' }}
            </el-tag>
            <span v-if="runCurrent.status === 'running'" class="run-polling-tip">（自动刷新中）</span>
          </div>
          <div class="run-info-row">
            <span class="run-info-label">运行模式：</span>{{ AiRunMode.getLabel(runCurrent.mode) || runCurrent.mode || '-' }}
          </div>
          <div class="run-info-row">
            <span class="run-info-label">耗时：</span>
            {{ runCurrent.durationMs != null ? runCurrent.durationMs + ' ms' : '-' }}
            <span class="run-info-label" style="margin-left: 24px">Token：</span>
            输入 {{ runCurrent.tokensPrompt != null ? runCurrent.tokensPrompt : 0 }} / 输出
            {{ runCurrent.tokensCompletion != null ? runCurrent.tokensCompletion : 0 }}
          </div>
          <div v-if="runCurrent.error" class="run-info-row">
            <span class="run-info-label">错误信息：</span>{{ runCurrent.error }}
          </div>
          <div v-if="runCurrent.nodes && runCurrent.nodes.length" style="margin-top: 12px">
            <div class="run-info-label" style="margin-bottom: 6px">节点执行情况：</div>
            <el-table :data="runCurrent.nodes" size="small" border>
              <el-table-column label="节点名称" prop="nodeName" min-width="120" :show-overflow-tooltip="true"/>
              <el-table-column label="节点ID" prop="nodeId" min-width="110" :show-overflow-tooltip="true"/>
              <el-table-column label="节点类型" prop="nodeType" width="110" align="center"/>
              <el-table-column label="状态" width="90" align="center">
                <template #default="scope">
                  <el-tag size="small" :type="AiNodeRunStatus.getTag(scope.row.nodeStatus)">
                    {{ AiNodeRunStatus.getLabel(scope.row.nodeStatus) || scope.row.nodeStatus || '-' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="耗时(ms)" prop="durationMs" width="90" align="center"/>
              <el-table-column label="错误信息" prop="errorMsg" min-width="150" :show-overflow-tooltip="true"/>
            </el-table>
          </div>
          <template v-if="runCurrent.status !== 'running'">
            <div class="run-info-label" style="margin: 12px 0 6px">运行输出：</div>
            <pre class="run-output">{{ formatOutput(runCurrent.output) }}</pre>
          </template>
        </template>
        <div v-else class="run-info-row">正在加载运行信息...</div>
      </div>
      <template #footer><div class="dialog-footer">
        <el-button
          v-if="runCurrent && runCurrent.status === 'running'" type="warning"
          :loading="runCanceling" @click="handleCancelRun"
        >
          取消运行
        </el-button>
        <el-button type="primary" @click="openRunProgress = false">关 闭</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
import {
  selectAiWorkflowPage,
  detailAiWorkflow,
  addAiWorkflow,
  updateAiWorkflow,
  deleteAiWorkflow,
  releaseAiWorkflow,
  validateAiWorkflow,
  runAiWorkflow,
  getAiWorkflowRun,
  cancelAiWorkflowRun
} from '@/api/ai/workflow'

export default {
  name: 'AiWorkflow',
  data() {
    return {
      // 显示搜索条件
      showSearch: true,
      // 列表加载
      loading: true,
      workflowList: [],
      selectRowList: [],
      single: true,
      queryParam: {
        pageTotal: 0,
        pageSize: 10,
        currentPage: 1,
        queryCond: {
          workflowName: undefined,
          workflowCode: undefined,
          workflowStatus: undefined
        }
      },
      // 新增/编辑弹窗
      dialogTitle: '',
      openDialog: false,
      form: {},
      rules: {
        workflowName: [
          { required: true, message: '流程名称不能为空', trigger: 'blur' }
        ],
        workflowCode: [
          { required: true, message: '流程编码不能为空', trigger: 'blur' }
        ]
      },
      // 发布中行 id
      releasingId: null,
      // 运行弹窗
      openRunDialog: false,
      runSubmitting: false,
      runForm: {
        workflowId: undefined,
        workflowName: '',
        mode: 'draft',
        input: ''
      },
      // 运行进度弹窗
      openRunProgress: false,
      currentRunId: '',
      runCurrent: null,
      runPollTimer: null,
      runPollStart: 0,
      runError: '',
      runCanceling: false
    }
  },
  created() {
    this.getWorkflowList()
  },
  beforeUnmount() {
    this.clearRunPoll()
  },
  methods: {
    /** 查询工作流列表 */
    getWorkflowList() {
      this.loading = true
      selectAiWorkflowPage(this.queryParam).then(response => {
        if (response && response.code === '0000') {
          this.queryParam.pageTotal = (response.data && response.data.pageTotal) || 0
          this.workflowList = (response.data && response.data.records) || []
        } else {
          this.workflowList = []
        }
        this.loading = false
      })
    },
    /** 搜索 */
    handleQuery() {
      this.queryParam.currentPage = 1
      this.getWorkflowList()
    },
    /** 重置搜索 */
    resetQuery() {
      this.resetForm('queryForm')
      this.queryParam.queryCond = {
        workflowName: undefined,
        workflowCode: undefined,
        workflowStatus: undefined
      }
      this.handleQuery()
    },
    /** 多选 */
    handleSelectionChange(selection) {
      this.selectRowList = selection
      this.single = selection.length !== 1
    },
    /** 新增 */
    handleAdd() {
      this.resetForm('form')
      this.form = {
        id: undefined,
        workflowCode: undefined,
        workflowName: undefined,
        workflowStatus: '0',
        workflowDesc: undefined,
        sort: 0
      }
      this.dialogTitle = '新增AI工作流'
      this.openDialog = true
    },
    /** 修改 */
    handleUpdate(row) {
      this.resetForm('form')
      const rowId = row ? row.id : (this.selectRowList.length === 1 ? this.selectRowList[0].id : undefined)
      if (!rowId) {
        this.messageWarning('请选择一条记录')
        return
      }
      detailAiWorkflow(rowId).then(response => {
        if (response && response.code === '0000') {
          const data = response.data || {}
          this.form = {
            id: data.id,
            workflowCode: data.workflowCode,
            workflowName: data.workflowName,
            workflowStatus: data.workflowStatus || '0',
            workflowDesc: data.workflowDesc,
            sort: data.sort != null ? data.sort : 0
          }
          this.dialogTitle = '修改AI工作流'
          this.openDialog = true
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 取消 */
    cancel() {
      this.openDialog = false
    },
    /** 提交表单（仅基础字段，草稿/发布定义由设计器维护） */
    buildPayload() {
      return {
        id: this.form.id,
        workflowCode: this.form.workflowCode,
        workflowName: this.form.workflowName,
        workflowStatus: this.form.workflowStatus,
        workflowDesc: this.form.workflowDesc,
        sort: this.form.sort
      }
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          return
        }
        const payload = this.buildPayload()
        const request = payload.id ? updateAiWorkflow(payload) : addAiWorkflow(payload)
        request.then(response => {
          if (response && response.code === '0000') {
            this.messageSuccess(payload.id ? '修改成功' : '新增成功')
            this.openDialog = false
            this.getWorkflowList()
          }
        }).catch(() => { /* 忽略 */ })
      })
    },
    /** 跳转设计器 */
    handleDesign(row) {
      this.$router.push('/ai/workflow/designer/' + row.id)
    },
    /** 发布工作流 */
    async handleRelease(row) {
      try {
        await this.$confirm(
          '确认发布工作流「' + row.workflowName + '」吗？发布后将生成新版本并更新已发布定义。',
          '警告',
          {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning'
          }
        )
      } catch (e) {
        return
      }
      this.releasingId = row.id
      try {
        const detailRes = await detailAiWorkflow(row.id)
        if (!detailRes || detailRes.code !== '0000') {
          return
        }
        const detail = detailRes.data || {}
        const draft = detail.draftDefinition
        if (!draft || (typeof draft === 'string' && draft.trim() === '')) {
          this.messageWarning('草稿定义为空，无法发布！')
          return
        }
        const validateResult = await validateAiWorkflow({ yaml: draft })
        if (!validateResult || validateResult.valid === false) {
          const errors = (validateResult && validateResult.errors) || ['工作流校验未通过']
          this.messageError('工作流校验未通过：' + errors.join('；'))
          return
        }
        const releaseRes = await releaseAiWorkflow(row.id)
        if (releaseRes && releaseRes.code === '0000') {
          const data = releaseRes.data || {}
          const versionText = data.releaseVersion != null ? '，当前版本 v' + data.releaseVersion : ''
          this.messageSuccess('发布成功' + versionText)
          this.getWorkflowList()
        }
      } catch (e) {
        // 错误提示由请求层统一处理
      } finally {
        this.releasingId = null
      }
    },
    /** 删除工作流 */
    handleDelete(row) {
      const rows = row ? [row] : this.selectRowList
      if (!rows || rows.length !== 1) {
        this.messageWarning('请选择一条记录进行删除')
        return
      }
      const target = rows[0]
      this.$confirm('确认删除工作流「' + target.workflowName + '」吗？', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return deleteAiWorkflow(target.id)
      }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('删除成功')
          this.getWorkflowList()
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 打开运行弹窗 */
    handleRun(row) {
      this.runForm = {
        workflowId: row.id,
        workflowName: row.workflowName,
        mode: row.workflowStatus === '1' ? 'release' : 'draft',
        input: ''
      }
      this.openRunDialog = true
    },
    /** 提交运行 */
    submitRunForm() {
      if (!this.runForm.workflowId) {
        this.messageWarning('请选择工作流')
        return
      }
      let parsedInput = {}
      const inputText = this.runForm.input
      if (inputText && inputText.trim() !== '') {
        try {
          parsedInput = JSON.parse(inputText)
        } catch (e) {
          this.messageWarning('运行入参必须是合法的 JSON 对象')
          return
        }
      }
      this.runSubmitting = true
      runAiWorkflow({
        workflowId: this.runForm.workflowId,
        mode: this.runForm.mode,
        input: parsedInput
      }).then(result => {
        this.runSubmitting = false
        this.openRunDialog = false
        if (!result || !result.runId) {
          this.messageError('运行接口未返回 runId')
          return
        }
        this.openRunProgressDialog(result.runId)
      }).catch(() => {
        this.runSubmitting = false
      })
    },
    /** 打开运行进度弹窗并开始轮询 */
    openRunProgressDialog(runId) {
      this.clearRunPoll()
      this.currentRunId = runId
      this.runCurrent = { runId: runId, status: 'running', mode: this.runForm.mode }
      this.runError = ''
      this.runCanceling = false
      this.runPollStart = Date.now()
      this.openRunProgress = true
      this.pollRun()
    },
    /** 查询一次运行状态 */
    pollRun() {
      if (!this.currentRunId) {
        return
      }
      const runId = this.currentRunId
      getAiWorkflowRun(runId).then(result => {
        if (runId !== this.currentRunId) {
          return
        }
        this.runCurrent = result || this.runCurrent
        this.runError = ''
        if (this.runCurrent && this.runCurrent.status && this.runCurrent.status !== 'running') {
          this.clearRunPoll()
          if (this.runCurrent.status === 'success') {
            this.getWorkflowList()
          }
        } else {
          this.scheduleRunPoll()
        }
      }).catch(err => {
        if (runId !== this.currentRunId) {
          return
        }
        this.runError = (err && err.message) || '查询运行结果失败'
        this.clearRunPoll()
      })
    },
    /** 计划下一次轮询（30 秒内 1s，之后 2s） */
    scheduleRunPoll() {
      this.clearRunPoll()
      const elapsed = Date.now() - this.runPollStart
      const delay = elapsed < 30000 ? 1000 : 2000
      this.runPollTimer = setTimeout(() => {
        this.runPollTimer = null
        this.pollRun()
      }, delay)
    },
    /** 清理轮询定时器 */
    clearRunPoll() {
      if (this.runPollTimer) {
        clearTimeout(this.runPollTimer)
        this.runPollTimer = null
      }
    },
    /** 取消运行 */
    handleCancelRun() {
      if (!this.currentRunId || this.runCanceling) {
        return
      }
      this.runCanceling = true
      cancelAiWorkflowRun(this.currentRunId).then(() => {
        this.runCanceling = false
        this.messageSuccess('已提交取消请求')
        this.pollRun()
      }).catch(() => {
        this.runCanceling = false
      })
    },
    /** 关闭进度弹窗 */
    handleRunProgressClose() {
      this.clearRunPoll()
      this.currentRunId = ''
      this.runCurrent = null
      this.runError = ''
    },
    /** 跳转运行日志 */
    handleRunLog(row) {
      let canNavigate = false
      try {
        const resolved = this.$router.resolve('/ai/run')
        canNavigate = !!(resolved && resolved.matched && resolved.matched.length > 0)
      } catch (e) {
        canNavigate = false
      }
      if (!canNavigate) {
        this.messageWarning('运行日志页面将在后续版本开放')
        return
      }
      this.$router.push({ path: '/ai/run', query: { workflowId: row.id }})
    },
    /** 输出展示格式化 */
    formatOutput(value) {
      if (value == null || value === '') {
        return '（无输出）'
      }
      if (typeof value === 'string') {
        return value
      }
      try {
        return JSON.stringify(value, null, 2)
      } catch (e) {
        return String(value)
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.run-info-row {
  margin-bottom: 8px;
  line-height: 24px;
  word-break: break-all;

  .run-info-label {
    color: #606266;
    margin-right: 4px;
  }

  .run-polling-tip {
    color: #909399;
    font-size: 12px;
    margin-left: 8px;
  }
}

.run-output {
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 10px 12px;
  margin: 0;
  max-height: 280px;
  overflow: auto;
  white-space: pre-wrap;
  word-break: break-all;
  font-size: 12px;
  line-height: 1.6;
}
</style>
