<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParam" :inline="true" label-width="80px">
      <el-form-item label="技能名称" prop="skillName">
        <el-input
          v-model="queryParam.queryCond.skillName" placeholder="请输入技能名称" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="技能编码" prop="skillCode">
        <el-input
          v-model="queryParam.queryCond.skillCode" placeholder="请输入技能编码" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="skillStatus">
        <el-select v-model="queryParam.queryCond.skillStatus" placeholder="请选择状态" clearable size="small">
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
          v-hasPerm="['ai:skill:add']"
        >
          新增
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success" icon="el-icon-edit" size="small" :disabled="single" @click="handleUpdate"
          v-hasPerm="['ai:skill:update']"
        >
          修改
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger" icon="el-icon-delete" size="small" :disabled="single" @click="handleDelete"
          v-hasPerm="['ai:skill:delete']"
        >
          删除
        </el-button>
      </el-col>
      <right-toolbar v-model:show-search="showSearch" @query-table="getSkillList"/>
    </el-row>

    <el-table v-loading="loading" :data="skillList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="技能名称" align="center" prop="skillName" :show-overflow-tooltip="true"/>
      <el-table-column label="技能编码" align="center" prop="skillCode" :show-overflow-tooltip="true"/>
      <el-table-column label="状态" align="center" width="90">
        <template #default="scope">
          <el-switch
            v-model="scope.row.skillStatus" :active-value="AgileSwitchStatus.ENABLE"
            :inactive-value="AgileSwitchStatus.DISABLE"
            @change="handleStatusChange(scope.row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="排序" align="center" prop="sort" width="70"/>
      <el-table-column label="技能描述" align="center" prop="skillDesc" :show-overflow-tooltip="true"/>
      <el-table-column label="操作" align="center" class-name="small-padding table-operation" min-width="150px">
        <template #default="scope">
          <el-button
            size="small" link icon="el-icon-edit" @click="handleUpdate(scope.row)"
            v-hasPerm="['ai:skill:update']"
          >
            编辑
          </el-button>
          <el-button
            size="small" link icon="el-icon-delete" @click="handleDelete(scope.row)"
            v-hasPerm="['ai:skill:delete']"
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
      @pagination="getSkillList"
    />

    <!-- 添加或修改AI技能对话框 -->
    <el-dialog :title="dialogTitle" v-model="openDialog" width="700px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="技能编码" prop="skillCode">
              <el-input v-model="form.skillCode" placeholder="请输入技能编码"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="技能名称" prop="skillName">
              <el-input v-model="form.skillName" placeholder="请输入技能名称"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="skillStatus">
              <el-radio-group v-model="form.skillStatus">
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
        </el-row>
        <el-form-item label="技能描述" prop="skillDesc">
          <el-input v-model="form.skillDesc" type="textarea" :rows="2" placeholder="请输入技能描述"/>
        </el-form-item>
        <el-form-item label="技能内容" prop="skillContent">
          <el-input
            v-model="form.skillContent" type="textarea" :rows="12"
            placeholder="请输入技能内容（提示词/操作指引）"
          />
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
  selectAiSkillPage,
  detailAiSkill,
  addAiSkill,
  updateAiSkill,
  deleteAiSkill
} from '@/api/ai/skill'

export default {
  name: 'AiSkill',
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
      // AI技能表格数据
      skillList: [],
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
          skillName: undefined,
          skillCode: undefined,
          skillStatus: undefined
        }
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        skillName: [
          { required: true, message: '技能名称不能为空', trigger: 'blur' }
        ],
        skillCode: [
          { required: true, message: '技能编码不能为空', trigger: 'blur' }
        ]
      }
    }
  },
  created() {
    this.getSkillList()
  },
  methods: {
    /** 查询AI技能列表 */
    getSkillList() {
      this.loading = true
      selectAiSkillPage(this.queryParam).then(response => {
        if (response && response.code === '0000') {
          this.queryParam.pageTotal = (response.data && response.data.pageTotal) || 0
          this.skillList = (response.data && response.data.records) || []
        } else {
          this.skillList = []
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
        skillCode: undefined,
        skillName: undefined,
        skillContent: undefined,
        skillDesc: undefined,
        skillStatus: this.AgileSwitchStatus.DISABLE,
        sort: 0
      }
      this.resetForm('form')
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParam.currentPage = 1
      this.getSkillList()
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
      this.dialogTitle = '添加AI技能'
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const target = row && row.id ? row : this.selectRowList[0]
      if (!target) {
        return
      }
      detailAiSkill(target.id).then(response => {
        if (response && response.code === '0000' && response.data) {
          this.form = response.data
          this.openDialog = true
          this.dialogTitle = '修改AI技能'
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
          skillCode: this.form.skillCode,
          skillName: this.form.skillName,
          skillContent: this.form.skillContent,
          skillDesc: this.form.skillDesc,
          skillStatus: this.form.skillStatus,
          sort: this.form.sort
        }
        if (this.form.id) {
          updateAiSkill(data).then(response => {
            if (response && response.code === '0000') {
              this.messageSuccess('修改成功')
              this.openDialog = false
              this.getSkillList()
            }
          })
        } else {
          addAiSkill(data).then(response => {
            if (response && response.code === '0000') {
              this.messageSuccess('新增成功')
              this.openDialog = false
              this.getSkillList()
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
      this.$confirm('请确认是否删除技能《' + target.skillName + '》的数据项?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return deleteAiSkill(target.id)
      }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('删除成功')
          this.getSkillList()
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 技能状态修改 */
    handleStatusChange(row) {
      const newStatus = row.skillStatus
      const oldStatus = newStatus === this.AgileSwitchStatus.ENABLE ? this.AgileSwitchStatus.DISABLE : this.AgileSwitchStatus.ENABLE
      const text = this.AgileSwitchStatus.getLabel(newStatus)
      this.$confirm('确认要' + text + '"' + row.skillName + '"技能吗?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        const data = {
          id: row.id,
          skillCode: row.skillCode,
          skillName: row.skillName,
          skillContent: row.skillContent,
          skillDesc: row.skillDesc,
          skillStatus: newStatus,
          sort: row.sort
        }
        return updateAiSkill(data).then(response => {
          if (response && response.code === '0000') {
            this.messageSuccess(text + '成功')
          } else {
            row.skillStatus = oldStatus
          }
        })
      }).catch(() => {
        row.skillStatus = oldStatus
      })
    }
  }
}
</script>
