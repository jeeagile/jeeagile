package com.jeeagile.ai.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jeeagile.ai.entity.AgileAiMcpServer;
import com.jeeagile.ai.entity.AgileAiTool;
import com.jeeagile.ai.mapper.AgileAiAgentToolMapper;
import com.jeeagile.ai.mapper.AgileAiMcpServerMapper;
import com.jeeagile.ai.mapper.AgileAiToolMapper;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.FakeMapper;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.MethodCall;
import com.jeeagile.ai.util.AgileAiConfigValidator;
import com.jeeagile.ai.util.AgileAiCryptoUtil;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.ai.vo.AgileAiSyncResultVo;
import com.jeeagile.ai.vo.AgileAiSyncToolVo;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;

import static com.jeeagile.ai.service.AgileAiServiceTestSupport.expectValidate;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.putUser;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.setField;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.withId;

/**
 * MCP 服务 Service 单元测试（校验规则、配置加密、传输方式变更、工具同步、级联删除）
 */
public class AgileAiMcpServerServiceTests {
    private static final String SSE_URL = "{\"url\":\"https://mcp.example.com/sse\"}";

    private AgileAiCryptoUtil cryptoUtil;
    private FakeMapper<AgileAiMcpServerMapper> serverMapper;
    private FakeMapper<AgileAiToolMapper> toolMapper;
    private FakeMapper<AgileAiAgentToolMapper> agentToolMapper;
    private AgileAiMcpServerServiceImpl serverService;

    @Before
    public void setUp() {
        putUser("u1");
        cryptoUtil = AgileAiServiceTestSupport.newCryptoUtil();
        serverMapper = FakeMapper.of(AgileAiMcpServerMapper.class);
        toolMapper = FakeMapper.of(AgileAiToolMapper.class);
        agentToolMapper = FakeMapper.of(AgileAiAgentToolMapper.class);
        serverService = new AgileAiMcpServerServiceImpl();
        setField(serverService, "baseMapper", serverMapper.proxy());
        setField(serverService, "agileAiToolMapper", toolMapper.proxy());
        setField(serverService, "agileAiAgentToolMapper", agentToolMapper.proxy());
        setField(serverService, "agileAiCryptoUtil", cryptoUtil);
    }

    private AgileAiMcpServer newServer() {
        return withId(new AgileAiMcpServer().setServerCode("srv").setServerName("Srv").setTransport("sse").setServerConfig(cryptoUtil.encrypt(SSE_URL)).setTimeoutMs(30000).setServerStatus("1").setHealthStatus("healthy").setProtocolVersion("2024-11-05"), "s1");
    }

    // ==================== 校验规则 ====================

    @Test
    public void testValidateModelBasics() {
        serverMapper.on("selectCount", args -> 1L);
        AgileAiMcpServer duplicate = new AgileAiMcpServer().setServerCode("srv").setTransport("sse");
        assertEquals("服务编码已存在！", expectValidate(() -> serverService.validateModel(duplicate)));

        serverMapper.on("selectCount", args -> 0L);
        assertEquals("传输方式非法！", expectValidate(() -> serverService.validateModel(new AgileAiMcpServer().setServerCode("s2"))));
        assertEquals("传输方式非法！", expectValidate(() -> serverService.validateModel(new AgileAiMcpServer().setServerCode("s2").setTransport("grpc"))));
        assertEquals("内置服务编码仅支持 jeeagile_system、jeeagile_db！",
                expectValidate(() -> serverService.validateModel(new AgileAiMcpServer().setServerCode("custom").setTransport("builtin"))));

        // builtin 不校验 timeoutMs
        serverService.validateModel(new AgileAiMcpServer().setServerCode("jeeagile_system").setTransport("builtin").setTimeoutMs(1));
        serverService.validateModel(new AgileAiMcpServer().setServerCode("jeeagile_db").setTransport("builtin"));

        // 非 builtin 超时范围
        assertEquals("超时时间必须在1000~120000毫秒之间！",
                expectValidate(() -> serverService.validateModel(new AgileAiMcpServer().setServerCode("s3").setTransport("sse").setTimeoutMs(999))));
        assertEquals("超时时间必须在1000~120000毫秒之间！",
                expectValidate(() -> serverService.validateModel(new AgileAiMcpServer().setServerCode("s3").setTransport("sse").setTimeoutMs(120001))));
        serverService.validateModel(new AgileAiMcpServer().setServerCode("s3").setTransport("sse").setTimeoutMs(1000));
        serverService.validateModel(new AgileAiMcpServer().setServerCode("s3").setTransport("sse").setTimeoutMs(120000));
        serverService.validateModel(new AgileAiMcpServer().setServerCode("s3").setTransport("sse"));
    }

    @Test
    public void testSaveModelValidateServerConfig() {
        assertEquals("服务配置不能为空！", expectValidate(() -> serverService.saveModelValidate(
                new AgileAiMcpServer().setServerCode("s1").setTransport("sse").setServerConfig(null))));
        assertEquals("服务配置url必须为合法的http/https地址！", expectValidate(() -> serverService.saveModelValidate(
                new AgileAiMcpServer().setServerCode("s1").setTransport("streamable_http").setServerConfig("{}"))));
        assertEquals("stdio服务配置command不能为空！", expectValidate(() -> serverService.saveModelValidate(
                new AgileAiMcpServer().setServerCode("s1").setTransport(" stdio ").setServerConfig("{}"))));

        // 合法配置通过
        serverService.saveModelValidate(new AgileAiMcpServer().setServerCode("s1").setTransport(" sse ")
                .setServerConfig("{\"url\":\"https://mcp.example.com/sse\"}"));
        // builtin 跳过配置校验
        serverService.saveModelValidate(new AgileAiMcpServer().setServerCode("jeeagile_system").setTransport("builtin"));
    }

    // ==================== 保存前处理 ====================

    @Test
    public void testSaveModelBeforeDefaults() {
        String config = "{\"url\":\"https://mcp.example.com/mcp?token=super-secret\"}";
        AgileAiMcpServer server = new AgileAiMcpServer()
                .setServerCode(" srv ")
                .setServerName(" Server ")
                .setTransport(" streamable_http ")
                .setServerConfig("  " + config + "  ")
                .setHealthStatus("healthy")
                .setProtocolVersion("2025-03-26")
                .setLastSyncTime(new Date())
                .setLastSyncError("old-error");
        serverService.saveModelBefore(server);
        assertEquals("0", server.getServerStatus());
        assertEquals("srv", server.getServerCode());
        assertEquals("Server", server.getServerName());
        assertEquals("streamable_http", server.getTransport());
        assertEquals("unknown", server.getHealthStatus());
        assertNull(server.getProtocolVersion());
        assertNull(server.getLastSyncTime());
        assertNull(server.getLastSyncError());
        assertEquals(Integer.valueOf(30000), server.getTimeoutMs());
        assertEquals(Boolean.FALSE, server.getTransportChanged());
        assertTrue(server.getServerConfig().startsWith("v1:"));
        assertEquals(config, cryptoUtil.decrypt(server.getServerConfig()));

        // 显式超时保留
        AgileAiMcpServer withTimeout = new AgileAiMcpServer()
                .setServerCode("srv")
                .setServerName("Server")
                .setTransport("sse")
                .setServerConfig(SSE_URL)
                .setTimeoutMs(60000);
        serverService.saveModelBefore(withTimeout);
        assertEquals(Integer.valueOf(60000), withTimeout.getTimeoutMs());
        assertFalse(server.getServerConfig().equals(withTimeout.getServerConfig()));
    }

    @Test
    public void testSaveModelBeforeBuiltin() {
        AgileAiMcpServer builtin = new AgileAiMcpServer()
                .setServerCode("jeeagile_system")
                .setServerName("系统内置")
                .setTransport(" builtin ")
                .setServerConfig("should-be-ignored")
                .setTimeoutMs(5000)
                .setHealthStatus("healthy")
                .setProtocolVersion("v1");
        serverService.saveModelBefore(builtin);
        assertEquals("builtin", builtin.getTransport());
        assertEquals("0", builtin.getServerStatus());
        assertEquals(Integer.valueOf(30000), builtin.getTimeoutMs());
        assertEquals("unknown", builtin.getHealthStatus());
        assertNull(builtin.getProtocolVersion());
        assertEquals(Boolean.FALSE, builtin.getTransportChanged());
        assertTrue(builtin.getServerConfig().startsWith("v1:"));
        assertEquals("{}", cryptoUtil.decrypt(builtin.getServerConfig()));
    }

    // ==================== 查询展示字段 ====================

    @Test
    public void testFillTransientConfigSummary() {
        String config = "{\"url\":\"https://mcp.example.com:8443/sse?token=secret\",\"headers\":{\"Authorization\":\"Bearer secret-token\"}}";
        AgileAiMcpServer server = withId(new AgileAiMcpServer().setTransport("sse").setServerConfig(cryptoUtil.encrypt(config)), "s1");
        serverMapper.on("selectById", args -> server);
        AgileAiMcpServer result = serverService.selectModel("s1");
        assertEquals("https://mcp.example.com:8443/sse?***", result.getConfigSummary());
        assertNull(result.getServerConfig());
        assertFalse(result.getConfigSummary().contains("secret"));

        // 损坏密文摘要为空
        AgileAiMcpServer broken = withId(new AgileAiMcpServer().setTransport("sse").setServerConfig("bad-cipher"), "s2");
        serverMapper.on("selectById", args -> broken);
        AgileAiMcpServer brokenResult = serverService.selectModel("s2");
        assertEquals("", brokenResult.getConfigSummary());
        assertNull(brokenResult.getServerConfig());

        // 无配置摘要为空
        AgileAiMcpServer empty = withId(new AgileAiMcpServer().setTransport("stdio"), "s3");
        serverMapper.on("selectById", args -> empty);
        assertEquals("", serverService.selectModel("s3").getConfigSummary());
    }

    @Test
    public void testSelectOptions() {
        AgileAiMcpServer s1 = withId(new AgileAiMcpServer().setServerCode("c1").setServerName("N1").setTransport("sse").setServerStatus("1").setServerDesc("d1"), "s1");
        serverMapper.onReturn("selectList", Arrays.asList(s1));
        List<AgileAiOptionVo> options = serverService.selectOptions();
        assertEquals(1, options.size());
        assertEquals("s1", options.get(0).getId());
        assertEquals("c1", options.get(0).getCode());
        assertEquals("N1", options.get(0).getName());
        assertEquals("sse", options.get(0).getType());
        assertEquals("1", options.get(0).getStatus());
        assertEquals("d1", options.get(0).getDesc());
        assertTrue(((com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AgileAiMcpServer>)
                serverMapper.lastCall("selectList").arg(0)).getSqlSegment().contains("server_status"));

        serverMapper.onReturn("selectList", null);
        assertTrue(serverService.selectOptions().isEmpty());
    }

    // ==================== 更新校验 ====================

    @Test
    public void testUpdateModelValidateRejections() {
        AgileAiMcpServer original = newServer();
        serverMapper.on("selectById", args -> original);

        // 记录不存在
        serverMapper.on("selectById", args -> null);
        assertEquals("MCP服务不存在！", expectValidate(() -> serverService.updateModelValidate(
                withId(new AgileAiMcpServer().setServerCode("srv").setServerName("Srv").setTransport("sse"), "missing"))));
        serverMapper.on("selectById", args -> original);

        // 禁止改为 builtin
        assertEquals("不允许将普通服务修改为内置服务！", expectValidate(() -> serverService.updateModelValidate(
                withId(new AgileAiMcpServer().setTransport("builtin"), "s1"))));
        // 非法传输方式
        assertEquals("传输方式非法！", expectValidate(() -> serverService.updateModelValidate(
                withId(new AgileAiMcpServer().setTransport("grpc"), "s1"))));
        // 编码重复
        serverMapper.on("selectCount", args -> 1L);
        assertEquals("服务编码已存在！", expectValidate(() -> serverService.updateModelValidate(
                withId(new AgileAiMcpServer().setServerCode(" dup "), "s1"))));
        serverMapper.on("selectCount", args -> 0L);
        // 超时范围
        assertEquals("超时时间必须在1000~120000毫秒之间！", expectValidate(() -> serverService.updateModelValidate(
                withId(new AgileAiMcpServer().setTimeoutMs(500), "s1"))));
        assertEquals("超时时间必须在1000~120000毫秒之间！", expectValidate(() -> serverService.updateModelValidate(
                withId(new AgileAiMcpServer().setTimeoutMs(120001), "s1"))));
        // 变更传输方式必须重填配置
        assertEquals("变更传输方式时必须重新填写服务配置！", expectValidate(() -> serverService.updateModelValidate(
                withId(new AgileAiMcpServer().setTransport("stdio"), "s1"))));
        assertEquals("变更传输方式时必须重新填写服务配置！", expectValidate(() -> serverService.updateModelValidate(
                withId(new AgileAiMcpServer().setTransport("stdio").setServerConfig("****"), "s1"))));
        // 新配置按新传输方式校验
        assertEquals("stdio服务配置command不能为空！", expectValidate(() -> serverService.updateModelValidate(
                withId(new AgileAiMcpServer().setTransport("stdio").setServerConfig("{}"), "s1"))));
        // 同传输方式且占位配置跳过校验
        serverService.updateModelValidate(withId(new AgileAiMcpServer(), "s1"));
        serverService.updateModelValidate(withId(new AgileAiMcpServer().setTransport("sse").setServerConfig("   "), "s1"));
        serverService.updateModelValidate(withId(new AgileAiMcpServer().setTransport("sse").setServerConfig("****"), "s1"));
        // 同传输方式新配置需合法
        assertEquals("服务配置必须为合法的JSON对象！", expectValidate(() -> serverService.updateModelValidate(
                withId(new AgileAiMcpServer().setTransport("sse").setServerConfig("abc"), "s1"))));
        // 合法变更通过
        serverService.updateModelValidate(withId(new AgileAiMcpServer().setTransport("stdio").setServerConfig("{\"command\":\"npx\",\"args\":[\"-y\",\"pkg\"]}"), "s1"));
        serverService.updateModelValidate(withId(new AgileAiMcpServer().setTransport("sse").setServerConfig("{\"url\":\"https://new.example.com/sse\"}"), "s1"));
    }

    @Test
    public void testUpdateModelValidateBuiltinRestrictions() {
        AgileAiMcpServer builtin = withId(new AgileAiMcpServer().setServerCode("jeeagile_system").setServerName("系统内置").setTransport("builtin").setServerConfig(cryptoUtil.encrypt("{}")).setTimeoutMs(30000), "b1");
        serverMapper.on("selectById", args -> builtin);

        assertEquals("内置服务编码不允许修改！", expectValidate(() -> serverService.updateModelValidate(
                withId(new AgileAiMcpServer().setServerCode("other"), "b1"))));
        assertEquals("内置服务传输方式不允许修改！", expectValidate(() -> serverService.updateModelValidate(
                withId(new AgileAiMcpServer().setTransport("sse"), "b1"))));

        // 未触犯限制时直接返回（不校验 serverConfig 等）
        serverService.updateModelValidate(withId(new AgileAiMcpServer().setServerCode("jeeagile_system").setTransport("builtin").setServerConfig("junk"), "b1"));
        serverService.updateModelValidate(withId(new AgileAiMcpServer(), "b1"));
    }

    // ==================== 更新前/后处理 ====================

    @Test
    public void testUpdateModelBeforeTransportChange() {
        AgileAiMcpServer original = newServer();
        Date lastSync = new Date(1700000000000L);
        original.setLastSyncTime(lastSync).setLastSyncError("old-err");
        serverMapper.on("selectById", args -> original);

        String newConfig = "{\"url\":\"https://mcp.example.com/mcp\"}";
        AgileAiMcpServer update = withId(new AgileAiMcpServer().setServerName(" New Name ").setTransport("streamable_http").setServerConfig(newConfig), "s1");
        serverService.updateModelValidate(update);
        serverService.updateModelBefore(update);

        assertEquals("srv", update.getServerCode());
        assertEquals("New Name", update.getServerName());
        assertEquals("streamable_http", update.getTransport());
        assertEquals(Integer.valueOf(30000), update.getTimeoutMs());
        assertEquals("1", update.getServerStatus());
        assertEquals("healthy", update.getHealthStatus());
        assertEquals("2024-11-05", update.getProtocolVersion());
        assertEquals(lastSync, update.getLastSyncTime());
        assertEquals("old-err", update.getLastSyncError());
        assertEquals(Boolean.TRUE, update.getTransportChanged());
        assertEquals("u1", update.getUpdateUser());
        assertNotNull(update.getUpdateTime());
        assertNotEquals(original.getServerConfig(), update.getServerConfig());
        assertEquals(newConfig, cryptoUtil.decrypt(update.getServerConfig()));

        // 传输方式变更后清空 protocolVersion
        assertTrue(serverService.updateModelAfter(update, true));
        assertEquals(1, serverMapper.count("update"));
        assertEquals(2, serverMapper.lastCall("update").argCount());
        assertNull(serverMapper.lastCall("update").arg(0));
        LambdaUpdateWrapper<AgileAiMcpServer> wrapper = (LambdaUpdateWrapper<AgileAiMcpServer>) serverMapper.lastCall("update").arg(1);
        assertTrue(wrapper.getSqlSet().contains("protocol_version"));
        assertTrue(wrapper.getSqlSegment().contains("id"));
        assertTrue("params=" + wrapper.getParamNameValuePairs(), wrapper.getParamNameValuePairs().values().contains("s1"));

        // updateFlag=false 不执行清理
        assertFalse(serverService.updateModelAfter(update, false));
        assertEquals(1, serverMapper.count("update"));
    }

    @Test
    public void testUpdateModelBeforeSameTransportPlaceholderAndNewConfig() {
        AgileAiMcpServer original = newServer();
        serverMapper.on("selectById", args -> original);

        // 占位配置：保留原密文，transportChanged=false
        AgileAiMcpServer placeholderUpdate = withId(new AgileAiMcpServer().setServerCode(" srv2 ").setServerConfig("   ").setTimeoutMs(60000), "s1");
        serverService.updateModelBefore(placeholderUpdate);
        assertEquals("srv2", placeholderUpdate.getServerCode());
        assertEquals("Srv", placeholderUpdate.getServerName());
        assertEquals("sse", placeholderUpdate.getTransport());
        assertEquals(Integer.valueOf(60000), placeholderUpdate.getTimeoutMs());
        assertEquals(original.getServerConfig(), placeholderUpdate.getServerConfig());
        assertEquals(Boolean.FALSE, placeholderUpdate.getTransportChanged());
        assertEquals("1", placeholderUpdate.getServerStatus());
        assertEquals("healthy", placeholderUpdate.getHealthStatus());
        assertEquals("2024-11-05", placeholderUpdate.getProtocolVersion());
        serverService.updateModelAfter(placeholderUpdate, true);
        assertEquals(0, serverMapper.count("update"));

        // 传入原配置摘要同样视为占位（摘要为 https://mcp.example.com/sse）
        AgileAiMcpServer summaryUpdate = withId(new AgileAiMcpServer().setServerConfig("https://mcp.example.com/sse"), "s1");
        serverService.updateModelBefore(summaryUpdate);
        assertEquals(original.getServerConfig(), summaryUpdate.getServerConfig());
        assertEquals(Boolean.FALSE, summaryUpdate.getTransportChanged());

        // 同传输方式新配置：重新加密
        String newConfig = "{\"url\":\"https://new.example.com/sse\"}";
        AgileAiMcpServer newConfigUpdate = withId(new AgileAiMcpServer().setTransport("sse").setServerConfig(newConfig), "s1");
        serverService.updateModelBefore(newConfigUpdate);
        assertNotEquals(original.getServerConfig(), newConfigUpdate.getServerConfig());
        assertEquals(newConfig, cryptoUtil.decrypt(newConfigUpdate.getServerConfig()));
        assertEquals(Boolean.FALSE, newConfigUpdate.getTransportChanged());
    }

    @Test
    public void testUpdateModelBeforeBuiltinIgnoresIncoming() {
        String builtinCipher = cryptoUtil.encrypt("{}");
        AgileAiMcpServer original = withId(new AgileAiMcpServer().setServerCode("jeeagile_system").setServerName("系统内置").setTransport("builtin").setServerConfig(builtinCipher).setTimeoutMs(30000).setServerStatus("1").setHealthStatus("unknown").setProtocolVersion("v1"), "b1");
        serverMapper.on("selectById", args -> original);

        AgileAiMcpServer update = withId(new AgileAiMcpServer().setServerCode("hacked").setServerName(" New Name ").setTransport("sse").setServerConfig("junk").setTimeoutMs(5000), "b1");
        serverService.updateModelBefore(update);
        assertEquals("jeeagile_system", update.getServerCode());
        assertEquals("builtin", update.getTransport());
        assertEquals(builtinCipher, update.getServerConfig());
        assertEquals(Integer.valueOf(30000), update.getTimeoutMs());
        assertEquals(Boolean.FALSE, update.getTransportChanged());
        assertEquals("New Name", update.getServerName());
        assertEquals("1", update.getServerStatus());
        assertEquals("unknown", update.getHealthStatus());
        assertEquals("v1", update.getProtocolVersion());
    }

    @Test
    public void testUpdateModelBeforeMissingOriginal() {
        serverMapper.on("selectById", args -> null);
        assertEquals("MCP服务不存在！", expectValidate(() -> serverService.updateModelBefore(withId(new AgileAiMcpServer(), "missing"))));
    }

    @Test
    public void testUpdateModelAfterDirect() {
        putUser("u7");
        AgileAiMcpServer entity = withId(new AgileAiMcpServer().setTransportChanged(Boolean.TRUE), "s1");
        assertTrue(serverService.updateModelAfter(entity, true));
        assertEquals(1, serverMapper.count("update"));
        MethodCall call = serverMapper.lastCall("update");
        assertEquals(2, call.argCount());
        assertNull(call.arg(0));
        LambdaUpdateWrapper<AgileAiMcpServer> wrapper = (LambdaUpdateWrapper<AgileAiMcpServer>) call.arg(1);
        assertTrue(wrapper.getSqlSet().contains("protocol_version"));
        assertTrue(wrapper.getSqlSet().contains("update_user"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("u7"));

        // 非 TRUE 或 flag=false 不清理
        assertFalse(serverService.updateModelAfter(entity, false));
        assertTrue(serverService.updateModelAfter(withId(new AgileAiMcpServer().setTransportChanged(Boolean.FALSE), "s1"), true));
        assertTrue(serverService.updateModelAfter(withId(new AgileAiMcpServer(), "s1"), true));
        assertEquals(1, serverMapper.count("update"));
    }

    // ==================== 级联删除 ====================

    @Test
    public void testDeleteModelWithTools() {
        final List<String> events = new ArrayList<>();
        toolMapper.on("selectList", args -> Arrays.asList(withId(new AgileAiTool(), "t1"), withId(new AgileAiTool(), "t2")));
        agentToolMapper.on("delete", args -> {
            events.add("agentTool.delete");
            return 1;
        });
        toolMapper.on("delete", args -> {
            events.add("tool.delete");
            return 1;
        });
        serverMapper.on("deleteById", args -> {
            events.add("server.deleteById");
            return 1;
        });
        assertTrue(serverService.deleteModel("s1"));
        assertEquals(Arrays.asList("agentTool.delete", "tool.delete", "server.deleteById"), events);
        assertTrue(((com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Object>)
                agentToolMapper.lastCall("delete").arg(0)).getSqlSegment().contains("tool_id"));
        assertTrue(((com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Object>)
                toolMapper.lastCall("delete").arg(0)).getSqlSegment().contains("server_id"));
        assertEquals("s1", serverMapper.lastCall("deleteById").arg(0));
    }

    @Test
    public void testDeleteModelWithoutTools() {
        toolMapper.on("selectList", args -> new ArrayList<AgileAiTool>());
        assertTrue(serverService.deleteModel("s1"));
        assertEquals(0, agentToolMapper.count("delete"));
        assertEquals(0, toolMapper.count("delete"));
        assertEquals(1, serverMapper.count("deleteById"));
    }

    @Test
    public void testDeleteModelToolsWithoutIds() {
        toolMapper.on("selectList", args -> Collections.singletonList(new AgileAiTool()));
        assertTrue(serverService.deleteModel("s1"));
        assertEquals(0, agentToolMapper.count("delete"));
        assertEquals(1, toolMapper.count("delete"));
        assertEquals(1, serverMapper.count("deleteById"));
    }

    // ==================== 同步 MCP 工具 ====================

    @Test
    public void testSaveSyncTools() {
        AgileAiMcpServer server = withId(new AgileAiMcpServer().setServerCode("srv"), "s1");
        serverMapper.on("selectById", args -> server);

        AgileAiTool t1 = withId(new AgileAiTool().setToolCode("mcp_srv_tool_a").setToolName("tool_a").setToolType("mcp").setServerId("s1").setRemoteName("tool_a").setToolStatus("1"), "t1");
        AgileAiTool t2 = withId(new AgileAiTool().setToolCode("mcp_srv_tool_old").setToolName("tool_old").setToolType("mcp").setServerId("s1").setRemoteName("tool_old").setToolStatus("0"), "t2");
        AgileAiTool t3 = withId(new AgileAiTool().setToolCode("mcp_srv_tool_disabled").setToolName("tool_disabled").setToolType("mcp").setServerId("s1").setRemoteName("tool_disabled").setToolStatus("1"), "t3");
        AgileAiTool codeRow = new AgileAiTool().setToolCode("mcp_srv_tool_b");
        toolMapper.onSequence("selectList", Arrays.asList(t1, t2, t3), Collections.singletonList(codeRow));

        JSONObject schema = JSON.parseObject("{\"type\":\"object\"}");
        List<AgileAiSyncToolVo> incoming = new ArrayList<>();
        incoming.add(new AgileAiSyncToolVo().setName("tool_a").setDescription("desc a").setInputSchema(schema));
        incoming.add(new AgileAiSyncToolVo().setName("tool_b"));
        incoming.add(new AgileAiSyncToolVo().setName("tool_old"));
        incoming.add(null);
        incoming.add(new AgileAiSyncToolVo().setName("   ").setDescription("blank"));
        incoming.add(new AgileAiSyncToolVo().setName(null));

        AgileAiSyncResultVo result = serverService.saveSyncTools("s1", incoming);
        assertEquals(1, result.getAdded());
        assertEquals(2, result.getUpdated());
        assertEquals(1, result.getDisabled());
        assertEquals(1, toolMapper.count("insert"));
        assertEquals(3, toolMapper.count("updateById"));

        // 新增工具
        AgileAiTool inserted = (AgileAiTool) toolMapper.lastCall("insert").arg(0);
        assertEquals("mcp_srv_tool_b_2", inserted.getToolCode());
        assertEquals("tool_b", inserted.getToolName());
        assertEquals("mcp", inserted.getToolType());
        assertEquals("s1", inserted.getServerId());
        assertEquals("tool_b", inserted.getRemoteName());
        assertNull(inserted.getToolDesc());
        assertEquals("{}", inserted.getToolSchema());
        assertEquals("1", inserted.getToolStatus());

        // 更新顺序：t1(更新 schema)、t2(更新 schema)、t3(停用)
        List<MethodCall> updates = toolMapper.calls("updateById");
        AgileAiTool upd1 = (AgileAiTool) updates.get(0).arg(0);
        assertEquals("t1", upd1.getId());
        assertEquals("{\"type\":\"object\"}", upd1.getToolSchema());
        assertEquals("u1", upd1.getUpdateUser());
        AgileAiTool upd2 = (AgileAiTool) updates.get(1).arg(0);
        assertEquals("t2", upd2.getId());
        assertEquals("{}", upd2.getToolSchema());
        AgileAiTool upd3 = (AgileAiTool) updates.get(2).arg(0);
        assertEquals("t3", upd3.getId());
        assertEquals("0", upd3.getToolStatus());
        assertEquals("u1", upd3.getUpdateUser());
    }

    @Test
    public void testSaveSyncToolsServerMissing() {
        serverMapper.on("selectById", args -> null);
        assertEquals("MCP服务不存在！", expectValidate(() -> serverService.saveSyncTools("missing",
                Collections.<AgileAiSyncToolVo>emptyList())));
    }

    @Test
    public void testSaveSyncToolsLongNameTruncation() {
        AgileAiMcpServer server = withId(new AgileAiMcpServer().setServerCode("srv"), "s2");
        serverMapper.on("selectById", args -> server);
        toolMapper.onSequence("selectList", new ArrayList<AgileAiTool>(), new ArrayList<AgileAiTool>());

        StringBuilder nameBuilder = new StringBuilder();
        StringBuilder descBuilder = new StringBuilder();
        for (int i = 0; i < 80; i++) {
            nameBuilder.append('a');
        }
        for (int i = 0; i < 400; i++) {
            descBuilder.append('d');
        }
        String longName = nameBuilder.toString();
        String longDesc = descBuilder.toString();
        JSONObject schema = JSON.parseObject("{\"type\":\"object\"}");

        AgileAiSyncResultVo result = serverService.saveSyncTools("s2",
                Collections.singletonList(new AgileAiSyncToolVo().setName("  " + longName + "  ").setDescription(longDesc).setInputSchema(schema)));
        assertEquals(1, result.getAdded());
        assertEquals(0, result.getUpdated());
        assertEquals(0, result.getDisabled());

        AgileAiTool inserted = (AgileAiTool) toolMapper.lastCall("insert").arg(0);
        String expectedCode = AgileAiConfigValidator.generateToolCode("srv", longName, new HashSet<String>());
        assertEquals(50, expectedCode.length());
        assertEquals(expectedCode, inserted.getToolCode());
        assertEquals(longName, inserted.getToolName());
        assertEquals(longName, inserted.getRemoteName());
        assertEquals(longDesc.substring(0, 300), inserted.getToolDesc());
        assertEquals(300, inserted.getToolDesc().length());
        assertEquals("{\"type\":\"object\"}", inserted.getToolSchema());
        assertEquals("s2", inserted.getServerId());
    }

    @Test
    public void testSaveSyncToolsDeduplicatesIncomingAndNullList() {
        AgileAiMcpServer server = withId(new AgileAiMcpServer().setServerCode("srv"), "s3");
        serverMapper.on("selectById", args -> server);
        toolMapper.on("selectList", args -> new ArrayList<AgileAiTool>());

        List<AgileAiSyncToolVo> incoming = new ArrayList<>();
        incoming.add(new AgileAiSyncToolVo().setName("dup").setDescription("first"));
        incoming.add(new AgileAiSyncToolVo().setName(" dup ").setDescription("second").setInputSchema(null));
        AgileAiSyncResultVo result = serverService.saveSyncTools("s3", incoming);
        assertEquals(1, result.getAdded());
        assertEquals(1, toolMapper.count("insert"));
        AgileAiTool inserted = (AgileAiTool) toolMapper.lastCall("insert").arg(0);
        assertEquals("second", inserted.getToolDesc());
        assertEquals("{}", inserted.getToolSchema());
        assertEquals("mcp_srv_dup", inserted.getToolCode());
        assertEquals("dup", inserted.getRemoteName());

        AgileAiSyncResultVo emptyResult = serverService.saveSyncTools("s3", null);
        assertEquals(0, emptyResult.getAdded());
        assertEquals(0, emptyResult.getUpdated());
        assertEquals(0, emptyResult.getDisabled());
        assertEquals(1, toolMapper.count("insert"));
    }
}
