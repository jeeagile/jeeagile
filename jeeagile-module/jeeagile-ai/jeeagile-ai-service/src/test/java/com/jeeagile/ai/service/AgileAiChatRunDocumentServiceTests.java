package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jeeagile.ai.entity.AgileAiChatMessage;
import com.jeeagile.ai.entity.AgileAiChatSession;
import com.jeeagile.ai.entity.AgileAiDocument;
import com.jeeagile.ai.entity.AgileAiDocumentChunk;
import com.jeeagile.ai.entity.AgileAiKnowledge;
import com.jeeagile.ai.entity.AgileAiWorkflow;
import com.jeeagile.ai.entity.AgileAiWorkflowNodeRun;
import com.jeeagile.ai.entity.AgileAiWorkflowRun;
import com.jeeagile.ai.mapper.AgileAiChatMessageMapper;
import com.jeeagile.ai.mapper.AgileAiChatSessionMapper;
import com.jeeagile.ai.mapper.AgileAiDocumentChunkMapper;
import com.jeeagile.ai.mapper.AgileAiDocumentMapper;
import com.jeeagile.ai.mapper.AgileAiKnowledgeMapper;
import com.jeeagile.ai.mapper.AgileAiWorkflowMapper;
import com.jeeagile.ai.mapper.AgileAiWorkflowNodeRunMapper;
import com.jeeagile.ai.mapper.AgileAiWorkflowRunMapper;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.FakeMapper;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.FakeMultipartFile;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.MethodCall;
import com.jeeagile.core.exception.AgileFrameException;
import com.jeeagile.frame.page.AgilePageable;
import org.junit.Before;
import org.junit.Test;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static com.jeeagile.ai.service.AgileAiServiceTestSupport.clearUser;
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
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.withCreateTime;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.withCreateUser;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.withId;

/**
 * AI 对话会话、工作流运行记录与知识库文档 Service 单元测试
 */
public class AgileAiChatRunDocumentServiceTests {
    // ==================== Chat ====================

    private FakeMapper<AgileAiChatSessionMapper> chatSessionMapper;
    private FakeMapper<AgileAiChatMessageMapper> chatMessageMapper;
    private AgileAiChatServiceImpl chatService;

    // ==================== Run ====================

    private FakeMapper<AgileAiWorkflowRunMapper> runMapper;
    private FakeMapper<AgileAiWorkflowMapper> workflowMapper;
    private FakeMapper<AgileAiWorkflowNodeRunMapper> nodeRunMapper;
    private AgileAiRunServiceImpl runService;

    // ==================== Document ====================

    private FakeMapper<AgileAiDocumentMapper> documentMapper;
    private FakeMapper<AgileAiDocumentChunkMapper> chunkMapper;
    private FakeMapper<AgileAiKnowledgeMapper> knowledgeMapper;
    private TestableDocumentService documentService;

    private static class TestableDocumentService extends AgileAiDocumentServiceImpl {
        private final List<MultipartFile> storeCalls = new ArrayList<>();
        private String storeResult = "/tmp/agile-ai-upload";

        @Override
        protected String storeFile(MultipartFile file) {
            storeCalls.add(file);
            return storeResult;
        }
    }

    @Before
    public void setUp() {
        putUser("u1");

        chatSessionMapper = FakeMapper.of(AgileAiChatSessionMapper.class);
        chatMessageMapper = FakeMapper.of(AgileAiChatMessageMapper.class);
        chatService = new AgileAiChatServiceImpl();
        setField(chatService, "baseMapper", chatSessionMapper.proxy());
        setField(chatService, "agileAiChatMessageMapper", chatMessageMapper.proxy());

        runMapper = FakeMapper.of(AgileAiWorkflowRunMapper.class);
        workflowMapper = FakeMapper.of(AgileAiWorkflowMapper.class);
        nodeRunMapper = FakeMapper.of(AgileAiWorkflowNodeRunMapper.class);
        runService = new AgileAiRunServiceImpl();
        setField(runService, "baseMapper", runMapper.proxy());
        setField(runService, "agileAiWorkflowMapper", workflowMapper.proxy());
        setField(runService, "agileAiWorkflowNodeRunMapper", nodeRunMapper.proxy());

        documentMapper = FakeMapper.of(AgileAiDocumentMapper.class);
        chunkMapper = FakeMapper.of(AgileAiDocumentChunkMapper.class);
        knowledgeMapper = FakeMapper.of(AgileAiKnowledgeMapper.class);
        documentService = new TestableDocumentService();
        setField(documentService, "baseMapper", documentMapper.proxy());
        setField(documentService, "agileAiDocumentChunkMapper", chunkMapper.proxy());
        setField(documentService, "agileAiKnowledgeMapper", knowledgeMapper.proxy());
    }

    // ==================== Chat: 基础 ====================

    @Test
    public void testClampMessageLimit() {
        assertEquals(50, AgileAiChatServiceImpl.clampMessageLimit(null));
        assertEquals(1, AgileAiChatServiceImpl.clampMessageLimit(-3));
        assertEquals(1, AgileAiChatServiceImpl.clampMessageLimit(0));
        assertEquals(1, AgileAiChatServiceImpl.clampMessageLimit(1));
        assertEquals(50, AgileAiChatServiceImpl.clampMessageLimit(50));
        assertEquals(200, AgileAiChatServiceImpl.clampMessageLimit(200));
        assertEquals(200, AgileAiChatServiceImpl.clampMessageLimit(201));
        assertEquals(200, AgileAiChatServiceImpl.clampMessageLimit(999));
    }

    @Test
    public void testSaveSession() {
        AgileAiChatSession session = chatService.saveSession("  My Chat  ");
        assertEquals("My Chat", session.getSessionTitle());
        assertEquals("u1", session.getCreateUser());
        assertEquals("u1", session.getUpdateUser());
        assertNotNull(session.getCreateTime());
        assertNotNull(session.getUpdateTime());
        assertEquals(1, chatSessionMapper.count("insert"));
        assertSame(session, chatSessionMapper.lastCall("insert").arg(0));

        assertEquals("会话标题不能为空！", expectValidate(() -> chatService.saveSession(null)));
        assertEquals("会话标题不能为空！", expectValidate(() -> chatService.saveSession("")));
        assertEquals("会话标题不能为空！", expectValidate(() -> chatService.saveSession("   ")));

        StringBuilder tooLong = new StringBuilder();
        for (int i = 0; i < 201; i++) {
            tooLong.append('a');
        }
        assertEquals("会话标题长度不能超过200个字符！", expectValidate(() -> chatService.saveSession(tooLong.toString())));
        // 200 字符边界可通过
        String exactly200 = tooLong.substring(0, 200);
        assertEquals(exactly200, chatService.saveSession(exactly200).getSessionTitle());

        // 插入失败抛框架异常
        chatSessionMapper.on("insert", args -> 0);
        AgileFrameException ex = expectThrows(AgileFrameException.class, () -> chatService.saveSession("Fail"));
        assertEquals("会话保存失败！", ex.getMessage());
    }

    @Test
    public void testUpdateSession() {
        AgileAiChatSession session = withCreateUser(withId(new AgileAiChatSession().setSessionTitle("Old"), "s1"), "u1");
        chatSessionMapper.on("selectById", args -> session);

        assertTrue(chatService.updateSession("s1", " New Title "));
        MethodCall updateCall = chatSessionMapper.lastCall("update");
        assertEquals(2, updateCall.argCount());
        assertNull(updateCall.arg(0));
        LambdaUpdateWrapper<AgileAiChatSession> wrapper = (LambdaUpdateWrapper<AgileAiChatSession>) updateCall.arg(1);
        assertTrue(wrapper.getSqlSet().contains("session_title"));
        assertTrue(wrapper.getSqlSet().contains("update_user"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("New Title"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("u1"));
        assertTrue(wrapper.getSqlSegment().contains("id"));

        // 标题校验先于归属校验
        chatSessionMapper.on("selectById", args -> null);
        assertEquals("会话标题不能为空！", expectValidate(() -> chatService.updateSession("missing", "   ")));
        // 会话不存在 / 归属校验
        assertEquals("会话不存在！", expectValidate(() -> chatService.updateSession("missing", "New")));
        assertEquals("会话不存在！", expectValidate(() -> chatService.updateSession(null, "New")));
        assertEquals("会话不存在！", expectValidate(() -> chatService.updateSession("   ", "New")));
        chatSessionMapper.on("selectById", args -> withCreateUser(withId(new AgileAiChatSession(), "s2"), "other"));
        assertEquals("无权操作该会话！", expectValidate(() -> chatService.updateSession("s2", "New")));

        // 更新影响 0 行返回 false
        chatSessionMapper.on("selectById", args -> session);
        chatSessionMapper.on("update", args -> 0);
        assertFalse(chatService.updateSession("s1", "New"));
    }

    @Test
    public void testDeleteSession() {
        final List<String> events = new ArrayList<>();
        chatSessionMapper.on("selectById", args -> withCreateUser(withId(new AgileAiChatSession(), "s1"), "u1"));
        chatMessageMapper.on("delete", args -> {
            events.add("message.delete");
            return 1;
        });
        chatSessionMapper.on("deleteById", args -> {
            events.add("session.deleteById");
            return 1;
        });
        assertTrue(chatService.deleteSession("s1"));
        assertEquals(Arrays.asList("message.delete", "session.deleteById"), events);
        assertTrue(((LambdaQueryWrapper<Object>) chatMessageMapper.lastCall("delete").arg(0))
                .getSqlSegment().contains("session_id"));
        assertEquals("s1", chatSessionMapper.lastCall("deleteById").arg(0));
    }

    @Test
    public void testSelectSessionList() {
        List<AgileAiChatSession> sessions = Collections.singletonList(withId(new AgileAiChatSession(), "s1"));
        chatSessionMapper.onReturn("selectList", sessions);
        List<AgileAiChatSession> result = chatService.selectSessionList();
        assertSame(sessions, result);
        LambdaQueryWrapper<AgileAiChatSession> wrapper = (LambdaQueryWrapper<AgileAiChatSession>)
                chatSessionMapper.lastCall("selectList").arg(0);
        assertTrue(wrapper.getSqlSegment().contains("create_user"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("u1"));

        chatSessionMapper.onReturn("selectList", null);
        assertTrue(chatService.selectSessionList().isEmpty());

        // 无用户上下文直接返回空列表，不查库
        int callCount = chatSessionMapper.count("selectList");
        clearUser();
        try {
            assertTrue(chatService.selectSessionList().isEmpty());
            assertEquals(callCount, chatSessionMapper.count("selectList"));
        } finally {
            putUser("u1");
        }
    }

    @Test
    public void testSelectMessageList() {
        chatSessionMapper.on("selectById", args -> withCreateUser(withId(new AgileAiChatSession(), "s1"), "u1"));
        AgileAiChatMessage m1 = withId(new AgileAiChatMessage(), "m1");
        AgileAiChatMessage m2 = withId(new AgileAiChatMessage(), "m2");
        AgileAiChatMessage m3 = withId(new AgileAiChatMessage(), "m3");
        chatMessageMapper.onReturn("selectList", Arrays.asList(m3, m2, m1));

        // 默认 limit=50，倒序结果翻转为升序
        List<AgileAiChatMessage> messages = chatService.selectMessageList(" s1 ", null, null);
        assertEquals(Arrays.asList(m1, m2, m3), messages);
        LambdaQueryWrapper<AgileAiChatMessage> wrapper = (LambdaQueryWrapper<AgileAiChatMessage>)
                chatMessageMapper.lastCall("selectList").arg(0);
        assertTrue(wrapper.getSqlSegment().contains("session_id"));
        assertTrue(wrapper.getSqlSegment().contains("LIMIT 50"));

        // limit 限制
        chatService.selectMessageList("s1", 999, null);
        assertTrue(((LambdaQueryWrapper<AgileAiChatMessage>) chatMessageMapper.lastCall("selectList").arg(0))
                .getSqlSegment().contains("LIMIT 200"));
        chatService.selectMessageList("s1", 0, null);
        assertTrue(((LambdaQueryWrapper<AgileAiChatMessage>) chatMessageMapper.lastCall("selectList").arg(0))
                .getSqlSegment().contains("LIMIT 1"));
        chatService.selectMessageList("s1", 50, null);
        assertTrue(((LambdaQueryWrapper<AgileAiChatMessage>) chatMessageMapper.lastCall("selectList").arg(0))
                .getSqlSegment().contains("LIMIT 50"));

        // 返回 null 时转空列表
        chatMessageMapper.onReturn("selectList", null);
        assertTrue(chatService.selectMessageList("s1", null, null).isEmpty());

        // 游标分页：createTime 非空
        Date cursorTime = new Date(1700000000000L);
        AgileAiChatMessage cursor = withCreateTime(withId(new AgileAiChatMessage().setSessionId("s1"), "m2"), cursorTime);
        chatMessageMapper.on("selectById", args -> "m2".equals(args[0]) ? cursor : null);
        chatMessageMapper.onReturn("selectList", Collections.singletonList(m1));
        assertEquals(Collections.singletonList(m1), chatService.selectMessageList("s1", 10, " m2 "));
        LambdaQueryWrapper<AgileAiChatMessage> cursorWrapper = (LambdaQueryWrapper<AgileAiChatMessage>)
                chatMessageMapper.lastCall("selectList").arg(0);
        String cursorSql = cursorWrapper.getSqlSegment();
        assertTrue(cursorSql.contains("create_time"));
        assertTrue(cursorSql.contains("id"));
        assertTrue(cursorWrapper.getParamNameValuePairs().containsValue(cursorTime));
        assertTrue(cursorWrapper.getParamNameValuePairs().containsValue("m2"));

        // 游标 createTime 为空时仅按 id 比较
        AgileAiChatMessage cursorNoTime = withId(new AgileAiChatMessage().setSessionId("s1"), "m1");
        chatMessageMapper.on("selectById", args -> "m1".equals(args[0]) ? cursorNoTime : null);
        chatService.selectMessageList("s1", 10, "m1");
        LambdaQueryWrapper<AgileAiChatMessage> idOnlyWrapper = (LambdaQueryWrapper<AgileAiChatMessage>)
                chatMessageMapper.lastCall("selectList").arg(0);
        String idOnlySql = idOnlyWrapper.getSqlSegment();
        int orderByIndex = idOnlySql.toUpperCase().indexOf("ORDER BY");
        String idOnlyCondition = orderByIndex >= 0 ? idOnlySql.substring(0, orderByIndex) : idOnlySql;
        assertFalse(idOnlyCondition.contains("create_time"));
        assertTrue(idOnlyWrapper.getParamNameValuePairs().containsValue("m1"));

        // 游标不存在 / 不属于该会话
        chatMessageMapper.on("selectById", args -> null);
        assertEquals("游标消息不存在！", expectValidate(() -> chatService.selectMessageList("s1", 10, "missing")));
        chatMessageMapper.on("selectById", args -> withId(new AgileAiChatMessage().setSessionId("s9"), "m9"));
        assertEquals("游标消息不存在！", expectValidate(() -> chatService.selectMessageList("s1", 10, "m9")));

        // 会话ID为空
        assertEquals("会话ID不能为空！", expectValidate(() -> chatService.selectMessageList(null, null, null)));
        assertEquals("会话ID不能为空！", expectValidate(() -> chatService.selectMessageList("", null, null)));
        assertEquals("会话ID不能为空！", expectValidate(() -> chatService.selectMessageList("   ", null, null)));
    }

    @Test
    public void testUpdateFeedback() {
        AgileAiChatMessage message = withId(new AgileAiChatMessage().setSessionId("s1"), "msg1");
        chatMessageMapper.on("selectById", args -> message);
        chatSessionMapper.on("selectById", args -> withCreateUser(withId(new AgileAiChatSession(), "s1"), "u1"));
        chatMessageMapper.on("update", args -> 1);

        assertTrue(chatService.updateFeedback("msg1", " LIKE "));
        MethodCall updateCall = chatMessageMapper.lastCall("update");
        assertEquals(2, updateCall.argCount());
        assertNull(updateCall.arg(0));
        LambdaUpdateWrapper<AgileAiChatMessage> wrapper = (LambdaUpdateWrapper<AgileAiChatMessage>) updateCall.arg(1);
        assertTrue(wrapper.getSqlSet().contains("feedback"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("like"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("u1"));
        assertTrue(wrapper.getSqlSegment().contains("id"));

        assertTrue(chatService.updateFeedback("msg1", " DISLIKE "));
        LambdaUpdateWrapper<AgileAiChatMessage> dislikeWrapper = (LambdaUpdateWrapper<AgileAiChatMessage>)
                chatMessageMapper.lastCall("update").arg(1);
        assertTrue(dislikeWrapper.getParamNameValuePairs().containsValue("dislike"));

        // 空白反馈归一为 null 清理
        assertTrue(chatService.updateFeedback("msg1", "   "));
        assertTrue(chatService.updateFeedback("msg1", null));

        // 非法反馈在查询消息前即抛出
        int selectBefore = chatMessageMapper.count("selectById");
        assertEquals("反馈类型非法！", expectValidate(() -> chatService.updateFeedback("msg1", "love")));
        assertEquals(selectBefore, chatMessageMapper.count("selectById"));

        // 消息不存在 / 无权操作
        chatMessageMapper.on("selectById", args -> null);
        assertEquals("消息不存在！", expectValidate(() -> chatService.updateFeedback("missing", "like")));
        int selectBeforeBlankId = chatMessageMapper.count("selectById");
        assertEquals("消息不存在！", expectValidate(() -> chatService.updateFeedback(null, "like")));
        assertEquals("消息不存在！", expectValidate(() -> chatService.updateFeedback("   ", "like")));
        assertEquals(selectBeforeBlankId, chatMessageMapper.count("selectById"));
        chatMessageMapper.on("selectById", args -> message);
        chatSessionMapper.on("selectById", args -> withCreateUser(withId(new AgileAiChatSession(), "s1"), "other"));
        assertEquals("无权操作该会话！", expectValidate(() -> chatService.updateFeedback("msg1", "like")));

        // 更新影响 0 行返回 false
        chatSessionMapper.on("selectById", args -> withCreateUser(withId(new AgileAiChatSession(), "s1"), "u1"));
        chatMessageMapper.on("update", args -> 0);
        assertFalse(chatService.updateFeedback("msg1", "like"));
    }

    @Test
    public void testDeleteMessage() {
        AgileAiChatMessage message = withId(new AgileAiChatMessage().setSessionId("s1"), "msg1");
        chatMessageMapper.on("selectById", args -> message);
        chatSessionMapper.on("selectById", args -> withCreateUser(withId(new AgileAiChatSession(), "s1"), "u1"));
        assertTrue(chatService.deleteMessage("msg1"));
        assertEquals("msg1", chatMessageMapper.lastCall("deleteById").arg(0));

        chatMessageMapper.on("selectById", args -> null);
        assertEquals("消息不存在！", expectValidate(() -> chatService.deleteMessage("missing")));
        int selectBeforeBlankId = chatMessageMapper.count("selectById");
        assertEquals("消息不存在！", expectValidate(() -> chatService.deleteMessage(null)));
        assertEquals("消息不存在！", expectValidate(() -> chatService.deleteMessage("   ")));
        assertEquals(selectBeforeBlankId, chatMessageMapper.count("selectById"));
        chatMessageMapper.on("selectById", args -> message);
        chatSessionMapper.on("selectById", args -> withCreateUser(withId(new AgileAiChatSession(), "s1"), "other"));
        assertEquals("无权操作该会话！", expectValidate(() -> chatService.deleteMessage("msg1")));
    }

    // ==================== Run ====================

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void testSelectRunPage() {
        final IPage<AgileAiWorkflowRun>[] captured = new IPage[1];
        AgileAiWorkflowRun r1 = withId(new AgileAiWorkflowRun().setWorkflowId("w1"), "r1");
        AgileAiWorkflowRun r2 = withId(new AgileAiWorkflowRun().setWorkflowId("w2"), "r2");
        AgileAiWorkflowRun r3 = withId(new AgileAiWorkflowRun().setWorkflowId("w1"), "r3");
        AgileAiWorkflowRun r4 = withId(new AgileAiWorkflowRun(), "r4");
        runMapper.on("selectPage", args -> {
            captured[0] = (IPage<AgileAiWorkflowRun>) args[0];
            captured[0].setRecords(new ArrayList<>(Arrays.asList(r1, r2, r3, r4)));
            return args[0];
        });
        List<AgileAiWorkflow> workflows = Arrays.asList(
                withId(new AgileAiWorkflow().setWorkflowName("WF One"), "w1"),
                withId(new AgileAiWorkflow().setWorkflowName("WF Two"), "w2"));
        workflowMapper.on("selectBatchIds", args -> workflows);

        AgilePageable<AgileAiWorkflowRun> pageable = new AgilePageable<>();
        pageable.setCurrentPage(2);
        pageable.setPageSize(500);
        Date start = new Date(1700000000000L);
        Date end = new Date(1700000100000L);
        pageable.setQueryCond(new AgileAiWorkflowRun()
                .setWorkflowId("w1")
                .setRunStatus("1")
                .setRunMode("manual")
                .setStartTime(start)
                .setEndTime(end));
        runService.selectRunPage(pageable);
        assertEquals(200L, captured[0].getSize());
        assertEquals(2L, captured[0].getCurrent());
        LambdaQueryWrapper<AgileAiWorkflowRun> wrapper = (LambdaQueryWrapper<AgileAiWorkflowRun>)
                runMapper.lastCall("selectPage").arg(1);
        String sql = wrapper.getSqlSegment();
        assertTrue(sql.contains("workflow_id"));
        assertTrue(sql.contains("run_status"));
        assertTrue(sql.contains("run_mode"));
        assertTrue(sql.contains("start_time"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(start));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(end));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("manual"));

        // 批量回填工作流名称（去重后查询 w1、w2）
        assertEquals(1, workflowMapper.count("selectBatchIds"));
        Collection<String> ids = (Collection<String>) workflowMapper.lastCall("selectBatchIds").arg(0);
        assertEquals(2, ids.size());
        assertTrue(ids.contains("w1"));
        assertTrue(ids.contains("w2"));
        assertEquals("WF One", r1.getWorkflowName());
        assertEquals("WF Two", r2.getWorkflowName());
        assertEquals("WF One", r3.getWorkflowName());
        assertNull(r4.getWorkflowName());

        // 无 workflowId 时不查询工作流名称
        int batchBefore = workflowMapper.count("selectBatchIds");
        runMapper.on("selectPage", args -> {
            captured[0] = (IPage<AgileAiWorkflowRun>) args[0];
            final List<AgileAiWorkflowRun> records = new ArrayList<>();
            records.add(withId(new AgileAiWorkflowRun(), "rx"));
            captured[0].setRecords(records);
            return args[0];
        });
        runService.selectRunPage(null);
        assertEquals(20L, captured[0].getSize());
        assertEquals(1L, captured[0].getCurrent());
        assertEquals(batchBefore, workflowMapper.count("selectBatchIds"));
        LambdaQueryWrapper<AgileAiWorkflowRun> emptyWrapper = (LambdaQueryWrapper<AgileAiWorkflowRun>)
                runMapper.lastCall("selectPage").arg(1);
        assertFalse(emptyWrapper.getSqlSegment().contains("workflow_id"));

        // 空记录不查询
        runMapper.on("selectPage", args -> {
            captured[0] = (IPage<AgileAiWorkflowRun>) args[0];
            captured[0].setRecords(new ArrayList<AgileAiWorkflowRun>());
            return args[0];
        });
        runService.selectRunPage(new AgilePageable<>());
        assertEquals(batchBefore, workflowMapper.count("selectBatchIds"));

        // 工作流查不到时名称为空
        runMapper.on("selectPage", args -> {
            captured[0] = (IPage<AgileAiWorkflowRun>) args[0];
            final List<AgileAiWorkflowRun> records = new ArrayList<>();
            records.add(withId(new AgileAiWorkflowRun().setWorkflowId("w9"), "r9"));
            captured[0].setRecords(records);
            return args[0];
        });
        workflowMapper.on("selectBatchIds", args -> null);
        runService.selectRunPage(new AgilePageable<>());
        assertNull(captured[0].getRecords().get(0).getWorkflowName());
    }

    @Test
    public void testSelectRunDetail() {
        runMapper.on("selectById", args -> withId(new AgileAiWorkflowRun().setWorkflowId("w1"), "r1"));
        workflowMapper.on("selectById", args -> withId(new AgileAiWorkflow().setWorkflowName("WF One"), "w1"));
        AgileAiWorkflowRun detail = runService.selectRunDetail("r1");
        assertEquals("WF One", detail.getWorkflowName());

        // workflowId 为空不查工作流
        int workflowCalls = workflowMapper.count("selectById");
        runMapper.on("selectById", args -> withId(new AgileAiWorkflowRun(), "r2"));
        AgileAiWorkflowRun noWorkflow = runService.selectRunDetail("r2");
        assertNull(noWorkflow.getWorkflowName());
        assertEquals(workflowCalls, workflowMapper.count("selectById"));

        // 工作流不存在名称保持为空
        runMapper.on("selectById", args -> withId(new AgileAiWorkflowRun().setWorkflowId("w9"), "r3"));
        workflowMapper.on("selectById", args -> null);
        assertNull(runService.selectRunDetail("r3").getWorkflowName());

        runMapper.on("selectById", args -> null);
        assertEquals("运行记录不存在！", expectValidate(() -> runService.selectRunDetail("missing")));
    }

    @Test
    public void testSelectRunNodes() {
        runMapper.on("selectById", args -> null);
        assertEquals("运行记录不存在！", expectValidate(() -> runService.selectRunNodes("missing")));

        runMapper.on("selectById", args -> withId(new AgileAiWorkflowRun(), "r1"));
        List<AgileAiWorkflowNodeRun> nodes = Collections.singletonList(withId(new AgileAiWorkflowNodeRun(), "n1"));
        nodeRunMapper.onReturn("selectList", nodes);
        assertSame(nodes, runService.selectRunNodes("r1"));
        LambdaQueryWrapper<AgileAiWorkflowNodeRun> wrapper = (LambdaQueryWrapper<AgileAiWorkflowNodeRun>)
                nodeRunMapper.lastCall("selectList").arg(0);
        assertTrue(wrapper.getSqlSegment().contains("run_id"));

        nodeRunMapper.onReturn("selectList", null);
        assertTrue(runService.selectRunNodes("r1").isEmpty());
    }

    // ==================== Document ====================

    private FakeMultipartFile validFile() {
        return new FakeMultipartFile("Report.PDF", new byte[]{1, 2, 3});
    }

    private void mockKnowledgeExists() {
        knowledgeMapper.on("selectById", args -> "kb1".equals(args[0]) ? withId(new AgileAiKnowledge(), "kb1") : null);
    }

    @Test
    public void testSaveUploadValidations() {
        // 文件为空
        assertEquals("上传文件不能为空！", expectValidate(() -> documentService.saveUpload(null, "kb1", null)));
        assertEquals("上传文件不能为空！", expectValidate(() -> documentService.saveUpload(
                new FakeMultipartFile("a.txt", new byte[0]), "kb1", null)));

        // 知识库ID为空
        assertEquals("知识库不能为空！", expectValidate(() -> documentService.saveUpload(validFile(), null, null)));
        assertEquals("知识库不能为空！", expectValidate(() -> documentService.saveUpload(validFile(), "  ", null)));

        // 知识库不存在
        knowledgeMapper.on("selectById", args -> null);
        assertEquals("知识库不存在！", expectValidate(() -> documentService.saveUpload(validFile(), " missing ", null)));

        mockKnowledgeExists();

        // 文件名非法
        assertEquals("文件名不能为空！", expectValidate(() -> documentService.saveUpload(
                new FakeMultipartFile(null, new byte[]{1}), "kb1", null)));
        assertEquals("文件名不能为空！", expectValidate(() -> documentService.saveUpload(
                new FakeMultipartFile("   ", new byte[]{1}), "kb1", null)));
        assertEquals("文件名不能为空！", expectValidate(() -> documentService.saveUpload(
                new FakeMultipartFile("/", new byte[]{1}), "kb1", null)));
        assertEquals("文件名不能为空！", expectValidate(() -> documentService.saveUpload(
                new FakeMultipartFile("path/to/", new byte[]{1}), "kb1", null)));

        // 扩展名非法
        assertEquals("仅支持 pdf、docx、txt、md 格式的文件！", expectValidate(() -> documentService.saveUpload(
                new FakeMultipartFile("a.exe", new byte[]{1}), "kb1", null)));
        assertEquals("仅支持 pdf、docx、txt、md 格式的文件！", expectValidate(() -> documentService.saveUpload(
                new FakeMultipartFile("README", new byte[]{1}), "kb1", null)));
        assertEquals("仅支持 pdf、docx、txt、md 格式的文件！", expectValidate(() -> documentService.saveUpload(
                new FakeMultipartFile("a.", new byte[]{1}), "kb1", null)));

        // 文件内容为空
        assertEquals("文件内容不能为空！", expectValidate(() -> documentService.saveUpload(
                new FakeMultipartFile("a.txt", new byte[0], 0, false), "kb1", null)));

        // 超过 50MB
        assertEquals("文件大小不能超过50MB！", expectValidate(() -> documentService.saveUpload(
                new FakeMultipartFile("a.txt", new byte[]{1}, 50L * 1024 * 1024 + 1, false), "kb1", null)));

        // 落盘失败
        documentService.storeResult = null;
        assertEquals("文件上传失败！", expectValidate(() -> documentService.saveUpload(validFile(), "kb1", null)));
        documentService.storeResult = "   ";
        assertEquals("文件上传失败！", expectValidate(() -> documentService.saveUpload(validFile(), "kb1", null)));
        assertEquals(0, documentMapper.count("insert"));
    }

    @Test
    public void testSaveUploadSuccess() {
        mockKnowledgeExists();
        documentService.storeResult = "/data/upload/abc.pdf";
        FakeMultipartFile file = new FakeMultipartFile("  C:\\docs\\Report.PDF  ", new byte[1024]);
        AgileAiDocument doc = documentService.saveUpload(file, " kb1 ", null);
        assertEquals("kb1", doc.getKnowledgeId());
        assertEquals("Report.PDF", doc.getDocumentName());
        assertEquals("Report.PDF", doc.getFileName());
        assertEquals("/data/upload/abc.pdf", doc.getFilePath());
        assertEquals(Long.valueOf(1024L), doc.getFileSize());
        assertEquals("pdf", doc.getFileType());
        assertEquals("pending", doc.getDocumentStatus());
        assertEquals(Integer.valueOf(0), doc.getChunkCount());
        assertEquals(Integer.valueOf(0), doc.getCharCount());
        assertEquals(1, documentMapper.count("insert"));
        assertSame(doc, documentMapper.lastCall("insert").arg(0));
        assertSame(file, documentService.storeCalls.get(0));

        // 自定义文档名 trim；超长文档名与文件名截断 200
        StringBuilder longName = new StringBuilder();
        for (int i = 0; i < 250; i++) {
            longName.append('n');
        }
        AgileAiDocument custom = documentService.saveUpload(
                new FakeMultipartFile(longName + ".md", new byte[]{1}), "kb1", "  My Doc  ");
        assertEquals("My Doc", custom.getDocumentName());
        assertEquals(200, custom.getFileName().length());
        assertEquals("md", custom.getFileType());

        AgileAiDocument longDocName = documentService.saveUpload(validFile(), "kb1", " " + longName + " ");
        assertEquals(200, longDocName.getDocumentName().length());
        assertEquals("Report.PDF", longDocName.getFileName());
    }

    @Test
    public void testSaveUploadCleansFileWhenInsertFails() throws Exception {
        mockKnowledgeExists();
        File tempFile = File.createTempFile("agile-ai-doc-test", ".txt");
        assertTrue(tempFile.exists());
        documentService.storeResult = tempFile.getAbsolutePath();

        documentMapper.on("insert", args -> 0);
        AgileFrameException ex = expectThrows(AgileFrameException.class,
                () -> documentService.saveUpload(validFile(), "kb1", null));
        assertEquals("文档保存失败！", ex.getMessage());
        assertFalse(tempFile.exists());

        // 运行时异常原样抛出并清理文件
        File tempFile2 = File.createTempFile("agile-ai-doc-test", ".txt");
        documentService.storeResult = tempFile2.getAbsolutePath();
        documentMapper.on("insert", args -> {
            throw new IllegalStateException("db error");
        });
        IllegalStateException runtimeEx = expectThrows(IllegalStateException.class,
                () -> documentService.saveUpload(validFile(), "kb1", null));
        assertEquals("db error", runtimeEx.getMessage());
        assertFalse(tempFile2.exists());
    }

    @Test
    public void testUpdateRetryAndSelectDetail() {
        documentMapper.on("selectById", args -> "d1".equals(args[0])
                ? withId(new AgileAiDocument().setDocumentStatus("fail"), "d1") : null);
        assertTrue(documentService.updateRetry("d1"));
        MethodCall updateCall = documentMapper.lastCall("update");
        assertEquals(2, updateCall.argCount());
        assertNull(updateCall.arg(0));
        LambdaUpdateWrapper<AgileAiDocument> wrapper = (LambdaUpdateWrapper<AgileAiDocument>) updateCall.arg(1);
        assertTrue(wrapper.getSqlSet().contains("document_status"));
        assertTrue(wrapper.getSqlSet().contains("error_msg"));
        assertTrue(wrapper.getSqlSegment().contains("document_status"));
        assertTrue(wrapper.getSqlSegment().contains("id"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("fail"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("pending"));

        assertEquals("文档不存在！", expectValidate(() -> documentService.updateRetry("missing")));

        AgileAiDocument detail = documentService.selectDetail("d1");
        assertEquals("d1", detail.getId());
        assertNull(documentService.selectDetail("missing"));
    }

    @Test
    public void testDeleteDocumentCascades() {
        final List<String> events = new ArrayList<>();
        chunkMapper.on("delete", args -> {
            events.add("chunk.delete");
            return 1;
        });
        documentMapper.on("deleteById", args -> {
            events.add("document.deleteById");
            return 1;
        });
        assertTrue(documentService.deleteModel("d1"));
        assertEquals(Arrays.asList("chunk.delete", "document.deleteById"), events);
        assertTrue(((LambdaQueryWrapper<Object>) chunkMapper.lastCall("delete").arg(0))
                .getSqlSegment().contains("document_id"));
        assertEquals("d1", documentMapper.lastCall("deleteById").arg(0));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void testSelectChunkPage() {
        assertEquals("文档ID不能为空！", expectValidate(() -> documentService.selectChunkPage(null)));
        AgilePageable<AgileAiDocumentChunk> noCond = new AgilePageable<>();
        assertEquals("文档ID不能为空！", expectValidate(() -> documentService.selectChunkPage(noCond)));
        AgilePageable<AgileAiDocumentChunk> blankCond = new AgilePageable<>();
        blankCond.setQueryCond(new AgileAiDocumentChunk().setDocumentId("  "));
        assertEquals("文档ID不能为空！", expectValidate(() -> documentService.selectChunkPage(blankCond)));

        documentMapper.on("selectById", args -> null);
        AgilePageable<AgileAiDocumentChunk> missingCond = new AgilePageable<>();
        missingCond.setQueryCond(new AgileAiDocumentChunk().setDocumentId(" d1 "));
        assertEquals("文档不存在！", expectValidate(() -> documentService.selectChunkPage(missingCond)));
        assertEquals("d1", documentMapper.lastCall("selectById").arg(0));

        documentMapper.on("selectById", args -> withId(new AgileAiDocument(), "d1"));
        final IPage<AgileAiDocumentChunk>[] captured = new IPage[1];
        chunkMapper.on("selectPage", args -> {
            captured[0] = (IPage<AgileAiDocumentChunk>) args[0];
            captured[0].setRecords(new ArrayList<>(Collections.singletonList(withId(new AgileAiDocumentChunk(), "c1"))));
            return args[0];
        });
        AgilePageable<AgileAiDocumentChunk> pageable = new AgilePageable<>();
        pageable.setCurrentPage(4);
        pageable.setPageSize(999);
        pageable.setQueryCond(new AgileAiDocumentChunk().setDocumentId("d1"));
        assertEquals(1, documentService.selectChunkPage(pageable).getRecords().size());
        assertEquals(200L, captured[0].getSize());
        assertEquals(4L, captured[0].getCurrent());
        LambdaQueryWrapper<AgileAiDocumentChunk> wrapper = (LambdaQueryWrapper<AgileAiDocumentChunk>)
                chunkMapper.lastCall("selectPage").arg(1);
        String sql = wrapper.getSqlSegment();
        assertTrue(sql.contains("document_id"));
        assertTrue(sql.contains("chunk_index"));
        assertTrue(sql.contains("id"));
    }
}
