package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jeeagile.ai.entity.AgileAiMcpServer;
import com.jeeagile.ai.entity.AgileAiProvider;
import com.jeeagile.ai.entity.AgileAiTool;
import com.jeeagile.ai.mapper.AgileAiAgentToolMapper;
import com.jeeagile.ai.mapper.AgileAiMcpServerMapper;
import com.jeeagile.ai.mapper.AgileAiProviderMapper;
import com.jeeagile.ai.mapper.AgileAiToolMapper;
import com.jeeagile.ai.util.AgileAiCryptoUtil;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.FakeMapper;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.MethodCall;
import com.jeeagile.frame.page.AgilePage;
import com.jeeagile.frame.page.AgilePageable;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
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
 * 敏感字段加密/掩码/占位回写相关测试（供应商、工具）
 */
public class AgileAiSensitiveFieldTests {
    private AgileAiCryptoUtil cryptoUtil;

    private FakeMapper<AgileAiProviderMapper> providerMapper;
    private AgileAiProviderServiceImpl providerService;

    private FakeMapper<AgileAiToolMapper> toolMapper;
    private FakeMapper<AgileAiAgentToolMapper> agentToolMapper;
    private FakeMapper<AgileAiMcpServerMapper> mcpServerMapper;
    private AgileAiToolServiceImpl toolService;

    @Before
    public void setUp() {
        putUser("u1");
        cryptoUtil = AgileAiServiceTestSupport.newCryptoUtil();

        providerMapper = FakeMapper.of(AgileAiProviderMapper.class);
        providerService = new AgileAiProviderServiceImpl();
        setField(providerService, "baseMapper", providerMapper.proxy());
        setField(providerService, "agileAiCryptoUtil", cryptoUtil);

        toolMapper = FakeMapper.of(AgileAiToolMapper.class);
        agentToolMapper = FakeMapper.of(AgileAiAgentToolMapper.class);
        mcpServerMapper = FakeMapper.of(AgileAiMcpServerMapper.class);
        toolService = new AgileAiToolServiceImpl();
        setField(toolService, "baseMapper", toolMapper.proxy());
        setField(toolService, "agileAiAgentToolMapper", agentToolMapper.proxy());
        setField(toolService, "agileAiMcpServerMapper", mcpServerMapper.proxy());
        setField(toolService, "agileAiCryptoUtil", cryptoUtil);
    }

    // ==================== Provider ====================

    @Test
    public void testProviderSaveEncryptsApiKeyAndDefaults() {
        AgileAiProvider provider = new AgileAiProvider()
                .setProviderCode(" openai ")
                .setProviderName(" OpenAI ")
                .setProviderType("openai")
                .setApiKey(" sk-secret-123456 ");
        AgileAiProvider saved = providerService.saveModel(provider);

        assertEquals(1, providerMapper.count("insert"));
        assertEquals(1, providerMapper.count("selectCount"));
        assertEquals("openai", saved.getProviderCode());
        assertEquals("OpenAI", saved.getProviderName());
        assertEquals("0", saved.getProviderStatus());
        assertTrue(saved.getApiKey().startsWith("v1:"));
        assertNotEquals("sk-secret-123456", saved.getApiKey());
        assertEquals("sk-secret-123456", cryptoUtil.decrypt(saved.getApiKey()));
    }

    @Test
    public void testProviderSaveRequiresApiKeyAndUniqueCode() {
        AgileAiProvider noKey = new AgileAiProvider()
                .setProviderCode("openai")
                .setProviderName("OpenAI")
                .setProviderType("openai");
        assertEquals("API Key不能为空！", expectValidate(() -> providerService.saveModel(noKey)));
        assertEquals(0, providerMapper.count("insert"));

        providerMapper.on("selectCount", args -> 1L);
        AgileAiProvider duplicate = new AgileAiProvider()
                .setProviderCode("openai")
                .setProviderName("OpenAI")
                .setProviderType("openai")
                .setApiKey("sk-x");
        assertEquals("供应商编码已存在！", expectValidate(() -> providerService.saveModel(duplicate)));
        assertEquals(0, providerMapper.count("insert"));
    }

    @Test
    public void testProviderUpdatePlaceholderKeepsOriginalCipherText() {
        String originalCipher = cryptoUtil.encrypt("sk-original-1234");
        AgileAiProvider original = withId(new AgileAiProvider().setProviderCode("openai").setProviderName("OpenAI").setProviderType("openai").setProviderStatus("1").setApiKey(originalCipher), "p1");
        providerMapper.on("selectById", args -> original);

        // 1. 掩码占位值直接提交
        AgileAiProvider maskUpdate = withId(new AgileAiProvider().setProviderCode(" openai ").setProviderName(" OpenAI New ").setProviderType("openai").setApiKey("****1234"), "p1");
        assertTrue(providerService.updateModel(maskUpdate));
        AgileAiProvider updatedArg = (AgileAiProvider) providerMapper.lastCall("updateById").arg(0);
        assertEquals(originalCipher, updatedArg.getApiKey());
        assertEquals("1", updatedArg.getProviderStatus());
        assertEquals("OpenAI New", updatedArg.getProviderName());
        assertEquals("openai", updatedArg.getProviderCode());
        assertEquals("u1", updatedArg.getUpdateUser());
        assertNotNull(updatedArg.getUpdateTime());

        // 2. 留空（null）不覆盖
        AgileAiProvider nullKeyUpdate = withId(new AgileAiProvider().setProviderCode("openai").setProviderName("OpenAI").setProviderType("openai"), "p1");
        assertTrue(providerService.updateModel(nullKeyUpdate));
        AgileAiProvider nullKeyArg = (AgileAiProvider) providerMapper.lastCall("updateById").arg(0);
        assertEquals(originalCipher, nullKeyArg.getApiKey());
        assertEquals("openai", nullKeyArg.getProviderCode());
        assertEquals("OpenAI", nullKeyArg.getProviderName());
        assertEquals("1", nullKeyArg.getProviderStatus());

        // 3. 与当前掩码相同也不覆盖
        AgileAiProvider sameMaskUpdate = withId(new AgileAiProvider().setProviderCode("openai").setProviderName("OpenAI").setProviderType("openai").setApiKey("  ****1234  "), "p1");
        assertTrue(providerService.updateModel(sameMaskUpdate));
        assertEquals(originalCipher, ((AgileAiProvider) providerMapper.lastCall("updateById").arg(0)).getApiKey());

        // 4. 新明文重新加密
        AgileAiProvider newKeyUpdate = withId(new AgileAiProvider().setProviderCode("openai").setProviderName("OpenAI").setProviderType("openai").setApiKey("  sk-new-9999  "), "p1");
        assertTrue(providerService.updateModel(newKeyUpdate));
        AgileAiProvider newKeyArg = (AgileAiProvider) providerMapper.lastCall("updateById").arg(0);
        assertNotEquals(originalCipher, newKeyArg.getApiKey());
        assertTrue(newKeyArg.getApiKey().startsWith("v1:"));
        assertEquals("sk-new-9999", cryptoUtil.decrypt(newKeyArg.getApiKey()));
        assertEquals(4, providerMapper.count("updateById"));
    }

    @Test
    public void testProviderUpdateOriginalNotFound() {
        providerMapper.on("selectById", args -> null);
        AgileAiProvider update = withId(new AgileAiProvider().setProviderCode("openai").setProviderName("OpenAI").setProviderType("openai"), "missing");
        assertEquals("供应商不存在！", expectValidate(() -> providerService.updateModel(update)));
        assertEquals(0, providerMapper.count("updateById"));
    }

    @Test
    public void testProviderSelectModelMasksApiKey() {
        AgileAiProvider original = withId(new AgileAiProvider().setProviderCode("openai").setProviderName("OpenAI").setApiKey(cryptoUtil.encrypt("sk-abcdefgh5678")), "p1");
        providerMapper.on("selectById", args -> original);
        AgileAiProvider result = providerService.selectModel("p1");
        assertEquals("****5678", result.getApiKeyMask());
        assertNull(result.getApiKey());

        // 损坏密文不抛异常，掩码为空
        AgileAiProvider broken = withId(new AgileAiProvider().setApiKey("not-a-valid-cipher"), "p2");
        providerMapper.on("selectById", args -> broken);
        AgileAiProvider brokenResult = providerService.selectModel("p2");
        assertEquals("", brokenResult.getApiKeyMask());
        assertNull(brokenResult.getApiKey());

        // 空密钥
        AgileAiProvider emptyKey = withId(new AgileAiProvider(), "p3");
        providerMapper.on("selectById", args -> emptyKey);
        AgileAiProvider emptyResult = providerService.selectModel("p3");
        assertEquals("", emptyResult.getApiKeyMask());

        // 不存在的记录
        providerMapper.on("selectById", args -> null);
        assertNull(providerService.selectModel("none"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testProviderSelectPageBatchMasksApiKey() {
        final AgileAiProvider row1 = withId(new AgileAiProvider().setApiKey(cryptoUtil.encrypt("sk-11112222")), "p1");
        final AgileAiProvider row2 = withId(new AgileAiProvider().setApiKey(cryptoUtil.encrypt("sk-33334444")), "p2");
        providerMapper.on("selectPage", args -> {
            IPage<AgileAiProvider> page = (IPage<AgileAiProvider>) args[0];
            page.setRecords(new ArrayList<>(Arrays.asList(row1, row2)));
            return page;
        });
        AgilePage<AgileAiProvider> result = providerService.selectPage(new AgilePageable<>());
        assertEquals(2, result.getRecords().size());
        assertEquals("****2222", result.getRecords().get(0).getApiKeyMask());
        assertNull(result.getRecords().get(0).getApiKey());
        assertEquals("****4444", result.getRecords().get(1).getApiKeyMask());
        assertNull(result.getRecords().get(1).getApiKey());
        assertEquals(0, providerMapper.count("selectById"));
    }

    @Test
    public void testProviderSelectOptions() {
        AgileAiProvider p1 = withId(new AgileAiProvider().setProviderCode("openai").setProviderName("OpenAI").setProviderType("openai").setProviderStatus("1").setProviderDesc("desc-1"), "p1");
        providerMapper.onReturn("selectList", Arrays.asList(p1));
        List<AgileAiOptionVo> options = providerService.selectOptions();
        assertEquals(1, options.size());
        AgileAiOptionVo option = options.get(0);
        assertEquals("p1", option.getId());
        assertEquals("openai", option.getCode());
        assertEquals("OpenAI", option.getName());
        assertEquals("openai", option.getType());
        assertEquals("1", option.getStatus());
        assertEquals("desc-1", option.getDesc());
        String sql = ((LambdaQueryWrapper<AgileAiProvider>) providerMapper.lastCall("selectList").arg(0)).getSqlSegment();
        assertTrue(sql.contains("provider_status"));

        providerMapper.onReturn("selectList", null);
        assertTrue(providerService.selectOptions().isEmpty());
    }

    // ==================== Tool ====================

    private static final String HTTP_CONFIG = "{\"url\":\"https://api.example.com/weather\",\"method\":\"POST\"}";

    @Test
    public void testToolSaveHttpEncryptsConfig() {
        AgileAiTool tool = new AgileAiTool()
                .setToolCode(" weather ")
                .setToolName(" Weather ")
                .setToolType("http")
                .setToolConfig("  " + HTTP_CONFIG + "  ")
                .setServerId("s-should-clear")
                .setRemoteName("r-should-clear");
        AgileAiTool saved = toolService.saveModel(tool);
        assertEquals(1, toolMapper.count("insert"));
        assertEquals("weather", saved.getToolCode());
        assertEquals("Weather", saved.getToolName());
        assertEquals("http", saved.getToolType());
        assertEquals("0", saved.getToolStatus());
        assertNull(saved.getServerId());
        assertNull(saved.getRemoteName());
        assertTrue(saved.getToolConfig().startsWith("v1:"));
        assertEquals(HTTP_CONFIG, cryptoUtil.decrypt(saved.getToolConfig()));
    }

    @Test
    public void testToolSaveLocalRules() {
        AgileAiTool local = new AgileAiTool()
                .setToolCode(" calc ")
                .setToolName("Calc")
                .setToolType(" local ")
                .setToolConfig("should-be-cleared")
                .setServerId("s1")
                .setRemoteName("r1");
        // 内置工具不允许配置
        assertEquals("内置工具无需工具配置！", expectValidate(() -> toolService.saveModel(local)));

        local.setToolConfig("   ");
        AgileAiTool saved = toolService.saveModel(local);
        assertEquals("calc", saved.getToolCode());
        assertEquals("local", saved.getToolType());
        assertEquals("0", saved.getToolStatus());
        assertNull(saved.getToolConfig());
        assertNull(saved.getServerId());
        assertNull(saved.getRemoteName());

        AgileAiTool badCode = new AgileAiTool()
                .setToolCode("custom_local")
                .setToolName("Custom")
                .setToolType("local");
        assertEquals("内置工具编码仅支持 get_current_time、calc！", expectValidate(() -> toolService.saveModel(badCode)));
    }

    @Test
    public void testToolSaveMcpRejectedAndInvalidType() {
        AgileAiTool mcp = new AgileAiTool()
                .setToolCode("mcp_srv_tool")
                .setToolName("Tool")
                .setToolType("mcp");
        assertEquals("MCP工具仅支持同步生成，不允许手动新增！", expectValidate(() -> toolService.saveModel(mcp)));

        AgileAiTool invalidType = new AgileAiTool()
                .setToolCode("x")
                .setToolName("X")
                .setToolType("grpc");
        assertEquals("工具类型非法！", expectValidate(() -> toolService.saveModel(invalidType)));

        toolMapper.on("selectCount", args -> 1L);
        AgileAiTool duplicate = new AgileAiTool()
                .setToolCode("weather")
                .setToolName("Weather")
                .setToolType("http")
                .setToolConfig(HTTP_CONFIG);
        assertEquals("工具编码已存在！", expectValidate(() -> toolService.saveModel(duplicate)));
    }

    @Test
    public void testToolSaveConfigValidationMessages() {
        AgileAiTool noConfig = new AgileAiTool().setToolCode("t1").setToolName("T1").setToolType("http");
        assertEquals("HTTP工具配置不能为空！", expectValidate(() -> toolService.saveModel(noConfig)));

        AgileAiTool badUrl = new AgileAiTool().setToolCode("t2").setToolName("T2").setToolType("http")
                .setToolConfig("{\"url\":\"ftp://bad\"}");
        assertEquals("工具配置url必须为合法的http/https地址！", expectValidate(() -> toolService.saveModel(badUrl)));

        AgileAiTool badSchema = new AgileAiTool().setToolCode("t3").setToolName("T3").setToolType("http")
                .setToolConfig(HTTP_CONFIG).setToolSchema("not-json");
        assertEquals("工具参数Schema必须为合法的JSON格式！", expectValidate(() -> toolService.saveModel(badSchema)));
        assertEquals(0, toolMapper.count("insert"));
    }

    @Test
    public void testToolUpdateHttpPlaceholderKeepsCipherAndImmutableFields() {
        String originalCipher = cryptoUtil.encrypt(HTTP_CONFIG);
        AgileAiTool original = withId(new AgileAiTool().setToolCode("weather").setToolName("Weather").setToolType("http").setToolConfig(originalCipher).setToolSchema("{\"type\":\"object\"}").setToolStatus("1"), "t1");
        toolMapper.on("selectById", args -> original);

        // 留空配置保留原密文，且强制保留 code/type/serverId/remoteName
        AgileAiTool blankConfigUpdate = withId(new AgileAiTool().setToolCode(" hacked ").setToolName(" New Weather ").setToolType("local").setServerId("s9").setRemoteName("r9").setToolConfig(null).setToolStatus(""), "t1");
        assertTrue(toolService.updateModel(blankConfigUpdate));
        AgileAiTool arg = (AgileAiTool) toolMapper.lastCall("updateById").arg(0);
        assertEquals(originalCipher, arg.getToolConfig());
        assertEquals("weather", arg.getToolCode());
        assertEquals("http", arg.getToolType());
        assertNull(arg.getServerId());
        assertNull(arg.getRemoteName());
        assertEquals("{\"type\":\"object\"}", arg.getToolSchema());
        assertEquals("1", arg.getToolStatus());
        assertEquals("New Weather", arg.getToolName());
        assertEquals("u1", arg.getUpdateUser());

        // 传入当前配置摘要也视为占位
        AgileAiTool summaryPlaceholderUpdate = withId(new AgileAiTool().setToolCode("weather").setToolName("Weather").setToolType("http").setToolConfig("https://api.example.com/weather"), "t1");
        assertTrue(toolService.updateModel(summaryPlaceholderUpdate));
        assertEquals(originalCipher, ((AgileAiTool) toolMapper.lastCall("updateById").arg(0)).getToolConfig());
        assertEquals(2, toolMapper.count("updateById"));
    }

    @Test
    public void testToolUpdateHttpNewConfigValidatedAndEncrypted() {
        String originalCipher = cryptoUtil.encrypt(HTTP_CONFIG);
        AgileAiTool original = withId(new AgileAiTool().setToolCode("weather").setToolName("Weather").setToolType("http").setToolConfig(originalCipher).setToolStatus("1"), "t1");
        toolMapper.on("selectById", args -> original);

        String newConfig = "{\"url\":\"https://new.example.com/api\"}";
        AgileAiTool update = withId(new AgileAiTool().setToolCode("weather").setToolName("Weather").setToolType("http").setToolConfig(newConfig), "t1");
        assertTrue(toolService.updateModel(update));
        AgileAiTool arg = (AgileAiTool) toolMapper.lastCall("updateById").arg(0);
        assertNotEquals(originalCipher, arg.getToolConfig());
        assertEquals(newConfig, cryptoUtil.decrypt(arg.getToolConfig()));

        AgileAiTool invalidUpdate = withId(new AgileAiTool().setToolCode("weather").setToolName("Weather").setToolType("http").setToolConfig("{\"url\":\"ftp://bad.example.com\"}"), "t1");
        assertEquals("工具配置url必须为合法的http/https地址！", expectValidate(() -> toolService.updateModel(invalidUpdate)));
        assertEquals(1, toolMapper.count("updateById"));
    }

    @Test
    public void testToolUpdateMcpKeepsSchema() {
        AgileAiTool original = withId(new AgileAiTool().setToolCode("mcp_srv_tool").setToolName("Tool").setToolType("mcp").setServerId("s1").setRemoteName("tool").setToolSchema("{\"type\":\"object\"}").setToolStatus("1"), "t2");
        toolMapper.on("selectById", args -> original);

        AgileAiTool update = withId(new AgileAiTool().setToolCode("hacked").setToolName(" Tool2 ").setToolType("mcp").setToolSchema("not-json").setServerId("s9").setRemoteName("other").setToolConfig("should-ignore"), "t2");
        assertTrue(toolService.updateModel(update));
        AgileAiTool arg = (AgileAiTool) toolMapper.lastCall("updateById").arg(0);
        assertEquals("mcp", arg.getToolType());
        assertEquals("mcp_srv_tool", arg.getToolCode());
        assertEquals("s1", arg.getServerId());
        assertEquals("tool", arg.getRemoteName());
        assertEquals("{\"type\":\"object\"}", arg.getToolSchema());
        assertNull(arg.getToolConfig());
        assertEquals("Tool2", arg.getToolName());
        assertEquals("1", arg.getToolStatus());
    }

    @Test
    public void testToolUpdateNotFound() {
        toolMapper.on("selectById", args -> null);
        AgileAiTool update = withId(new AgileAiTool().setToolCode("weather").setToolName("Weather").setToolType("http").setToolConfig(HTTP_CONFIG), "missing");
        assertEquals("工具不存在！", expectValidate(() -> toolService.updateModel(update)));
        assertEquals(0, toolMapper.count("updateById"));
    }

    @Test
    public void testToolFillTransientSummaryAndServerName() {
        String config = "{\"url\":\"https://api.example.com:8443/mcp?token=super-secret\",\"headers\":{\"Authorization\":\"Bearer secret-token\"}}";
        AgileAiTool tool = withId(new AgileAiTool().setToolCode("weather").setToolName("Weather").setToolType("http").setToolConfig(cryptoUtil.encrypt(config)).setServerId("s1"), "t1");
        toolMapper.on("selectById", args -> tool);
        mcpServerMapper.on("selectById", args -> withId(new AgileAiMcpServer().setServerName("My MCP"), "s1"));
        AgileAiTool result = toolService.selectModel("t1");
        assertEquals("https://api.example.com:8443/mcp?***", result.getConfigSummary());
        assertFalse(result.getConfigSummary().contains("super-secret"));
        assertNull(result.getToolConfig());
        assertEquals("My MCP", result.getServerName());

        // 无配置的工具摘要为空
        AgileAiTool localTool = withId(new AgileAiTool().setToolCode("calc").setToolType("local"), "t2");
        toolMapper.on("selectById", args -> localTool);
        AgileAiTool localResult = toolService.selectModel("t2");
        assertEquals("", localResult.getConfigSummary());
        assertNull(localResult.getToolConfig());
        assertNull(localResult.getServerName());

        // 服务不存在时不回填 serverName
        AgileAiTool orphanTool = withId(new AgileAiTool().setToolType("mcp").setServerId("s-missing"), "t3");
        toolMapper.on("selectById", args -> orphanTool);
        mcpServerMapper.on("selectById", args -> null);
        assertNull(toolService.selectModel("t3").getServerName());
    }

    @Test
    public void testToolDeleteModelCascades() {
        final List<String> events = new ArrayList<>();
        agentToolMapper.on("delete", args -> {
            events.add("agentTool.delete");
            return 1;
        });
        toolMapper.on("deleteById", args -> {
            events.add("tool.deleteById");
            return 1;
        });
        assertTrue(toolService.deleteModel("t1"));
        assertEquals(Arrays.asList("agentTool.delete", "tool.deleteById"), events);
        String agentToolSql = ((LambdaQueryWrapper<Object>) agentToolMapper.lastCall("delete").arg(0)).getSqlSegment();
        assertTrue(agentToolSql.contains("tool_id"));
        assertEquals("t1", toolMapper.lastCall("deleteById").arg(0));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testToolSelectOptionsCachesServerName() {
        AgileAiTool t1 = withId(new AgileAiTool().setToolCode("c1").setToolName("N1").setToolType("mcp").setToolStatus("1").setServerId("s1").setToolDesc("d1"), "t1");
        AgileAiTool t2 = withId(new AgileAiTool().setToolCode("c2").setToolName("N2").setToolType("mcp").setToolStatus("1").setServerId("s1"), "t2");
        AgileAiTool t3 = withId(new AgileAiTool().setToolCode("c3").setToolName("N3").setToolType("local").setToolStatus("1"), "t3");
        AgileAiTool t4 = withId(new AgileAiTool().setToolCode("c4").setToolName("N4").setToolType("mcp").setToolStatus("1").setServerId("s2"), "t4");
        toolMapper.onReturn("selectList", Arrays.asList(t1, t2, t3, t4));
        mcpServerMapper.on("selectById", args -> "s1".equals(args[0])
                ? withId(new AgileAiMcpServer().setServerName("Server1"), "s1") : null);

        List<AgileAiOptionVo> options = toolService.selectOptions();
        assertEquals(4, options.size());
        assertEquals("Server1", options.get(0).getServerName());
        assertEquals("Server1", options.get(1).getServerName());
        assertNull(options.get(2).getServerName());
        assertNull(options.get(3).getServerName());
        assertEquals("c1", options.get(0).getCode());
        assertEquals("N1", options.get(0).getName());
        assertEquals("mcp", options.get(0).getType());
        assertEquals("1", options.get(0).getStatus());
        assertEquals("s1", options.get(0).getServerId());
        assertEquals("d1", options.get(0).getDesc());
        // s1 仅查询一次，s2 查询一次
        assertEquals(2, mcpServerMapper.count("selectById"));
        String sql = ((LambdaQueryWrapper<AgileAiTool>) toolMapper.lastCall("selectList").arg(0)).getSqlSegment();
        assertTrue(sql.contains("tool_status"));
    }
}
