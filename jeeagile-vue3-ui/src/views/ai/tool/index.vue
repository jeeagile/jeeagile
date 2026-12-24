<template>
  <div class="app-container">
    <el-tabs v-model="activeTab">
      <!-- 工具列表 -->
      <el-tab-pane label="工具列表" name="tool">
        <el-form v-show="showSearch" ref="toolQueryForm" :model="toolQueryParam" :inline="true" label-width="80px">
          <el-form-item label="工具名称" prop="toolName">
            <el-input
              v-model="toolQueryParam.queryCond.toolName" placeholder="请输入工具名称" clearable size="small"
              @keyup.enter="handleToolQuery"
            />
          </el-form-item>
          <el-form-item label="工具编码" prop="toolCode">
            <el-input
              v-model="toolQueryParam.queryCond.toolCode" placeholder="请输入工具编码" clearable size="small"
              @keyup.enter="handleToolQuery"
            />
          </el-form-item>
          <el-form-item label="工具类型" prop="toolType">
            <el-select v-model="toolQueryParam.queryCond.toolType" placeholder="请选择工具类型" clearable size="small">
              <el-option
                v-for="item in AiToolType.getList()" :key="item.value" :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="状态" prop="toolStatus">
            <el-select v-model="toolQueryParam.queryCond.toolStatus" placeholder="请选择状态" clearable size="small">
              <el-option
                v-for="item in AgileSwitchStatus.getList()" :key="item.value" :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button class="el-button--cyan" icon="el-icon-search" size="small" @click="handleToolQuery">搜索</el-button>
            <el-button icon="el-icon-refresh" size="small" @click="resetToolQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button
              type="primary" icon="el-icon-plus" size="small" @click="handleToolAdd"
              v-hasPerm="['ai:tool:add']"
            >
              新增
            </el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button
              type="success" icon="el-icon-edit" size="small" :disabled="toolSingle" @click="handleToolUpdate"
              v-hasPerm="['ai:tool:update']"
            >
              修改
            </el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button
              type="danger" icon="el-icon-delete" size="small" :disabled="toolSingle" @click="handleToolDelete"
              v-hasPerm="['ai:tool:delete']"
            >
              删除
            </el-button>
          </el-col>
          <right-toolbar v-model:show-search="showSearch" @query-table="getToolList"/>
        </el-row>

        <el-table v-loading="toolLoading" :data="toolList" @selection-change="handleToolSelectionChange">
          <el-table-column type="selection" width="55" align="center"/>
          <el-table-column label="工具名称" align="center" prop="toolName" :show-overflow-tooltip="true"/>
          <el-table-column label="工具编码" align="center" prop="toolCode" :show-overflow-tooltip="true"/>
          <el-table-column label="工具类型" align="center" width="90">
            <template #default="scope">
              <el-tag :type="AiToolType.getTag(scope.row.toolType)">
                {{ AiToolType.getLabel(scope.row.toolType) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="所属MCP服务" align="center" :show-overflow-tooltip="true">
            <template #default="scope">
              <span v-if="scope.row.toolType === 'mcp'">
                {{ scope.row.serverName || '-' }}<template v-if="scope.row.remoteName"> / {{ scope.row.remoteName }}</template>
              </span>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="配置摘要" align="center" prop="configSummary" :show-overflow-tooltip="true"/>
          <el-table-column label="工具描述" align="center" prop="toolDesc" :show-overflow-tooltip="true"/>
          <el-table-column label="状态" align="center" width="90">
            <template #default="scope">
              <el-switch
                v-model="scope.row.toolStatus" :active-value="AgileSwitchStatus.ENABLE"
                :inactive-value="AgileSwitchStatus.DISABLE"
                @change="handleToolStatusChange(scope.row)"
              />
            </template>
          </el-table-column>
          <el-table-column label="排序" align="center" prop="sort" width="70"/>
          <el-table-column label="操作" align="center" class-name="small-padding table-operation" min-width="230px">
            <template #default="scope">
              <el-button
                size="small" link icon="el-icon-edit" @click="handleToolUpdate(scope.row)"
                v-hasPerm="['ai:tool:update']"
              >
                编辑
              </el-button>
              <el-button
                size="small" link icon="el-icon-caret-right" @click="handleToolTest(scope.row)"
                v-hasPerm="['ai:tool:test']"
              >
                测试
              </el-button>
              <el-button
                size="small" link icon="el-icon-delete" @click="handleToolDelete(scope.row)"
                v-hasPerm="['ai:tool:delete']"
              >
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <!-- 分页 -->
        <pagination
          v-show="toolQueryParam.pageTotal>0" :total-page="toolQueryParam.pageTotal"
          v-model:current-page="toolQueryParam.currentPage" v-model:limit="toolQueryParam.pageSize"
          @pagination="getToolList"
        />
      </el-tab-pane>

      <!-- MCP 服务 -->
      <el-tab-pane label="MCP 服务" name="mcp">
        <el-alert
          title="同步后的工具会出现在「工具列表」中，在智能体编辑中绑定即可在对话/试运行中调用；内置服务（jeeagile_system / jeeagile_db）无需填写连接配置。"
          type="info" :closable="false" show-icon style="margin-bottom: 12px"
        />

        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-dropdown @command="handleMcpTemplate" v-hasPerm="['ai:tool:add']">
              <el-button type="primary" icon="el-icon-plus" size="small">添加服务</el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="custom">自定义服务</el-dropdown-item>
                  <el-dropdown-item command="jeeagile_system" divided>内置服务：JeeAgile 系统查询</el-dropdown-item>
                  <el-dropdown-item command="jeeagile_db">内置服务：受治理数据查询</el-dropdown-item>
                  <el-dropdown-item command="stdio_filesystem" divided>stdio 示例模板：文件系统</el-dropdown-item>
                  <el-dropdown-item command="stdio_fetch">stdio 示例模板：HTTP Fetch</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </el-col>
          <el-col :span="1.5">
            <el-button
              type="success" icon="el-icon-edit" size="small" :disabled="mcpSingle" @click="handleMcpUpdate"
              v-hasPerm="['ai:tool:update']"
            >
              修改
            </el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button
              type="danger" icon="el-icon-delete" size="small" :disabled="mcpSingle" @click="handleMcpDelete"
              v-hasPerm="['ai:tool:delete']"
            >
              删除
            </el-button>
          </el-col>
          <right-toolbar v-model:show-search="showSearch" @query-table="getMcpList"/>
        </el-row>

        <el-table v-loading="mcpLoading" :data="mcpList" @selection-change="handleMcpSelectionChange">
          <el-table-column type="selection" width="55" align="center"/>
          <el-table-column label="服务名称" align="center" prop="serverName" :show-overflow-tooltip="true"/>
          <el-table-column label="服务编码" align="center" prop="serverCode" :show-overflow-tooltip="true"/>
          <el-table-column label="传输方式" align="center" width="130">
            <template #default="scope">
              <el-tag :type="AiMcpTransport.getTag(scope.row.transport)">
                {{ AiMcpTransport.getLabel(scope.row.transport) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="配置摘要" align="center" prop="configSummary" :show-overflow-tooltip="true"/>
          <el-table-column label="状态" align="center" width="90">
            <template #default="scope">
              <el-switch
                v-model="scope.row.serverStatus" :active-value="AgileSwitchStatus.ENABLE"
                :inactive-value="AgileSwitchStatus.DISABLE"
                @change="handleMcpStatusChange(scope.row)"
              />
            </template>
          </el-table-column>
          <el-table-column label="健康状态" align="center" width="90">
            <template #default="scope">
              <el-tag :type="AiMcpHealth.getTag(scope.row.healthStatus)">
                {{ AiMcpHealth.getLabel(scope.row.healthStatus) || scope.row.healthStatus || '-' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column
            label="最近同步" align="center" prop="lastSyncTime" width="165"
            :show-overflow-tooltip="true"
          />
          <el-table-column label="最近错误" align="center" prop="lastSyncError" :show-overflow-tooltip="true"/>
          <el-table-column label="排序" align="center" prop="sort" width="70"/>
          <el-table-column label="操作" align="center" class-name="small-padding table-operation" min-width="360px">
            <template #default="scope">
              <el-button
                size="small" link icon="el-icon-edit" @click="handleMcpUpdate(scope.row)"
                v-hasPerm="['ai:tool:update']"
              >
                编辑
              </el-button>
              <el-button
                size="small" link icon="el-icon-connection" @click="handleMcpTest(scope.row)"
                v-hasPerm="['ai:tool:test']"
              >
                测试连接
              </el-button>
              <el-button
                size="small" link icon="el-icon-caret-right" @click="handleMcpCall(scope.row)"
                v-hasPerm="['ai:tool:test']"
              >
                试调用
              </el-button>
              <el-button
                size="small" link icon="el-icon-refresh" :loading="mcpSyncingId === scope.row.id"
                @click="handleMcpSync(scope.row)" v-hasPerm="['ai:tool:mcp']"
              >
                同步工具
              </el-button>
              <el-button
                size="small" link icon="el-icon-delete" @click="handleMcpDelete(scope.row)"
                v-hasPerm="['ai:tool:delete']"
              >
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <!-- 分页 -->
        <pagination
          v-show="mcpQueryParam.pageTotal>0" :total-page="mcpQueryParam.pageTotal"
          v-model:current-page="mcpQueryParam.currentPage" v-model:limit="mcpQueryParam.pageSize"
          @pagination="getMcpList"
        />
      </el-tab-pane>
    </el-tabs>

    <!-- 添加或修改AI工具对话框 -->
    <el-dialog :title="toolDialogTitle" v-model="openToolDialog" width="700px" append-to-body>
      <el-alert
        v-if="toolForm.toolType === 'mcp'"
        title="MCP 工具由同步生成，仅支持修改显示名称、描述、排序和启用状态。"
        type="info" :closable="false" show-icon style="margin-bottom: 12px"
      />
      <el-form ref="toolForm" :model="toolForm" :rules="toolRules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="工具名称" prop="toolName">
              <el-input v-model="toolForm.toolName" placeholder="请输入工具名称"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="工具类型" prop="toolType">
              <el-select v-model="toolForm.toolType" :disabled="!!toolForm.id" style="width: 100%">
                <el-option
                  v-for="item in toolTypeSelectOptions" :key="item.value" :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="工具编码" prop="toolCode">
              <el-select
                v-if="!toolForm.id && toolForm.toolType === 'local'" v-model="toolForm.toolCode"
                placeholder="请选择内置工具编码" style="width: 100%"
              >
                <el-option
                  v-for="item in localToolCodeOptions" :key="item.value" :label="item.label"
                  :value="item.value"
                />
              </el-select>
              <el-input
                v-else v-model="toolForm.toolCode" :disabled="!!toolForm.id"
                placeholder="请输入工具编码，如 http_weather"
              />
            </el-form-item>
          </el-col>
          <el-col v-if="toolForm.toolType === 'mcp'" :span="12">
            <el-form-item label="所属MCP服务">
              <el-input v-model="toolForm.serverName" disabled/>
            </el-form-item>
          </el-col>
          <el-col v-if="toolForm.toolType === 'mcp'" :span="12">
            <el-form-item label="远程工具名">
              <el-input v-model="toolForm.remoteName" disabled/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="toolStatus">
              <el-radio-group v-model="toolForm.toolStatus">
                <el-radio v-for="item in AgileSwitchStatus.getList()" :key="item.value" :value="item.value">
                  {{ item.label }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序" prop="sort">
              <el-input-number
                v-model="toolForm.sort" :min="0" :max="9999" controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="toolForm.toolType !== 'mcp'" label="参数Schema" prop="toolSchema">
          <el-input
            v-model="toolForm.toolSchema" type="textarea" :rows="4"
            placeholder="可选，JSON 对象，如 {&quot;type&quot;:&quot;object&quot;,&quot;properties&quot;:{}}"
          />
        </el-form-item>
        <el-form-item v-if="toolForm.toolType === 'local'">
          <el-alert
            title="内置工具无需工具配置，由 Python 内置执行器实现（支持 get_current_time、calc）。"
            type="info" :closable="false" show-icon
          />
        </el-form-item>
        <template v-if="toolForm.toolType === 'http'">
          <el-form-item v-if="toolForm.id && toolForm.configSummary" label="配置摘要">
            <el-alert
              :title="'当前配置摘要：' + toolForm.configSummary + '，留空则保持不变。'" type="info"
              :closable="false" show-icon
            />
          </el-form-item>
          <el-form-item label="工具配置" prop="toolConfig">
            <el-input
              v-model="toolConfigText" type="textarea" :rows="6"
              :placeholder="toolForm.id ? '留空则不修改；填写新的 JSON 配置将覆盖原配置' : '{\n  &quot;url&quot;: &quot;https://example.com/api&quot;,\n  &quot;method&quot;: &quot;POST&quot;,\n  &quot;headers&quot;: {},\n  &quot;timeoutMs&quot;: 10000\n}'"
            />
          </el-form-item>
        </template>
        <el-form-item label="工具描述" prop="toolDesc">
          <el-input v-model="toolForm.toolDesc" type="textarea" :rows="2" placeholder="请输入工具描述"/>
        </el-form-item>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="submitToolForm">确 定</el-button>
        <el-button @click="cancelTool">取 消</el-button>
      </div></template>
    </el-dialog>

    <!-- 工具测试对话框 -->
    <el-dialog
      :title="'工具测试' + (toolTestTarget ? ' - ' + toolTestTarget.toolName : '')"
      v-model="openToolTestDialog" width="600px" append-to-body
    >
      <el-form label-width="90px">
        <el-form-item label="调用参数">
          <el-input
            v-model="toolTestArgs" type="textarea" :rows="4"
            placeholder="JSON 对象，如 {&quot;expression&quot;:&quot;1+1&quot;}"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="toolTestLoading" @click="submitToolTest">测试</el-button>
        </el-form-item>
      </el-form>
      <div v-loading="toolTestLoading" style="min-height: 80px">
        <el-alert
          v-if="toolTestError" :title="toolTestError" type="error" :closable="false" show-icon
          style="margin-bottom: 12px"
        />
        <div v-if="toolTestResult">
          <el-alert
            :title="toolTestResult.success ? '工具测试成功' : '工具测试失败'"
            :type="toolTestResult.success ? 'success' : 'error'" :closable="false" show-icon
            style="margin-bottom: 12px"
          />
          <div class="mcp-info-row">
            <span class="mcp-info-label">耗时：</span>
            {{ toolTestResult.latencyMs != null ? toolTestResult.latencyMs + ' ms' : '-' }}
          </div>
          <div v-if="!toolTestResult.success" class="mcp-info-row">
            <span class="mcp-info-label">错误信息：</span>{{ toolTestResult.error || '-' }}
          </div>
          <template v-if="toolTestResult.success">
            <div class="mcp-info-label" style="margin: 12px 0 6px">返回结果：</div>
            <pre class="mcp-output">{{ formatOutput(toolTestResult.output) }}</pre>
          </template>
        </div>
        <div v-if="!toolTestLoading && !toolTestResult && !toolTestError" class="mcp-info-row">暂无测试结果</div>
      </div>
      <template #footer><div class="dialog-footer">
        <el-button @click="openToolTestDialog = false">关 闭</el-button>
      </div></template>
    </el-dialog>

    <!-- 添加或修改MCP服务对话框 -->
    <el-dialog :title="mcpDialogTitle" v-model="openMcpDialog" width="720px" append-to-body>
      <el-alert
        v-if="mcpIsBuiltin"
        title="内置服务由部署环境/受治理契约提供，无需填写连接配置；仅可修改名称、状态、描述和排序。"
        type="info" :closable="false" show-icon style="margin-bottom: 12px"
      />
      <el-alert
        v-if="mcpTransportChanged"
        title="变更传输方式时必须重新填写服务配置。"
        type="warning" :closable="false" show-icon style="margin-bottom: 12px"
      />
      <el-alert
        v-if="mcpForm.transport === 'stdio'"
        title="stdio 传输默认关闭：需开启 AI_MCP_STDIO_ENABLED=true、配置命令绝对路径白名单，并由运维预装对应命令。"
        type="warning" :closable="false" show-icon style="margin-bottom: 12px"
      />
      <el-form ref="mcpForm" :model="mcpForm" :rules="mcpRules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="服务名称" prop="serverName">
              <el-input v-model="mcpForm.serverName" placeholder="请输入服务名称"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="服务编码" prop="serverCode">
              <el-select v-if="mcpIsBuiltin" v-model="mcpForm.serverCode" disabled style="width: 100%">
                <el-option label="jeeagile_system" value="jeeagile_system"/>
                <el-option label="jeeagile_db" value="jeeagile_db"/>
              </el-select>
              <el-input v-else v-model="mcpForm.serverCode" placeholder="请输入服务编码，如 github_mcp"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="传输方式" prop="transport">
              <el-select v-model="mcpForm.transport" :disabled="mcpIsBuiltin" style="width: 100%">
                <el-option v-if="mcpIsBuiltin" label="内置服务" value="builtin"/>
                <el-option
                  v-for="item in mcpTransportOptions" :key="item.value" :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col v-if="!mcpIsBuiltin" :span="12">
            <el-form-item label="超时时间(ms)" prop="timeoutMs">
              <el-input-number
                v-model="mcpForm.timeoutMs" :min="1000" :max="120000" :step="1000"
                controls-position="right" style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="serverStatus">
              <el-radio-group v-model="mcpForm.serverStatus">
                <el-radio v-for="item in AgileSwitchStatus.getList()" :key="item.value" :value="item.value">
                  {{ item.label }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序" prop="sort">
              <el-input-number
                v-model="mcpForm.sort" :min="0" :max="9999" controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="服务描述" prop="serverDesc">
          <el-input v-model="mcpForm.serverDesc" type="textarea" :rows="2" placeholder="请输入服务描述"/>
        </el-form-item>
        <el-form-item v-if="mcpIsBuiltin" label="内置工具">
          <div class="mcp-tool-list">
            <div v-for="(item, idx) in builtinToolList" :key="idx" class="mcp-tool-item">{{ item }}</div>
          </div>
        </el-form-item>
        <template v-if="!mcpIsBuiltin">
          <el-form-item v-if="mcpForm.id && mcpForm.configSummary" label="配置摘要">
            <el-alert
              :title="'当前配置摘要：' + mcpForm.configSummary + '，留空则保持不变。'" type="info"
              :closable="false" show-icon
            />
          </el-form-item>
          <el-form-item label="服务配置" prop="serverConfig">
            <el-input v-model="mcpConfigText" type="textarea" :rows="6" :placeholder="mcpConfigPlaceholder"/>
          </el-form-item>
        </template>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="info" plain :loading="mcpDialogTesting" @click="handleMcpDialogTest">测试连接</el-button>
        <el-button type="primary" @click="submitMcpForm">确 定</el-button>
        <el-button @click="cancelMcp">取 消</el-button>
      </div></template>
    </el-dialog>

    <!-- MCP 服务测试连接对话框 -->
    <el-dialog :title="mcpTestTitle" v-model="openMcpTestDialog" width="640px" append-to-body>
      <div v-loading="mcpTestLoading" style="min-height: 100px">
        <template v-if="!mcpTestLoading && mcpTestResult">
          <el-alert
            :title="mcpTestResult.success ? 'MCP 服务连接成功' : 'MCP 服务连接失败'"
            :type="mcpTestResult.success ? 'success' : 'error'" :closable="false" show-icon
            style="margin-bottom: 12px"
          />
          <div class="mcp-info-row">
            <span class="mcp-info-label">传输方式：</span>{{ mcpTestResult.transport || '-' }}
          </div>
          <div class="mcp-info-row">
            <span class="mcp-info-label">协议版本：</span>{{ mcpTestResult.protocolVersion || '-' }}
          </div>
          <div class="mcp-info-row">
            <span class="mcp-info-label">工具数量：</span>
            {{ mcpTestResult.toolCount != null ? mcpTestResult.toolCount : (mcpTestResult.tools ? mcpTestResult.tools.length : 0) }}
          </div>
          <div class="mcp-info-row">
            <span class="mcp-info-label">耗时：</span>
            {{ mcpTestResult.latencyMs != null ? mcpTestResult.latencyMs + ' ms' : '-' }}
          </div>
          <div v-if="!mcpTestResult.success" class="mcp-info-row">
            <span class="mcp-info-label">错误信息：</span>{{ formatMcpError(mcpTestResult.error) }}
          </div>
          <template v-if="mcpTestResult.tools && mcpTestResult.tools.length">
            <div class="mcp-info-label" style="margin: 12px 0 6px">工具清单：</div>
            <div class="mcp-tool-list">
              <div v-for="(tool, idx) in mcpTestResult.tools" :key="idx" class="mcp-tool-item">
                <span class="mcp-tool-name">{{ tool.name }}</span>
                <span class="mcp-tool-desc">{{ tool.description }}</span>
              </div>
            </div>
          </template>
        </template>
        <div v-if="!mcpTestLoading && !mcpTestResult" class="mcp-info-row">暂无测试结果</div>
      </div>
      <template #footer><div class="dialog-footer">
        <el-button @click="openMcpTestDialog = false">关 闭</el-button>
      </div></template>
    </el-dialog>

    <!-- MCP 工具试调用对话框 -->
    <el-dialog
      :title="'试调用 MCP 工具' + (mcpCallTarget ? ' - ' + mcpCallTarget.serverName : '')"
      v-model="openMcpCallDialog" width="680px" append-to-body
    >
      <el-form label-width="90px">
        <el-form-item label="工具名称">
          <el-select
            v-model="mcpCallRemoteName" filterable allow-create default-first-option
            placeholder="选择已同步工具，或直接输入 remoteName（如 db.datasets）" style="width: 100%"
          >
            <el-option v-for="item in mcpCallOptions" :key="item.value" :label="item.label" :value="item.value"/>
          </el-select>
        </el-form-item>
        <el-form-item label="调用参数">
          <el-input
            v-model="mcpCallArgs" type="textarea" :rows="5"
            placeholder="JSON 对象，如 {&quot;dataset&quot;:&quot;example_dataset&quot;}"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="mcpCallLoading" @click="submitMcpCall">调用</el-button>
        </el-form-item>
      </el-form>
      <div v-loading="mcpCallLoading" style="min-height: 80px">
        <el-alert
          v-if="mcpCallError" :title="mcpCallError" type="error" :closable="false" show-icon
          style="margin-bottom: 12px"
        />
        <div v-if="mcpCallResult">
          <el-alert
            :title="mcpCallResult.success ? '工具调用成功' : '工具调用失败'"
            :type="mcpCallResult.success ? 'success' : 'error'" :closable="false" show-icon
            style="margin-bottom: 12px"
          />
          <div class="mcp-info-row">
            <span class="mcp-info-label">耗时：</span>
            {{ mcpCallResult.latencyMs != null ? mcpCallResult.latencyMs + ' ms' : '-' }}
          </div>
          <div v-if="!mcpCallResult.success" class="mcp-info-row">
            <span class="mcp-info-label">错误信息：</span>{{ formatMcpError(mcpCallResult.error) }}
          </div>
          <template v-if="mcpCallResult.output != null && mcpCallResult.output !== ''">
            <div class="mcp-info-label" style="margin: 12px 0 6px">返回结果：</div>
            <pre class="mcp-output">{{ formatOutput(mcpCallResult.output) }}</pre>
          </template>
        </div>
      </div>
      <template #footer><div class="dialog-footer">
        <el-button @click="openMcpCallDialog = false">关 闭</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
import {
  selectAiToolPage,
  detailAiTool,
  addAiTool,
  updateAiTool,
  deleteAiTool,
  testAiTool
} from '@/api/ai/tool'
import {
  selectAiMcpServerPage,
  detailAiMcpServer,
  addAiMcpServer,
  updateAiMcpServer,
  deleteAiMcpServer,
  saveAiMcpServerTools,
  testAiMcpServer,
  discoverAiMcpServerTools,
  callAiMcpTool
} from '@/api/ai/mcp'

const MCP_ERROR_MAP = {
  MCP_DISABLED: 'MCP 服务已停用，请先启用服务',
  MCP_TIMEOUT: 'MCP 服务调用超时',
  MCP_NETWORK: 'MCP 服务网络不可达',
  MCP_PROTOCOL: 'MCP 协议握手失败',
  MCP_SESSION_EXPIRED: 'MCP 会话已过期，请重试',
  MCP_TOOL_ERROR: 'MCP 工具执行返回错误',
  MCP_CIRCUIT_OPEN: 'MCP 服务熔断中，请稍后再试',
  MCP_CONFIG_INVALID: 'MCP 服务配置不合法',
  MCP_QUERY_REJECTED: '受治理查询被拒绝',
  MCP_QUERY_TIMEOUT: '受治理查询超时'
}

const MCP_REASON_MAP = {
  dataset_not_found: '数据集不存在',
  metric_not_allowed: '指标不在允许范围',
  dimension_not_allowed: '维度不在允许范围',
  filter_not_allowed: '过滤条件不在允许范围',
  filter_value_invalid: '过滤值不合法',
  column_denied: '访问了禁止的列',
  tenant_filter_required: '缺少租户过滤条件'
}

const STDIO_FILESYSTEM_CONFIG = {
  command: 'npx',
  args: ['-y', '@modelcontextprotocol/server-filesystem', '/path/to/allowed/dir'],
  env: {}
}

const STDIO_FETCH_CONFIG = {
  command: 'uvx',
  args: ['mcp-server-fetch'],
  env: {}
}

export default {
  name: 'AiTool',
  data() {
    return {
      // 当前页签
      activeTab: 'tool',
      // 显示搜索条件
      showSearch: true,
      // 工具列表
      toolLoading: true,
      toolList: [],
      toolSelectRowList: [],
      toolSingle: true,
      toolQueryParam: {
        pageTotal: 0,
        pageSize: 10,
        currentPage: 1,
        queryCond: {
          toolName: undefined,
          toolCode: undefined,
          toolType: undefined,
          toolStatus: undefined
        }
      },
      // 工具表单
      toolDialogTitle: '',
      openToolDialog: false,
      toolForm: {},
      toolConfigText: '',
      toolRules: {
        toolName: [
          { required: true, message: '工具名称不能为空', trigger: 'blur' }
        ],
        toolCode: [
          { required: true, message: '工具编码不能为空', trigger: 'blur' }
        ],
        toolType: [
          { required: true, message: '工具类型不能为空', trigger: 'change' }
        ]
      },
      // 工具测试
      openToolTestDialog: false,
      toolTestTarget: null,
      toolTestArgs: '{}',
      toolTestLoading: false,
      toolTestResult: null,
      toolTestError: '',
      // MCP 服务列表
      mcpLoading: true,
      mcpList: [],
      mcpSelectRowList: [],
      mcpSingle: true,
      mcpQueryParam: {
        pageTotal: 0,
        pageSize: 10,
        currentPage: 1,
        queryCond: {}
      },
      // MCP 服务表单
      mcpDialogTitle: '',
      openMcpDialog: false,
      mcpForm: {},
      mcpConfigText: '',
      mcpOriginalTransport: undefined,
      mcpRules: {
        serverName: [
          { required: true, message: '服务名称不能为空', trigger: 'blur' }
        ],
        serverCode: [
          { required: true, message: '服务编码不能为空', trigger: 'blur' }
        ],
        transport: [
          { required: true, message: '传输方式不能为空', trigger: 'change' }
        ]
      },
      // MCP 测试连接
      openMcpTestDialog: false,
      mcpTestTitle: 'MCP 服务测试连接',
      mcpTestLoading: false,
      mcpTestResult: null,
      // MCP 编辑弹窗内测试中
      mcpDialogTesting: false,
      // MCP 试调用
      openMcpCallDialog: false,
      mcpCallTarget: null,
      mcpCallRemoteName: '',
      mcpCallArgs: '{}',
      mcpCallLoading: false,
      mcpCallResult: null,
      mcpCallError: '',
      mcpCallOptions: [],
      // MCP 同步中行 id
      mcpSyncingId: null
    }
  },
  computed: {
    toolTypeSelectOptions() {
      const list = this.AiToolType.getList()
      if (this.toolForm && this.toolForm.id) {
        return list
      }
      return list.filter(item => item.value === 'local' || item.value === 'http')
    },
    localToolCodeOptions() {
      return [
        { value: 'get_current_time', label: 'get_current_time（获取当前时间）' },
        { value: 'calc', label: 'calc（四则运算计算器）' }
      ]
    },
    mcpIsBuiltin() {
      return !!(this.mcpForm && this.mcpForm.transport === 'builtin')
    },
    mcpTransportOptions() {
      return this.AiMcpTransport.getList().filter(item => item.value !== 'builtin')
    },
    mcpTransportChanged() {
      return !!(this.mcpForm && this.mcpForm.id && this.mcpOriginalTransport &&
        this.mcpForm.transport !== this.mcpOriginalTransport)
    },
    mcpConfigPlaceholder() {
      const transport = this.mcpForm ? this.mcpForm.transport : ''
      if (transport === 'stdio') {
        return '{\n  "command": "/usr/local/bin/npx",\n  "args": ["-y", "@modelcontextprotocol/server-filesystem", "/data/docs"],\n  "env": {}\n}'
      }
      return '{\n  "url": "https://example.com/mcp",\n  "headers": {}\n}'
    },
    builtinToolList() {
      const code = this.mcpForm ? this.mcpForm.serverCode : ''
      if (code === 'jeeagile_system') {
        return [
          'sys.online.count - 统计当前租户在线用户数',
          'sys.online.list - 查询当前租户在线用户列表',
          'sys.user.search - 按关键字检索用户（脱敏展示）',
          'sys.dept.list - 查询部门列表',
          'sys.dict.lookup - 按字典类型查询字典项'
        ]
      }
      if (code === 'jeeagile_db') {
        return [
          'db.datasets - 列出受治理数据集及其口径',
          'db.describe - 查看数据集指标/维度/过滤字段定义',
          'db.query_dataset - 按受治理规则查询数据集（无通用 SQL）'
        ]
      }
      return []
    }
  },
  created() {
    this.getToolList()
    this.getMcpList()
  },
  methods: {
    /** 查询工具列表 */
    getToolList() {
      this.toolLoading = true
      selectAiToolPage(this.toolQueryParam).then(response => {
        if (response && response.code === '0000') {
          this.toolQueryParam.pageTotal = (response.data && response.data.pageTotal) || 0
          this.toolList = (response.data && response.data.records) || []
        } else {
          this.toolList = []
        }
        this.toolLoading = false
      })
    },
    /** 工具查询 */
    handleToolQuery() {
      this.toolQueryParam.currentPage = 1
      this.getToolList()
    },
    /** 工具重置查询 */
    resetToolQuery() {
      this.resetForm('toolQueryForm')
      this.handleToolQuery()
    },
    /** 工具多选 */
    handleToolSelectionChange(selection) {
      this.toolSelectRowList = selection
      this.toolSingle = selection.length !== 1
    },
    /** 工具表单重置 */
    resetToolForm() {
      this.toolForm = {
        id: undefined,
        toolCode: undefined,
        toolName: undefined,
        toolType: this.AiToolType.LOCAL,
        toolSchema: undefined,
        toolStatus: this.AgileSwitchStatus.DISABLE,
        toolDesc: undefined,
        sort: 0,
        serverName: undefined,
        remoteName: undefined,
        configSummary: undefined
      }
      this.toolConfigText = ''
      this.resetForm('toolForm')
    },
    /** 取消工具编辑 */
    cancelTool() {
      this.openToolDialog = false
      this.resetToolForm()
    },
    /** 新增工具 */
    handleToolAdd() {
      this.resetToolForm()
      this.openToolDialog = true
      this.toolDialogTitle = '添加AI工具'
    },
    /** 修改工具 */
    handleToolUpdate(row) {
      this.resetToolForm()
      const target = row && row.id ? row : this.toolSelectRowList[0]
      if (!target) {
        return
      }
      detailAiTool(target.id).then(response => {
        if (response && response.code === '0000' && response.data) {
          const data = response.data
          this.toolForm = {
            id: data.id,
            toolCode: data.toolCode,
            toolName: data.toolName,
            toolType: data.toolType,
            toolSchema: data.toolSchema,
            toolStatus: data.toolStatus,
            toolDesc: data.toolDesc,
            sort: data.sort,
            serverName: data.serverName,
            remoteName: data.remoteName,
            configSummary: data.configSummary
          }
          this.toolConfigText = ''
          this.openToolDialog = true
          this.toolDialogTitle = data.toolType === 'mcp' ? '修改MCP工具' : '修改AI工具'
        }
      })
    },
    /** 提交工具表单 */
    submitToolForm() {
      this.$refs.toolForm.validate(valid => {
        if (!valid) {
          return
        }
        const data = {
          id: this.toolForm.id,
          toolCode: this.toolForm.toolCode,
          toolName: this.toolForm.toolName,
          toolType: this.toolForm.toolType,
          toolSchema: this.toolForm.toolSchema,
          toolStatus: this.toolForm.toolStatus,
          toolDesc: this.toolForm.toolDesc,
          sort: this.toolForm.sort
        }
        if (this.toolForm.toolType === 'http') {
          const configText = (this.toolConfigText || '').trim()
          if (configText) {
            let parsed
            try {
              parsed = JSON.parse(configText)
            } catch (e) {
              this.messageWarning('工具配置必须为合法的JSON对象')
              return
            }
            if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
              this.messageWarning('工具配置必须为合法的JSON对象')
              return
            }
            data.toolConfig = configText
          } else if (!this.toolForm.id) {
            this.messageWarning('请输入 HTTP 工具配置')
            return
          }
        }
        if (this.toolForm.id) {
          updateAiTool(data).then(response => {
            if (response && response.code === '0000') {
              this.messageSuccess('修改成功')
              this.openToolDialog = false
              this.getToolList()
            }
          })
        } else {
          addAiTool(data).then(response => {
            if (response && response.code === '0000') {
              this.messageSuccess('新增成功')
              this.openToolDialog = false
              this.getToolList()
            }
          })
        }
      })
    },
    /** 删除工具 */
    handleToolDelete(row) {
      const target = row && row.id ? row : this.toolSelectRowList[0]
      if (!target) {
        return
      }
      this.$confirm('请确认是否删除工具《' + target.toolName + '》的数据项?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return deleteAiTool(target.id)
      }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('删除成功')
          this.getToolList()
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** 工具状态修改 */
    handleToolStatusChange(row) {
      const newStatus = row.toolStatus
      const oldStatus = newStatus === this.AgileSwitchStatus.ENABLE ? this.AgileSwitchStatus.DISABLE : this.AgileSwitchStatus.ENABLE
      const text = this.AgileSwitchStatus.getLabel(newStatus)
      this.$confirm('确认要' + text + '"' + row.toolName + '"工具吗?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        const data = {
          id: row.id,
          toolCode: row.toolCode,
          toolName: row.toolName,
          toolType: row.toolType,
          toolSchema: row.toolSchema,
          toolStatus: newStatus,
          toolDesc: row.toolDesc,
          sort: row.sort
        }
        return updateAiTool(data).then(response => {
          if (response && response.code === '0000') {
            this.messageSuccess(text + '成功')
          } else {
            row.toolStatus = oldStatus
          }
        })
      }).catch(() => {
        row.toolStatus = oldStatus
      })
    },
    /** 打开工具测试 */
    handleToolTest(row) {
      this.toolTestTarget = row
      this.toolTestArgs = '{}'
      this.toolTestResult = null
      this.toolTestError = ''
      this.toolTestLoading = false
      this.openToolTestDialog = true
    },
    /** 提交工具测试 */
    submitToolTest() {
      if (!this.toolTestTarget) {
        return
      }
      const argsText = (this.toolTestArgs || '').trim()
      let args = {}
      if (argsText) {
        try {
          args = JSON.parse(argsText)
        } catch (e) {
          this.messageWarning('调用参数必须为合法的JSON对象')
          return
        }
        if (!args || typeof args !== 'object' || Array.isArray(args)) {
          this.messageWarning('调用参数必须为合法的JSON对象')
          return
        }
      }
      this.toolTestLoading = true
      this.toolTestResult = null
      this.toolTestError = ''
      testAiTool({ toolId: this.toolTestTarget.id, args: args }).then(result => {
        this.toolTestResult = result || { success: false, error: '测试返回为空' }
        this.toolTestLoading = false
      }).catch(err => {
        this.toolTestError = (err && err.message) || '工具测试失败'
        this.toolTestLoading = false
      })
    },
    /** MCP 错误对象映射 */
    mapMcpError(err) {
      if (!err) {
        return 'MCP 服务调用失败'
      }
      const reason = err.data && err.data.reason ? err.data.reason : ''
      const message = err.message || ''
      let text = ''
      const codeKeys = Object.keys(MCP_ERROR_MAP)
      for (let i = 0; i < codeKeys.length; i++) {
        if (err.code === codeKeys[i] || message.indexOf(codeKeys[i]) >= 0) {
          text = MCP_ERROR_MAP[codeKeys[i]]
          break
        }
      }
      let matchedReason = reason && MCP_REASON_MAP[reason] ? reason : ''
      if (!matchedReason) {
        const reasonKeys = Object.keys(MCP_REASON_MAP)
        for (let j = 0; j < reasonKeys.length; j++) {
          if (message.indexOf(reasonKeys[j]) >= 0) {
            matchedReason = reasonKeys[j]
            break
          }
        }
      }
      if (matchedReason) {
        if (text) {
          text += '：' + MCP_REASON_MAP[matchedReason]
        } else {
          text = '受治理查询被拒绝：' + MCP_REASON_MAP[matchedReason]
        }
      }
      if (!text) {
        text = message || ('MCP 调用失败' + (err.code ? '（' + err.code + '）' : ''))
      }
      return text
    },
    /** MCP 错误文本映射 */
    formatMcpError(value) {
      if (!value) {
        return '-'
      }
      return this.mapMcpError({ message: String(value) })
    },
    /** 输出内容格式化 */
    formatOutput(value) {
      if (value == null) {
        return ''
      }
      if (typeof value === 'string') {
        return value
      }
      try {
        return JSON.stringify(value, null, 2)
      } catch (e) {
        return String(value)
      }
    },
    /** 查询 MCP 服务列表 */
    getMcpList() {
      this.mcpLoading = true
      selectAiMcpServerPage(this.mcpQueryParam).then(response => {
        if (response && response.code === '0000') {
          this.mcpQueryParam.pageTotal = (response.data && response.data.pageTotal) || 0
          this.mcpList = (response.data && response.data.records) || []
        } else {
          this.mcpList = []
        }
        this.mcpLoading = false
      })
    },
    /** MCP 多选 */
    handleMcpSelectionChange(selection) {
      this.mcpSelectRowList = selection
      this.mcpSingle = selection.length !== 1
    },
    /** MCP 表单重置 */
    resetMcpForm() {
      this.mcpForm = {
        id: undefined,
        serverCode: undefined,
        serverName: undefined,
        transport: 'streamable_http',
        timeoutMs: 30000,
        serverStatus: this.AgileSwitchStatus.DISABLE,
        serverDesc: undefined,
        sort: 0,
        configSummary: undefined
      }
      this.mcpConfigText = ''
      this.mcpOriginalTransport = undefined
      this.mcpDialogTesting = false
      this.resetForm('mcpForm')
    },
    /** 取消 MCP 编辑 */
    cancelMcp() {
      this.openMcpDialog = false
      this.resetMcpForm()
    },
    /** 按模板添加 MCP 服务 */
    handleMcpTemplate(command) {
      this.resetMcpForm()
      if (command === 'custom') {
        this.mcpDialogTitle = '添加MCP服务'
      } else if (command === 'jeeagile_system') {
        this.mcpForm.serverCode = 'jeeagile_system'
        this.mcpForm.serverName = 'JeeAgile 系统查询'
        this.mcpForm.transport = 'builtin'
        this.mcpForm.serverDesc = '内置只读系统查询服务（5 个只读样例工具）'
        this.mcpDialogTitle = '添加内置MCP服务'
      } else if (command === 'jeeagile_db') {
        this.mcpForm.serverCode = 'jeeagile_db'
        this.mcpForm.serverName = '受治理数据查询'
        this.mcpForm.transport = 'builtin'
        this.mcpForm.serverDesc = '内置受治理数据查询服务（db.datasets / db.describe / db.query_dataset）'
        this.mcpDialogTitle = '添加内置MCP服务'
      } else if (command === 'stdio_filesystem') {
        this.mcpForm.serverCode = 'filesystem'
        this.mcpForm.serverName = '文件系统 MCP'
        this.mcpForm.transport = 'stdio'
        this.mcpForm.serverDesc = 'stdio 示例：文件系统 MCP 服务'
        this.mcpConfigText = JSON.stringify(STDIO_FILESYSTEM_CONFIG, null, 2)
        this.mcpDialogTitle = '添加MCP服务'
      } else if (command === 'stdio_fetch') {
        this.mcpForm.serverCode = 'fetch'
        this.mcpForm.serverName = 'HTTP Fetch MCP'
        this.mcpForm.transport = 'stdio'
        this.mcpForm.serverDesc = 'stdio 示例：HTTP Fetch MCP 服务'
        this.mcpConfigText = JSON.stringify(STDIO_FETCH_CONFIG, null, 2)
        this.mcpDialogTitle = '添加MCP服务'
      }
      this.openMcpDialog = true
    },
    /** 修改 MCP 服务 */
    handleMcpUpdate(row) {
      this.resetMcpForm()
      const target = row && row.id ? row : this.mcpSelectRowList[0]
      if (!target) {
        return
      }
      detailAiMcpServer(target.id).then(response => {
        if (response && response.code === '0000' && response.data) {
          const data = response.data
          this.mcpForm = {
            id: data.id,
            serverCode: data.serverCode,
            serverName: data.serverName,
            transport: data.transport,
            timeoutMs: data.timeoutMs != null ? data.timeoutMs : 30000,
            serverStatus: data.serverStatus,
            serverDesc: data.serverDesc,
            sort: data.sort,
            configSummary: data.configSummary
          }
          this.mcpConfigText = ''
          this.mcpOriginalTransport = data.transport
          this.openMcpDialog = true
          this.mcpDialogTitle = data.transport === 'builtin' ? '修改内置MCP服务' : '修改MCP服务'
        }
      })
    },
    /** 保存 MCP 服务（新增或修改） */
    saveMcpFormData(data) {
      if (data.id) {
        updateAiMcpServer(data).then(response => {
          if (response && response.code === '0000') {
            this.messageSuccess('修改成功')
            this.openMcpDialog = false
            this.getMcpList()
          }
        })
      } else {
        addAiMcpServer(data).then(response => {
          if (response && response.code === '0000') {
            this.messageSuccess('新增成功')
            this.openMcpDialog = false
            this.getMcpList()
          }
        })
      }
    },
    /** 提交 MCP 服务表单 */
    submitMcpForm() {
      this.$refs.mcpForm.validate(valid => {
        if (!valid) {
          return
        }
        if (this.mcpIsBuiltin) {
          this.saveMcpFormData({
            id: this.mcpForm.id,
            serverCode: this.mcpForm.serverCode,
            serverName: this.mcpForm.serverName,
            transport: 'builtin',
            serverStatus: this.mcpForm.serverStatus,
            serverDesc: this.mcpForm.serverDesc,
            sort: this.mcpForm.sort
          })
          return
        }
        const configText = (this.mcpConfigText || '').trim()
        if (!configText) {
          if (!this.mcpForm.id) {
            this.messageWarning('请输入服务配置')
            return
          }
          if (this.mcpTransportChanged) {
            this.messageWarning('变更传输方式时必须重新填写服务配置')
            return
          }
        } else {
          let parsed
          try {
            parsed = JSON.parse(configText)
          } catch (e) {
            this.messageWarning('服务配置必须为合法的JSON对象')
            return
          }
          if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
            this.messageWarning('服务配置必须为合法的JSON对象')
            return
          }
        }
        const data = {
          id: this.mcpForm.id,
          serverCode: this.mcpForm.serverCode,
          serverName: this.mcpForm.serverName,
          transport: this.mcpForm.transport,
          timeoutMs: this.mcpForm.timeoutMs,
          serverStatus: this.mcpForm.serverStatus,
          serverDesc: this.mcpForm.serverDesc,
          sort: this.mcpForm.sort
        }
        if (configText) {
          data.serverConfig = configText
        }
        this.saveMcpFormData(data)
      })
    },
    /** 删除 MCP 服务 */
    handleMcpDelete(row) {
      const target = row && row.id ? row : this.mcpSelectRowList[0]
      if (!target) {
        return
      }
      this.$confirm('请确认是否删除MCP服务《' + target.serverName + '》？将同时删除其同步生成的工具并解除智能体绑定。', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return deleteAiMcpServer(target.id)
      }).then(response => {
        if (response && response.code === '0000') {
          this.messageSuccess('删除成功')
          this.getMcpList()
          this.getToolList()
        }
      }).catch(() => { /* 忽略 */ })
    },
    /** MCP 服务状态修改 */
    handleMcpStatusChange(row) {
      const newStatus = row.serverStatus
      const oldStatus = newStatus === this.AgileSwitchStatus.ENABLE ? this.AgileSwitchStatus.DISABLE : this.AgileSwitchStatus.ENABLE
      const text = this.AgileSwitchStatus.getLabel(newStatus)
      this.$confirm('确认要' + text + '"' + row.serverName + '"MCP服务吗?', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        const data = {
          id: row.id,
          serverCode: row.serverCode,
          serverName: row.serverName,
          transport: row.transport,
          serverStatus: newStatus,
          serverDesc: row.serverDesc,
          sort: row.sort
        }
        if (row.transport !== 'builtin') {
          data.timeoutMs = row.timeoutMs
        }
        return updateAiMcpServer(data).then(response => {
          if (response && response.code === '0000') {
            this.messageSuccess(text + '成功')
          } else {
            row.serverStatus = oldStatus
          }
        })
      }).catch(() => {
        row.serverStatus = oldStatus
      })
    },
    /** 执行 MCP 测试连接并展示结果弹窗 */
    runMcpTest(title, payload) {
      this.mcpTestTitle = title
      this.mcpTestResult = null
      this.mcpTestLoading = true
      this.openMcpTestDialog = true
      return testAiMcpServer(payload).then(result => {
        this.mcpTestResult = result || { success: false, error: '测试返回为空' }
        this.mcpTestLoading = false
      }).catch(err => {
        this.mcpTestResult = { success: false, error: this.mapMcpError(err), tools: [] }
        this.mcpTestLoading = false
      })
    },
    /** MCP 服务测试连接（已保存服务） */
    handleMcpTest(row) {
      this.runMcpTest('MCP 服务测试连接 - ' + row.serverName, { serverId: row.id })
    },
    /** MCP 编辑弹窗测试连接（未保存配置走临时配置不落库，编辑留空则测试已保存配置） */
    handleMcpDialogTest() {
      if (!this.mcpForm) {
        return
      }
      const title = 'MCP 服务测试连接 - ' + (this.mcpForm.serverName || '未保存配置')
      if (this.mcpIsBuiltin) {
        const payload = { transport: 'builtin', serverCode: this.mcpForm.serverCode }
        if (this.mcpForm.id) {
          payload.serverId = this.mcpForm.id
        }
        this.mcpDialogTesting = true
        this.runMcpTest(title, payload).then(() => {
          this.mcpDialogTesting = false
        })
        return
      }
      const configText = (this.mcpConfigText || '').trim()
      const payload = { transport: this.mcpForm.transport }
      if (configText) {
        let parsed
        try {
          parsed = JSON.parse(configText)
        } catch (e) {
          this.messageWarning('服务配置必须为合法的JSON对象')
          return
        }
        if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
          this.messageWarning('服务配置必须为合法的JSON对象')
          return
        }
        payload.serverConfig = configText
      } else if (this.mcpForm.id) {
        if (this.mcpTransportChanged) {
          this.messageWarning('变更传输方式时必须重新填写服务配置后再测试连接')
          return
        }
        payload.serverId = this.mcpForm.id
      } else {
        this.messageWarning('请输入服务配置后再测试连接')
        return
      }
      this.mcpDialogTesting = true
      this.runMcpTest(title, payload).then(() => {
        this.mcpDialogTesting = false
      })
    },
    /** 打开 MCP 工具试调用 */
    handleMcpCall(row) {
      this.mcpCallTarget = row
      this.mcpCallRemoteName = ''
      this.mcpCallArgs = '{}'
      this.mcpCallResult = null
      this.mcpCallError = ''
      this.mcpCallLoading = false
      this.mcpCallOptions = []
      this.openMcpCallDialog = true
      selectAiToolPage({
        pageTotal: 0,
        pageSize: 200,
        currentPage: 1,
        queryCond: { serverId: row.id }
      }).then(response => {
        if (response && response.code === '0000' && response.data && response.data.records) {
          this.mcpCallOptions = response.data.records.map(item => {
            return {
              value: item.remoteName || item.toolCode,
              label: (item.remoteName || item.toolCode) + (item.toolName ? ' - ' + item.toolName : '')
            }
          })
        }
      })
    },
    /** 提交 MCP 工具试调用 */
    submitMcpCall() {
      const remoteName = (this.mcpCallRemoteName || '').trim()
      if (!remoteName) {
        this.messageWarning('请选择或输入工具名称（remoteName）')
        return
      }
      if (!this.mcpCallTarget) {
        return
      }
      const argsText = (this.mcpCallArgs || '').trim()
      let args = {}
      if (argsText) {
        try {
          args = JSON.parse(argsText)
        } catch (e) {
          this.messageWarning('调用参数必须为合法的JSON对象')
          return
        }
        if (!args || typeof args !== 'object' || Array.isArray(args)) {
          this.messageWarning('调用参数必须为合法的JSON对象')
          return
        }
      }
      this.mcpCallLoading = true
      this.mcpCallResult = null
      this.mcpCallError = ''
      callAiMcpTool({
        serverId: this.mcpCallTarget.id,
        remoteName: remoteName,
        args: args
      }).then(result => {
        this.mcpCallResult = result || { success: false, error: '调用返回为空' }
        this.mcpCallLoading = false
      }).catch(err => {
        this.mcpCallError = this.mapMcpError(err)
        this.mcpCallLoading = false
      })
    },
    /** 同步 MCP 工具（发现 → 保存） */
    async handleMcpSync(row) {
      try {
        await this.$confirm('确认要同步 MCP 服务《' + row.serverName + '》的工具列表吗?', '警告', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })
      } catch (e) {
        return
      }
      this.mcpSyncingId = row.id
      try {
        const result = await discoverAiMcpServerTools({ serverId: row.id })
        if (!result || result.success !== true) {
          this.messageError('同步失败：' + this.formatMcpError((result && result.error) || ''))
          this.getMcpList()
          return
        }
        const tools = (result.tools || []).map(item => {
          return {
            name: item.name,
            description: item.description,
            inputSchema: item.inputSchema
          }
        })
        const response = await saveAiMcpServerTools(row.id, tools)
        if (response && response.code === '0000') {
          const data = response.data || {}
          this.messageSuccess('同步成功：新增 ' + (data.added || 0) + '，更新 ' + (data.updated || 0) + '，停用 ' + (data.disabled || 0))
          this.getMcpList()
          this.getToolList()
        }
      } catch (err) {
        this.messageError('同步失败：' + this.mapMcpError(err))
      } finally {
        this.mcpSyncingId = null
      }
    }
  }
}
</script>

<style scoped>
  .mcp-info-row {
    line-height: 26px;
    color: #606266;
  }

  .mcp-info-label {
    color: #909399;
  }

  .mcp-tool-list {
    width: 100%;
    max-height: 240px;
    overflow-y: auto;
  }

  .mcp-tool-item {
    line-height: 24px;
    padding: 4px 8px;
    border: 1px solid #ebeef5;
    border-radius: 4px;
    margin-bottom: 6px;
    word-break: break-all;
  }

  .mcp-tool-name {
    font-weight: 600;
    color: #303133;
    margin-right: 8px;
  }

  .mcp-tool-desc {
    color: #909399;
    font-size: 13px;
  }

  .mcp-output {
    background: #f5f7fa;
    border: 1px solid #ebeef5;
    border-radius: 4px;
    padding: 10px 12px;
    margin: 0;
    white-space: pre-wrap;
    word-break: break-all;
    max-height: 280px;
    overflow-y: auto;
    font-size: 13px;
    line-height: 20px;
  }
</style>
