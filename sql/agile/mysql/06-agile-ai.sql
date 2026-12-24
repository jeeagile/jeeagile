-- =============================================================
-- JeeAgile AI 平台 数据库脚本（17 表 + 字典配置 + 菜单按钮权限）
-- 执行顺序：01-agile-frame.sql -> 02~05 -> 06-agile-ai.sql -> 09-agile-tenant.sql
-- 说明：AI 17 张表自带 tenant_id（DEFAULT 'jeeagile'），不改 09-agile-tenant.sql
-- 字典 INSERT 直接按 agile_sys_dict_type 10 列 / agile_sys_dict_data 13 列写入（与 03-agile-process.sql 一致，执行顺序须在 09-agile-tenant.sql 之前）
-- 菜单 INSERT 直接按 agile_sys_menu 20 列写入（与 03-agile-process.sql 一致，执行顺序须在 09-agile-tenant.sql 之前）
-- 图标说明：顶级使用新增 ai.svg；C 行 menu_icon 复用前端已存在的 svg 图标名
-- =============================================================

drop table if exists agile_ai_workflow_node_run;
drop table if exists agile_ai_workflow_run;
drop table if exists agile_ai_workflow;
drop table if exists agile_ai_agent_knowledge;
drop table if exists agile_ai_agent_tool;
drop table if exists agile_ai_agent;
drop table if exists agile_ai_document_chunk;
drop table if exists agile_ai_document;
drop table if exists agile_ai_knowledge;
drop table if exists agile_ai_chat_message;
drop table if exists agile_ai_chat_session;
drop table if exists agile_ai_mcp_server;
drop table if exists agile_ai_tool;
drop table if exists agile_ai_skill;
drop table if exists agile_ai_model;
drop table if exists agile_ai_provider;
drop table if exists agile_ai_interactive_run;

/*==============================================================*/
/* table: agile_ai_provider AI 模型供应商                          */
/*==============================================================*/
CREATE TABLE agile_ai_provider (
    id varchar(32) NOT NULL COMMENT '主键id',
    provider_code varchar(50) NOT NULL COMMENT '供应商编码',
    provider_name varchar(100) NOT NULL COMMENT '供应商名称',
    provider_type varchar(20) NOT NULL COMMENT '供应商类型（openai/deepseek/zhipu/qwen/minimax/volc/ollama/custom）',
    base_url varchar(255) DEFAULT NULL COMMENT '接口地址',
    api_key varchar(500) DEFAULT NULL COMMENT 'API Key（AES 密文）',
    provider_status varchar(1) DEFAULT '0' COMMENT '供应商状态（0停用 1启用）',
    provider_desc varchar(300) DEFAULT NULL COMMENT '供应商描述',
    sort int DEFAULT NULL COMMENT '排序',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    UNIQUE KEY uk_provider_code (tenant_id, provider_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 模型供应商';
alter table agile_ai_provider comment 'AI 模型供应商';

/*==============================================================*/
/* table: agile_ai_model AI 模型                                   */
/*==============================================================*/
CREATE TABLE agile_ai_model (
    id varchar(32) NOT NULL COMMENT '主键id',
    provider_id varchar(32) NOT NULL COMMENT '供应商ID',
    model_code varchar(100) NOT NULL COMMENT '模型编码',
    model_name varchar(100) NOT NULL COMMENT '模型名称',
    model_type varchar(20) NOT NULL COMMENT '模型类型（chat/embedding/rerank）',
    context_length int DEFAULT NULL COMMENT '上下文长度',
    dimension int DEFAULT NULL COMMENT '向量维度（embedding）',
    capabilities varchar(255) DEFAULT NULL COMMENT '能力标签（逗号分隔）',
    default_params text COMMENT '默认参数（JSON）',
    model_default varchar(1) DEFAULT '0' COMMENT '是否默认（0否 1是）',
    model_status varchar(1) DEFAULT '0' COMMENT '模型状态（0停用 1启用）',
    model_desc varchar(300) DEFAULT NULL COMMENT '模型描述',
    sort int DEFAULT NULL COMMENT '排序',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    UNIQUE KEY uk_model_provider_code (tenant_id, provider_id, model_code),
    KEY idx_model_type_default (tenant_id, model_type, model_default)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 模型';
alter table agile_ai_model comment 'AI 模型';

/*==============================================================*/
/* table: agile_ai_chat_session AI 对话会话                        */
/*==============================================================*/
CREATE TABLE agile_ai_chat_session (
    id varchar(32) NOT NULL COMMENT '主键id',
    session_title varchar(200) DEFAULT NULL COMMENT '会话标题',
    model_id varchar(32) DEFAULT NULL COMMENT '模型ID',
    agent_id varchar(32) DEFAULT NULL COMMENT '智能体ID',
    knowledge_id varchar(32) DEFAULT NULL COMMENT '知识库ID',
    system_prompt text COMMENT '系统提示词',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人（归属人）',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    KEY idx_session_user (tenant_id, create_user, update_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 对话会话';
alter table agile_ai_chat_session comment 'AI 对话会话';

/*==============================================================*/
/* table: agile_ai_chat_message AI 对话消息                        */
/*==============================================================*/
CREATE TABLE agile_ai_chat_message (
    id varchar(32) NOT NULL COMMENT '主键id',
    session_id varchar(32) NOT NULL COMMENT '会话ID',
    message_role varchar(20) NOT NULL COMMENT '消息角色（user/assistant/system/tool）',
    message_content longtext COMMENT '消息内容',
    reasoning_content longtext COMMENT '推理内容',
    model_id varchar(32) DEFAULT NULL COMMENT '模型ID',
    tokens_prompt int DEFAULT NULL COMMENT '提示词 tokens',
    tokens_completion int DEFAULT NULL COMMENT '补全 tokens',
    latency_ms int DEFAULT NULL COMMENT '耗时（毫秒）',
    message_status varchar(20) DEFAULT NULL COMMENT '消息状态（success/error/stopped）',
    error_msg varchar(500) DEFAULT NULL COMMENT '错误信息',
    feedback varchar(20) DEFAULT NULL COMMENT '反馈（like/dislike）',
    request_id varchar(64) DEFAULT NULL COMMENT '请求ID',
    message_meta text COMMENT '消息元数据（JSON）',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    KEY idx_msg_session (session_id, create_time),
    KEY idx_msg_user (tenant_id, create_user, create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 对话消息';
alter table agile_ai_chat_message comment 'AI 对话消息';

/*==============================================================*/
/* table: agile_ai_knowledge AI 知识库                             */
/*==============================================================*/
CREATE TABLE agile_ai_knowledge (
    id varchar(32) NOT NULL COMMENT '主键id',
    kb_code varchar(50) NOT NULL COMMENT '知识库编码',
    kb_name varchar(100) NOT NULL COMMENT '知识库名称',
    embedding_model_id varchar(32) NOT NULL COMMENT '向量模型ID',
    rerank_model_id varchar(32) DEFAULT NULL COMMENT '重排模型ID',
    vector_store_type varchar(20) DEFAULT 'pgvector' COMMENT '向量库类型',
    collection_name varchar(64) NOT NULL COMMENT '集合名（全局唯一，^[a-z][a-z0-9_]{0,31}$）',
    vector_dimension int DEFAULT NULL COMMENT '向量维度',
    chunk_size int DEFAULT 500 COMMENT '分片大小',
    chunk_overlap int DEFAULT 50 COMMENT '分片重叠',
    top_k int DEFAULT 5 COMMENT '检索TopK',
    score_threshold decimal(4,3) DEFAULT 0.500 COMMENT '相似度阈值',
    kb_status varchar(1) DEFAULT '0' COMMENT '知识库状态（0停用 1启用）',
    kb_desc varchar(300) DEFAULT NULL COMMENT '知识库描述',
    sort int DEFAULT NULL COMMENT '排序',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    UNIQUE KEY uk_kb_code (tenant_id, kb_code),
    UNIQUE KEY uk_kb_collection (collection_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 知识库';
alter table agile_ai_knowledge comment 'AI 知识库';

/*==============================================================*/
/* table: agile_ai_document AI 知识库文档                          */
/*==============================================================*/
CREATE TABLE agile_ai_document (
    id varchar(32) NOT NULL COMMENT '主键id',
    knowledge_id varchar(32) NOT NULL COMMENT '知识库ID',
    document_name varchar(200) NOT NULL COMMENT '文档名称',
    file_name varchar(200) DEFAULT NULL COMMENT '原始文件名',
    file_path varchar(500) DEFAULT NULL COMMENT '文件路径',
    file_size bigint DEFAULT NULL COMMENT '文件大小（字节）',
    file_type varchar(20) DEFAULT NULL COMMENT '文件类型（pdf/docx/txt/md）',
    document_status varchar(20) DEFAULT 'pending' COMMENT '文档状态（pending/processing/success/fail）',
    chunk_count int DEFAULT NULL COMMENT '分片数量',
    char_count int DEFAULT NULL COMMENT '字符数',
    error_msg varchar(500) DEFAULT NULL COMMENT '错误信息',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    KEY idx_doc_kb_status (knowledge_id, document_status),
    KEY idx_doc_status_time (document_status, update_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 知识库文档';
alter table agile_ai_document comment 'AI 知识库文档';

/*==============================================================*/
/* table: agile_ai_document_chunk AI 文档分片                      */
/*==============================================================*/
CREATE TABLE agile_ai_document_chunk (
    id varchar(32) NOT NULL COMMENT '主键id',
    document_id varchar(32) NOT NULL COMMENT '文档ID',
    knowledge_id varchar(32) NOT NULL COMMENT '知识库ID',
    chunk_index int DEFAULT NULL COMMENT '分片序号',
    chunk_content longtext COMMENT '分片内容',
    token_count int DEFAULT NULL COMMENT 'token 数',
    vector_id varchar(64) DEFAULT NULL COMMENT '向量ID（= chunk id）',
    metadata text COMMENT '元数据（JSON）',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    KEY idx_chunk_doc_idx (document_id, chunk_index),
    KEY idx_chunk_kb_vec (knowledge_id, vector_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 文档分片';
alter table agile_ai_document_chunk comment 'AI 文档分片';

/*==============================================================*/
/* table: agile_ai_agent AI 智能体                                 */
/*==============================================================*/
CREATE TABLE agile_ai_agent (
    id varchar(32) NOT NULL COMMENT '主键id',
    agent_code varchar(50) NOT NULL COMMENT '智能体编码',
    agent_name varchar(100) NOT NULL COMMENT '智能体名称',
    agent_type varchar(20) NOT NULL COMMENT '智能体类型（react/supervisor/workflow）',
    model_id varchar(32) DEFAULT NULL COMMENT '模型ID',
    system_prompt text COMMENT '系统提示词',
    workflow_id varchar(32) DEFAULT NULL COMMENT '工作流ID',
    agent_config text COMMENT '智能体配置（JSON：maxIterations、skillCodes、subAgents 等）',
    agent_status varchar(1) DEFAULT '0' COMMENT '智能体状态（0停用 1启用）',
    agent_desc varchar(300) DEFAULT NULL COMMENT '智能体描述',
    sort int DEFAULT NULL COMMENT '排序',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    UNIQUE KEY uk_agent_code (tenant_id, agent_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 智能体';
alter table agile_ai_agent comment 'AI 智能体';

/*==============================================================*/
/* table: agile_ai_agent_tool AI 智能体工具关联                    */
/*==============================================================*/
CREATE TABLE agile_ai_agent_tool (
    id varchar(32) NOT NULL COMMENT '主键id',
    agent_id varchar(32) NOT NULL COMMENT '智能体ID',
    tool_id varchar(32) NOT NULL COMMENT '工具ID',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    UNIQUE KEY uk_agent_tool (agent_id, tool_id),
    KEY idx_at_tool (tool_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 智能体工具关联';
alter table agile_ai_agent_tool comment 'AI 智能体工具关联';

/*==============================================================*/
/* table: agile_ai_agent_knowledge AI 智能体知识库关联             */
/*==============================================================*/
CREATE TABLE agile_ai_agent_knowledge (
    id varchar(32) NOT NULL COMMENT '主键id',
    agent_id varchar(32) NOT NULL COMMENT '智能体ID',
    knowledge_id varchar(32) NOT NULL COMMENT '知识库ID',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    UNIQUE KEY uk_agent_kb (agent_id, knowledge_id),
    KEY idx_ak_kb (knowledge_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 智能体知识库关联';
alter table agile_ai_agent_knowledge comment 'AI 智能体知识库关联';

/*==============================================================*/
/* table: agile_ai_tool AI 工具                                    */
/*==============================================================*/
CREATE TABLE agile_ai_tool (
    id varchar(32) NOT NULL COMMENT '主键id',
    tool_code varchar(50) NOT NULL COMMENT '工具编码',
    tool_name varchar(100) NOT NULL COMMENT '工具名称',
    tool_type varchar(20) NOT NULL COMMENT '工具类型（local/http/mcp）',
    server_id varchar(32) DEFAULT NULL COMMENT 'MCP 服务ID',
    remote_name varchar(200) DEFAULT NULL COMMENT 'MCP 远端工具名',
    tool_schema mediumtext COMMENT '参数 Schema（JSON）',
    tool_config text COMMENT '工具配置（AES 密文 JSON）',
    tool_status varchar(1) DEFAULT '0' COMMENT '工具状态（0停用 1启用）',
    tool_desc varchar(300) DEFAULT NULL COMMENT '工具描述',
    sort int DEFAULT NULL COMMENT '排序',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    UNIQUE KEY uk_tool_code (tenant_id, tool_code),
    UNIQUE KEY uk_tool_mcp (server_id, remote_name),
    KEY idx_tool_server (server_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 工具';
alter table agile_ai_tool comment 'AI 工具';

/*==============================================================*/
/* table: agile_ai_skill AI 技能                                   */
/*==============================================================*/
CREATE TABLE agile_ai_skill (
    id varchar(32) NOT NULL COMMENT '主键id',
    skill_code varchar(50) NOT NULL COMMENT '技能编码',
    skill_name varchar(100) NOT NULL COMMENT '技能名称',
    skill_content longtext COMMENT '技能内容',
    skill_status varchar(1) DEFAULT '0' COMMENT '技能状态（0停用 1启用）',
    skill_desc varchar(300) DEFAULT NULL COMMENT '技能描述',
    sort int DEFAULT NULL COMMENT '排序',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    UNIQUE KEY uk_skill_code (tenant_id, skill_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 技能';
alter table agile_ai_skill comment 'AI 技能';

/*==============================================================*/
/* table: agile_ai_workflow AI 工作流                              */
/*==============================================================*/
CREATE TABLE agile_ai_workflow (
    id varchar(32) NOT NULL COMMENT '主键id',
    workflow_code varchar(50) NOT NULL COMMENT '工作流编码',
    workflow_name varchar(100) NOT NULL COMMENT '工作流名称',
    workflow_status varchar(1) DEFAULT '0' COMMENT '工作流状态（0草稿 1已发布 2停用）',
    release_version int DEFAULT 0 COMMENT '发布版本号',
    draft_definition text COMMENT '草稿定义（YAML）',
    draft_layout text COMMENT '草稿布局（JSON）',
    release_definition text COMMENT '发布定义（YAML）',
    release_layout text COMMENT '发布布局（JSON）',
    workflow_desc varchar(300) DEFAULT NULL COMMENT '工作流描述',
    sort int DEFAULT NULL COMMENT '排序',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    UNIQUE KEY uk_workflow_code (tenant_id, workflow_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 工作流';
alter table agile_ai_workflow comment 'AI 工作流';

/*==============================================================*/
/* table: agile_ai_workflow_run AI 工作流执行记录                  */
/*==============================================================*/
CREATE TABLE agile_ai_workflow_run (
    id varchar(32) NOT NULL COMMENT '主键id',
    workflow_id varchar(32) NOT NULL COMMENT '工作流ID',
    workflow_version int DEFAULT NULL COMMENT '工作流版本',
    run_mode varchar(10) DEFAULT NULL COMMENT '运行模式（draft/release）',
    session_id varchar(32) DEFAULT NULL COMMENT '会话ID',
    run_input longtext COMMENT '输入（JSON）',
    run_output longtext COMMENT '输出',
    run_status varchar(20) DEFAULT 'running' COMMENT '运行状态（running/success/fail）',
    error_msg varchar(500) DEFAULT NULL COMMENT '错误信息',
    tokens_prompt int DEFAULT NULL COMMENT '提示词 tokens',
    tokens_completion int DEFAULT NULL COMMENT '补全 tokens',
    start_time datetime DEFAULT NULL COMMENT '开始时间',
    end_time datetime DEFAULT NULL COMMENT '结束时间',
    duration_ms int DEFAULT NULL COMMENT '耗时（毫秒）',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    KEY idx_run_wf_time (workflow_id, start_time),
    KEY idx_run_tenant_status (tenant_id, run_status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 工作流执行记录';
alter table agile_ai_workflow_run comment 'AI 工作流执行记录';

/*==============================================================*/
/* table: agile_ai_workflow_node_run AI 工作流节点执行记录         */
/*==============================================================*/
CREATE TABLE agile_ai_workflow_node_run (
    id varchar(32) NOT NULL COMMENT '主键id',
    run_id varchar(32) NOT NULL COMMENT '运行记录ID',
    node_id varchar(64) DEFAULT NULL COMMENT '节点ID',
    node_name varchar(100) DEFAULT NULL COMMENT '节点名称',
    node_type varchar(30) DEFAULT NULL COMMENT '节点类型',
    node_input longtext COMMENT '节点输入',
    node_output longtext COMMENT '节点输出',
    node_status varchar(20) DEFAULT 'running' COMMENT '节点状态（running/success/fail/skip）',
    error_msg varchar(500) DEFAULT NULL COMMENT '错误信息',
    start_time datetime DEFAULT NULL COMMENT '开始时间',
    end_time datetime DEFAULT NULL COMMENT '结束时间',
    duration_ms int DEFAULT NULL COMMENT '耗时（毫秒）',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    KEY idx_node_run (run_id, start_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 工作流节点执行记录';
alter table agile_ai_workflow_node_run comment 'AI 工作流节点执行记录';

/*==============================================================*/
/* table: agile_ai_mcp_server AI MCP 服务                          */
/*==============================================================*/
CREATE TABLE agile_ai_mcp_server (
    id varchar(32) NOT NULL COMMENT '主键id',
    server_code varchar(50) NOT NULL COMMENT '服务编码',
    server_name varchar(100) NOT NULL COMMENT '服务名称',
    transport varchar(20) NOT NULL COMMENT '传输方式（streamable_http/sse/stdio/builtin）',
    server_config text COMMENT '服务配置（AES 密文 JSON）',
    timeout_ms int DEFAULT 30000 COMMENT '超时时间（毫秒）',
    server_status varchar(1) DEFAULT '0' COMMENT '服务状态（0停用 1启用）',
    health_status varchar(20) DEFAULT 'unknown' COMMENT '健康状态（unknown/healthy/unhealthy，Python 写）',
    protocol_version varchar(20) DEFAULT NULL COMMENT '协议版本（Python 写）',
    last_sync_time datetime DEFAULT NULL COMMENT '最近同步时间（Python 写）',
    last_sync_error varchar(500) DEFAULT NULL COMMENT '最近同步错误（Python 写）',
    server_desc varchar(300) DEFAULT NULL COMMENT '服务描述',
    sort int DEFAULT NULL COMMENT '排序',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    UNIQUE KEY uk_server_code (tenant_id, server_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI MCP 服务';
alter table agile_ai_mcp_server comment 'AI MCP 服务';

/*==============================================================*/
/* table: agile_ai_interactive_run AI 交互式表单运行                  */
/*==============================================================*/
CREATE TABLE agile_ai_interactive_run (
    id varchar(32) NOT NULL COMMENT '主键id',
    form_code varchar(64) NOT NULL COMMENT '表单编码',
    form_title varchar(100) DEFAULT NULL COMMENT '表单标题',
    run_status varchar(20) NOT NULL DEFAULT 'waiting_input' COMMENT '运行状态（waiting_input/completed/cancelled/failed）',
    run_data longtext COMMENT '运行数据（JSON：schema/values/phase/interactionId/result/steps）',
    idempotency_key varchar(64) DEFAULT NULL COMMENT '幂等键',
    expires_time datetime DEFAULT NULL COMMENT '过期时间',
    tenant_id varchar(32) NOT NULL DEFAULT 'jeeagile' COMMENT '租户ID',
    create_user varchar(32) DEFAULT NULL COMMENT '创建人',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_user varchar(32) DEFAULT NULL COMMENT '修改人',
    update_time datetime DEFAULT NULL COMMENT '修改时间',
    PRIMARY KEY (id) USING BTREE,
    KEY idx_interactive_run_user (tenant_id, create_user, create_time),
    KEY idx_interactive_run_status (run_status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 交互式表单运行';
alter table agile_ai_interactive_run comment 'AI 交互式表单运行';

-- =============================================================
-- 字典配置（AI 常量字典，可在 系统管理 -> 字典管理 中维护）
-- 字典类型 id：16~30；字典数据 id：类型 id + 序号（161~304）
-- 直接 INSERT 到 agile_sys_dict_type（10 列，与 03-agile-process.sql 一致）；
-- 须在 09-agile-tenant.sql 之前执行，由 09 统一补充 tenant_id
-- =============================================================

INSERT INTO agile_sys_dict_type VALUES ('16', 'AI供应商类型', 'ai_provider_type', '0', '0', 'AI供应商类型', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('17', 'AI模型类型', 'ai_model_type', '0', '0', 'AI模型类型', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('18', 'AI智能体类型', 'ai_agent_type', '0', '0', 'AI智能体类型', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('19', 'AI工具类型', 'ai_tool_type', '0', '0', 'AI工具类型', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('20', 'MCP传输方式', 'ai_mcp_transport', '0', '0', 'MCP传输方式', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('21', 'MCP健康状态', 'ai_mcp_health', '0', '0', 'MCP健康状态', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('22', 'AI文档状态', 'ai_document_status', '0', '0', 'AI文档状态', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('23', 'AI消息角色', 'ai_message_role', '0', '0', 'AI消息角色', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('24', 'AI消息状态', 'ai_message_status', '0', '0', 'AI消息状态', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('25', 'AI消息反馈', 'ai_feedback', '0', '0', 'AI消息反馈', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('26', 'AI工作流状态', 'ai_workflow_status', '0', '0', 'AI工作流状态', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('27', 'AI运行状态', 'ai_run_status', '0', '0', 'AI运行状态', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('28', 'AI节点运行状态', 'ai_node_run_status', '0', '0', 'AI节点运行状态', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('29', 'AI运行模式', 'ai_run_mode', '0', '0', 'AI运行模式', NULL, NULL, NULL, NULL);
INSERT INTO agile_sys_dict_type VALUES ('30', 'AI文档文件类型', 'ai_file_type', '0', '0', 'AI文档文件类型', NULL, NULL, NULL, NULL);

INSERT INTO agile_sys_dict_data VALUES ('161','0',1,'OpenAI','openai','ai_provider_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('162','0',2,'DeepSeek','deepseek','ai_provider_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('163','0',3,'智谱AI','zhipu','ai_provider_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('164','0',4,'通义千问','qwen','ai_provider_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('165','0',5,'MiniMax','minimax','ai_provider_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('166','0',6,'火山方舟','volc','ai_provider_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('167','0',7,'Ollama','ollama','ai_provider_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('168','0',8,'自定义','custom','ai_provider_type','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('171','0',1,'对话模型','chat','ai_model_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('172','0',2,'向量模型','embedding','ai_model_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('173','0',3,'重排模型','rerank','ai_model_type','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('181','0',1,'ReAct','react','ai_agent_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('182','0',2,'Supervisor','supervisor','ai_agent_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('183','0',3,'工作流','workflow','ai_agent_type','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('191','0',1,'内置','local','ai_tool_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('192','0',2,'HTTP','http','ai_tool_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('193','0',3,'MCP','mcp','ai_tool_type','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('201','0',1,'Streamable HTTP','streamable_http','ai_mcp_transport','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('202','0',2,'SSE','sse','ai_mcp_transport','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('203','0',3,'stdio','stdio','ai_mcp_transport','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('204','0',4,'内置服务','builtin','ai_mcp_transport','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('211','0',1,'未知','unknown','ai_mcp_health','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('212','0',2,'健康','healthy','ai_mcp_health','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('213','0',3,'异常','unhealthy','ai_mcp_health','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('221','0',1,'待解析','pending','ai_document_status','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('222','0',2,'解析中','processing','ai_document_status','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('223','0',3,'成功','success','ai_document_status','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('224','0',4,'失败','fail','ai_document_status','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('231','0',1,'用户','user','ai_message_role','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('232','0',2,'助手','assistant','ai_message_role','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('233','0',3,'系统','system','ai_message_role','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('234','0',4,'工具','tool','ai_message_role','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('241','0',1,'成功','success','ai_message_status','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('242','0',2,'失败','error','ai_message_status','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('243','0',3,'已停止','stopped','ai_message_status','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('251','0',1,'赞','like','ai_feedback','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('252','0',2,'踩','dislike','ai_feedback','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('261','0',1,'草稿','0','ai_workflow_status','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('262','0',2,'已发布','1','ai_workflow_status','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('263','0',3,'停用','2','ai_workflow_status','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('271','0',1,'运行中','running','ai_run_status','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('272','0',2,'成功','success','ai_run_status','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('273','0',3,'失败','fail','ai_run_status','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('281','0',1,'运行中','running','ai_node_run_status','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('282','0',2,'成功','success','ai_node_run_status','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('283','0',3,'失败','fail','ai_node_run_status','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('284','0',4,'跳过','skip','ai_node_run_status','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('291','0',1,'草稿','draft','ai_run_mode','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('292','0',2,'已发布','release','ai_run_mode','0','0',NULL,NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_dict_data VALUES ('301','0',1,'PDF','pdf','ai_file_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('302','0',2,'DOCX','docx','ai_file_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('303','0',3,'TXT','txt','ai_file_type','0','0',NULL,NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_dict_data VALUES ('304','0',4,'Markdown','md','ai_file_type','0','0',NULL,NULL,NULL,NULL,NULL);

-- =============================================================
-- 菜单与按钮权限
-- id：9 顶级目录；901~909 子菜单；5 位编号为按钮，父 id 为菜单 id
-- 直接 INSERT 到 agile_sys_menu（20 列，与 03-agile-process.sql 一致）；
-- 须在 09-agile-tenant.sql 之前执行，由 09 统一补充 tenant_id
-- =============================================================

INSERT INTO agile_sys_menu VALUES ('9','0','AI平台',9,'','ai','ai','M','0','0','0','','','','','AI平台目录',NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_menu VALUES ('901','9','模型供应商',1,'ai/provider/index','provider','server','C','0','0','0','01','','','ai:provider:page','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90101','901','模型供应商明细',1,'','','#','F','0','0','0','','','','ai:provider:detail','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90102','901','模型供应商新增',2,'','','#','F','0','0','0','','','','ai:provider:add','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90103','901','模型供应商修改',3,'','','#','F','0','0','0','','','','ai:provider:update','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90104','901','模型供应商删除',4,'','','#','F','0','0','0','','','','ai:provider:delete','',NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_menu VALUES ('902','9','模型管理',2,'ai/model/index','model','model','C','0','0','0','01','','','ai:model:page','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90201','902','模型管理明细',1,'','','#','F','0','0','0','','','','ai:model:detail','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90202','902','模型管理新增',2,'','','#','F','0','0','0','','','','ai:model:add','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90203','902','模型管理修改',3,'','','#','F','0','0','0','','','','ai:model:update','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90204','902','模型管理删除',4,'','','#','F','0','0','0','','','','ai:model:delete','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90205','902','模型测试连接',5,'','','#','F','0','0','0','','','','ai:model:test','',NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_menu VALUES ('903','9','知识库',3,'ai/knowledge/index','knowledge','documentation','C','0','0','0','01','','','ai:knowledge:page','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90301','903','知识库明细',1,'','','#','F','0','0','0','','','','ai:knowledge:detail','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90302','903','知识库新增',2,'','','#','F','0','0','0','','','','ai:knowledge:add','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90303','903','知识库修改',3,'','','#','F','0','0','0','','','','ai:knowledge:update','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90304','903','知识库删除',4,'','','#','F','0','0','0','','','','ai:knowledge:delete','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90305','903','知识库检索测试',5,'','','#','F','0','0','0','','','','ai:knowledge:search','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90306','903','文档上传',6,'','','#','F','0','0','0','','','','ai:document:upload','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90307','903','文档删除',7,'','','#','F','0','0','0','','','','ai:document:delete','',NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_menu VALUES ('904','9','智能体',4,'ai/agent/index','agent','people','C','0','0','0','01','','','ai:agent:page','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90401','904','智能体明细',1,'','','#','F','0','0','0','','','','ai:agent:detail','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90402','904','智能体新增',2,'','','#','F','0','0','0','','','','ai:agent:add','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90403','904','智能体修改',3,'','','#','F','0','0','0','','','','ai:agent:update','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90404','904','智能体删除',4,'','','#','F','0','0','0','','','','ai:agent:delete','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90405','904','智能体试运行',5,'','','#','F','0','0','0','','','','ai:agent:invoke','',NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_menu VALUES ('905','9','工具管理',5,'ai/tool/index','tool','tool','C','0','0','0','01','','','ai:tool:page','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90501','905','工具明细',1,'','','#','F','0','0','0','','','','ai:tool:detail','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90502','905','工具新增',2,'','','#','F','0','0','0','','','','ai:tool:add','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90503','905','工具修改',3,'','','#','F','0','0','0','','','','ai:tool:update','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90504','905','工具删除',4,'','','#','F','0','0','0','','','','ai:tool:delete','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90505','905','工具测试',5,'','','#','F','0','0','0','','','','ai:tool:test','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90506','905','MCP工具同步',6,'','','#','F','0','0','0','','','','ai:tool:mcp','',NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_menu VALUES ('906','9','技能管理',6,'ai/skill/index','skill','skill','C','0','0','0','01','','','ai:skill:page','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90601','906','技能明细',1,'','','#','F','0','0','0','','','','ai:skill:detail','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90602','906','技能新增',2,'','','#','F','0','0','0','','','','ai:skill:add','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90603','906','技能修改',3,'','','#','F','0','0','0','','','','ai:skill:update','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90604','906','技能删除',4,'','','#','F','0','0','0','','','','ai:skill:delete','',NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_menu VALUES ('907','9','工作流',7,'ai/workflow/index','workflow','process','C','0','0','0','01','','','ai:workflow:page','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90701','907','工作流明细',1,'','','#','F','0','0','0','','','','ai:workflow:detail','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90702','907','工作流新增',2,'','','#','F','0','0','0','','','','ai:workflow:add','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90703','907','工作流修改',3,'','','#','F','0','0','0','','','','ai:workflow:update','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90704','907','工作流删除',4,'','','#','F','0','0','0','','','','ai:workflow:delete','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90705','907','设计器保存草稿',5,'','','#','F','0','0','0','','','','ai:workflow:design','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90706','907','工作流发布',6,'','','#','F','0','0','0','','','','ai:workflow:release','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90707','907','工作流运行',7,'','','#','F','0','0','0','','','','ai:workflow:run','',NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_menu VALUES ('908','9','执行日志',8,'ai/run/index','run','logger','C','0','0','0','01','','','ai:run:page','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90801','908','日志详情',1,'','','#','F','0','0','0','','','','ai:run:detail','',NULL,NULL,NULL,NULL);

INSERT INTO agile_sys_menu VALUES ('909','9','对话助手',9,'ai/chat/index','chat','message','C','0','0','0','01','','','ai:chat:page','',NULL,NULL,NULL,NULL);
INSERT INTO agile_sys_menu VALUES ('90901','909','发送对话',1,'','','#','F','0','0','0','','','','ai:chat:chat','',NULL,NULL,NULL,NULL);
