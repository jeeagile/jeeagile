<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParam" :inline="true" label-width="100px">
      <el-form-item label="供应商" prop="providerId">
        <el-select
          v-model="queryParam.queryCond.providerId" placeholder="请选择供应商" clearable size="small"
          style="width: 180px"
        >
          <el-option v-for="item in providerOptions" :key="item.id" :label="item.name" :value="item.id"/>
        </el-select>
      </el-form-item>
      <el-form-item label="模型名称" prop="modelName">
        <el-input
          v-model="queryParam.queryCond.modelName" placeholder="请输入模型名称" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="模型编码" prop="modelCode">
        <el-input
          v-model="queryParam.queryCond.modelCode" placeholder="请输入模型编码" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="模型类型" prop="modelType">
        <el-select v-model="queryParam.queryCond.modelType" placeholder="请选择模型类型" clearable size="small">
          <el-option
            v-for="item in AiModelType.getList()" :key="item.value" :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="modelStatus">
        <el-select v-model="queryParam.queryCond.modelStatus" placeholder="请选择状态" clearable size="small">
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
          v-hasPerm="['ai:model:add']"
        >
          新增
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success" icon="el-icon-edit" size="small" :disabled="single" @click="handleUpdate"
          v-hasPerm="['ai:model:update']"
        >
          修改
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger" icon="el-icon-delete" size="small" :disabled="single" @click="handleDelete"
          v-hasPerm="['ai:model:delete']"
        >
          删除
        </el-button>
      </el-col>
      <right-toolbar v-model:show-search="showSearch" @query-table="getModelList"/>
    </el-row>

    <el-table v-loading="loading" :data="modelList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="模型名称" align="center" prop="modelName" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ scope.row.modelName }}</span>
          <el-tag
            v-if="scope.row.modelDefault === AgileYesNo.YES" type="success" size="small"
            style="margin-left: 6px"
          >默认
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="模型编码" align="center" prop="modelCode" :show-overflow-tooltip="true"/>
      <el-table-column label="所属供应商" align="center" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ getProviderName(scope.row.providerId) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="模型类型" align="center" width="100">
        <template #default="scope">
          <el-tag :type="AiModelType.getTag(scope.row.modelType)">
            {{ AiModelType.getLabel(scope.row.modelType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="上下文长度" align="center" prop="contextLength" width="100"/>
      <el-table-column label="向量维度" align="center" prop="dimension" width="90"/>
      <el-table-column label="能力标签" align="center" prop="capabilities" :show-overflow-tooltip="true"/>
      <el-table-column label="状态" align="center" width="90">
        <template #default="scope">
          <el-switch
            v-model="scope.row.modelStatus" :active-value="AgileSwitchStatus.ENABLE"
            :inactive-value="AgileSwitchStatus.DISABLE"
            @change="handleStatusChange(scope.row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="排序" align="center" prop="sort" width="70"/>
      <el-table-column label="操作" align="center" class-name="small-padding table-operation" min-width="280px">
        <template #default="scope">
          <el-button
            size="small" link icon="el-icon-edit" @click="handleUpdate(scope.row)"
            v-hasPerm="['ai:model:update']"
          >
            编辑
          </el-button>
          <el-button
            size="small" link icon="el-icon-star-off" @click="handleSetDefault(scope.row)"
            :disabled="scope.row.modelDefault === AgileYesNo.YES"
            v-hasPerm="['ai:model:update']"
          >
            设为默认
          </el-button>
          <el-button
            size="small" link icon="el-icon-connection" @click="handleTest(scope.row)"
            v-hasPerm="['ai:model:test']"
          >
            测试连接
          </el-button>
          <el-button
            size="small" link icon="el-icon-delete" @click="handleDelete(scope.row)"
            v-hasPerm="['ai:model:delete']"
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
      @pagination="getModelList"
    />

    <!-- 添加或修改AI模型对话框 -->
    <el-dialog :title="dialogTitle" v-model="openDialog" width="680px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="所属供应商" prop="providerId">
              <el-select v-model="form.providerId" placeholder="请选择供应商" style="width: 100%">
                <el-option v-for="item in providerOptions" :key="item.id" :label="item.name" :value="item.id"/>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="模型类型" prop="modelType">
              <el-select v-model="form.modelType" placeholder="请选择模型类型" style="width: 100%">
                <el-option
                  v-for="item in AiModelType.getList()" :key="item.value" :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="模型名称" prop="modelName">
              <el-input v-model="form.modelName" placeholder="请输入模型名称"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="模型编码" prop="modelCode">
              <el-input v-model="form.modelCode" placeholder="例如 gpt-4o、deepseek-chat"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="上下文长度" prop="contextLength">
              <el-input-number
                v-model="form.contextLength" :min="0" :max="10000000" controls-position="right"
                style="width: 100%" placeholder="可选，如 128000"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="向量维度" prop="dimension">
              <el-input-number
                v-model="form.dimension" :min="1" :max="2000" controls-position="right"
                style="width: 100%" placeholder="向量模型填写 1~2000"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否默认" prop="modelDefault">
              <el-radio-group v-model="form.modelDefault">
                <el-radio v-for="item in AgileYesNo.getList()" :key="item.value" :value="item.value">
                  {{ item.label }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="modelStatus">
              <el-radio-group v-model="form.modelStatus">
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
          <el-col :span="12">
            <el-form-item label="能力标签" prop="capabilities">
              <el-input v-model="form.capabilities" placeholder="如 function_call,vision"/>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="默认参数" prop="defaultParams">
          <el-input
            v-model="form.defaultParams" type="textarea" :rows="3"
            placeholder="JSON 格式，如 {&quot;temperature&quot;:0.7,&quot;max_tokens&quot;:2048}"
          />
        </el-form-item>
        <el-form-item label="模型描述" prop="modelDesc">
          <el-input v-model="form.modelDesc" type="textarea" :rows="2" placeholder="请输入模型描述"/>
        </el-form-item>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button v-if="form.providerId && form.modelCode" type="info" plain @click="handleTestForm">
          测试连接
        </el-button>
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div></template>
    </el-dialog>

    <!-- 模型连接测试结果对话框 -->
    <el-dialog title="模型连接测试" v-model="openTestDialog" width="520px" append-to-body>
      <div v-loading="testLoading" style="min-height: 80px">
        <div v-if="!testLoading && testResult">
          <el-alert
            :title="testResult.success ? '模型连接测试成功' : '模型连接测试失败'"
            :type="testResult.success ? 'success' : 'error'" :closable="false" show-icon
            style="margin-bottom: 12px"
          />
          <div class="test-info-row"><span class="test-info-label">模型：</span>{{ testResult.model || '-' }}</div>
          <div class="test-info-row">
            <span class="test-info-label">耗时：</span>
            {{ testResult.latencyMs != null ? testResult.latencyMs + ' ms' : '-' }}
          </div>
          <div v-if="testResult.success" class="test-info-row">
            <span class="test-info-label">返回样例：</span>{{ testResult.sample || '-' }}
          </div>
          <div v-else class="test-info-row">
            <span class="test-info-label">错误信息：</span>{{ testResult.error || '-' }}
          </div>
        </div>
        <div v-if="!testLoading && !testResult" class="test-info-row">暂无测试结果</div>
      </div>
      <template #footer><div class="dialog-footer">
        <el-button @click="openTestDialog = false">关 闭</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
import {
  selectAiModelPage,
  detailAiModel,
  addAiModel,
  updateAiModel,
  deleteAiModel,
  setDefaultAiModel,
  testAiModel
} from '@/api/ai/model'
import { selectAiProviderOptions } from '@/api/ai/provider'

export default {
  name: 'AiModel',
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
      // AI模型表格数据
      modelList: [],
      // 供应商下拉选项
      providerOptions: [],
      // 弹出层标题
      dialogTitle: '',
      // 是否显示弹出层
      openDialog: false,
      // 测试连接对话框
      openTestDialog: false,
      testLoading: false,
      testResult: null,
      // 查询参数
      queryParam: {
        pageTotal: 0,
        pageSize: 10,
        currentPage: 1,
        queryCond: {
          providerId: undefined,
          modelName: undefined,
          modelCode: undefined,
          modelType: undefined,
          modelStatus: undefined
        }
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        providerId: [
          { required: true, message: '供应商不能为空', trigger: 'change' }
        ],
        modelName: [
          { required: true, message: '模型名称不能为空', trigger: 'blur' }
        ],
        modelCode: [
          { required: true, message: '模型编码不能为空', trigger: 'blur' }
        ],
        modelType: [
          { required: true, message: '模型类型不能为空', trigger: 'change' }
        ]
      }
    }
  },
  computed: {
    providerNameMap() {
      const map = {}
      this.providerOptions.forEach(item => {
        map[item.id] = item.name
      })
      return map
    }
  },
  created() {
    this.getProviderOptions()
    this.getModelList()
  },
  methods: {
    /** 查询供应商下拉选项 */
    getProviderOptions() {
      selectAiProviderOptions({}).then(response => {
        if (response && response.code === '0000') {
          this.providerOptions = response.data || []
        }
      })
    },
    /** 查询AI模型列表 */
    getModelList() {
      this.loading = true
      selectAiModelPage(this.queryParam).then(response => {
        if (response && response.code === '0000') {
          this.queryParam.pageTotal = (response.data && response.data.pageTotal) || 0
          this.modelList = (response.data && response.data.records) || []
        } else {
          this.modelList = []
        }
        this.loading = false
      })
    },
    /** 供应商名称 */
    getProviderName(providerId) {
      return this.providerNameMap[providerId] || providerId || '-'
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
        providerId: undefined,
        modelName: undefined,
        modelCode: undefined,
        modelType: this.AiModelType.CHAT,
        contextLength: undefined,
        dimension: undefined,
        capabilities: undefined,
        defaultParams: undefined,
        modelDefault: this.AgileYesNo.NO,
        modelStatus: this.AgileSwitchStatus.DISABLE,
        modelDesc: undefined,
        sort: 0
      }
      this.resetForm('form')
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParam.currentPage = 1
      this.getModelList()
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
      this.dialogTitle = '添加AI模型'
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const target = row && row.id ? row : this.selectRowList[0]
      if (!target) {
        return
      }
      detailAiModel(target.id).then(response => {
        if (response && response.code === '0000' && response.data) {
          this.form = response.data
          this.openDialog = true
          this.dialogTitle = '修改AI模型'
        }
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          return
        }
        const data = {
          id: this.form.id,
          providerId: this.form.providerId,
          modelName: this.form.modelName,
          modelCode: this.form.modelCode,
          modelType: this.form.modelType,
          contextLength: this.form.contextLength,
          dimension: this.form.dimension,
          capabilities: this.form.capabilities,
          defaultParams: this.form.defaultParams,
          modelDefault: this.form.modelDefault,
          modelStatus: this.form.modelStatus,
          modelDesc: this.form.modelDesc,
          sort: this.form.sort
        }
        if (this.form.id) {
          updateAiModel(data).then(response => {
            if (response && response.code === '0000') {
              this.messageSuccess('修改成功')
              this.openDialog = false
              this.getModelList()
            }
          })
        } else {
          addAiModel(data).then(response => {
            if (response && response.code === '0000') {
              this.messageSuccess('新增成功')
              this.openDialog = false
              this.getModelList()
            }
          })
        }
      })
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const target = row && row.id ? row : this.selectRowList[0]
      if (!target) {
        return
      }
      this.$confirm('请确认是否删除模型《' + target.modelName + '》的数据项?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return deleteAiModel(target.id)
      }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('删除成功')
          this.getModelList()
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 设为默认模型 */
    handleSetDefault(row) {
      this.$confirm('确认要将模型《' + row.modelName + '》设为默认模型吗?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return setDefaultAiModel(row.id)
      }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('设置默认成功')
          this.getModelList()
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 执行模型连接测试 */
    runTest(payload) {
      this.testResult = null
      this.testLoading = true
      this.openTestDialog = true
      testAiModel(payload).then(result => {
        this.testResult = result || { success: false, error: '测试返回为空' }
        this.testLoading = false
      }).catch(err => {
        this.testResult = { success: false, error: (err && err.message) || '模型测试失败' }
        this.testLoading = false
      })
    },
    /** 行操作：测试连接 */
    handleTest(row) {
      this.runTest({
        modelId: row.id,
        providerId: row.providerId,
        modelCode: row.modelCode
      })
    },
    /** 表单：测试连接 */
    handleTestForm() {
      if (!this.form.providerId || !this.form.modelCode) {
        this.messageWarning('请先选择供应商并填写模型编码')
        return
      }
      this.runTest({
        modelId: this.form.id,
        providerId: this.form.providerId,
        modelCode: this.form.modelCode
      })
    },
    /** 模型状态修改 */
    handleStatusChange(row) {
      const newStatus = row.modelStatus
      const oldStatus = newStatus === this.AgileSwitchStatus.ENABLE ? this.AgileSwitchStatus.DISABLE : this.AgileSwitchStatus.ENABLE
      const text = this.AgileSwitchStatus.getLabel(newStatus)
      this.$confirm('确认要' + text + '"' + row.modelName + '"模型吗?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        const data = {
          id: row.id,
          providerId: row.providerId,
          modelName: row.modelName,
          modelCode: row.modelCode,
          modelType: row.modelType,
          contextLength: row.contextLength,
          dimension: row.dimension,
          capabilities: row.capabilities,
          defaultParams: row.defaultParams,
          modelDefault: row.modelDefault,
          modelStatus: newStatus,
          modelDesc: row.modelDesc,
          sort: row.sort
        }
        return updateAiModel(data).then(response => {
          if (response && response.code === '0000') {
            this.messageSuccess(text + '成功')
          } else {
            row.modelStatus = oldStatus
          }
        })
      }).catch(() => {
        row.modelStatus = oldStatus
      })
    }
  }
}
</script>

<style scoped>
  .test-info-row {
    line-height: 28px;
    color: #606266;
    word-break: break-all;
  }

  .test-info-label {
    color: #909399;
  }
</style>
