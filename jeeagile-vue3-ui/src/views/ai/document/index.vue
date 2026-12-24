<template>
  <div class="app-container">
    <div class="document-header">
      <el-button icon="el-icon-back" size="small" @click="goBack">返回知识库</el-button>
      <div class="document-header-info">
        <span class="document-header-title">{{ knowledgeInfo.kbName || '文档管理' }}</span>
        <el-tag v-if="knowledgeInfo.kbCode" size="small" type="info">{{ knowledgeInfo.kbCode }}</el-tag>
        <span v-if="knowledgeInfo.collectionName" class="document-header-meta">
          集合：{{ knowledgeInfo.collectionName }}
        </span>
        <span v-if="knowledgeInfo.vectorDimension" class="document-header-meta">
          向量维度：{{ knowledgeInfo.vectorDimension }}
        </span>
        <span v-if="chunkMetaText" class="document-header-meta">{{ chunkMetaText }}</span>
      </div>
    </div>

    <el-form v-show="showSearch" ref="queryForm" :model="queryParam" :inline="true" label-width="80px">
      <el-form-item label="文档名称" prop="queryCond.documentName">
        <el-input
          v-model="queryParam.queryCond.documentName" placeholder="请输入文档名称" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="queryCond.documentStatus">
        <el-select v-model="queryParam.queryCond.documentStatus" placeholder="请选择状态" clearable size="small">
          <el-option
            v-for="item in AiDocumentStatus.getList()" :key="item.value" :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="文件类型" prop="queryCond.fileType">
        <el-select v-model="queryParam.queryCond.fileType" placeholder="请选择类型" clearable size="small">
          <el-option
            v-for="item in fileTypeOptions" :key="item.value" :label="item.label"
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
        <el-upload
          action="#" accept=".pdf,.docx,.txt,.md" :show-file-list="false"
          :before-upload="beforeUpload" :http-request="handleUpload" :disabled="uploading"
        >
          <el-button
            type="primary" icon="el-icon-upload2" size="small" :loading="uploading"
            v-hasPerm="['ai:document:upload']"
          >
            上传文档
          </el-button>
        </el-upload>
      </el-col>
      <el-col :span="1.5">
        <span class="upload-tip">支持 pdf / docx / txt / md，单个文件不超过 50MB</span>
      </el-col>
      <right-toolbar v-model:show-search="showSearch" @query-table="getDocumentList"/>
    </el-row>

    <el-table v-loading="loading" :data="documentList">
      <el-table-column label="文档名称" align="center" prop="documentName" :show-overflow-tooltip="true"/>
      <el-table-column label="文件名" align="center" prop="fileName" :show-overflow-tooltip="true"/>
      <el-table-column label="文件类型" align="center" width="90">
        <template #default="scope">
          <el-tag v-if="scope.row.fileType" size="small" type="info">
            {{ (scope.row.fileType || '').toUpperCase() }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="文件大小" align="center" width="100">
        <template #default="scope">
          <span>{{ formatFileSize(scope.row.fileSize) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" width="90">
        <template #default="scope">
          <el-tag :type="getStatusTag(scope.row.documentStatus)" size="small">
            {{ getStatusLabel(scope.row.documentStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="分片数" align="center" prop="chunkCount" width="80"/>
      <el-table-column label="字符数" align="center" prop="charCount" width="90"/>
      <el-table-column label="错误信息" align="center" min-width="160" :show-overflow-tooltip="true">
        <template #default="scope">
          <span v-if="scope.row.errorMsg" class="error-message">{{ scope.row.errorMsg }}</span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="170"/>
      <el-table-column label="操作" align="center" class-name="small-padding table-operation" min-width="220px">
        <template #default="scope">
          <el-button size="small" link icon="el-icon-tickets" @click="handleChunks(scope.row)">
            分片
          </el-button>
          <el-button
            v-if="scope.row.documentStatus === 'fail'"
            size="small" link icon="el-icon-refresh" @click="handleRetry(scope.row)"
            v-hasPerm="['ai:document:upload']"
          >
            重新解析
          </el-button>
          <el-button
            size="small" link icon="el-icon-delete" @click="handleDelete(scope.row)"
            v-hasPerm="['ai:document:delete']"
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
      @pagination="getDocumentList"
    />

    <!-- 文档分片抽屉 -->
    <el-drawer v-model="openChunkDrawer" title="文档分片" size="720px" append-to-body>
      <div class="chunk-drawer">
        <div class="chunk-drawer-header">
          <span class="chunk-drawer-title">{{ chunkDocument.documentName || '-' }}</span>
          <el-tag v-if="chunkDocument.documentStatus" :type="getStatusTag(chunkDocument.documentStatus)" size="small">
            {{ getStatusLabel(chunkDocument.documentStatus) }}
          </el-tag>
          <span class="chunk-drawer-meta">
            分片数：{{ chunkDocument.chunkCount || chunkQuery.pageTotal }}
          </span>
        </div>
        <el-table v-loading="chunkLoading" :data="chunkList">
          <el-table-column label="序号" align="center" prop="chunkIndex" width="70"/>
          <el-table-column label="分片内容" align="center" min-width="260">
            <template #default="scope">
              <div class="chunk-content">{{ scope.row.chunkContent }}</div>
            </template>
          </el-table-column>
          <el-table-column label="字符数" align="center" width="80">
            <template #default="scope">
              <span>{{ getChunkCharCount(scope.row) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="Token数" align="center" prop="tokenCount" width="90"/>
        </el-table>
        <pagination
          v-show="chunkQuery.pageTotal>0" :total-page="chunkQuery.pageTotal"
          v-model:current-page="chunkQuery.currentPage" v-model:limit="chunkQuery.pageSize"
          @pagination="getChunkList"
        />
      </div>
    </el-drawer>
  </div>
</template>

<script>
import {
  selectAiDocumentPage,
  selectAiDocumentChunkPage,
  uploadAiDocument,
  retryAiDocument,
  deleteAiDocument,
  triggerAiDocumentIngest,
  deleteAiDocumentVectors
} from '@/api/ai/document'
import { detailAiKnowledge } from '@/api/ai/knowledge'

const ALLOWED_EXTENSIONS = ['pdf', 'docx', 'txt', 'md']
const MAX_FILE_SIZE = 50 * 1024 * 1024
// 轮询退避间隔：3s → 6s → 12s → 15s（之后保持 15s）
const POLL_DELAYS = [3000, 6000, 12000, 15000]

export default {
  name: 'AiDocument',
  data() {
    return {
      // 遮罩层
      loading: true,
      // 显示搜索条件
      showSearch: true,
      // 知识库ID
      knowledgeId: '',
      // 知识库信息
      knowledgeInfo: {},
      // 上传状态
      uploading: false,
      // AI文档表格数据
      documentList: [],
      // 分片抽屉
      openChunkDrawer: false,
      chunkLoading: false,
      chunkList: [],
      chunkDocument: {},
      chunkQuery: {
        pageTotal: 0,
        pageSize: 10,
        currentPage: 1,
        queryCond: {
          documentId: undefined
        }
      },
      // 文件类型选项
      fileTypeOptions: [
        { value: 'pdf', label: 'PDF' },
        { value: 'docx', label: 'DOCX' },
        { value: 'txt', label: 'TXT' },
        { value: 'md', label: 'Markdown' }
      ],
      // 查询参数
      queryParam: {
        pageTotal: 0,
        pageSize: 10,
        currentPage: 1,
        queryCond: {
          knowledgeId: '',
          documentName: undefined,
          documentStatus: undefined,
          fileType: undefined
        }
      },
      // 轮询定时器
      pollTimer: null,
      // 轮询退避下标
      pollDelayIndex: 0,
      // 当前列表是否存在待解析/解析中文档
      hasProcessing: false,
      // 组件是否已销毁
      destroyed: false
    }
  },
  computed: {
    chunkMetaText() {
      const info = this.knowledgeInfo || {}
      if (info.chunkSize === undefined || info.chunkSize === null) {
        return ''
      }
      let overlap = '-'
      if (info.chunkOverlap !== undefined && info.chunkOverlap !== null) {
        overlap = info.chunkOverlap
      }
      return '分片大小：' + info.chunkSize + ' / 重叠：' + overlap
    }
  },
  created() {
    const params = this.$route.params || {}
    this.knowledgeId = (params.knowledgeId || '').trim()
    this.queryParam.queryCond.knowledgeId = this.knowledgeId
    this.loadKnowledgeInfo()
    this.getDocumentList()
  },
  mounted() {
    document.addEventListener('visibilitychange', this.handleVisibilityChange)
  },
  beforeUnmount() {
    this.destroyed = true
    this.stopPolling()
    document.removeEventListener('visibilitychange', this.handleVisibilityChange)
  },
  methods: {
    /** 返回知识库列表 */
    goBack() {
      this.$router.push('/ai/knowledge')
    },
    /** 加载知识库信息 */
    loadKnowledgeInfo() {
      if (!this.knowledgeId) {
        return
      }
      detailAiKnowledge(this.knowledgeId).then(response => {
        if (response && response.code === '0000' && response.data) {
          this.knowledgeInfo = response.data
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 查询AI文档列表（silent=true 时静默轮询，不显示遮罩） */
    getDocumentList(silent) {
      const isSilent = silent === true
      if (!this.knowledgeId) {
        this.documentList = []
        this.queryParam.pageTotal = 0
        this.loading = false
        this.hasProcessing = false
        this.stopPolling()
        return
      }
      if (!isSilent) {
        this.loading = true
      }
      selectAiDocumentPage(this.queryParam).then(response => {
        if (response && response.code === '0000') {
          const data = response.data || {}
          this.queryParam.pageTotal = data.pageTotal || 0
          this.documentList = data.records || []
          this.hasProcessing = this.documentList.some(item => this.isProcessingStatus(item.documentStatus))
          if (!this.hasProcessing) {
            this.stopPolling()
          } else {
            this.schedulePollIfNeeded()
          }
        } else if (!isSilent) {
          this.documentList = []
          this.queryParam.pageTotal = 0
          this.hasProcessing = false
          this.stopPolling()
        } else {
          // 静默轮询失败时保持退避重试，避免临时异常中断轮询
          this.schedulePollIfNeeded()
        }
        if (!isSilent) {
          this.loading = false
        }
      }).catch(() => {
        if (!isSilent) {
          this.documentList = []
          this.queryParam.pageTotal = 0
          this.loading = false
          this.hasProcessing = false
          this.stopPolling()
        } else {
          this.schedulePollIfNeeded()
        }
      })
    },
    /** 是否为待解析/解析中状态 */
    isProcessingStatus(status) {
      return status === 'pending' || status === 'processing'
    },
    /** 满足条件时安排下一次轮询 */
    schedulePollIfNeeded() {
      if (this.hasProcessing && !this.pollTimer && !document.hidden && !this.destroyed && this.knowledgeId) {
        this.scheduleNextPoll()
      }
    },
    /** 安排下一次轮询（3s→6s→12s→15s 退避） */
    scheduleNextPoll() {
      if (this.destroyed || document.hidden || !this.knowledgeId) {
        return
      }
      this.clearPollTimer()
      const maxIndex = POLL_DELAYS.length - 1
      const delay = POLL_DELAYS[Math.min(this.pollDelayIndex, maxIndex)]
      this.pollTimer = setTimeout(() => {
        this.pollTimer = null
        this.pollDelayIndex = Math.min(this.pollDelayIndex + 1, maxIndex)
        if (!this.destroyed && !document.hidden) {
          this.getDocumentList(true)
        }
      }, delay)
    },
    /** 清除轮询定时器 */
    clearPollTimer() {
      if (this.pollTimer) {
        clearTimeout(this.pollTimer)
        this.pollTimer = null
      }
    },
    /** 停止轮询并重置退避 */
    stopPolling() {
      this.clearPollTimer()
      this.pollDelayIndex = 0
    },
    /** 页面可见性变化：隐藏暂停轮询，恢复后立即静默拉取一次 */
    handleVisibilityChange() {
      if (this.destroyed) {
        return
      }
      if (document.hidden) {
        this.clearPollTimer()
        this.pollDelayIndex = 0
        return
      }
      if (this.knowledgeId) {
        this.pollDelayIndex = 0
        this.getDocumentList(true)
      }
    },
    /** 上传前校验：扩展名、空文件、大小上限 */
    beforeUpload(file) {
      if (!this.knowledgeId) {
        this.messageWarning('知识库ID不能为空')
        return false
      }
      const name = (file && file.name) || ''
      const dotIndex = name.lastIndexOf('.')
      const extension = dotIndex >= 0 ? name.slice(dotIndex + 1).toLowerCase() : ''
      if (!ALLOWED_EXTENSIONS.includes(extension)) {
        this.messageWarning('仅支持上传 pdf、docx、txt、md 格式的文件')
        return false
      }
      if (!file.size) {
        this.messageWarning('文件内容不能为空')
        return false
      }
      if (file.size > MAX_FILE_SIZE) {
        this.messageWarning('文件大小不能超过50MB')
        return false
      }
      return true
    },
    /** 上传文档（el-upload 自定义 http-request） */
    handleUpload(option) {
      if (!this.knowledgeId) {
        this.messageWarning('知识库ID不能为空')
        return
      }
      const formData = new FormData()
      formData.append('file', option.file)
      formData.append('knowledgeId', this.knowledgeId)
      this.uploading = true
      uploadAiDocument(formData).then(response => {
        this.uploading = false
        if (response && response.code === '0000') {
          this.messageSuccess('上传成功，已提交解析')
          const documentId = response.data && response.data.id
          this.stopPolling()
          this.getDocumentList()
          if (documentId) {
            this.triggerIngest(documentId)
          }
        }
      }).catch(() => {
        this.uploading = false
      })
    },
    /** 触发 Python 解析入库（失败忽略，由列表轮询/Python 定时任务兜底） */
    triggerIngest(documentId) {
      triggerAiDocumentIngest({ documentId }).catch(() => { /* 忽略 */ })
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParam.currentPage = 1
      this.getDocumentList()
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.queryParam.queryCond.documentName = undefined
      this.queryParam.queryCond.documentStatus = undefined
      this.queryParam.queryCond.fileType = undefined
      this.queryParam.currentPage = 1
      if (this.$refs.queryForm) {
        this.$refs.queryForm.clearValidate()
      }
      this.getDocumentList()
    },
    /** 重新解析失败文档 */
    handleRetry(row) {
      this.$confirm('确认重新解析文档《' + (row.documentName || row.fileName || '') + '》吗？', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return retryAiDocument(row.id)
      }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('已提交重新解析')
          this.stopPolling()
          this.getDocumentList()
          this.triggerIngest(row.id)
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 删除文档（Java 成功后 best-effort 清理向量） */
    handleDelete(row) {
      const tip = '请确认是否删除文档《' + (row.documentName || row.fileName || '') + '》？文档分片将一并删除。'
      this.$confirm(tip, '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return deleteAiDocument(row.id)
      }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('删除成功')
          this.getDocumentList()
          deleteAiDocumentVectors({
            documentId: row.id,
            collectionName: this.knowledgeInfo.collectionName
          }).catch(() => {
            this.messageWarning('向量将在后台对账时清理')
          })
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 查看文档分片 */
    handleChunks(row) {
      const documentId = row && row.id
      this.chunkDocument = row || {}
      this.chunkList = []
      this.chunkQuery.pageTotal = 0
      this.chunkQuery.currentPage = 1
      this.chunkQuery.pageSize = 10
      this.chunkQuery.queryCond.documentId = documentId
      this.openChunkDrawer = true
      this.getChunkList()
    },
    /** 查询文档分片列表 */
    getChunkList() {
      const documentId = this.chunkQuery.queryCond.documentId
      if (!documentId) {
        this.chunkList = []
        this.chunkQuery.pageTotal = 0
        return
      }
      this.chunkLoading = true
      selectAiDocumentChunkPage(this.chunkQuery).then(response => {
        if (response && response.code === '0000') {
          const data = response.data || {}
          this.chunkQuery.pageTotal = data.pageTotal || 0
          this.chunkList = data.records || []
        } else {
          this.chunkList = []
        }
        this.chunkLoading = false
      }).catch(() => {
        this.chunkList = []
        this.chunkLoading = false
      })
    },
    /** 状态显示文本 */
    getStatusLabel(status) {
      if (!status) {
        return '-'
      }
      return this.AiDocumentStatus.getLabel(status) || status
    },
    /** 状态标签类型 */
    getStatusTag(status) {
      if (!status || !this.AiDocumentStatus.has(status)) {
        return 'info'
      }
      return this.AiDocumentStatus.getTag(status)
    },
    /** 文件大小格式化 */
    formatFileSize(fileSize) {
      if (fileSize === undefined || fileSize === null || fileSize === '') {
        return '-'
      }
      const size = Number(fileSize)
      if (Number.isNaN(size) || size < 0) {
        return '-'
      }
      if (size < 1024) {
        return size + ' B'
      }
      if (size < 1024 * 1024) {
        return (size / 1024).toFixed(2) + ' KB'
      }
      return (size / 1024 / 1024).toFixed(2) + ' MB'
    },
    /** 分片字符数 */
    getChunkCharCount(row) {
      return ((row && row.chunkContent) || '').length
    }
  }
}
</script>

<style scoped>
  .document-header {
    display: flex;
    align-items: center;
    margin-bottom: 16px;
  }

  .document-header-info {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
    margin-left: 12px;
  }

  .document-header-title {
    font-size: 16px;
    font-weight: 600;
    color: #303133;
  }

  .document-header-meta {
    color: #606266;
    font-size: 13px;
  }

  .upload-tip {
    color: #909399;
    font-size: 12px;
    line-height: 32px;
  }

  .error-message {
    color: #f56c6c;
  }

  .chunk-drawer {
    padding: 0 8px;
  }

  .chunk-drawer-header {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 12px;
  }

  .chunk-drawer-title {
    font-size: 14px;
    font-weight: 600;
    color: #303133;
  }

  .chunk-drawer-meta {
    color: #606266;
    font-size: 13px;
  }

  .chunk-content {
    color: #303133;
    font-size: 13px;
    line-height: 20px;
    white-space: pre-wrap;
    word-break: break-all;
    max-height: 140px;
    overflow-y: auto;
    text-align: left;
  }
</style>
