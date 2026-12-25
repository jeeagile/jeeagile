<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParam" :inline="true" label-width="100px">
      <el-form-item label="智能体名称" prop="agentName">
        <el-input
          v-model="queryParam.queryCond.agentName" placeholder="请输入智能体名称" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="智能体编码" prop="agentCode">
        <el-input
          v-model="queryParam.queryCond.agentCode" placeholder="请输入智能体编码" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="智能体类型" prop="agentType">
        <el-select v-model="queryParam.queryCond.agentType" placeholder="请选择智能体类型" clearable size="small">
          <el-option
            v-for="item in AiAgentType.getList()" :key="item.value" :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="agentStatus">
        <el-select v-model="queryParam.queryCond.agentStatus" placeholder="请选择状态" clearable size="small">
          <el-option
            v-for="item in AgileSwitchStatus.getList()" :key="item.value" :label="item.label"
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
          v-hasPerm="['ai:agent:add']"
        >
          新增
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success" icon="el-icon-edit" size="small" :disabled="single" @click="handleUpdate"
          v-hasPerm="['ai:agent:update']"
        >
          修改
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger" icon="el-icon-delete" size="small" :disabled="single" @click="handleDelete"
          v-hasPerm="['ai:agent:delete']"
        >
          删除
        </el-button>
      </el-col>
      <right-toolbar v-model:show-search="showSearch" @query-table="getAgentList"/>
    </el-row>

    <el-table v-loading="loading" :data="agentList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="智能体名称" align="center" prop="agentName" :show-overflow-tooltip="true"/>
      <el-table-column label="智能体编码" align="center" prop="agentCode" :show-overflow-tooltip="true"/>
      <el-table-column label="智能体类型" align="center" width="110">
        <template #default="scope">
          <el-tag :type="AiAgentType.getTag(scope.row.agentType)">
            {{ AiAgentType.getLabel(scope.row.agentType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="对话模型" align="center" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ getModelName(scope.row.modelId) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" width="90">
        <template #default="scope">
          <el-switch
            v-model="scope.row.agentStatus" :active-value="AgileSwitchStatus.ENABLE"
            :inactive-value="AgileSwitchStatus.DISABLE"
            @change="handleStatusChange(scope.row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="排序" align="center" prop="sort" width="70"/>
      <el-table-column label="描述" align="center" prop="agentDesc" :show-overflow-tooltip="true"/>
      <el-table-column label="操作" align="center" class-name="small-padding table-operation" min-width="240px">
        <template #default="scope">
          <el-button
            size="small" link icon="el-icon-edit" @click="handleUpdate(scope.row)"
            v-hasPerm="['ai:agent:update']"
          >
            编辑
          </el-button>
          <el-button
            size="small" link icon="el-icon-video-play" @click="handleInvoke(scope.row)"
            v-hasPerm="['ai:agent:invoke']"
          >
            试运行
          </el-button>
          <el-button
            size="small" link icon="el-icon-delete" @click="handleDelete(scope.row)"
            v-hasPerm="['ai:agent:delete']"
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
      @pagination="getAgentList"
    />

    <!-- 添加或修改AI智能体对话框 -->
    <el-dialog :title="dialogTitle" v-model="openDialog" width="820px" append-to-body>
      <el-alert
        v-if="configValidateResult"
        :title="configValidateResult.valid ? '智能体配置校验通过' : '智能体配置校验未通过'"
        :type="configValidateResult.valid ? 'success' : 'error'" :closable="false" show-icon
        style="margin-bottom: 12px"
      >
        <div v-if="!configValidateResult.valid && configValidateResult.errors && configValidateResult.errors.length">
          <div v-for="(err, idx) in configValidateResult.errors" :key="idx">{{ err }}</div>
        </div>
      </el-alert>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="智能体名称" prop="agentName">
              <el-input v-model="form.agentName" placeholder="请输入智能体名称"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="智能体编码" prop="agentCode">
              <el-input v-model="form.agentCode" placeholder="请输入智能体编码"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="智能体类型" prop="agentType">
              <el-select v-model="form.agentType" placeholder="请选择智能体类型" style="width: 100%">
                <el-option
                  v-for="item in AiAgentType.getList()" :key="item.value" :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="对话模型" prop="modelId">
              <el-select
                v-model="form.modelId" placeholder="留空使用默认对话模型" clearable filterable
                style="width: 100%"
              >
                <el-option
                  v-for="item in modelOptions" :key="item.id"
                  :label="item.name + '（' + item.code + '）'" :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col v-if="form.agentType === AiAgentType.WORKFLOW" :span="12">
            <el-form-item label="关联工作流" prop="workflowId">
              <el-select v-model="form.workflowId" placeholder="请选择工作流" clearable filterable style="width: 100%">
                <el-option
                  v-for="item in workflowOptions" :key="item.id"
                  :label="item.name + '（' + item.code + '）'" :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col v-if="form.agentType === AiAgentType.SUPERVISOR" :span="24">
            <el-form-item label="子智能体" prop="subAgents">
              <el-select
                v-model="form.subAgents" multiple placeholder="请选择子智能体（可多选）" filterable
                style="width: 100%"
              >
                <el-option
                  v-for="item in subAgentOptions" :key="item.id"
                  :label="item.name + '（' + item.code + '）'" :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最大迭代次数" prop="maxIterations">
              <el-input-number
                v-model="form.maxIterations" :min="1" :max="10" controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="agentStatus">
              <el-radio-group v-model="form.agentStatus">
                <el-radio v-for="item in AgileSwitchStatus.getList()" :key="item.value" :value="item.value">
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
          <el-col :span="24">
            <el-form-item label="工具" prop="toolIds">
              <el-select
                v-model="form.toolIds" multiple placeholder="请选择工具（可多选）" filterable
                style="width: 100%"
              >
                <el-option
                  v-for="item in toolOptions" :key="item.id" :label="formatToolLabel(item)"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="知识库" prop="knowledgeIds">
              <el-select
                v-model="form.knowledgeIds" multiple placeholder="请选择知识库（可多选）" filterable
                style="width: 100%"
              >
                <el-option
                  v-for="item in knowledgeOptions" :key="item.id"
                  :label="item.name + '（' + item.code + '）'" :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="技能" prop="skillCodes">
              <el-select
                v-model="form.skillCodes" multiple placeholder="请选择技能（可多选）" filterable
                style="width: 100%"
              >
                <el-option
                  v-for="item in skillOptions" :key="item.code"
                  :label="item.name + '（' + item.code + '）'" :value="item.code"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="系统提示词" prop="systemPrompt">
          <el-input v-model="form.systemPrompt" type="textarea" :rows="6" placeholder="请输入系统提示词"/>
        </el-form-item>
        <el-form-item label="描述" prop="agentDesc">
          <el-input v-model="form.agentDesc" type="textarea" :rows="2" placeholder="请输入智能体描述"/>
        </el-form-item>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button v-if="form.id" type="info" plain :loading="configValidating" @click="handleValidateConfig">
          校验配置
        </el-button>
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div></template>
    </el-dialog>

    <!-- 智能体试运行对话框 -->
    <el-dialog :title="invokeTitle" v-model="openInvokeDialog" width="720px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="试运行模型">
          <el-select
            v-model="invokeModelId" placeholder="默认使用智能体配置/默认对话模型" clearable filterable
            style="width: 100%"
          >
            <el-option
              v-for="item in modelOptions" :key="item.id"
              :label="item.name + '（' + item.code + '）'" :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="输入内容">
          <el-input v-model="invokeInput" type="textarea" :rows="4" placeholder="请输入试运行输入内容"/>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="invokeLoading" @click="submitInvoke">开始试运行</el-button>
        </el-form-item>
      </el-form>
      <div v-loading="invokeLoading" style="min-height: 80px">
        <el-alert
          v-if="invokeError" :title="invokeError" type="error" :closable="false" show-icon
          style="margin-bottom: 12px"
        />
        <div v-if="invokeResult">
          <el-alert
            :title="'试运行完成（模型：' + (invokeResult.model || '-') + '）'" type="success"
            :closable="false" show-icon style="margin-bottom: 12px"
          />
          <div class="invoke-info-row">
            <span class="invoke-info-label">Tokens：</span>{{ invokeResult.tokensUsed != null ? invokeResult.tokensUsed : '-' }}
            <span class="invoke-info-label" style="margin-left: 16px">耗时：</span>
            {{ invokeResult.latencyMs != null ? invokeResult.latencyMs + ' ms' : '-' }}
            <span class="invoke-info-label" style="margin-left: 16px">降级：</span>
            {{ invokeResult.fallback ? '是' : '否' }}
          </div>
          <div class="invoke-info-row">
            <span class="invoke-info-label">TraceId：</span>{{ invokeResult.traceId || '-' }}
          </div>
          <div class="invoke-info-label" style="margin: 12px 0 6px">输出结果：</div>
          <pre class="invoke-output">{{ invokeResult.output || '' }}</pre>
          <template v-if="invokeResult.toolCalls && invokeResult.toolCalls.length">
            <div class="invoke-info-label" style="margin: 12px 0 6px">工具调用：</div>
            <pre class="invoke-output">{{ formatJson(invokeResult.toolCalls) }}</pre>
          </template>
        </div>
      </div>
      <template #footer><div class="dialog-footer">
        <el-button @click="openInvokeDialog = false">关 闭</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
import {
  selectAiAgentPage,
  selectAiAgentOptions,
  detailAiAgent,
  addAiAgent,
  updateAiAgent,
  deleteAiAgent,
  invokeAiAgent,
  validateAiAgent
} from '@/api/ai/agent'
import { selectAiModelOptions } from '@/api/ai/model'
import { selectAiWorkflowOptions } from '@/api/ai/workflow'
import { selectAiToolOptions } from '@/api/ai/tool'
import { selectAiKnowledgeOptions } from '@/api/ai/knowledge'
import { selectAiSkillOptions } from '@/api/ai/skill'

const DEFAULT_MAX_ITERATIONS = 3

export default {
  name: 'AiAgent',
  data() {
    return {
      // 遮罩层
      loading: true,
      // 已选择的列表
      selectRowList: [],
      // 非单个禁用
      single: true,
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // AI智能体表格数据
      agentList: [],
      // 下拉选项
      modelOptions: [],
      workflowOptions: [],
      toolOptions: [],
      knowledgeOptions: [],
      skillOptions: [],
      agentOptions: [],
      // 弹出层标题
      dialogTitle: '',
      // 是否显示弹出层
      openDialog: false,
      // 配置校验
      configValidating: false,
      configValidateResult: null,
      // 试运行
      openInvokeDialog: false,
      invokeTitle: '智能体试运行',
      invokeTarget: null,
      invokeModelId: undefined,
      invokeInput: '',
      invokeLoading: false,
      invokeResult: null,
      invokeError: '',
      // 查询参数
      queryParam: {
        pageTotal: 0,
        pageSize: 10,
        currentPage: 1,
        queryCond: {
          agentName: undefined,
          agentCode: undefined,
          agentType: undefined,
          agentStatus: undefined
        }
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        agentName: [
          { required: true, message: '智能体名称不能为空', trigger: 'blur' }
        ],
        agentCode: [
          { required: true, message: '智能体编码不能为空', trigger: 'blur' }
        ],
        agentType: [
          { required: true, message: '智能体类型不能为空', trigger: 'change' }
        ]
      }
    }
  },
  computed: {
    modelNameMap() {
      const map = {}
      this.modelOptions.forEach(item => {
        map[item.id] = item.name + '（' + item.code + '）'
      })
      return map
    },
    subAgentOptions() {
      const selfId = this.form.id
      return this.agentOptions.filter(item => item.id !== selfId)
    }
  },
  created() {
    this.getModelOptions()
    this.getWorkflowOptions()
    this.getToolOptions()
    this.getKnowledgeOptions()
    this.getSkillOptions()
    this.getAgentOptions()
    this.getAgentList()
  },
  methods: {
    /** 加载下拉选项 */
    getModelOptions() {
      selectAiModelOptions({ modelType: 'chat' }).then(response => {
        if (response && response.code === '0000') {
          this.modelOptions = response.data || []
        }
      })
    },
    getWorkflowOptions() {
      selectAiWorkflowOptions({}).then(response => {
        if (response && response.code === '0000') {
          this.workflowOptions = response.data || []
        }
      })
    },
    getToolOptions() {
      selectAiToolOptions({}).then(response => {
        if (response && response.code === '0000') {
          this.toolOptions = response.data || []
        }
      })
    },
    getKnowledgeOptions() {
      selectAiKnowledgeOptions({}).then(response => {
        if (response && response.code === '0000') {
          this.knowledgeOptions = response.data || []
        }
      })
    },
    getSkillOptions() {
      selectAiSkillOptions({}).then(response => {
        if (response && response.code === '0000') {
          this.skillOptions = response.data || []
        }
      })
    },
    getAgentOptions() {
      selectAiAgentOptions({}).then(response => {
        if (response && response.code === '0000') {
          this.agentOptions = response.data || []
        }
      })
    },
    /** 查询AI智能体列表 */
    getAgentList() {
      this.loading = true
      selectAiAgentPage(this.queryParam).then(response => {
        if (response && response.code === '0000') {
          this.queryParam.pageTotal = (response.data && response.data.pageTotal) || 0
          this.agentList = (response.data && response.data.records) || []
        } else {
          this.agentList = []
        }
        this.loading = false
      })
    },
    /** 模型名称 */
    getModelName(modelId) {
      if (!modelId) {
        return '默认模型'
      }
      return this.modelNameMap[modelId] || modelId
    },
    /** 工具选项展示 */
    formatToolLabel(item) {
      const typeLabel = this.AiToolType.getLabel(item.type) || item.type
      let label = item.name + '（' + typeLabel
      if (item.serverName) {
        label += ' / ' + item.serverName
      }
      label += '）'
      return label
    },
    /** JSON 格式化 */
    formatJson(value) {
      try {
        return JSON.stringify(value, null, 2)
      } catch (e) {
        return String(value)
      }
    },
    /** 取消按钮 */
    cancel() {
      this.openDialog = false
      this.reset()
    },
    /** 表单重置 */
    reset() {
      this.form = {
        id: undefined,
        agentCode: undefined,
        agentName: undefined,
        agentType: this.AiAgentType.REACT,
        modelId: undefined,
        workflowId: undefined,
        systemPrompt: undefined,
        agentStatus: this.AgileSwitchStatus.DISABLE,
        agentDesc: undefined,
        sort: 0,
        toolIds: [],
        knowledgeIds: [],
        maxIterations: DEFAULT_MAX_ITERATIONS,
        skillCodes: [],
        subAgents: [],
        agentConfigExtra: {}
      }
      this.configValidateResult = null
      this.resetForm('form')
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParam.currentPage = 1
      this.getAgentList()
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm('queryForm')
      this.handleQuery()
    },
    /** 多选框选中数据 */
    handleSelectionChange(selection) {
      this.selectRowList = selection
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.openDialog = true
      this.dialogTitle = '添加AI智能体'
    },
    /** 解析智能体配置 */
    parseAgentConfig(rawConfig) {
      if (rawConfig == null || rawConfig === '') {
        return {}
      }
      if (typeof rawConfig === 'object' && !Array.isArray(rawConfig)) {
        return rawConfig
      }
      try {
        const parsed = JSON.parse(rawConfig)
        if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) {
          return parsed
        }
      } catch (e) {
        return {}
      }
      return {}
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const target = row && row.id ? row : this.selectRowList[0]
      if (!target) {
        return
      }
      detailAiAgent(target.id).then(response => {
        if (response && response.code === '0000' && response.data) {
          const data = response.data
          const config = this.parseAgentConfig(data.agentConfig)
          const extra = { ...config }
          delete extra.maxIterations
          delete extra.skillCodes
          delete extra.subAgents
          this.form = {
            ...data,
            modelId: data.modelId || undefined,
            workflowId: data.workflowId || undefined,
            toolIds: Array.isArray(data.toolIds) ? data.toolIds : [],
            knowledgeIds: Array.isArray(data.knowledgeIds) ? data.knowledgeIds : [],
            maxIterations: config.maxIterations != null ? Number(config.maxIterations) : DEFAULT_MAX_ITERATIONS,
            skillCodes: Array.isArray(config.skillCodes) ? config.skillCodes : [],
            subAgents: Array.isArray(config.subAgents) ? config.subAgents : [],
            agentConfigExtra: extra
          }
          this.configValidateResult = null
          this.openDialog = true
          this.dialogTitle = '修改AI智能体'
        }
      })
    },
    /** 构造智能体配置 JSON */
    buildAgentConfig() {
      const config = { ...(this.form.agentConfigExtra || {}) }
      config.maxIterations = this.form.maxIterations != null ? this.form.maxIterations : DEFAULT_MAX_ITERATIONS
      config.skillCodes = this.form.skillCodes || []
      if (this.form.agentType === this.AiAgentType.SUPERVISOR) {
        config.subAgents = this.form.subAgents || []
      } else {
        delete config.subAgents
      }
      return JSON.stringify(config)
    },
    /** 构造提交数据 */
    buildPayload() {
      const isWorkflow = this.form.agentType === this.AiAgentType.WORKFLOW
      return {
        id: this.form.id,
        agentCode: this.form.agentCode,
        agentName: this.form.agentName,
        agentType: this.form.agentType,
        modelId: this.form.modelId || '',
        workflowId: isWorkflow ? (this.form.workflowId || '') : '',
        systemPrompt: this.form.systemPrompt,
        agentConfig: this.buildAgentConfig(),
        agentStatus: this.form.agentStatus,
        agentDesc: this.form.agentDesc,
        sort: this.form.sort,
        toolIds: this.form.toolIds || [],
        knowledgeIds: this.form.knowledgeIds || []
      }
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          return
        }
        if (this.form.agentType === this.AiAgentType.WORKFLOW && !this.form.workflowId) {
          this.messageWarning('工作流类型智能体必须选择工作流')
          return
        }
        if (this.form.agentType === this.AiAgentType.SUPERVISOR &&
          (!this.form.subAgents || this.form.subAgents.length === 0)) {
          this.messageWarning('supervisor类型智能体必须配置子智能体')
          return
        }
        const data = this.buildPayload()
        if (this.form.id) {
          updateAiAgent(data).then(response => {
            if (response && response.code === '0000') {
              this.messageSuccess('修改成功')
              this.openDialog = false
              this.getAgentList()
            }
          })
        } else {
          addAiAgent(data).then(response => {
            if (response && response.code === '0000') {
              this.messageSuccess('新增成功')
              this.openDialog = false
              this.getAgentList()
            }
          })
        }
      })
    },
    /** 校验智能体配置 */
    handleValidateConfig() {
      if (!this.form.id) {
        return
      }
      this.configValidating = true
      validateAiAgent({ agentId: this.form.id }).then(result => {
        this.configValidateResult = result || { valid: false, errors: ['校验返回为空'] }
        this.configValidating = false
      }).catch(err => {
        this.configValidateResult = { valid: false, errors: [(err && err.message) || '校验失败'] }
        this.configValidating = false
      })
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const target = row && row.id ? row : this.selectRowList[0]
      if (!target) {
        return
      }
      this.$confirm('请确认是否删除智能体《' + target.agentName + '》的数据项?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return deleteAiAgent(target.id)
      }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('删除成功')
          this.getAgentList()
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 打开试运行对话框 */
    handleInvoke(row) {
      this.invokeTarget = row
      this.invokeTitle = '智能体试运行 - ' + row.agentName
      this.invokeModelId = undefined
      this.invokeInput = ''
      this.invokeResult = null
      this.invokeError = ''
      this.invokeLoading = false
      this.openInvokeDialog = true
    },
    /** 提交试运行 */
    submitInvoke() {
      const input = (this.invokeInput || '').trim()
      if (!input) {
        this.messageWarning('请输入试运行输入内容')
        return
      }
      if (!this.invokeTarget) {
        return
      }
      const payload = {
        agentId: this.invokeTarget.id,
        input: input
      }
      if (this.invokeModelId) {
        payload.modelId = this.invokeModelId
      }
      this.invokeLoading = true
      this.invokeResult = null
      this.invokeError = ''
      invokeAiAgent(payload).then(result => {
        this.invokeResult = result || null
        this.invokeLoading = false
      }).catch(err => {
        this.invokeError = (err && err.message) || '试运行失败'
        this.invokeLoading = false
      })
    },
    /** 智能体状态修改 */
    handleStatusChange(row) {
      const newStatus = row.agentStatus
      const oldStatus = newStatus === this.AgileSwitchStatus.ENABLE ? this.AgileSwitchStatus.DISABLE : this.AgileSwitchStatus.ENABLE
      const text = this.AgileSwitchStatus.getLabel(newStatus)
      this.$confirm('确认要' + text + '"' + row.agentName + '"智能体吗?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        const data = {
          id: row.id,
          agentCode: row.agentCode,
          agentName: row.agentName,
          agentType: row.agentType,
          modelId: row.modelId || '',
          workflowId: row.workflowId || '',
          systemPrompt: row.systemPrompt,
          agentConfig: row.agentConfig,
          agentStatus: newStatus,
          agentDesc: row.agentDesc,
          sort: row.sort
        }
        return updateAiAgent(data).then(response => {
          if (response && response.code === '0000') {
            this.messageSuccess(text + '成功')
          } else {
            row.agentStatus = oldStatus
          }
        })
      }).catch(() => {
        row.agentStatus = oldStatus
      })
    }
  }
}
</script>

<style scoped>
  .invoke-info-row {
    line-height: 26px;
    color: #606266;
  }

  .invoke-info-label {
    color: #909399;
  }

  .invoke-output {
    background: #f5f7fa;
    border: 1px solid #ebeef5;
    border-radius: 4px;
    padding: 10px 12px;
    margin: 0;
    white-space: pre-wrap;
    word-break: break-all;
    max-height: 280px;
    overflow-y: auto;
    font-size: 13px;
    line-height: 20px;
  }
</style>
