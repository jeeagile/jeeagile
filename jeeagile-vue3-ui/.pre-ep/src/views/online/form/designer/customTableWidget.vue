<template>
  <el-col :span="widgetConfig.span">
    <el-row :style="{'margin-bottom': widgetConfig.supportBottom === 1 ? '20px' : undefined}">
      <el-col :span="24" style="margin-bottom: 10px;"
              v-if="pageType !== OnlinePageType.QUERY && pageType !== OnlinePageType.ORDER">
        <el-row type="flex" justify="space-between">
          <div class="table-title" :style="{'border-left': '3px solid ' + widgetConfig.titleColor}">
            {{widgetConfig.showName}}
          </div>
          <div>
            <el-button size="small"
                       v-for="operation in getTableOperation(false)" :key="operation.id"
                       :icon="operation.icon"
                       :plain="operation.plain"
                       :type="operation.btnType"
                       @click.stop="onOperationClick(operation)">
              {{operation.name}}
            </el-button>
          </div>
        </el-row>
      </el-col>
      <el-col :span="24">
        <el-table size="small" header-cell-class-name="table-header-gray" ref="tableImpl" v-loading="loading"
                  :style="{height: (widgetConfig.height != null && widgetConfig.height !== '') ? widgetConfig.height + 'px' : undefined}"
                  :height="(widgetConfig.height != null && widgetConfig.height !== '') ? widgetConfig.height + 'px' : undefined"
                  :data="tableWidget.dataList" :row-key="getPrimaryFieldName"
                  @sort-change="tableWidget.onSortChange">
          <el-table-column label="序号" header-align="center" align="center" type="index" width="55px"
                           :index="tableWidget.getTableIndex"/>
          <template v-for="tableColumn in widgetConfig.tableColumnList">
            <el-table-column v-if="(tableColumn.onlineColumn || {}).fieldType === 'Boolean'"
                             :key="tableColumn.variableName"
                             :label="tableColumn.showName" :width="tableColumn.columnWidth + 'px'"
                             :prop="tableColumn.onlineColumn.fieldName"
                             :sortable="tableColumn.sortable ? 'custom' : false"
                             :align="tableColumn.columnAlign"
            >
              <template #default="scope">
                <el-tag size="small" :type="scope.row[tableColumn.dataFieldName] ? 'success' : 'danger'">
                  {{scope.row[tableColumn.dataFieldName] ? '是' : '否'}}
                </el-tag>
              </template>
            </el-table-column>
            <!-- 普通非字典字段 -->
            <template v-else-if="(tableColumn.onlineColumn || {}).onlineDict == null">
              <el-table-column :label="tableColumn.showName"
                               v-if="tableColumn.onlineColumn &&
                  (tableColumn.onlineColumn.fieldKind === OnlineFieldKind.UPLOAD ||
                  tableColumn.onlineColumn.fieldKind === OnlineFieldKind.UPLOAD_IMAGE)"
                               :key="(tableColumn.onlineColumn || {}).variableName"
                               :width="tableColumn.columnWidth + 'px'"
                               :align="tableColumn.columnAlign"
              >
                <template #default="scope">
                  <template v-if="tableColumn.onlineColumn.fieldKind === OnlineFieldKind.UPLOAD_IMAGE">
                    <el-image
                      v-for="item in parseTableUploadData(tableColumn, scope.row)"
                      :preview-src-list="getTablePictureList(tableColumn, scope.row)"
                      class="table-cell-image" :key="item.variableName" :src="item.url" fit="fill">
                      <template #error><div class="table-cell-image">
                        <el-icon><el-icon-picture-outline /></el-icon>
                      </div></template>
                    </el-image>
                  </template>
                  <template v-else>
                    <a v-for="item in parseTableUploadData(tableColumn, scope.row)"
                       :key="item.url" href="javascript:void(0);" @click="downloadFile(item.url, item.name)">
                      {{item.name}}
                    </a>
                  </template>
                </template>
              </el-table-column>
              <el-table-column v-else :key="(tableColumn.onlineColumn || {}).variableName"
                               :label="tableColumn.showName" :prop="tableColumn.dataFieldName"
                               :width="tableColumn.columnWidth + 'px'"
                               :sortable="tableColumn.sortable ? 'custom' : false"
                               :align="tableColumn.columnAlign"
              />
            </template>
            <!-- 字典字段 -->
            <el-table-column v-else :key="(tableColumn.onlineColumn || {}).variableName"
                             :label="tableColumn.showName" :width="tableColumn.columnWidth + 'px'"
                             :prop="tableColumn.dataFieldName"
                             :sortable="tableColumn.sortable ? 'custom' : false"
                             :align="tableColumn.columnAlign"
            >
              <template #default="scope">
                <span>
                  {{getDictLabel(tableColumn, scope.row)}}
                </span>
              </template>
            </el-table-column>
          </template>
          <el-table-column v-if="pageType === OnlinePageType.ORDER" label="创建时间" fixed="right" width="200px"
                           prop="startTime"/>
          <el-table-column v-if="pageType === OnlinePageType.ORDER" label="流程状态" fixed="right" width="150px"
                           prop="orderStatus">
            <template #default="scope">
              {{ ProcessOrderStatus.getLabel(scope.row.orderStatus) }}
            </template>
          </el-table-column>
          <el-table-column
            v-if="getTableOperation(true).length > 0 || pageType === OnlinePageType.ORDER"
            label="操作" :width="(widgetConfig.operationWidth || 200) + 'px'" fixed="right" align="center">
            <template #default="scope">
              <el-button v-for="operation in getTableOperation(true)" :key="operation.id"
                         :class="operation.btnClass"
                         :icon="operation.icon"
                         type="text" size="small"
                         @click.stop="onOperationClick(operation, scope.row)"
              >
                {{operation.name}}
              </el-button>
              <el-button type="text" size="small"
                         v-if="pageType === OnlinePageType.ORDER"
                         @click.stop="onViewProcessOrder(scope.row)">
                详情
              </el-button>
              <el-button type="text" size="small"
                         v-if="pageType === OnlinePageType.ORDER && scope.row.canHandle"
                         @click.stop="onHandlerProcessOrder(scope.row)">
                办理
              </el-button>
<!--              <el-button type="text" size="small"-->
<!--                         v-if="pageType === OnlinePageType.ORDER"-->
<!--                         @click.stop="onHandlerRemindClick(scope.row)">-->
<!--                催办-->
<!--              </el-button>-->
              <el-button type="text" size="small" class="table-btn error"
                         v-if="pageType === OnlinePageType.ORDER && scope.row.orderStatus === ProcessOrderStatus.SUBMITTED && scope.row.startUser === userId"
                         @click.stop="onCancelProcessOrder(scope.row)">
                撤销
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-col>
      <el-col :span="24" v-if="widgetConfig.pageFlag && !this.isNew">
        <el-row type="flex" justify="end" style="margin-top: 10px;">
          <el-pagination
            :background="true"
            :total="tableWidget.pageTotal"
            :current-page="tableWidget.currentPage"
            :page-size="tableWidget.pageSize"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            @current-change="tableWidget.onCurrentPageChange"
            @size-change="tableWidget.onPageSizeChange">
          </el-pagination>
        </el-row>
      </el-col>
    </el-row>
  </el-col>
</template>

<script>
  import { getOnlineDictData } from '../util'
  import { TableWidget } from '../util/widget'
  import { mapGetters } from 'vuex'
  import { selectPageData } from '@/api/online/operation'

  export default {
    name: 'CustomTableWidget',
    props: {
      pageType: {
        type: String,
        required: true
      },
      widgetConfig: {
        type: Object,
        required: true
      },
      tableQueryParam: {
        type: Function
      },
      loadTableDataFunc: {
        type: Function
      },
      flowData: {
        type: Object
      },
      isNew: {
        type: Boolean,
        default: false
      },
      isDesigner: {
        type: Boolean,
        default: false
      }
    },
    inject: ['preview'],
    data() {
      return {
        loading: false,
        // 表格用到的字典数据
        tableDictValueListMap: new Map(),
        tableWidget: new TableWidget(
          this.loadTableData,
          this.loadTableVerify,
          this.widgetConfig.pageFlag && !this.isNew,
          false,
          this.widgetConfig.orderFieldName,
          this.widgetConfig.ascending
        )
      }
    },
    methods: {
      onViewProcessOrder(row) {
        this.$emit('viewProcessOrder', row, this.widgetConfig)
      },
      onHandlerProcessOrder(row) {
        this.$emit('handlerProcessOrder', row, this.widgetConfig)
      },
      onHandlerRemindClick(row) {
        this.$emit('handlerRemind', row, this.widgetConfig)
      },
      onCancelProcessOrder(row) {
        this.$emit('cancelProcessOrder', row, this.widgetConfig)
      },
      getTableWidget() {
        return this.tableWidget
      },
      setTableWidget(tableWidget) {
        let timer = setInterval(() => {
          if (!this.tableWidget.loading) {
            this.tableWidget.pageTotal = tableWidget.pageTotal
            this.tableWidget.currentPage = tableWidget.currentPage
            this.tableWidget.pageSize = tableWidget.pageSize
            this.tableWidget.refreshTable()
            clearInterval(timer)
          }
        }, 30)
      },
      /** 点击操作按钮 */
      onOperationClick(operation, row) {
        this.$emit('operationClick', operation, row, this.widgetConfig)
      },
      /** 加载表数据 */
      loadTableData(params) {
        if (this.widgetConfig.onlineTable == null || this.isDesigner || this.isNew || this.preview()) {
          return Promise.resolve({
            dataList: this.tableWidget.dataList,
            pageTotal: 0
          })
        }
        if (params == null) params = {}
        const filterParam = this.tableQueryParam ? this.tableQueryParam(this.widgetConfig) : undefined
        const queryList = this.widgetConfig.tableColumnList.map(item => {
          return {
            tableId: item.onlineTable.tableId,
            tableName: item.onlineTable.tableName,
            modelName: item.onlineTable.modelName,
            tableType: item.onlineTable.tableType,
            columnId: item.onlineColumn.columnId,
            columnName: item.onlineColumn.columnName,
            fieldName: item.onlineColumn.fieldName
          }
        })
        const orderList = params.orderParam?.map(item => {
          const tableColumn = this.widgetConfig.tableColumnList.find(onlineColumn => onlineColumn.dataFieldName === item.fieldName)
          if (tableColumn) {
            return {
              tableId: tableColumn.onlineTable.tableId,
              tableName: tableColumn.onlineTable.tableName,
              modelName: tableColumn.onlineTable.modelName,
              tableType: tableColumn.onlineTable.tableType,
              columnId: tableColumn.onlineColumn.columnId,
              columnName: tableColumn.onlineColumn.columnName,
              fieldName: tableColumn.onlineColumn.fieldName,
              asc: item.asc
            }
          }
        })
        const queryParam = {
          currentPage: params.pageParam.currentPage,
          pageSize: params.pageParam.pageSize,
          queryCond: {
            tableId: this.widgetConfig.tableId,
            queryList: queryList,
            filterList: filterParam,
            orderList: orderList
          }
        }
        this.loading = true
        return new Promise((resolve, reject) => {
          if (typeof this.loadTableDataFunc === 'function') {
            return this.loadTableDataFunc(queryParam).then(data => {
              this.loading = false
              resolve(data)
            })
          }
          selectPageData(queryParam).then(response => {
              this.loading = false
              resolve({
                dataList: (response.data && response.data.records) || [],
                pageTotal: (response.data && response.data.pageTotal) || 0
              })
            }
          )
        })
      },
      loadTableVerify() {
        return true
      },
      /** 页面是否是返回状态 */
      isResume() {
        let key = this.$route.fullPath
        return this.onlinePageCache[key] != null
      },
      /** 刷新表格数据 */
      refresh(row, operatorType) {
        if (this.isResume()) return
        if (!this.isNew) {
          this.tableWidget.refreshTable()
        } else {
          if (operatorType === this.OnlineOperationType.ADD) this.tableWidget.dataList.push(row)
          if (operatorType === this.OnlineOperationType.EDIT) {
            this.tableWidget.dataList = this.tableWidget.dataList.map(item => {
              if (item.__cascade_add_id__ == null ? item[this.primaryColumnName] === row[this.primaryColumnName] : item.__cascade_add_id__ === row.__cascade_add_id__) {
                return {
                  ...row
                }
              } else {
                return item
              }
            })
          }
          if (operatorType === this.OnlineOperationType.DELETE) {
            this.tableWidget.dataList = this.tableWidget.dataList.filter(item => {
              return item !== row
            })
          }
        }
      },
      /** 获取表操作按钮 */
      getTableOperation(rowOperation) {
        if (this.widgetConfig.readOnly) return []
        let tempList = this.widgetConfig.operationList.filter(operation => {
          return operation.rowOperation === rowOperation && operation.enabled
        })
        if (rowOperation) {
          let customOperation = []
          return customOperation.concat(tempList.filter(item => {
            if (item.type === this.OnlineOperationType.CUSTOM) customOperation.push(item)
            return item.type !== this.OnlineOperationType.CUSTOM
          }))
        }
        return tempList
      },
      /** 获取表格列字段 */
      getTableColumnFieldName(tableColumn) {
        if (!tableColumn.onlineColumn) return null
        let fieldName = this.getColumnFieldName(tableColumn.onlineTable, tableColumn.onlineColumn)
        if (this.pageType === this.OnlineTableType.ORDER) {
          fieldName = 'masterTable__' + tableColumn.onlineColumn.fieldName
        }
        return fieldName
      },
      /** 获取表格cell数据字典值 */
      getDictLabel(tableColumn, row) {
        let dictData = null
        let value = row[tableColumn.dataFieldName]
        if (tableColumn.onlineColumn.onlineDict != null) {
          if (row[tableColumn.fieldName + '__DictMap']) {
            return row[tableColumn.fieldName + '__DictMap'].dictLabel
          }
        }
        let dictValueList = this.tableDictValueListMap.get(tableColumn.onlineColumn.dictId)
        if (dictValueList != null) {
          dictData = dictValueList.get(value)
        }
        return dictData?.dictLabel
      },
      getColumnFieldName(onlineTable, onlineColumn) {
        return (onlineTable.tableType !== this.OnlineTableType.MASTER ? onlineTable.modelName + '__' : '') + onlineColumn.fieldName
      }
    },
    mounted() {
      if (Array.isArray(this.widgetConfig.tableColumnList)) {
        this.widgetConfig.tableColumnList.forEach(tableColumn => {
          tableColumn.dataFieldName = this.getTableColumnFieldName(tableColumn)
          let onlineColumn = tableColumn.onlineColumn
          if (onlineColumn && onlineColumn.onlineDict && onlineColumn.onlineDict.dictType !== this.OnlineDictType.TABLE) {
            if (!this.tableDictValueListMap.has(onlineColumn.onlineDict.dictId)) {
              let tempMap = new Map()
              this.tableDictValueListMap.set(onlineColumn.onlineDict.id, tempMap)
              getOnlineDictData(this, onlineColumn.onlineDict, null).then(dictDataList => {
                if (Array.isArray(dictDataList)) {
                  dictDataList.forEach(data => {
                    this.tableDictValueListMap.get(onlineColumn.onlineDict.id).set(data.dictValue, data)
                  })
                }
              })
            }
          }
        })
        this.refresh()
      } else {
        this.refresh()
      }
    },
    computed: {
      ...mapGetters(['onlinePageCache', 'userId']),
      /** 获取主键字段名  */
      getPrimaryFieldName() {
        if (this.widgetConfig && this.widgetConfig.onlineTable && Array.isArray(this.widgetConfig.onlineTable.tableColumnList)) {
          const primaryOnlineColumn = this.widgetConfig.onlineTable.tableColumnList.find(item => item.columnId === this.widgetConfig.onlineTable.primaryColumnId)
          return this.getColumnFieldName(this.widgetConfig.onlineTable, primaryOnlineColumn)
        }
        return null
      }
    }
  }
</script>

<style scoped>
  .table-title {
    padding: 0px 5px;
    height: 22px;
    line-height: 22px;
    margin: 3px 0px;
  }
</style>
