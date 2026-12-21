<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParam" :inline="true" label-width="80px">
      <el-form-item label="登录用户" prop="loginName">
        <el-input v-model="queryParam.queryCond.loginName" placeholder="请输入登录用户名" clearable style="width: 240px;"
                  size="small" @keyup.enter="handleQuery"/>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParam.queryCond.status" placeholder="登录状态" clearable size="small" style="width: 240px">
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
                   v-hasPerm="['logger:login:delete']">
          删除
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" icon="el-icon-delete" size="small" @click="handleClean"
                   v-hasPerm="['logger:login:clear']">
          清空
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" icon="el-icon-download" size="small" @click="handleExport"
                   v-hasPerm="['logger:login:export']">
          导出
        </el-button>
      </el-col>
      <right-toolbar v-model:show-search="showSearch" @queryTable="getLoginList"/>
    </el-row>

    <el-table v-loading="loading" :data="loginList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="登录用户名" align="center" prop="loginName"/>
      <el-table-column label="主机" align="center" prop="loginIp" width="150" :show-overflow-tooltip="true"/>
      <el-table-column label="登录地址" align="center" prop="loginAddress" :show-overflow-tooltip="true"/>
      <el-table-column label="设备名称" align="center" prop="loginDevice" :show-overflow-tooltip="true"/>
      <el-table-column label="操作系统" align="center" prop="loginOs" :show-overflow-tooltip="true"/>
      <el-table-column label="浏览器" align="center" prop="loginBrowser" :show-overflow-tooltip="true"/>
      <el-table-column label="登录状态" align="center" prop="status">
        <template #default="scope">
          <el-tag size="small" :type="AgileSuccessFail.getTag(scope.row.status)">
            {{AgileSuccessFail.getLabel(scope.row.status)}}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="登录信息" align="center" prop="message" :show-overflow-tooltip="true"/>
      <el-table-column label="登录日期" align="center" prop="loginTime" width="180"/>
    </el-table>
    <!-- 分页 -->
    <pagination v-show="queryParam.pageTotal>0" :total-page="queryParam.pageTotal"
                v-model:current-page="queryParam.currentPage" v-model:limit="queryParam.pageSize"
                @pagination="getLoginList"/>
  </div>
</template>

<script>
  import { selectLoginLoggerPage, deleteLoginLogger, cleanLoginLogger, exportLoginLogger } from '@/api/system/logger/login'

  export default {
    name: 'Login',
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
        loginList: [],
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
            title: undefined,
            type: undefined,
            status: undefined,
            loginName: undefined,
            excelName: '登录日志'
          }
        }
      }
    },
    created() {
      this.getLoginList()
    },
    methods: {
      /** 查询登录日志 */
      getLoginList() {
        this.loading = true
        selectLoginLoggerPage(this.queryParam).then(response => {
            this.queryParam.pageTotal = (response.data && response.data.pageTotal) || 0
            this.loginList = (response.data && response.data.records) || []
            this.loading = false
          }
        )
      },
      /** 搜索按钮操作 */
      handleQuery() {
        this.queryParam.currentPage = 1
        this.getLoginList()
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
          return deleteLoginLogger(row.id)
        }).then(() => {
          this.getLoginList()
          this.messageSuccess('删除成功')
        })
      },
      /** 清空按钮操作 */
      handleClean() {
        this.$confirm('是否确认清空所有操作日志数据项?', '警告', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          return cleanLoginLogger()
        }).then(() => {
          this.getLoginList()
          this.messageSuccess('清空成功')
        })
      },
      /** 导出按钮操作 */
      handleExport() {
        this.$confirm('请确认是否导出登录日志数据项?', '警告', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          return exportLoginLogger(this.queryParam.queryCond)
        })
      }
    }
  }
</script>

