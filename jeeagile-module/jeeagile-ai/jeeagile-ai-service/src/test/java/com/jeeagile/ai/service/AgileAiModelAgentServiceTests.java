package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jeeagile.ai.entity.AgileAiAgent;
import com.jeeagile.ai.entity.AgileAiAgentKnowledge;
import com.jeeagile.ai.entity.AgileAiAgentTool;
import com.jeeagile.ai.entity.AgileAiKnowledge;
import com.jeeagile.ai.entity.AgileAiModel;
import com.jeeagile.ai.entity.AgileAiProvider;
import com.jeeagile.ai.entity.AgileAiTool;
import com.jeeagile.ai.entity.AgileAiWorkflow;
import com.jeeagile.ai.mapper.AgileAiAgentKnowledgeMapper;
import com.jeeagile.ai.mapper.AgileAiAgentMapper;
import com.jeeagile.ai.mapper.AgileAiAgentToolMapper;
import com.jeeagile.ai.mapper.AgileAiKnowledgeMapper;
import com.jeeagile.ai.mapper.AgileAiModelMapper;
import com.jeeagile.ai.mapper.AgileAiProviderMapper;
import com.jeeagile.ai.mapper.AgileAiToolMapper;
import com.jeeagile.ai.mapper.AgileAiWorkflowMapper;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.FakeMapper;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.MethodCall;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.frame.page.AgilePage;
import com.jeeagile.frame.page.AgilePageable;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.jeeagile.ai.service.AgileAiServiceTestSupport.expectValidate;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.putUser;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.setField;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.withId;

/**
 * AI 模型与智能体 Service 单元测试
 */
public class AgileAiModelAgentServiceTests {
    // ==================== Model ====================

    private FakeMapper<AgileAiModelMapper> modelMapper;
    private FakeMapper<AgileAiProviderMapper> providerMapper;
    private AgileAiModelServiceImpl modelService;

    // ==================== Agent ====================

    private FakeMapper<AgileAiAgentMapper> agentMapper;
    private FakeMapper<AgileAiAgentToolMapper> agentToolMapper;
    private FakeMapper<AgileAiAgentKnowledgeMapper> agentKnowledgeMapper;
    private FakeMapper<AgileAiToolMapper> toolMapper;
    private FakeMapper<AgileAiKnowledgeMapper> knowledgeMapper;
    private FakeMapper<AgileAiWorkflowMapper> workflowMapper;
    private AgileAiAgentServiceImpl agentService;

    @Before
    public void setUp() {
        putUser("u1");

        modelMapper = FakeMapper.of(AgileAiModelMapper.class);
        providerMapper = FakeMapper.of(AgileAiProviderMapper.class);
        modelService = new AgileAiModelServiceImpl();
        setField(modelService, "baseMapper", modelMapper.proxy());
        setField(modelService, "agileAiProviderMapper", providerMapper.proxy());
        providerMapper.on("selectById", args -> "p1".equals(args[0]) ? withId(new AgileAiProvider(), "p1") : null);

        agentMapper = FakeMapper.of(AgileAiAgentMapper.class);
        agentToolMapper = FakeMapper.of(AgileAiAgentToolMapper.class);
        agentKnowledgeMapper = FakeMapper.of(AgileAiAgentKnowledgeMapper.class);
        toolMapper = FakeMapper.of(AgileAiToolMapper.class);
        knowledgeMapper = FakeMapper.of(AgileAiKnowledgeMapper.class);
        workflowMapper = FakeMapper.of(AgileAiWorkflowMapper.class);
        agentService = new AgileAiAgentServiceImpl();
        setField(agentService, "baseMapper", agentMapper.proxy());
        setField(agentService, "agileAiAgentToolMapper", agentToolMapper.proxy());
        setField(agentService, "agileAiAgentKnowledgeMapper", agentKnowledgeMapper.proxy());
        setField(agentService, "agileAiToolMapper", toolMapper.proxy());
        setField(agentService, "agileAiKnowledgeMapper", knowledgeMapper.proxy());
        setField(agentService, "agileAiWorkflowMapper", workflowMapper.proxy());
        setField(agentService, "agileAiModelMapper", modelMapper.proxy());

        modelMapper.on("selectById", args -> "m1".equals(args[0])
                ? withId(new AgileAiModel().setModelType("chat").setModelCode("gpt-4"), "m1") : null);
        workflowMapper.on("selectById", args -> "w1".equals(args[0])
                ? withId(new AgileAiWorkflow().setWorkflowName("WF"), "w1") : null);
        toolMapper.on("selectById", args -> "t1".equals(args[0]) ? withId(new AgileAiTool(), "t1") : null);
        knowledgeMapper.on("selectById", args -> "k1".equals(args[0]) ? withId(new AgileAiKnowledge(), "k1") : null);
    }

    // ==================== 通用分页限制 ====================

    @Test
    public void testClampPageSize() {
        assertEquals(1, AgileAiBaseServiceImpl.clampPageSize(-5));
        assertEquals(1, AgileAiBaseServiceImpl.clampPageSize(0));
        assertEquals(1, AgileAiBaseServiceImpl.clampPageSize(1));
        assertEquals(50, AgileAiBaseServiceImpl.clampPageSize(50));
        assertEquals(200, AgileAiBaseServiceImpl.clampPageSize(200));
        assertEquals(200, AgileAiBaseServiceImpl.clampPageSize(201));
        assertEquals(200, AgileAiBaseServiceImpl.clampPageSize(9999));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testModelSelectPageClampsAndFilters() {
        final IPage<AgileAiModel>[] captured = new IPage[1];
        modelMapper.on("selectPage", args -> {
            captured[0] = (IPage<AgileAiModel>) args[0];
            captured[0].setRecords(new ArrayList<AgileAiModel>());
            return args[0];
        });

        AgilePageable<AgileAiModel> pageable = new AgilePageable<>();
        pageable.setCurrentPage(3);
        pageable.setPageSize(999);
        pageable.setQueryCond(new AgileAiModel()
                .setProviderId("p1")
                .setModelName("gpt")
                .setModelCode("gpt-4")
                .setModelType("chat")
                .setModelStatus("1")
                .setModelDefault("1"));
        modelService.selectPage(pageable);
        assertEquals(200L, captured[0].getSize());
        assertEquals(3L, captured[0].getCurrent());
        LambdaQueryWrapper<AgileAiModel> wrapper = (LambdaQueryWrapper<AgileAiModel>) modelMapper.lastCall("selectPage").arg(1);
        String sql = wrapper.getSqlSegment();
        assertTrue(sql.contains("provider_id"));
        assertTrue(sql.contains("model_name"));
        assertTrue(sql.contains("model_code"));
        assertTrue(sql.contains("model_type"));
        assertTrue(sql.contains("model_status"));
        assertTrue(sql.contains("model_default"));
        assertTrue(sql.contains("ORDER BY"));

        // 空分页参数：默认 20 条 / 第 1 页
        modelService.selectPage(null);
        assertEquals(20L, captured[0].getSize());
        assertEquals(1L, captured[0].getCurrent());
        LambdaQueryWrapper<AgileAiModel> emptyWrapper = (LambdaQueryWrapper<AgileAiModel>) modelMapper.lastCall("selectPage").arg(1);
        assertFalse(emptyWrapper.getSqlSegment().contains("provider_id"));
    }

    // ==================== Model validateModel ====================

    @Test
    public void testModelValidateModelRejections() {
        assertEquals("供应商不存在！", expectValidate(() -> modelService.validateModel(
                new AgileAiModel().setModelType("chat").setModelCode("c1"))));
        assertEquals("供应商不存在！", expectValidate(() -> modelService.validateModel(
                new AgileAiModel().setProviderId("  ").setModelType("chat").setModelCode("c1"))));
        assertEquals("供应商不存在！", expectValidate(() -> modelService.validateModel(
                new AgileAiModel().setProviderId("missing").setModelType("chat").setModelCode("c1"))));

        assertEquals("模型类型非法！", expectValidate(() -> modelService.validateModel(
                new AgileAiModel().setProviderId("p1").setModelType("image").setModelCode("c1"))));
        assertEquals("模型类型非法！", expectValidate(() -> modelService.validateModel(
                new AgileAiModel().setProviderId("p1").setModelCode("c1"))));

        assertEquals("向量维度必须在1~2000之间！", expectValidate(() -> modelService.validateModel(
                new AgileAiModel().setProviderId("p1").setModelType("embedding").setModelCode("c1").setDimension(0))));
        assertEquals("向量维度必须在1~2000之间！", expectValidate(() -> modelService.validateModel(
                new AgileAiModel().setProviderId("p1").setModelType("embedding").setModelCode("c1").setDimension(2001))));

        modelMapper.on("selectCount", args -> 1L);
        assertEquals("模型编码已存在！", expectValidate(() -> modelService.validateModel(
                withId(new AgileAiModel().setProviderId(" p1 ").setModelType("chat").setModelCode(" gpt-4 "), "m1"))));
        LambdaQueryWrapper<AgileAiModel> countWrapper = (LambdaQueryWrapper<AgileAiModel>) modelMapper.lastCall("selectCount").arg(0);
        String countSql = countWrapper.getSqlSegment();
        assertTrue(countSql.contains("provider_id"));
        assertTrue(countSql.contains("model_code"));
        assertTrue(countSql.contains("id"));

        // 合法边界
        modelMapper.on("selectCount", args -> 0L);
        modelService.validateModel(new AgileAiModel().setProviderId("p1").setModelType(" embedding ").setModelCode(" emb ")
                .setDimension(1536));
        modelService.validateModel(new AgileAiModel().setProviderId("p1").setModelType("chat")
                .setDimension(2000));
        modelService.validateModel(new AgileAiModel().setProviderId("p1").setModelType("chat")
                .setDimension(1));
    }

    // ==================== Model save / update / setDefault ====================

    @Test
    public void testModelSaveDefaultsAndClearOtherDefaults() {
        AgileAiModel model = new AgileAiModel()
                .setProviderId(" p1 ")
                .setModelCode(" gpt-4 ")
                .setModelName(" GPT-4 ")
                .setModelType(" chat ");
        AgileAiModel saved = modelService.saveModel(model);
        assertEquals("0", saved.getModelDefault());
        assertEquals("0", saved.getModelStatus());
        assertEquals("p1", saved.getProviderId());
        assertEquals("gpt-4", saved.getModelCode());
        assertEquals("GPT-4", saved.getModelName());
        assertEquals("chat", saved.getModelType());
        assertEquals(1, modelMapper.count("insert"));
        assertEquals(0, modelMapper.count("update"));

        // 默认模型触发清除同类型其它默认标记
        AgileAiModel defaultModel = new AgileAiModel()
                .setProviderId("p1")
                .setModelCode("gpt-4o")
                .setModelName("GPT-4o")
                .setModelType("chat")
                .setModelDefault("1");
        modelService.saveModel(defaultModel);
        assertEquals(2, modelMapper.count("insert"));
        assertEquals(1, modelMapper.count("update"));
        MethodCall call = modelMapper.lastCall("update");
        assertEquals(2, call.argCount());
        assertNull(call.arg(0));
        LambdaUpdateWrapper<AgileAiModel> wrapper = (LambdaUpdateWrapper<AgileAiModel>) call.arg(1);
        assertTrue(wrapper.getSqlSet().contains("model_default"));
        assertTrue(wrapper.getSqlSet().contains("update_user"));
        assertTrue(wrapper.getSqlSegment().contains("model_type"));
        assertTrue(wrapper.getSqlSegment().contains("model_default"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("0"));
    }

    @Test
    public void testModelUpdateModelDefaultsAndTrim() {
        AgileAiModel original = withId(new AgileAiModel().setProviderId("p1").setModelCode("gpt-4").setModelName("Old").setModelType("chat").setModelDefault("1").setModelStatus("1"), "m1");
        modelMapper.on("selectById", args -> original);

        AgileAiModel update = withId(new AgileAiModel().setProviderId(" p1 ").setModelCode(" gpt-4 ").setModelName(" New Name ").setModelType(" chat "), "m1");
        assertTrue(modelService.updateModel(update));
        assertEquals("1", update.getModelDefault());
        assertEquals("1", update.getModelStatus());
        assertEquals("p1", update.getProviderId());
        assertEquals("gpt-4", update.getModelCode());
        assertEquals("New Name", update.getModelName());
        assertEquals("chat", update.getModelType());
        assertEquals("u1", update.getUpdateUser());
        assertNotNull(update.getUpdateTime());
        assertEquals(1, modelMapper.count("updateById"));
        // modelDefault=YES 时更新后清除其它默认
        assertEquals(1, modelMapper.count("update"));
        LambdaUpdateWrapper<AgileAiModel> wrapper = (LambdaUpdateWrapper<AgileAiModel>) modelMapper.lastCall("update").arg(1);
        assertTrue(wrapper.getSqlSegment().contains("model_type"));
        assertTrue(wrapper.getSqlSegment().contains("id"));
    }

    @Test
    public void testModelUpdateOriginalMissing() {
        modelMapper.on("selectById", args -> null);
        AgileAiModel update = withId(new AgileAiModel().setProviderId("p1").setModelCode("gpt-4").setModelName("X").setModelType("chat"), "missing");
        assertEquals("模型不存在！", expectValidate(() -> modelService.updateModel(update)));
        assertEquals(0, modelMapper.count("updateById"));
    }

    @Test
    public void testModelUpdateModelAfterDirect() {
        assertFalse(modelService.updateModelAfter(new AgileAiModel().setModelDefault("1"), false));
        assertEquals(0, modelMapper.count("update"));

        assertTrue(modelService.updateModelAfter(new AgileAiModel().setModelDefault("0"), true));
        assertEquals(0, modelMapper.count("update"));

        assertTrue(modelService.updateModelAfter(new AgileAiModel().setModelDefault("1").setModelType("embedding"), true));
        assertEquals(1, modelMapper.count("update"));
    }

    @Test
    public void testModelSetDefault() {
        modelMapper.on("selectById", args -> null);
        assertEquals("模型不存在！", expectValidate(() -> modelService.setDefault("missing")));

        putUser("u77");
        AgileAiModel model = withId(new AgileAiModel().setModelType("chat").setModelCode("gpt-4"), "m1");
        modelMapper.on("selectById", args -> model);
        assertTrue(modelService.setDefault("m1"));
        assertEquals(2, modelMapper.count("update"));
        List<MethodCall> calls = modelMapper.calls("update");
        for (MethodCall call : calls) {
            assertEquals(2, call.argCount());
            assertNull(call.arg(0));
        }
        LambdaUpdateWrapper<AgileAiModel> clearWrapper = (LambdaUpdateWrapper<AgileAiModel>) calls.get(0).arg(1);
        assertTrue(clearWrapper.getSqlSet().contains("model_default"));
        assertTrue(clearWrapper.getSqlSet().contains("update_user"));
        String clearSql = clearWrapper.getSqlSegment();
        assertTrue(clearSql.contains("model_type"));
        assertTrue(clearSql.contains("id"));
        assertTrue(clearSql.contains("model_default"));
        assertTrue(clearWrapper.getParamNameValuePairs().containsValue("0"));
        assertTrue(clearWrapper.getParamNameValuePairs().containsValue("u77"));

        LambdaUpdateWrapper<AgileAiModel> setWrapper = (LambdaUpdateWrapper<AgileAiModel>) calls.get(1).arg(1);
        assertTrue(setWrapper.getSqlSet().contains("model_default"));
        assertTrue(setWrapper.getSqlSegment().contains("id"));
        assertTrue(setWrapper.getParamNameValuePairs().containsValue("1"));
        assertTrue(setWrapper.getParamNameValuePairs().containsValue("u77"));

        // 第二次 update 返回 0 -> false
        final int[] updateCalls = {0};
        modelMapper.on("update", args -> {
            updateCalls[0]++;
            return updateCalls[0] == 1 ? 1 : 0;
        });
        assertFalse(modelService.setDefault("m1"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testModelSelectOptions() {
        AgileAiModel m1 = withId(new AgileAiModel().setModelCode("text-embedding-3").setModelName("Embedding").setModelType("embedding").setModelStatus("1").setModelDesc("desc"), "m1");
        modelMapper.onReturn("selectList", Collections.singletonList(m1));
        List<AgileAiOptionVo> options = modelService.selectOptions(" embedding ");
        assertEquals(1, options.size());
        assertEquals("m1", options.get(0).getId());
        assertEquals("text-embedding-3", options.get(0).getCode());
        assertEquals("Embedding", options.get(0).getName());
        assertEquals("embedding", options.get(0).getType());
        assertEquals("1", options.get(0).getStatus());
        assertEquals("desc", options.get(0).getDesc());
        LambdaQueryWrapper<AgileAiModel> wrapper = (LambdaQueryWrapper<AgileAiModel>) modelMapper.lastCall("selectList").arg(0);
        assertTrue(wrapper.getSqlSegment().contains("model_status"));
        assertTrue(wrapper.getSqlSegment().contains("model_type"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("embedding"));

        modelMapper.onReturn("selectList", null);
        assertTrue(modelService.selectOptions(null).isEmpty());
        LambdaQueryWrapper<AgileAiModel> noTypeWrapper = (LambdaQueryWrapper<AgileAiModel>) modelMapper.lastCall("selectList").arg(0);
        assertFalse(noTypeWrapper.getSqlSegment().contains("model_type"));
        assertTrue(noTypeWrapper.getSqlSegment().contains("model_status"));
    }

    // ==================== Agent validateModel ====================

    private AgileAiAgent newAgent(String type) {
        return new AgileAiAgent().setAgentCode("ag1").setAgentName("AG1").setAgentType(type);
    }

    @Test
    public void testAgentValidateModelBasics() {
        agentMapper.on("selectCount", args -> 1L);
        assertEquals("智能体编码已存在！", expectValidate(() -> agentService.validateModel(newAgent("react"))));
        agentMapper.on("selectCount", args -> 0L);

        assertEquals("智能体类型非法！", expectValidate(() -> agentService.validateModel(newAgent(null))));
        assertEquals("智能体类型非法！", expectValidate(() -> agentService.validateModel(newAgent("bad"))));

        assertEquals("模型不存在！", expectValidate(() -> agentService.validateModel(newAgent("react").setModelId(" missing "))));
        agentService.validateModel(newAgent("react").setModelId(" m1 "));

        assertEquals("工作流类型智能体必须选择工作流！", expectValidate(() ->
                agentService.validateModel(newAgent("workflow"))));
        assertEquals("工作流不存在！", expectValidate(() ->
                agentService.validateModel(newAgent("workflow").setWorkflowId(" missing "))));
        agentService.validateModel(newAgent("workflow").setWorkflowId(" w1 "));

        assertEquals("智能体配置必须为合法的JSON对象！", expectValidate(() ->
                agentService.validateModel(newAgent("react").setAgentConfig("not-json"))));
        agentService.validateModel(newAgent("react").setAgentConfig("{\"maxIterations\":5}"));
    }

    @Test
    public void testAgentValidateSupervisorConfig() {
        assertEquals("supervisor类型智能体必须配置子智能体！", expectValidate(() ->
                agentService.validateModel(newAgent("supervisor"))));
        assertEquals("supervisor类型智能体必须配置子智能体！", expectValidate(() ->
                agentService.validateModel(newAgent("supervisor").setAgentConfig("{}"))));
        assertEquals("supervisor类型智能体必须配置子智能体！", expectValidate(() ->
                agentService.validateModel(newAgent("supervisor").setAgentConfig("{\"subAgents\":[]}"))));
        assertEquals("supervisor类型智能体必须配置子智能体！", expectValidate(() ->
                agentService.validateModel(newAgent("supervisor").setAgentConfig("{\"subAgents\":\"agent1\"}"))));
        assertEquals("supervisor类型智能体必须配置子智能体！", expectValidate(() ->
                agentService.validateModel(newAgent("supervisor").setAgentConfig("{\"subAgents\":[\"a1\",123]}"))));
        assertEquals("supervisor类型智能体必须配置子智能体！", expectValidate(() ->
                agentService.validateModel(newAgent("supervisor").setAgentConfig("{\"subAgents\":[\"a1\",\"  \"]}"))));

        assertEquals("子智能体不能包含自身！", expectValidate(() ->
                agentService.validateModel(withId(newAgent("supervisor").setAgentConfig("{\"subAgents\":[\" self \"]}"), "self"))));

        agentService.validateModel(newAgent("supervisor").setAgentConfig("{\"subAgents\":[\"a1\",\"a2\"]}"));
        agentService.validateModel(withId(newAgent("supervisor").setAgentConfig("{\"subAgents\":[\"a1\",\"a2\"]}"), "self"));
    }

    @Test
    public void testAgentValidateRelationsDistinctAndMissing() {
        assertEquals("工具不存在！", expectValidate(() -> agentService.validateModel(
                newAgent("react").setToolIds(new ArrayList<>(Arrays.asList("t1", "missing"))))));
        assertEquals("知识库不存在！", expectValidate(() -> agentService.validateModel(
                newAgent("react").setKnowledgeIds(new ArrayList<>(Arrays.asList("k1", "missing"))))));

        int toolSelectBefore = toolMapper.count("selectById");
        int knowledgeSelectBefore = knowledgeMapper.count("selectById");
        AgileAiAgent agent = newAgent("react")
                .setToolIds(new ArrayList<>(Arrays.asList(" t1 ", "t1", "", null)))
                .setKnowledgeIds(new ArrayList<>(Arrays.asList(" k1 ", "", null, "k1 ")));
        agentService.validateModel(agent);
        assertEquals(Collections.singletonList("t1"), agent.getToolIds());
        assertEquals(Collections.singletonList("k1"), agent.getKnowledgeIds());
        // 去重后只查一次
        assertEquals(toolSelectBefore + 1, toolMapper.count("selectById"));
        assertEquals(knowledgeSelectBefore + 1, knowledgeMapper.count("selectById"));
    }

    // ==================== Agent save / update / delete ====================

    @Test
    public void testAgentSaveModelWithRelations() {
        agentMapper.on("insert", args -> {
            ((AgileAiAgent) args[0]).setId("a-generated");
            return 1;
        });
        AgileAiAgent agent = new AgileAiAgent()
                .setAgentCode(" ag1 ")
                .setAgentName(" AG1 ")
                .setAgentType(" react ")
                .setToolIds(new ArrayList<>(Arrays.asList("t1", " t1 ", "")))
                .setKnowledgeIds(new ArrayList<>(Collections.singletonList(" k1 ")));
        AgileAiAgent saved = agentService.saveModel(agent);
        assertEquals("0", saved.getAgentStatus());
        assertEquals("ag1", saved.getAgentCode());
        assertEquals("AG1", saved.getAgentName());
        assertEquals("react", saved.getAgentType());
        assertEquals(Collections.singletonList("t1"), saved.getToolIds());
        assertEquals(Collections.singletonList("k1"), saved.getKnowledgeIds());
        assertEquals(1, agentMapper.count("insert"));

        assertEquals(1, agentToolMapper.count("delete"));
        assertTrue(((LambdaQueryWrapper<Object>) agentToolMapper.lastCall("delete").arg(0)).getSqlSegment().contains("agent_id"));
        assertEquals(1, agentToolMapper.count("insert"));
        AgileAiAgentTool insertedTool = (AgileAiAgentTool) agentToolMapper.lastCall("insert").arg(0);
        assertEquals("a-generated", insertedTool.getAgentId());
        assertEquals("t1", insertedTool.getToolId());

        assertEquals(1, agentKnowledgeMapper.count("delete"));
        assertEquals(1, agentKnowledgeMapper.count("insert"));
        AgileAiAgentKnowledge insertedKnowledge = (AgileAiAgentKnowledge) agentKnowledgeMapper.lastCall("insert").arg(0);
        assertEquals("a-generated", insertedKnowledge.getAgentId());
        assertEquals("k1", insertedKnowledge.getKnowledgeId());

        // 无关联列表时不操作关联表
        AgileAiAgent simple = new AgileAiAgent()
                .setAgentCode("ag2")
                .setAgentName("AG2")
                .setAgentType("react");
        agentService.saveModel(simple);
        assertEquals(1, agentToolMapper.count("delete"));
        assertEquals(1, agentToolMapper.count("insert"));
        assertEquals(1, agentKnowledgeMapper.count("delete"));
        assertEquals(1, agentKnowledgeMapper.count("insert"));
    }

    @Test
    public void testAgentUpdateModelWithRelations() {
        AgileAiAgent original = withId(new AgileAiAgent().setAgentCode("a1").setAgentName("Old").setAgentType("react").setAgentStatus("1"), "a1");
        agentMapper.on("selectById", args -> original);

        AgileAiAgent update = withId(new AgileAiAgent().setAgentCode(" a1 ").setAgentName(" New Name ").setAgentType(" react ").setToolIds(new ArrayList<>(Collections.singletonList(" t1 "))), "a1");
        assertTrue(agentService.updateModel(update));
        assertEquals("1", update.getAgentStatus());
        assertEquals("a1", update.getAgentCode());
        assertEquals("New Name", update.getAgentName());
        assertEquals("u1", update.getUpdateUser());
        assertEquals(1, agentMapper.count("updateById"));
        AgileAiAgent updatedArg = (AgileAiAgent) agentMapper.lastCall("updateById").arg(0);
        assertEquals("1", updatedArg.getAgentStatus());
        assertEquals("New Name", updatedArg.getAgentName());

        assertEquals(1, agentToolMapper.count("delete"));
        assertEquals(1, agentToolMapper.count("insert"));
        assertEquals("a1", ((AgileAiAgentTool) agentToolMapper.lastCall("insert").arg(0)).getAgentId());
        assertEquals("t1", ((AgileAiAgentTool) agentToolMapper.lastCall("insert").arg(0)).getToolId());
        assertEquals(0, agentKnowledgeMapper.count("delete"));
        assertEquals(0, agentKnowledgeMapper.count("insert"));
    }

    @Test
    public void testAgentUpdateOriginalMissing() {
        agentMapper.on("selectById", args -> null);
        AgileAiAgent update = withId(new AgileAiAgent().setAgentCode("ag1").setAgentName("AG1").setAgentType("react"), "missing");
        assertEquals("智能体不存在！", expectValidate(() -> agentService.updateModel(update)));
        assertEquals(0, agentMapper.count("updateById"));
    }

    @Test
    public void testAgentDeleteModelCascades() {
        final List<String> events = new ArrayList<>();
        agentToolMapper.on("delete", args -> {
            events.add("agentTool.delete");
            return 1;
        });
        agentKnowledgeMapper.on("delete", args -> {
            events.add("agentKnowledge.delete");
            return 1;
        });
        agentMapper.on("deleteById", args -> {
            events.add("agent.deleteById");
            return 1;
        });
        assertTrue(agentService.deleteModel("a1"));
        assertEquals(Arrays.asList("agentTool.delete", "agentKnowledge.delete", "agent.deleteById"), events);
        assertTrue(((LambdaQueryWrapper<Object>) agentToolMapper.lastCall("delete").arg(0)).getSqlSegment().contains("agent_id"));
        assertTrue(((LambdaQueryWrapper<Object>) agentKnowledgeMapper.lastCall("delete").arg(0)).getSqlSegment().contains("agent_id"));
        assertEquals("a1", agentMapper.lastCall("deleteById").arg(0));
    }

    @Test
    public void testAgentFillTransientAndBatchSkipped() {
        AgileAiAgent agent = withId(new AgileAiAgent().setAgentCode("a1"), "a1");
        agentMapper.on("selectById", args -> agent);
        agentToolMapper.onReturn("selectList", Arrays.asList(
                new AgileAiAgentTool().setToolId("t1"),
                null,
                new AgileAiAgentTool().setToolId("  "),
                new AgileAiAgentTool().setToolId("t2")));
        agentKnowledgeMapper.onReturn("selectList", null);
        AgileAiAgent detail = agentService.selectModel("a1");
        assertEquals(Arrays.asList("t1", "t2"), detail.getToolIds());
        assertTrue(detail.getKnowledgeIds().isEmpty());
        assertEquals(1, agentToolMapper.count("selectList"));
        assertEquals(1, agentKnowledgeMapper.count("selectList"));

        // id 为空时跳过
        agentMapper.on("selectById", args -> new AgileAiAgent());
        agentService.selectModel("none");
        assertEquals(1, agentToolMapper.count("selectList"));

        // 列表场景不逐条回填关联（避免 N+1）
        int toolListBefore = agentToolMapper.count("selectList");
        int knowledgeListBefore = agentKnowledgeMapper.count("selectList");
        agentMapper.on("selectList", args -> Collections.singletonList(withId(new AgileAiAgent(), "a1")));
        agentMapper.on("selectPage", args -> {
            IPage<AgileAiAgent> page = (IPage<AgileAiAgent>) args[0];
            page.setRecords(new ArrayList<>(Collections.singletonList(withId(new AgileAiAgent(), "a1"))));
            return page;
        });
        agentService.selectList();
        agentService.selectList(new AgileAiAgent());
        agentService.selectPage(new AgilePageable<AgileAiAgent>());
        assertEquals(toolListBefore, agentToolMapper.count("selectList"));
        assertEquals(knowledgeListBefore, agentKnowledgeMapper.count("selectList"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testAgentSelectOptions() {
        AgileAiAgent a1 = withId(new AgileAiAgent().setAgentCode("ag1").setAgentName("Agent One").setAgentType("react").setAgentStatus("1").setAgentDesc("desc"), "a1");
        agentMapper.onReturn("selectList", Collections.singletonList(a1));
        List<AgileAiOptionVo> options = agentService.selectOptions();
        assertEquals(1, options.size());
        assertEquals("a1", options.get(0).getId());
        assertEquals("ag1", options.get(0).getCode());
        assertEquals("Agent One", options.get(0).getName());
        assertEquals("react", options.get(0).getType());
        assertEquals("1", options.get(0).getStatus());
        assertEquals("desc", options.get(0).getDesc());
        assertTrue(((LambdaQueryWrapper<AgileAiAgent>) agentMapper.lastCall("selectList").arg(0))
                .getSqlSegment().contains("agent_status"));

        agentMapper.onReturn("selectList", null);
        assertTrue(agentService.selectOptions().isEmpty());
    }
}
