<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParam" :inline="true" label-width="100px">
      <el-form-item label="知识库名称" prop="kbName">
        <el-input
          v-model="queryParam.queryCond.kbName" placeholder="请输入知识库名称" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="知识库编码" prop="kbCode">
        <el-input
          v-model="queryParam.queryCond.kbCode" placeholder="请输入知识库编码" clearable size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="kbStatus">
        <el-select v-model="queryParam.queryCond.kbStatus" placeholder="请选择状态" clearable size="small">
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
          v-hasPerm="['ai:knowledge:add']"
        >
          新增
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success" icon="el-icon-edit" size="small" :disabled="single" @click="handleUpdate"
          v-hasPerm="['ai:knowledge:update']"
        >
          修改
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger" icon="el-icon-delete" size="small" :disabled="single" @click="handleDelete"
          v-hasPerm="['ai:knowledge:delete']"
        >
          删除
        </el-button>
      </el-col>
      <right-toolbar v-model:show-search="showSearch" @query-table="getKnowledgeList"/>
    </el-row>

    <el-table v-loading="loading" :data="knowledgeList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="知识库名称" align="center" prop="kbName" :show-overflow-tooltip="true"/>
      <el-table-column label="知识库编码" align="center" prop="kbCode" :show-overflow-tooltip="true"/>
      <el-table-column label="向量化模型" align="center" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ getModelName(scope.row.embeddingModelId) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="集合名称" align="center" prop="collectionName" :show-overflow-tooltip="true"/>
      <el-table-column label="向量库类型" align="center" prop="vectorStoreType" width="100"/>
      <el-table-column label="向量维度" align="center" prop="vectorDimension" width="90"/>
      <el-table-column label="分片大小" align="center" prop="chunkSize" width="90"/>
      <el-table-column label="分片重叠" align="center" prop="chunkOverlap" width="90"/>
      <el-table-column label="召回数量" align="center" prop="topK" width="90"/>
      <el-table-column label="相似度阈值" align="center" prop="scoreThreshold" width="100"/>
      <el-table-column label="状态" align="center" width="90">
        <template #default="scope">
          <el-switch
            v-model="scope.row.kbStatus" :active-value="AgileSwitchStatus.ENABLE"
            :inactive-value="AgileSwitchStatus.DISABLE"
            @change="handleStatusChange(scope.row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="排序" align="center" prop="sort" width="70"/>
      <el-table-column label="操作" align="center" class-name="small-padding table-operation" min-width="320px">
        <template #default="scope">
          <el-button
            size="small" link icon="el-icon-edit" @click="handleUpdate(scope.row)"
            v-hasPerm="['ai:knowledge:update']"
          >
            编辑
          </el-button>
          <el-button
            size="small" link icon="el-icon-document" @click="handleDocument(scope.row)"
            v-hasPerm="['ai:knowledge:page']"
          >
            文档管理
          </el-button>
          <el-button
            size="small" link icon="el-icon-search" @click="handleSearch(scope.row)"
            v-hasPerm="['ai:knowledge:search']"
          >
            检索测试
          </el-button>
          <el-button
            size="small" link icon="el-icon-delete" @click="handleDelete(scope.row)"
            v-hasPerm="['ai:knowledge:delete']"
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
      @pagination="getKnowledgeList"
    />

    <!-- 添加或修改AI知识库对话框 -->
    <el-dialog :title="dialogTitle" v-model="openDialog" width="760px" append-to-body>
      <el-alert
        v-if="form.id && form.hasDocument"
        title="知识库已存在文档，禁止修改向量化模型、向量维度、集合名称和向量库类型。"
        type="warning" :closable="false" show-icon style="margin-bottom: 16px"
      />
      <el-form ref="form" :model="form" :rules="rules" label-width="120px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="知识库名称" prop="kbName">
              <el-input v-model="form.kbName" placeholder="请输入知识库名称"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="知识库编码" prop="kbCode">
              <el-input v-model="form.kbCode" placeholder="请输入知识库编码"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="向量化模型" prop="embeddingModelId">
              <el-select
                v-model="form.embeddingModelId" placeholder="请选择向量模型（embedding）" style="width: 100%"
                :disabled="form.id && form.hasDocument"
              >
                <el-option
                  v-for="item in embeddingModelOptions" :key="item.id"
                  :label="item.name + '（' + item.code + '）'" :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="重排模型" prop="rerankModelId">
              <el-select
                v-model="form.rerankModelId" placeholder="可选，重排模型（rerank）" clearable
                style="width: 100%"
              >
                <el-option
                  v-for="item in rerankModelOptions" :key="item.id"
                  :label="item.name + '（' + item.code + '）'" :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="向量库类型" prop="vectorStoreType">
              <el-select
                v-model="form.vectorStoreType" style="width: 100%"
                :disabled="!!form.id"
              >
                <el-option label="pgvector" value="pgvector"/>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="集合名称" prop="collectionName">
              <el-input
                v-model="form.collectionName" maxlength="32" show-word-limit
                :disabled="form.id && form.hasDocument"
                placeholder="留空自动生成，如 kb_ab12cd34"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="向量维度" prop="vectorDimension">
              <el-input :model-value="form.vectorDimension" disabled placeholder="保存时按向量模型维度自动写入"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分片大小" prop="chunkSize">
              <el-input-number
                v-model="form.chunkSize" :min="1" :max="5000" controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分片重叠" prop="chunkOverlap">
              <el-input-number
                v-model="form.chunkOverlap" :min="0" :max="4999" controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="召回数量" prop="topK">
              <el-input-number
                v-model="form.topK" :min="1" :max="100" controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="相似度阈值" prop="scoreThreshold">
              <el-input-number
                v-model="form.scoreThreshold" :min="0" :max="1" :step="0.05" :precision="3"
                controls-position="right" style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="kbStatus">
              <el-radio-group v-model="form.kbStatus">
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
        <el-form-item label="知识库描述" prop="kbDesc">
          <el-input v-model="form.kbDesc" type="textarea" :rows="2" placeholder="请输入知识库描述"/>
        </el-form-item>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div></template>
    </el-dialog>

    <!-- 检索测试抽屉 -->
    <el-drawer v-model="openSearchDrawer" title="知识库检索测试" size="540px" append-to-body>
      <div class="search-drawer">
        <el-form :model="searchForm" label-width="90px">
          <el-form-item label="知识库">
            <span>{{ searchForm.kbName }}</span>
          </el-form-item>
          <el-form-item label="检索问题">
            <el-input v-model="searchForm.query" type="textarea" :rows="3" placeholder="请输入检索问题或关键词"/>
          </el-form-item>
          <el-form-item label="召回数量">
            <el-input-number
              v-model="searchForm.topK" :min="1" :max="100" controls-position="right"
              style="width: 160px"
            />
          </el-form-item>
          <el-form-item label="相似度阈值">
            <el-input-number
              v-model="searchForm.scoreThreshold" :min="0" :max="1" :step="0.05" :precision="3"
              controls-position="right" style="width: 160px"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="searchLoading" @click="runSearch">检 索</el-button>
          </el-form-item>
        </el-form>
        <div v-loading="searchLoading" class="search-result">
          <div v-if="!searchLoading && searchResultList.length === 0" class="search-empty">暂无检索结果</div>
          <div v-for="(item, index) in searchResultList" :key="index" class="search-item">
            <div class="search-item-header">
              <el-tag type="success" size="small">{{ formatScore(item.score) }}</el-tag>
              <span class="search-item-source">
                {{ item.documentName || item.documentId }}
                <template v-if="item.chunkIndex != null"> #{{ item.chunkIndex }}</template>
              </span>
            </div>
            <div class="search-item-content">{{ item.content }}</div>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script>
import {
  selectAiKnowledgePage,
  detailAiKnowledge,
  addAiKnowledge,
  updateAiKnowledge,
  deleteAiKnowledge,
  searchAiKnowledge,
  deleteAiKnowledgeVectors
} from '@/api/ai/knowledge'
import { selectAiModelOptions } from '@/api/ai/model'

const COLLECTION_NAME_PATTERN = /^[a-z][a-z0-9_]{0,31}$/

export default {
  name: 'AiKnowledge',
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
      // AI知识库表格数据
      knowledgeList: [],
      // 模型下拉选项
      embeddingModelOptions: [],
      rerankModelOptions: [],
      // 弹出层标题
      dialogTitle: '',
      // 是否显示弹出层
      openDialog: false,
      // 检索测试抽屉
      openSearchDrawer: false,
      searchLoading: false,
      searchResultList: [],
      searchForm: {
        knowledgeId: undefined,
        kbName: undefined,
        query: '',
        topK: 5,
        scoreThreshold: 0.5
      },
      // 查询参数
      queryParam: {
        pageTotal: 0,
        pageSize: 10,
        currentPage: 1,
        queryCond: {
          kbName: undefined,
          kbCode: undefined,
          kbStatus: undefined
        }
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        kbName: [
          { required: true, message: '知识库名称不能为空', trigger: 'blur' }
        ],
        kbCode: [
          { required: true, message: '知识库编码不能为空', trigger: 'blur' }
        ],
        embeddingModelId: [
          { required: true, message: '向量化模型不能为空', trigger: 'change' }
        ]
      }
    }
  },
  computed: {
    modelNameMap() {
      const map = {}
      this.embeddingModelOptions.forEach(item => {
        map[item.id] = item.name + '（' + item.code + '）'
      })
      this.rerankModelOptions.forEach(item => {
        map[item.id] = item.name + '（' + item.code + '）'
      })
      return map
    }
  },
  created() {
    this.getEmbeddingModelOptions()
    this.getRerankModelOptions()
    this.getKnowledgeList()
  },
  methods: {
    /** 查询向量模型下拉选项 */
    getEmbeddingModelOptions() {
      selectAiModelOptions({ modelType: 'embedding' }).then(response => {
        if (response && response.code === '0000') {
          this.embeddingModelOptions = response.data || []
        }
      })
    },
    /** 查询重排模型下拉选项 */
    getRerankModelOptions() {
      selectAiModelOptions({ modelType: 'rerank' }).then(response => {
        if (response && response.code === '0000') {
          this.rerankModelOptions = response.data || []
        }
      })
    },
    /** 查询AI知识库列表 */
    getKnowledgeList() {
      this.loading = true
      selectAiKnowledgePage(this.queryParam).then(response => {
        if (response && response.code === '0000') {
          this.queryParam.pageTotal = (response.data && response.data.pageTotal) || 0
          this.knowledgeList = (response.data && response.data.records) || []
        } else {
          this.knowledgeList = []
        }
        this.loading = false
      })
    },
    /** 模型名称 */
    getModelName(modelId) {
      return this.modelNameMap[modelId] || modelId || '-'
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
        kbCode: undefined,
        kbName: undefined,
        embeddingModelId: undefined,
        rerankModelId: undefined,
        vectorStoreType: 'pgvector',
        collectionName: undefined,
        vectorDimension: undefined,
        chunkSize: 500,
        chunkOverlap: 50,
        topK: 5,
        scoreThreshold: 0.5,
        kbStatus: this.AgileSwitchStatus.DISABLE,
        kbDesc: undefined,
        sort: 0,
        hasDocument: false
      }
      this.resetForm('form')
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParam.currentPage = 1
      this.getKnowledgeList()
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
      this.dialogTitle = '添加AI知识库'
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const target = row && row.id ? row : this.selectRowList[0]
      if (!target) {
        return
      }
      detailAiKnowledge(target.id).then(response => {
        if (response && response.code === '0000' && response.data) {
          this.form = response.data
          if (!this.form.vectorStoreType) {
            this.form.vectorStoreType = 'pgvector'
          }
          this.openDialog = true
          this.dialogTitle = '修改AI知识库'
        }
      })
    },
    /** 构造提交数据 */
    buildPayload() {
      const data = {
        id: this.form.id,
        kbCode: this.form.kbCode,
        kbName: this.form.kbName,
        embeddingModelId: this.form.embeddingModelId,
        rerankModelId: this.form.id ? (this.form.rerankModelId || '') : this.form.rerankModelId,
        vectorStoreType: this.form.vectorStoreType,
        collectionName: this.form.collectionName,
        vectorDimension: this.form.vectorDimension,
        chunkSize: this.form.chunkSize,
        chunkOverlap: this.form.chunkOverlap,
        topK: this.form.topK,
        scoreThreshold: this.form.scoreThreshold,
        kbStatus: this.form.kbStatus,
        kbDesc: this.form.kbDesc,
        sort: this.form.sort
      }
      return data
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          return
        }
        const collectionName = (this.form.collectionName || '').trim()
        if (collectionName && !COLLECTION_NAME_PATTERN.test(collectionName)) {
          this.messageWarning('集合名称须以小写字母开头，仅包含小写字母、数字、下划线，长度不超过32位')
          return
        }
        const chunkSize = this.form.chunkSize != null ? this.form.chunkSize : 500
        const chunkOverlap = this.form.chunkOverlap != null ? this.form.chunkOverlap : 50
        if (chunkOverlap >= chunkSize) {
          this.messageWarning('分片重叠必须小于分片大小')
          return
        }
        const data = this.buildPayload()
        if (this.form.id) {
          updateAiKnowledge(data).then(response => {
            if (response && response.code === '0000') {
              this.messageSuccess('修改成功')
              this.openDialog = false
              this.getKnowledgeList()
            }
          })
        } else {
          addAiKnowledge(data).then(response => {
            if (response && response.code === '0000') {
              this.messageSuccess('新增成功')
              this.openDialog = false
              this.getKnowledgeList()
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
      this.$confirm('请确认是否删除知识库《' + target.kbName + '》？其下文档与切片数据将一并删除。', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return deleteAiKnowledge(target.id)
      }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('删除成功')
          this.getKnowledgeList()
          deleteAiKnowledgeVectors({
            knowledgeId: target.id,
            collectionName: target.collectionName
          }).catch(() => {
            this.messageWarning('向量将在后台对账时清理')
          })
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 文档管理 */
    handleDocument(row) {
      this.$router.push('/ai/knowledge/document/' + row.id)
    },
    /** 打开检索测试抽屉 */
    handleSearch(row) {
      this.searchForm = {
        knowledgeId: row.id,
        kbName: row.kbName,
        query: '',
        topK: row.topK || 5,
        scoreThreshold: row.scoreThreshold != null ? Number(row.scoreThreshold) : 0.5
      }
      this.searchResultList = []
      this.searchLoading = false
      this.openSearchDrawer = true
    },
    /** 执行检索测试 */
    runSearch() {
      const query = (this.searchForm.query || '').trim()
      if (!query) {
        this.messageWarning('请输入检索问题')
        return
      }
      this.searchLoading = true
      this.searchResultList = []
      searchAiKnowledge({
        knowledgeId: this.searchForm.knowledgeId,
        query: query,
        topK: this.searchForm.topK,
        scoreThreshold: this.searchForm.scoreThreshold
      }).then(result => {
        this.searchResultList = Array.isArray(result) ? result : []
        this.searchLoading = false
      }).catch(() => {
        this.searchResultList = []
        this.searchLoading = false
      })
    },
    /** 相似度展示 */
    formatScore(score) {
      if (score == null || Number.isNaN(Number(score))) {
        return '-'
      }
      return Number(score).toFixed(4)
    },
    /** 知识库状态修改 */
    handleStatusChange(row) {
      const newStatus = row.kbStatus
      const oldStatus = newStatus === this.AgileSwitchStatus.ENABLE ? this.AgileSwitchStatus.DISABLE : this.AgileSwitchStatus.ENABLE
      const text = this.AgileSwitchStatus.getLabel(newStatus)
      this.$confirm('确认要' + text + '"' + row.kbName + '"知识库吗?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        const data = {
          id: row.id,
          kbCode: row.kbCode,
          kbName: row.kbName,
          embeddingModelId: row.embeddingModelId,
          rerankModelId: row.rerankModelId || '',
          vectorStoreType: row.vectorStoreType,
          collectionName: row.collectionName,
          vectorDimension: row.vectorDimension,
          chunkSize: row.chunkSize,
          chunkOverlap: row.chunkOverlap,
          topK: row.topK,
          scoreThreshold: row.scoreThreshold,
          kbStatus: newStatus,
          kbDesc: row.kbDesc,
          sort: row.sort
        }
        return updateAiKnowledge(data).then(response => {
          if (response && response.code === '0000') {
            this.messageSuccess(text + '成功')
          } else {
            row.kbStatus = oldStatus
          }
        })
      }).catch(() => {
        row.kbStatus = oldStatus
      })
    }
  }
}
</script>

<style scoped>
  .search-drawer {
    padding: 0 8px;
  }

  .search-result {
    min-height: 120px;
  }

  .search-empty {
    text-align: center;
    color: #909399;
    padding: 24px 0;
  }

  .search-item {
    border: 1px solid #ebeef5;
    border-radius: 4px;
    padding: 10px 12px;
    margin-bottom: 10px;
  }

  .search-item-header {
    display: flex;
    align-items: center;
    margin-bottom: 8px;
  }

  .search-item-source {
    margin-left: 8px;
    color: #606266;
    font-size: 13px;
  }

  .search-item-content {
    color: #303133;
    font-size: 13px;
    line-height: 20px;
    white-space: pre-wrap;
    word-break: break-all;
    max-height: 180px;
    overflow-y: auto;
  }
</style>
