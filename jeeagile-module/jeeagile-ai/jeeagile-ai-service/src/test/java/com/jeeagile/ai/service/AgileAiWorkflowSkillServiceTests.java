package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jeeagile.ai.entity.AgileAiSkill;
import com.jeeagile.ai.entity.AgileAiWorkflow;
import com.jeeagile.ai.mapper.AgileAiSkillMapper;
import com.jeeagile.ai.mapper.AgileAiWorkflowMapper;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.FakeMapper;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.MethodCall;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.ai.vo.AgileAiWorkflowDraftVo;
import com.jeeagile.core.exception.AgileFrameException;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static com.jeeagile.ai.service.AgileAiServiceTestSupport.expectThrows;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.expectValidate;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.putUser;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.setField;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.withId;

/**
 * AI 工作流与技能 Service 单元测试
 */
public class AgileAiWorkflowSkillServiceTests {
    private FakeMapper<AgileAiWorkflowMapper> workflowMapper;
    private AgileAiWorkflowServiceImpl workflowService;

    private FakeMapper<AgileAiSkillMapper> skillMapper;
    private AgileAiSkillServiceImpl skillService;

    @Before
    public void setUp() {
        putUser("u1");
        workflowMapper = FakeMapper.of(AgileAiWorkflowMapper.class);
        workflowService = new AgileAiWorkflowServiceImpl();
        setField(workflowService, "baseMapper", workflowMapper.proxy());

        skillMapper = FakeMapper.of(AgileAiSkillMapper.class);
        skillService = new AgileAiSkillServiceImpl();
        setField(skillService, "baseMapper", skillMapper.proxy());
    }

    // ==================== Workflow ====================

    @Test
    public void testWorkflowValidateModel() {
        workflowMapper.on("selectCount", args -> 1L);
        assertEquals("工作流编码已存在！", expectValidate(() -> workflowService.validateModel(
                withId(new AgileAiWorkflow().setWorkflowCode(" wf1 "), "w1"))));
        LambdaQueryWrapper<AgileAiWorkflow> wrapper = (LambdaQueryWrapper<AgileAiWorkflow>)
                workflowMapper.lastCall("selectCount").arg(0);
        assertTrue(wrapper.getSqlSegment().contains("workflow_code"));
        assertTrue(wrapper.getSqlSegment().contains("id"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("wf1"));

        workflowMapper.on("selectCount", args -> 0L);
        workflowService.validateModel(withId(new AgileAiWorkflow().setWorkflowCode(" wf1 "), "w1"));
    }

    @Test
    public void testWorkflowSaveModelBefore() {
        AgileAiWorkflow workflow = new AgileAiWorkflow()
                .setWorkflowCode(" wf1 ")
                .setWorkflowName(" WF One ")
                .setReleaseVersion(5);
        workflowService.saveModelBefore(workflow);
        assertEquals("0", workflow.getWorkflowStatus());
        assertEquals(Integer.valueOf(0), workflow.getReleaseVersion());
        assertEquals("wf1", workflow.getWorkflowCode());
        assertEquals("WF One", workflow.getWorkflowName());

        AgileAiWorkflow explicitStatus = new AgileAiWorkflow()
                .setWorkflowCode("wf2")
                .setWorkflowName("WF Two")
                .setWorkflowStatus("1");
        workflowService.saveModelBefore(explicitStatus);
        assertEquals("1", explicitStatus.getWorkflowStatus());
        assertEquals(Integer.valueOf(0), explicitStatus.getReleaseVersion());
    }

    @Test
    public void testWorkflowUpdateModelBeforeKeepsProtectedFields() {
        AgileAiWorkflow original = withId(new AgileAiWorkflow().setWorkflowCode("wf1").setWorkflowName("WF One").setWorkflowStatus("1").setDraftDefinition("draft-def").setDraftLayout("draft-layout").setReleaseDefinition("rel-def").setReleaseLayout("rel-layout").setReleaseVersion(3), "w1");
        workflowMapper.on("selectById", args -> original);

        AgileAiWorkflow update = withId(new AgileAiWorkflow().setWorkflowCode(" wf-new ").setWorkflowName(" WF New ").setWorkflowStatus("").setDraftDefinition("hack-def").setDraftLayout("hack-layout").setReleaseDefinition("hack-rel-def").setReleaseLayout("hack-rel-layout").setReleaseVersion(99), "w1");
        workflowService.updateModelBefore(update);
        // 定义/布局/发布信息不允许通过普通更新修改
        assertEquals("draft-def", update.getDraftDefinition());
        assertEquals("draft-layout", update.getDraftLayout());
        assertEquals("rel-def", update.getReleaseDefinition());
        assertEquals("rel-layout", update.getReleaseLayout());
        assertEquals(Integer.valueOf(3), update.getReleaseVersion());
        assertEquals("1", update.getWorkflowStatus());
        assertEquals("wf-new", update.getWorkflowCode());
        assertEquals("WF New", update.getWorkflowName());
        assertEquals("u1", update.getUpdateUser());
        assertNotNull(update.getUpdateTime());

        // 未传字段回填原值
        AgileAiWorkflow partial = withId(new AgileAiWorkflow(), "w1");
        workflowService.updateModelBefore(partial);
        assertEquals("1", partial.getWorkflowStatus());
        assertEquals("wf1", partial.getWorkflowCode());
        assertEquals("WF One", partial.getWorkflowName());

        workflowMapper.on("selectById", args -> null);
        assertEquals("工作流不存在！", expectValidate(() -> workflowService.updateModelBefore(withId(new AgileAiWorkflow(), "missing"))));
    }

    @Test
    public void testWorkflowSelectDraft() {
        workflowMapper.on("selectById", args -> null);
        assertEquals("工作流不存在！", expectValidate(() -> workflowService.selectDraft("missing")));

        AgileAiWorkflow workflow = withId(new AgileAiWorkflow().setWorkflowCode("wf1").setDraftDefinition("{\"nodes\":[]}").setDraftLayout("{\"zoom\":1}"), "w1");
        workflowMapper.on("selectById", args -> workflow);
        AgileAiWorkflowDraftVo draftVo = workflowService.selectDraft("w1");
        assertSame(workflow, draftVo.getWorkflow());
        assertEquals("{\"nodes\":[]}", draftVo.getDraftDefinition());
        assertEquals("{\"zoom\":1}", draftVo.getDraftLayout());
    }

    @Test
    public void testWorkflowUpdateDraft() {
        workflowMapper.on("selectById", args -> null);
        assertEquals("工作流不存在！", expectValidate(() -> workflowService.updateDraft("missing", "def", "layout")));

        workflowMapper.on("selectById", args -> withId(new AgileAiWorkflow(), "w1"));
        String definition = "{\"nodes\":[{\"id\":\"start\"}]}";
        String layout = "{\"zoom\":1}";
        assertTrue(workflowService.updateDraft("w1", definition, layout));
        MethodCall updateCall = workflowMapper.lastCall("update");
        assertEquals(2, updateCall.argCount());
        assertNull(updateCall.arg(0));
        LambdaUpdateWrapper<AgileAiWorkflow> wrapper = (LambdaUpdateWrapper<AgileAiWorkflow>) updateCall.arg(1);
        assertTrue(wrapper.getSqlSet().contains("draft_definition"));
        assertTrue(wrapper.getSqlSet().contains("draft_layout"));
        assertTrue(wrapper.getSqlSet().contains("update_user"));
        assertTrue(wrapper.getSqlSet().contains("update_time"));
        assertTrue(wrapper.getSqlSegment().contains("id"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(definition));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(layout));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("u1"));

        workflowMapper.on("update", args -> 0);
        assertFalse(workflowService.updateDraft("w1", definition, layout));
    }

    @Test
    public void testWorkflowUpdateLayout() {
        workflowMapper.on("selectById", args -> null);
        assertEquals("工作流不存在！", expectValidate(() -> workflowService.updateLayout("missing", "layout")));

        workflowMapper.on("selectById", args -> withId(new AgileAiWorkflow(), "w1"));
        workflowMapper.on("update", args -> 1);
        String layout = "{\"x\":1}";
        assertTrue(workflowService.updateLayout("w1", layout));
        MethodCall updateCall = workflowMapper.lastCall("update");
        assertEquals(2, updateCall.argCount());
        assertNull(updateCall.arg(0));
        LambdaUpdateWrapper<AgileAiWorkflow> wrapper = (LambdaUpdateWrapper<AgileAiWorkflow>) updateCall.arg(1);
        assertTrue(wrapper.getSqlSet().contains("draft_layout"));
        assertFalse(wrapper.getSqlSet().contains("draft_definition"));
        assertTrue(wrapper.getSqlSet().contains("update_user"));
        assertTrue(wrapper.getSqlSet().contains("update_time"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(layout));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("u1"));

        workflowMapper.on("update", args -> 0);
        assertFalse(workflowService.updateLayout("w1", layout));
    }

    @Test
    public void testWorkflowUpdateRelease() {
        workflowMapper.on("selectById", args -> null);
        assertEquals("工作流不存在！", expectValidate(() -> workflowService.updateRelease("missing")));

        workflowMapper.on("selectById", args -> withId(new AgileAiWorkflow(), "w1"));
        workflowMapper.on("selectById", args -> withId(new AgileAiWorkflow().setDraftDefinition(null), "w1"));
        assertEquals("草稿定义为空，无法发布！", expectValidate(() -> workflowService.updateRelease("w1")));
        workflowMapper.on("selectById", args -> withId(new AgileAiWorkflow().setDraftDefinition("  "), "w1"));
        assertEquals("草稿定义为空，无法发布！", expectValidate(() -> workflowService.updateRelease("w1")));

        // 正常发布：版本号递增
        AgileAiWorkflow workflow = withId(new AgileAiWorkflow().setWorkflowCode("wf1").setDraftDefinition("{\"nodes\":[]}").setDraftLayout("{\"zoom\":1}").setReleaseVersion(5).setWorkflowStatus("0"), "w1");
        workflowMapper.on("selectById", args -> workflow);
        AgileAiWorkflow released = workflowService.updateRelease("w1");
        assertEquals(Integer.valueOf(6), released.getReleaseVersion());
        assertEquals("1", released.getWorkflowStatus());
        assertEquals("{\"nodes\":[]}", released.getReleaseDefinition());
        assertEquals("{\"zoom\":1}", released.getReleaseLayout());
        assertEquals("u1", released.getUpdateUser());
        assertNotNull(released.getUpdateTime());
        MethodCall updateCall = workflowMapper.lastCall("update");
        assertEquals(2, updateCall.argCount());
        LambdaUpdateWrapper<AgileAiWorkflow> wrapper = (LambdaUpdateWrapper<AgileAiWorkflow>) updateCall.arg(1);
        String sqlSet = wrapper.getSqlSet();
        assertTrue(sqlSet.contains("release_definition"));
        assertTrue(sqlSet.contains("release_layout"));
        assertTrue(sqlSet.contains("release_version"));
        assertTrue(sqlSet.contains("workflow_status"));
        assertTrue(sqlSet.contains("update_user"));
        assertTrue(sqlSet.contains("update_time"));
        assertTrue(wrapper.getSqlSegment().contains("id"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(6));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("1"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("u1"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("{\"nodes\":[]}"));

        // releaseVersion 为 null 时从 1 开始
        AgileAiWorkflow firstRelease = withId(new AgileAiWorkflow().setDraftDefinition("{\"nodes\":[]}").setDraftLayout("layout"), "w2");
        workflowMapper.on("selectById", args -> firstRelease);
        AgileAiWorkflow firstReleased = workflowService.updateRelease("w2");
        assertEquals(Integer.valueOf(1), firstReleased.getReleaseVersion());
        assertTrue(((LambdaUpdateWrapper<AgileAiWorkflow>) workflowMapper.lastCall("update").arg(1))
                .getParamNameValuePairs().containsValue(1));

        // 更新 0 行抛框架异常
        workflowMapper.on("selectById", args -> workflow);
        workflowMapper.on("update", args -> 0);
        AgileFrameException ex = expectThrows(AgileFrameException.class, () -> workflowService.updateRelease("w1"));
        assertEquals("工作流发布失败！", ex.getMessage());
    }

    @Test
    public void testWorkflowSelectOptions() {
        AgileAiWorkflow workflow = withId(new AgileAiWorkflow().setWorkflowCode("wf1").setWorkflowName("WF One").setWorkflowStatus("1").setWorkflowDesc("desc1"), "w1");
        workflowMapper.onReturn("selectList", Collections.singletonList(workflow));
        List<AgileAiOptionVo> options = workflowService.selectOptions();
        assertEquals(1, options.size());
        assertEquals("w1", options.get(0).getId());
        assertEquals("wf1", options.get(0).getCode());
        assertEquals("WF One", options.get(0).getName());
        assertEquals("1", options.get(0).getType());
        assertEquals("1", options.get(0).getStatus());
        assertEquals("desc1", options.get(0).getDesc());
        LambdaQueryWrapper<AgileAiWorkflow> wrapper = (LambdaQueryWrapper<AgileAiWorkflow>)
                workflowMapper.lastCall("selectList").arg(0);
        assertTrue(wrapper.getSqlSegment().contains("workflow_status"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("2"));

        workflowMapper.onReturn("selectList", null);
        assertTrue(workflowService.selectOptions().isEmpty());
    }

    // ==================== Skill ====================

    @Test
    public void testSkillValidateModel() {
        skillMapper.on("selectCount", args -> 1L);
        assertEquals("技能编码已存在！", expectValidate(() -> skillService.validateModel(
                withId(new AgileAiSkill().setSkillCode(" sk1 "), "s1"))));
        LambdaQueryWrapper<AgileAiSkill> wrapper = (LambdaQueryWrapper<AgileAiSkill>)
                skillMapper.lastCall("selectCount").arg(0);
        assertTrue(wrapper.getSqlSegment().contains("skill_code"));
        assertTrue(wrapper.getSqlSegment().contains("id"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("sk1"));

        skillMapper.on("selectCount", args -> 0L);
        skillService.validateModel(new AgileAiSkill().setSkillCode(" sk1 "));
    }

    @Test
    public void testSkillSaveModelBefore() {
        AgileAiSkill skill = new AgileAiSkill()
                .setSkillCode(" sk1 ")
                .setSkillName(" Skill One ");
        skillService.saveModelBefore(skill);
        assertEquals("0", skill.getSkillStatus());
        assertEquals("sk1", skill.getSkillCode());
        assertEquals("Skill One", skill.getSkillName());

        AgileAiSkill explicitStatus = new AgileAiSkill()
                .setSkillCode("sk2")
                .setSkillName("Skill Two")
                .setSkillStatus("1");
        skillService.saveModelBefore(explicitStatus);
        assertEquals("1", explicitStatus.getSkillStatus());
    }

    @Test
    public void testSkillUpdateModelBefore() {
        AgileAiSkill original = withId(new AgileAiSkill().setSkillCode("sk1").setSkillName("Skill One").setSkillStatus("1"), "s1");
        skillMapper.on("selectById", args -> original);

        AgileAiSkill partial = withId(new AgileAiSkill(), "s1");
        skillService.updateModelBefore(partial);
        assertEquals("1", partial.getSkillStatus());
        assertEquals("sk1", partial.getSkillCode());
        assertEquals("Skill One", partial.getSkillName());
        assertEquals("u1", partial.getUpdateUser());
        assertNotNull(partial.getUpdateTime());

        AgileAiSkill update = withId(new AgileAiSkill().setSkillCode(" sk-new ").setSkillName(" New Name ").setSkillStatus("0"), "s1");
        skillService.updateModelBefore(update);
        assertEquals("0", update.getSkillStatus());
        assertEquals("sk-new", update.getSkillCode());
        assertEquals("New Name", update.getSkillName());

        skillMapper.on("selectById", args -> null);
        assertEquals("技能不存在！", expectValidate(() -> skillService.updateModelBefore(withId(new AgileAiSkill(), "missing"))));
    }

    @Test
    public void testSkillSelectOptions() {
        AgileAiSkill skill = withId(new AgileAiSkill().setSkillCode("sk1").setSkillName("Skill One").setSkillStatus("1").setSkillDesc("desc1"), "s1");
        skillMapper.onReturn("selectList", Collections.singletonList(skill));
        List<AgileAiOptionVo> options = skillService.selectOptions();
        assertEquals(1, options.size());
        assertEquals("s1", options.get(0).getId());
        assertEquals("sk1", options.get(0).getCode());
        assertEquals("Skill One", options.get(0).getName());
        assertNull(options.get(0).getType());
        assertEquals("1", options.get(0).getStatus());
        assertEquals("desc1", options.get(0).getDesc());
        LambdaQueryWrapper<AgileAiSkill> wrapper = (LambdaQueryWrapper<AgileAiSkill>)
                skillMapper.lastCall("selectList").arg(0);
        assertTrue(wrapper.getSqlSegment().contains("skill_status"));

        skillMapper.onReturn("selectList", null);
        assertTrue(skillService.selectOptions().isEmpty());
    }
}
