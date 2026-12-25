<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParam" :inline="true" label-width="100px">
      <el-form-item label="供应商名称" prop="providerName">
        <el-input
          v-model="queryParam.queryCond.providerName" placeholder="请输入供应商名称" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="供应商编码" prop="providerCode">
        <el-input
          v-model="queryParam.queryCond.providerCode" placeholder="请输入供应商编码" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="供应商类型" prop="providerType">
        <el-select v-model="queryParam.queryCond.providerType" placeholder="请选择供应商类型" clearable size="small">
          <el-option
            v-for="item in AiProviderType.getList()" :key="item.value" :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="providerStatus">
        <el-select v-model="queryParam.queryCond.providerStatus" placeholder="请选择状态" clearable size="small">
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
          v-hasPerm="['ai:provider:add']"
        >
          新增
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success" icon="el-icon-edit" size="small" :disabled="single" @click="handleUpdate"
          v-hasPerm="['ai:provider:update']"
        >
          修改
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger" icon="el-icon-delete" size="small" :disabled="single" @click="handleDelete"
          v-hasPerm="['ai:provider:delete']"
        >
          删除
        </el-button>
      </el-col>
      <right-toolbar v-model:show-search="showSearch" @query-table="getProviderList"/>
    </el-row>

    <el-table v-loading="loading" :data="providerList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="供应商名称" align="center" prop="providerName" :show-overflow-tooltip="true"/>
      <el-table-column label="供应商编码" align="center" prop="providerCode" :show-overflow-tooltip="true"/>
      <el-table-column label="供应商类型" align="center" width="110">
        <template #default="scope">
          <el-tag :type="AiProviderType.getTag(scope.row.providerType)">
            {{ AiProviderType.getLabel(scope.row.providerType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="基础地址" align="center" prop="baseUrl" :show-overflow-tooltip="true"/>
      <el-table-column label="API Key" align="center" prop="apiKeyMask" width="150"/>
      <el-table-column label="状态" align="center" width="90">
        <template #default="scope">
          <el-switch
            v-model="scope.row.providerStatus" :active-value="AgileSwitchStatus.ENABLE"
            :inactive-value="AgileSwitchStatus.DISABLE"
            @change="handleStatusChange(scope.row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="排序" align="center" prop="sort" width="70"/>
      <el-table-column label="操作" align="center" class-name="small-padding table-operation" min-width="150px">
        <template #default="scope">
          <el-button
            size="small" link icon="el-icon-edit" @click="handleUpdate(scope.row)"
            v-hasPerm="['ai:provider:update']"
          >
            编辑
          </el-button>
          <el-button
            size="small" link icon="el-icon-delete" @click="handleDelete(scope.row)"
            v-hasPerm="['ai:provider:delete']"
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
      @pagination="getProviderList"
    />

    <!-- 添加或修改AI模型供应商对话框 -->
    <el-dialog :title="dialogTitle" v-model="openDialog" width="620px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="供应商名称" prop="providerName">
          <el-input v-model="form.providerName" placeholder="请输入供应商名称"/>
        </el-form-item>
        <el-form-item label="供应商编码" prop="providerCode">
          <el-input v-model="form.providerCode" placeholder="例如 openai、deepseek"/>
        </el-form-item>
        <el-form-item label="供应商类型" prop="providerType">
          <el-select v-model="form.providerType" placeholder="请选择供应商类型" style="width: 100%">
            <el-option
              v-for="item in AiProviderType.getList()" :key="item.value" :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="基础地址" prop="baseUrl">
          <el-input v-model="form.baseUrl" placeholder="请输入模型服务基础地址，如 https://api.openai.com/v1"/>
        </el-form-item>
        <el-form-item label="API Key" prop="apiKey">
          <el-input
            v-model="form.apiKey" type="password" show-password clearable
            :placeholder="form.id ? '留空则不修改，当前：' + (form.apiKeyMask || '已配置') : '请输入 API Key'"
          />
          <div v-if="form.id" class="form-tip">留空则保留原有 API Key，不回显明文。</div>
        </el-form-item>
        <el-form-item label="状态" prop="providerStatus">
          <el-radio-group v-model="form.providerStatus">
            <el-radio v-for="item in AgileSwitchStatus.getList()" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="form.sort" :min="0" :max="9999" controls-position="right" style="width: 100%"/>
        </el-form-item>
        <el-form-item label="供应商描述" prop="providerDesc">
          <el-input v-model="form.providerDesc" type="textarea" :rows="3" placeholder="请输入供应商描述"/>
        </el-form-item>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
import {
  selectAiProviderPage,
  detailAiProvider,
  addAiProvider,
  updateAiProvider,
  deleteAiProvider
} from '@/api/ai/provider'

export default {
  name: 'AiProvider',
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
      // AI模型供应商表格数据
      providerList: [],
      // 弹出层标题
      dialogTitle: '',
      // 是否显示弹出层
      openDialog: false,
      // 查询参数
      queryParam: {
        pageTotal: 0,
        pageSize: 10,
        currentPage: 1,
        queryCond: {
          providerName: undefined,
          providerCode: undefined,
          providerType: undefined,
          providerStatus: undefined
        }
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        providerName: [
          { required: true, message: '供应商名称不能为空', trigger: 'blur' }
        ],
        providerCode: [
          { required: true, message: '供应商编码不能为空', trigger: 'blur' }
        ],
        providerType: [
          { required: true, message: '供应商类型不能为空', trigger: 'change' }
        ]
      }
    }
  },
  created() {
    this.getProviderList()
  },
  methods: {
    /** 查询AI模型供应商列表 */
    getProviderList() {
      this.loading = true
      selectAiProviderPage(this.queryParam).then(response => {
        if (response && response.code === '0000') {
          this.queryParam.pageTotal = (response.data && response.data.pageTotal) || 0
          this.providerList = (response.data && response.data.records) || []
        } else {
          this.providerList = []
        }
        this.loading = false
      })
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
        providerCode: undefined,
        providerName: undefined,
        providerType: this.AiProviderType.OPENAI,
        baseUrl: undefined,
        apiKey: undefined,
        providerStatus: this.AgileSwitchStatus.DISABLE,
        providerDesc: undefined,
        sort: 0
      }
      this.resetForm('form')
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParam.currentPage = 1
      this.getProviderList()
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
      this.dialogTitle = '添加AI模型供应商'
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const target = row && row.id ? row : this.selectRowList[0]
      if (!target) {
        return
      }
      detailAiProvider(target.id).then(response => {
        if (response && response.code === '0000' && response.data) {
          this.form = response.data
          this.form.apiKey = undefined
          this.openDialog = true
          this.dialogTitle = '修改AI模型供应商'
        }
      })
    },
    /** 构造提交数据 */
    buildPayload() {
      const data = {
        id: this.form.id,
        providerCode: this.form.providerCode,
        providerName: this.form.providerName,
        providerType: this.form.providerType,
        baseUrl: this.form.baseUrl,
        providerStatus: this.form.providerStatus,
        providerDesc: this.form.providerDesc,
        sort: this.form.sort
      }
      if (this.form.apiKey) {
        data.apiKey = this.form.apiKey
      }
      return data
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          return
        }
        if (!this.form.id && !this.form.apiKey) {
          this.messageWarning('请输入 API Key')
          return
        }
        const data = this.buildPayload()
        if (this.form.id) {
          updateAiProvider(data).then(response => {
            if (response && response.code === '0000') {
              this.messageSuccess('修改成功')
              this.openDialog = false
              this.getProviderList()
            }
          })
        } else {
          addAiProvider(data).then(response => {
            if (response && response.code === '0000') {
              this.messageSuccess('新增成功')
              this.openDialog = false
              this.getProviderList()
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
      this.$confirm('请确认是否删除供应商《' + target.providerName + '》的数据项?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return deleteAiProvider(target.id)
      }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('删除成功')
          this.getProviderList()
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 供应商状态修改 */
    handleStatusChange(row) {
      const newStatus = row.providerStatus
      const oldStatus = newStatus === this.AgileSwitchStatus.ENABLE ? this.AgileSwitchStatus.DISABLE : this.AgileSwitchStatus.ENABLE
      const text = this.AgileSwitchStatus.getLabel(newStatus)
      this.$confirm('确认要' + text + '"' + row.providerName + '"供应商吗?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        const data = {
          id: row.id,
          providerCode: row.providerCode,
          providerName: row.providerName,
          providerType: row.providerType,
          baseUrl: row.baseUrl,
          providerStatus: newStatus,
          providerDesc: row.providerDesc,
          sort: row.sort
        }
        return updateAiProvider(data).then(response => {
          if (response && response.code === '0000') {
            this.messageSuccess(text + '成功')
          } else {
            row.providerStatus = oldStatus
          }
        })
      }).catch(() => {
        row.providerStatus = oldStatus
      })
    }
  }
}
</script>
