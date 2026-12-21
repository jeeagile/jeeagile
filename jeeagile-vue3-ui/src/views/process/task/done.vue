<template>
  <div class="app-container">
    <el-form :model="queryParam" ref="queryForm" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="流程编码" prop="processCode">
        <el-input v-model="queryParam.queryCond.processCode" placeholder="请输入流程编码" clearable size="small"
                  @keyup.enter="handleQuery"/>
      </el-form-item>
      <el-form-item label="流程名称" prop="processName">
        <el-input v-model="queryParam.queryCond.processName" placeholder="请输入流程名称" clearable size="small"
                  @keyup.enter="handleQuery"/>
      </el-form-item>
      <el-form-item label="发起人" prop="processName">
        <el-input v-model="queryParam.queryCond.startUserName" placeholder="请输入流程发起人名称" clearable size="small"
                  @keyup.enter="handleQuery"/>
      </el-form-item>
      <el-form-item>
        <el-button class="el-button--cyan" icon="el-icon-search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getProcessDoneList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="processList">
      <el-table-column label="流程编码" align="center" prop="processCode"/>
      <el-table-column label="流程名称" align="center" prop="processName" :show-overflow-tooltip="true"/>
      <el-table-column label="发起人" width="150" align="center" prop="startUserName"/>
      <el-table-column label="提交时间" width="150" align="center" prop="startTime"/>
      <el-table-column label="结束时间" width="150" align="center" prop="endTime"/>
      <el-table-column label="操作" align="center" class-name="small-padding table-operation" min-width="95px">
        <template #default="scope">
          <el-button size="small" link icon="el-icon-view" @click="handleDetailOrder(scope.row)">
            查看详细
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <!-- 分页 -->
    <pagination v-show="queryParam.pageTotal>0" :total-page="queryParam.pageTotal"
                v-model:current-page="queryParam.currentPage" v-model:limit="queryParam.pageSize"
                @pagination="getProcessDoneList"/>
  </div>
</template>

<script>
  import {
    selectDonePage
  } from '@/api/process/task'
  export default {
    name: 'Apply',
    data() {
      return {
        // 遮罩层
        loading: true,
        // 显示搜索条件
        showSearch: true,
        taskStatusOptionList: [],
        // 流程列表
        processList: [],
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
      this.getProcessDoneList()
      this.getSysDictDataList('process_task_status').then(response => {
        this.taskStatusOptionList = response.data
      })
    },
    methods: {
      /** 查询流程表单列表 */
      getProcessDoneList() {
        selectDonePage(this.queryParam).then(response => {
            this.queryParam.pageTotal = (response.data && response.data.pageTotal) || 0
            this.processList = (response.data && response.data.records) || []
            this.loading = false
          }
        )
      },
      /** 流程查看 */
      handleDetailOrder(row) {
        this.$router.push({ path: '/process/order/detail/' + row.orderId }).catch(() => {})
      },
      /** 搜索按钮操作 */
      handleQuery() {
        this.queryParam.pageNum = 1
        this.getProcessDoneList()
      },
      /** 重置按钮操作 */
      resetQuery() {
        this.resetForm('queryForm')
        this.handleQuery()
      }
    }
  }
</script>
