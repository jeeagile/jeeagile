<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParam" :inline="true" label-width="80px">
      <el-form-item label="操作模块" prop="operateModule">
        <el-input v-model="queryParam.queryCond.operateModule" placeholder="请输入操作模块" clearable style="width: 240px;"
                  size="small" @keyup.enter="handleQuery"/>
      </el-form-item>
      <el-form-item label="操作人员" prop="operateUser">
        <el-input v-model="queryParam.queryCond.operateUser" placeholder="请输入操作人员" clearable style="width: 240px;"
                  size="small" @keyup.enter="handleQuery"/>
      </el-form-item>
      <el-form-item label="操作类型" prop="operateType">
        <el-select v-model="queryParam.queryCond.operateType" placeholder="操作类型" clearable size="small"
                   style="width: 240px">
          <el-option v-for="item in AgileOperateType.getList()" :key="item.value" :label="item.label"
                     :value="item.value"/>
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParam.queryCond.status" placeholder="操作状态" clearable size="small" style="width: 240px">
          <el-option v-for="item in AgileSuccessFail.getList()" :key="item.value" :label="item.label"
                     :value="item.value"/>
        </el-select>
      </el-form-item>
      <el-form-item label="操作时间">
        <el-date-picker v-model="dateRange" size="small" style="width: 240px" value-format="YYYY-MM-DD" type="daterange"
                        range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期"/>
      </el-form-item>
      <el-form-item>
        <el-button class="el-button--cyan" icon="el-icon-search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="danger" icon="el-icon-delete" size="small" :disabled="single" @click="handleDelete"
                   v-hasPerm="['logger:operate:delete']">
          删除
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" icon="el-icon-delete" size="small" @click="handleClear"
                   v-hasPerm="['logger:operate:clear']">
          清空
        </el-button>
      </el-col>
      <el-button type="warning" icon="el-icon-download" size="small" @click="handleExport"
                 v-hasPerm="['logger:operate:export']">
        导出
      </el-button>
      <right-toolbar v-model:show-search="showSearch" @queryTable="getLoggerList"/>
    </el-row>

    <el-table v-loading="loading" :data="loggerList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="操作模块" align="center" prop="operateModule" :show-overflow-tooltip="true"/>
      <el-table-column label="操作类型" align="center" prop="operateType">
        <template #default="scope">
          {{AgileOperateType.getLabel(scope.row.operateType)}}
        </template>
      </el-table-column>
      <el-table-column label="操作人员" align="center" prop="operateUser"/>
      <el-table-column label="请求方式" align="center" prop="requestMethod"/>
      <el-table-column label="操作主机" align="center" prop="operateIp" width="150" :show-overflow-tooltip="true"/>
      <el-table-column label="操作地址" align="center" prop="operateAddress" :show-overflow-tooltip="true"/>
      <el-table-column label="操作状态" align="center" prop="status">
        <template #default="scope">
          <el-tag size="small" :type="AgileSuccessFail.getTag(scope.row.status)">
            {{AgileSuccessFail.getLabel(scope.row.status)}}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作日期" align="center" prop="createTime" width="180"/>
      <el-table-column label="执行时间" align="center" prop="executeTime" :show-overflow-tooltip="true">
        <template #default="scope">
          <el-tag v-if="scope.row.executeTime < 30000" type="success" size="small">{{scope.row.executeTime}}ms</el-tag>
          <el-tag v-else-if="scope.row.executeTime < 90000" type="warning" size="small">{{scope.row.executeTime}}ms
          </el-tag>
          <el-tag v-else size="small" type="danger">{{scope.row.executeTime}}ms</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding table-operation" min-width="70px">
        <template #default="scope">
          <el-button size="small" link icon="el-icon-view" @click="handleView(scope.row)"
                     v-hasPerm="['logger:operate:detail']">
            详细
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <!-- 分页 -->
    <pagination v-show="queryParam.pageTotal>0" :total-page="queryParam.pageTotal"
                v-model:current-page="queryParam.currentPage" v-model:limit="queryParam.pageSize"
                @pagination="getLoggerList"/>

    <!-- 操作日志详细 -->
    <el-dialog title="操作日志详细" v-model="openDialog" width="700px" append-to-body>
      <el-form ref="form" :model="form" label-width="100px" size="small">
        <el-row>
          <el-col :span="24">
            <el-form-item label="操作模块：">{{ form.operateModule }} / {{AgileOperateType.getLabel(form.operateType)}}
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="操作描述：">{{ form.operateNotes }}</el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="请求方式：">{{ form.requestMethod }}</el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="执行时间：">{{ form.executeTime }}ms</el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="登录信息：">{{ form.operateUser }} / {{ form.operateIp }} / {{ form.operateAddress }}
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="服务地址：">{{ form.serverAddress }}{{ form.requestUri }}</el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="操作方法：">{{ form.executeMethod }}</el-form-item>
          </el-col>
          <el-col :span="24" v-if="form.requestParam">
            <el-form-item label="请求参数：">{{ form.requestParam }}</el-form-item>
          </el-col>
          <el-col :span="24" v-if="form.responseParam">
            <el-form-item label="返回参数：">{{ form.responseParam }}</el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="操作状态：">
              <el-tag size="small" :type="AgileSuccessFail.getTag(form.status)">
                {{AgileSuccessFail.getLabel(form.status)}}
              </el-tag>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="操作时间：">{{ form.createTime }}</el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item v-if="form.status === '1'" label="操作信息：">{{ form.message }}</el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button @click="openDialog = false">关 闭</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
  import { selectOperateLoggerPage, deleteOperateLogger, clearOperateLogger, exportOperateLogger } from '@/api/system/logger/operate'

  export default {
    name: 'Operate',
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
        // 表格数据
        loggerList: [],
        // 是否显示弹出层
        openDialog: false,
        // 日期范围
        dateRange: [],
        // 表单参数
        form: {},
        // 查询参数
        queryParam: {
          pageTotal: 0,
          pageSize: 10,
          currentPage: 1,
          queryCond: {
            operateModule: undefined,
            operateType: undefined,
            operateUser: undefined,
            status: undefined,
            excelName: '操作日志'
          }
        }
      }
    },
    created() {
      this.getLoggerList()
    },
    methods: {
      /** 查询登录日志 */
      getLoggerList() {
        this.loading = true
        selectOperateLoggerPage(this.queryParam).then(response => {
            this.queryParam.pageTotal = (response.data && response.data.pageTotal) || 0
            this.loggerList = (response.data && response.data.records) || []
            this.loading = false
          }
        )
      },
      /** 搜索按钮操作 */
      handleQuery() {
        this.queryParam.currentPage = 1
        this.getLoggerList()
      },
      /** 重置按钮操作 */
      resetQuery() {
        this.dateRange = []
        this.resetForm('queryForm')
        this.handleQuery()
      },
      /** 多选框选中数据 */
      handleSelectionChange(selection) {
        this.selectRowList = selection
        this.single = selection.length != 1
        this.multiple = !selection.length
      },
      /** 详细按钮操作 */
      handleView(row) {
        this.openDialog = true
        this.form = row
      },
      /** 删除按钮操作 */
      handleDelete(row) {
        row = undefined === row.id ? this.selectRowList[0] : row
        this.$confirm('是否确认删除日志编号为"' + row.id + '"的数据项?', '警告', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          return deleteOperateLogger(row.id)
        }).then(() => {
          this.getLoggerList()
          this.messageSuccess('删除成功')
        })
      },
      /** 清空按钮操作 */
      handleClear() {
        this.$confirm('是否确认清空所有操作日志数据项?', '警告', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          return clearOperateLogger()
        }).then(() => {
          this.getLoggerList()
          this.messageSuccess('清空成功')
        })
      },
      /** 导出按钮操作 */
      handleExport() {
        this.$confirm('请确认是否导出操作日志数据项?', '警告', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          return exportOperateLogger(this.queryParam.queryCond)
        })
      }
    }
  }
</script>

