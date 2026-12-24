<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParam" :inline="true" label-width="80px">
      <el-form-item label="工作流" prop="queryCond.workflowId">
        <el-select
          v-model="queryParam.queryCond.workflowId" placeholder="请选择工作流" clearable filterable
          size="small" style="width: 220px"
        >
          <el-option
            v-for="item in workflowOptions" :key="item.id"
            :label="item.name || item.code || item.id" :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="运行状态" prop="queryCond.runStatus">
        <el-select
          v-model="queryParam.queryCond.runStatus" placeholder="请选择状态" clearable size="small"
          style="width: 140px"
        >
          <el-option
            v-for="item in AiRunStatus.getList()" :key="item.value" :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="运行模式" prop="queryCond.runMode">
        <el-select
          v-model="queryParam.queryCond.runMode" placeholder="请选择模式" clearable size="small"
          style="width: 140px"
        >
          <el-option
            v-for="item in AiRunMode.getList()" :key="item.value" :label="item.label"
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
        <el-button icon="el-icon-refresh" size="small" @click="getRunList">刷新</el-button>
      </el-col>
      <right-toolbar v-model:show-search="showSearch" @query-table="getRunList"/>
    </el-row>

    <el-table v-loading="loading" :data="runList">
      <el-table-column label="工作流名称" align="center" min-width="150" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ scope.row.workflowName || scope.row.workflowId || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="版本" align="center" width="80">
        <template #default="scope">
          <span>{{ formatVersion(scope.row) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="运行模式" align="center" width="90">
        <template #default="scope">
          <el-tag size="small" :type="AiRunMode.getTag(scope.row.runMode)">
            {{ AiRunMode.getLabel(scope.row.runMode) || scope.row.runMode || '-' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="运行状态" align="center" width="90">
        <template #default="scope">
          <el-tag size="small" :type="AiRunStatus.getTag(scope.row.runStatus)">
            {{ AiRunStatus.getLabel(scope.row.runStatus) || scope.row.runStatus || '-' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="开始时间" align="center" prop="startTime" width="170"/>
      <el-table-column label="耗时" align="center" width="100">
        <template #default="scope">
          <span>{{ formatDuration(scope.row.durationMs) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="Token（输入/输出）" align="center" min-width="130">
        <template #default="scope">
          <span>{{ formatTokens(scope.row) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding table-operation" width="100">
        <template #default="scope">
          <el-button
            size="small" link icon="el-icon-view" @click="handleDetail(scope.row)"
            v-hasPerm="['ai:run:detail']"
          >
            详情
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="queryParam.pageTotal>0" :total-page="queryParam.pageTotal"
      v-model:current-page="queryParam.currentPage" v-model:limit="queryParam.pageSize"
      @pagination="getRunList"
    />

    <!-- 执行日志详情抽屉 -->
    <el-drawer
      v-model="openDetailDrawer" title="执行日志详情" size="880px" append-to-body
      @close="handleDetailClose"
    >
      <div v-loading="detailLoading" class="run-detail">
        <div class="run-detail-header">
          <span class="run-detail-title">{{ runDetail.workflowName || runDetail.workflowId || '运行日志' }}</span>
          <el-tag size="small" :type="AiRunStatus.getTag(runDetail.runStatus)">
            {{ AiRunStatus.getLabel(runDetail.runStatus) || runDetail.runStatus || '-' }}
          </el-tag>
          <el-tag v-if="runDetail.runMode" size="small" :type="AiRunMode.getTag(runDetail.runMode)">
            {{ AiRunMode.getLabel(runDetail.runMode) || runDetail.runMode }}
          </el-tag>
          <span v-if="runDetail.runStatus === 'running'" class="run-detail-tip">
            （运行中，可点击刷新查看最新进度）
          </span>
          <el-button
            size="small" icon="el-icon-refresh" :loading="detailLoading" style="margin-left: auto"
            @click="refreshDetail"
          >
            刷新
          </el-button>
        </div>

        <el-descriptions :column="2" border size="small" class="run-detail-desc">
          <el-descriptions-item label="运行ID">{{ runDetail.id || '-' }}</el-descriptions-item>
          <el-descriptions-item label="工作流ID">{{ runDetail.workflowId || '-' }}</el-descriptions-item>
          <el-descriptions-item label="版本">{{ formatVersion(runDetail) }}</el-descriptions-item>
          <el-descriptions-item label="运行模式">
            {{ AiRunMode.getLabel(runDetail.runMode) || runDetail.runMode || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ runDetail.startTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ runDetail.endTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="耗时">{{ formatDuration(runDetail.durationMs) }}</el-descriptions-item>
          <el-descriptions-item label="Token">{{ formatTokens(runDetail) }}</el-descriptions-item>
          <el-descriptions-item label="错误信息" :span="2">
            <span v-if="runDetail.errorMsg" class="error-message">{{ runDetail.errorMsg }}</span>
            <span v-else>-</span>
          </el-descriptions-item>
        </el-descriptions>

        <el-collapse v-model="activeCollapse" class="run-detail-collapse">
          <el-collapse-item title="运行输入" name="input">
            <pre class="json-block">{{ formatJson(runDetail.runInput) }}</pre>
          </el-collapse-item>
          <el-collapse-item title="运行输出" name="output">
            <pre class="json-block">{{ formatJson(runDetail.runOutput) }}</pre>
          </el-collapse-item>
        </el-collapse>

        <div class="run-detail-section">
          <div class="run-detail-section-title">节点执行时间线（{{ nodeList.length }}）</div>
          <el-table :data="nodeList" size="small" border>
            <el-table-column type="expand">
              <template #default="scope">
                <div class="node-detail-expand">
                  <div class="node-detail-block">
                    <div class="node-detail-label">节点输入</div>
                    <pre class="json-block">{{ formatJson(scope.row.nodeInput) }}</pre>
                  </div>
                  <div class="node-detail-block">
                    <div class="node-detail-label">节点输出</div>
                    <pre class="json-block">{{ formatJson(scope.row.nodeOutput) }}</pre>
                  </div>
                  <div v-if="scope.row.errorMsg" class="node-detail-block">
                    <div class="node-detail-label">错误信息</div>
                    <pre class="json-block error-block">{{ scope.row.errorMsg }}</pre>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="节点名称" prop="nodeName" min-width="120" :show-overflow-tooltip="true"/>
            <el-table-column label="节点ID" prop="nodeId" min-width="110" :show-overflow-tooltip="true"/>
            <el-table-column label="类型" prop="nodeType" width="110" align="center"/>
            <el-table-column label="状态" width="90" align="center">
              <template #default="scope">
                <el-tag size="small" :type="AiNodeRunStatus.getTag(scope.row.nodeStatus)">
                  {{ AiNodeRunStatus.getLabel(scope.row.nodeStatus) || scope.row.nodeStatus || '-' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="耗时(ms)" prop="durationMs" width="90" align="center"/>
            <el-table-column label="开始时间" prop="startTime" width="160" align="center"/>
            <el-table-column label="错误信息" min-width="150" :show-overflow-tooltip="true">
              <template #default="scope">
                <span v-if="scope.row.errorMsg" class="error-message">{{ scope.row.errorMsg }}</span>
                <span v-else>-</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script>
import { selectAiRunPage, detailAiRun, selectAiRunNodeList } from '@/api/ai/run'
import { selectAiWorkflowOptions } from '@/api/ai/workflow'

export default {
  name: 'AiRun',
  data() {
    return {
      // 显示搜索条件
      showSearch: true,
      // 列表加载
      loading: true,
      runList: [],
      workflowOptions: [],
      queryParam: {
        pageTotal: 0,
        pageSize: 10,
        currentPage: 1,
        queryCond: {
          workflowId: undefined,
          runStatus: undefined,
          runMode: undefined
        }
      },
      // 详情抽屉
      openDetailDrawer: false,
      detailLoading: false,
      currentRunId: '',
      runDetail: {},
      nodeList: [],
      activeCollapse: ['output']
    }
  },
  created() {
    this.loadWorkflowOptions()
    this.applyRouteQuery()
    this.getRunList()
  },
  methods: {
    /** 加载工作流下拉选项 */
    loadWorkflowOptions() {
      selectAiWorkflowOptions({}).then(response => {
        if (response && response.code === '0000') {
          this.workflowOptions = Array.isArray(response.data) ? response.data : []
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 读取路由参数中的工作流筛选 */
    applyRouteQuery() {
      const workflowId = this.$route.query ? this.$route.query.workflowId : undefined
      if (workflowId) {
        this.queryParam.queryCond.workflowId = String(workflowId)
      }
    },
    /** 查询执行日志列表 */
    getRunList() {
      this.loading = true
      selectAiRunPage(this.queryParam).then(response => {
        if (response && response.code === '0000') {
          this.queryParam.pageTotal = (response.data && response.data.pageTotal) || 0
          this.runList = (response.data && response.data.records) || []
        } else {
          this.runList = []
        }
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    /** 搜索 */
    handleQuery() {
      this.queryParam.currentPage = 1
      this.getRunList()
    },
    /** 重置搜索 */
    resetQuery() {
      this.resetForm('queryForm')
      this.queryParam.queryCond = {
        workflowId: undefined,
        runStatus: undefined,
        runMode: undefined
      }
      this.handleQuery()
    },
    /** 打开详情抽屉 */
    handleDetail(row) {
      this.currentRunId = row.id
      this.runDetail = { ...row }
      this.nodeList = []
      this.activeCollapse = ['output']
      this.openDetailDrawer = true
      this.loadRunDetail()
    },
    /** 加载运行详情与节点日志 */
    loadRunDetail() {
      const runId = this.currentRunId
      if (!runId) {
        return
      }
      this.detailLoading = true
      Promise.all([
        detailAiRun(runId).catch(err => ({ error: err })),
        selectAiRunNodeList(runId).catch(err => ({ error: err }))
      ]).then(([detailRes, nodesRes]) => {
        if (runId !== this.currentRunId) {
          return
        }
        if (detailRes && detailRes.code === '0000' && detailRes.data) {
          this.runDetail = detailRes.data
        }
        if (nodesRes && nodesRes.code === '0000') {
          this.nodeList = Array.isArray(nodesRes.data) ? nodesRes.data : []
        }
        this.detailLoading = false
      })
    },
    /** 手动刷新详情 */
    refreshDetail() {
      this.loadRunDetail()
    },
    /** 关闭详情抽屉 */
    handleDetailClose() {
      this.currentRunId = ''
      this.runDetail = {}
      this.nodeList = []
      this.detailLoading = false
    },
    /** 版本展示 */
    formatVersion(row) {
      if (!row) {
        return '-'
      }
      if (row.runMode === 'draft') {
        return '草稿'
      }
      return row.workflowVersion != null ? 'v' + row.workflowVersion : '-'
    },
    /** 耗时展示 */
    formatDuration(durationMs) {
      return durationMs != null ? durationMs + ' ms' : '-'
    },
    /** Token 展示 */
    formatTokens(row) {
      if (!row) {
        return '-'
      }
      const prompt = row.tokensPrompt != null ? row.tokensPrompt : 0
      const completion = row.tokensCompletion != null ? row.tokensCompletion : 0
      return '输入 ' + prompt + ' / 输出 ' + completion
    },
    /** JSON 格式化展示 */
    formatJson(value) {
      if (value === null || value === undefined || value === '') {
        return '（无）'
      }
      if (typeof value === 'string') {
        const text = value.trim()
        if (!text) {
          return '（无）'
        }
        try {
          const parsed = JSON.parse(text)
          return JSON.stringify(parsed, null, 2)
        } catch (e) {
          return value
        }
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
.run-detail-header {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.run-detail-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.run-detail-tip {
  font-size: 12px;
  color: #909399;
}

.run-detail-desc {
  margin-bottom: 12px;
}

.run-detail-collapse {
  margin-bottom: 14px;
}

.run-detail-section-title {
  margin: 6px 0 8px;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.error-message {
  color: #f56c6c;
  word-break: break-all;
}

.json-block {
  margin: 0;
  padding: 8px 10px;
  max-height: 240px;
  overflow: auto;
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  white-space: pre-wrap;
  word-break: break-all;
  font-size: 12px;
  line-height: 1.6;
}

.node-detail-expand {
  padding: 6px 12px;
}

.node-detail-block + .node-detail-block {
  margin-top: 8px;
}

.node-detail-label {
  margin-bottom: 4px;
  font-size: 12px;
  color: #606266;
}

.error-block {
  color: #f56c6c;
  background: #fef0f0;
  border-color: #fde2e2;
}
</style>
