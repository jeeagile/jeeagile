package com.jeeagile.ai.controller;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.jeeagile.ai.entity.AgileAiWorkflow;
import com.jeeagile.ai.entity.AgileAiWorkflowNodeRun;
import com.jeeagile.ai.entity.AgileAiWorkflowRun;
import com.jeeagile.ai.service.IAgileAiRunService;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.ai.vo.AgileAiSyncResultVo;
import com.jeeagile.ai.vo.AgileAiSyncToolVo;
import com.jeeagile.ai.vo.AgileAiWorkflowDraftVo;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.result.AgileResultCode;
import com.jeeagile.frame.page.AgilePage;
import com.jeeagile.frame.page.AgilePageable;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Proxy;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * AI 控制器自定义端点单元测试（基于动态代理 Stub 服务）
 */
public class AgileAiControllerTests {

    private static final class Invocation {
        private final String name;
        private final Object[] args;

        private Invocation(String name, Object[] args) {
            this.name = name;
            this.args = args == null ? new Object[0] : args;
        }

        private Object arg(int index) {
            return args[index];
        }

        private int argCount() {
            return args.length;
        }
    }

    private static final class Stub implements InvocationHandler {
        private final List<Invocation> calls = new ArrayList<Invocation>();
        private final Map<String, Object> returnValues = new HashMap<String, Object>();

        private Stub on(String methodName, Object value) {
            returnValues.put(methodName, value);
            return this;
        }

        private List<Invocation> calls(String methodName) {
            List<Invocation> matched = new ArrayList<Invocation>();
            for (Invocation call : calls) {
                if (call.name.equals(methodName)) {
                    matched.add(call);
                }
            }
            return matched;
        }

        private int count(String methodName) {
            return calls(methodName).size();
        }

        private Invocation lastCall(String methodName) {
            List<Invocation> matched = calls(methodName);
            assertFalse("未调用方法: " + methodName, matched.isEmpty());
            return matched.get(matched.size() - 1);
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String methodName = method.getName();
            if (method.getDeclaringClass() == Object.class) {
                if ("toString".equals(methodName)) {
                    return "StubProxy";
                }
                if ("hashCode".equals(methodName)) {
                    return System.identityHashCode(proxy);
                }
                if ("equals".equals(methodName)) {
                    return proxy == args[0];
                }
            }
            calls.add(new Invocation(methodName, args));
            if (returnValues.containsKey(methodName)) {
                return returnValues.get(methodName);
            }
            Class<?> returnType = method.getReturnType();
            if (returnType == boolean.class || returnType == Boolean.class) {
                return Boolean.FALSE;
            }
            if (returnType == int.class || returnType == Integer.class) {
                return Integer.valueOf(0);
            }
            if (returnType == long.class || returnType == Long.class) {
                return Long.valueOf(0L);
            }
            if (returnType == String.class) {
                return "";
            }
            if (List.class.isAssignableFrom(returnType)) {
                return new ArrayList<Object>();
            }
            return null;
        }
    }

    private void injectService(Object controller, Stub stub) throws Exception {
        Class<?> serviceInterface = resolveServiceInterface(controller.getClass());
        Object proxy = Proxy.newProxyInstance(serviceInterface.getClassLoader(),
                new Class<?>[]{serviceInterface}, stub);
        Field field = findField(controller.getClass(), "agileService");
        field.setAccessible(true);
        field.set(controller, proxy);
    }

    private static Class<?> resolveServiceInterface(Class<?> controllerClass) {
        Type type = controllerClass.getGenericSuperclass();
        assertTrue(controllerClass.getSimpleName() + " 应继承参数化基类", type instanceof ParameterizedType);
        return (Class<?>) ((ParameterizedType) type).getActualTypeArguments()[0];
    }

    private static Field findField(Class<?> clazz, String fieldName) throws NoSuchFieldException {
        Class<?> current = clazz;
        while (current != null) {
            try {
                return current.getDeclaredField(fieldName);
            } catch (NoSuchFieldException ex) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(fieldName);
    }

    @Test
    public void testSimpleOptionsControllers() throws Exception {
        List<AgileAiOptionVo> options = Collections.singletonList(
                new AgileAiOptionVo().setId("o1").setCode("c1").setName("N1").setStatus("1"));
        Class<?>[] controllerClasses = new Class<?>[]{
                AgileAiProviderController.class,
                AgileAiKnowledgeController.class,
                AgileAiAgentController.class,
                AgileAiToolController.class,
                AgileAiMcpServerController.class,
                AgileAiSkillController.class,
                AgileAiWorkflowController.class
        };
        for (Class<?> controllerClass : controllerClasses) {
            Object controller = controllerClass.getDeclaredConstructor().newInstance();
            Stub stub = new Stub();
            stub.on("selectOptions", options);
            injectService(controller, stub);

            Object result = controllerClass.getMethod("selectOptions").invoke(controller);
            assertTrue(controllerClass.getSimpleName() + " 应返回 AgileResult", result instanceof AgileResult);
            AgileResult<?> agileResult = (AgileResult<?>) result;
            assertEquals(controllerClass.getSimpleName(), AgileResultCode.SUCCESS.getCode(), agileResult.getCode());
            assertSame(controllerClass.getSimpleName(), options, agileResult.getData());
            assertEquals(controllerClass.getSimpleName(), 1, stub.count("selectOptions"));
            assertEquals(controllerClass.getSimpleName(), 0, stub.lastCall("selectOptions").argCount());
        }
    }

    @Test
    public void testModelSelectOptions() throws Exception {
        AgileAiModelController controller = new AgileAiModelController();
        Stub stub = new Stub();
        List<AgileAiOptionVo> options = Collections.singletonList(
                new AgileAiOptionVo().setId("m1").setCode("text-embedding-3-small").setName("Embedding").setType("embedding"));
        stub.on("selectOptions", options);
        injectService(controller, stub);

        AgileResult<?> byQuery = controller.selectOptions("embedding", null);
        assertEquals(AgileResultCode.SUCCESS.getCode(), byQuery.getCode());
        assertSame(options, byQuery.getData());
        assertEquals("embedding", stub.lastCall("selectOptions").arg(0));

        JSONObject body = new JSONObject();
        body.put("modelType", "rerank");
        AgileResult<?> byBody = controller.selectOptions(null, body);
        assertSame(options, byBody.getData());
        assertEquals("rerank", stub.lastCall("selectOptions").arg(0));

        // 空字符串 query 回退到 body 中的 modelType
        controller.selectOptions("", body);
        assertEquals("rerank", stub.lastCall("selectOptions").arg(0));

        // query 优先于 body
        controller.selectOptions("chat", body);
        assertEquals("chat", stub.lastCall("selectOptions").arg(0));

        // 空白字符串不是 empty，原样透传
        controller.selectOptions("   ", body);
        assertEquals("   ", stub.lastCall("selectOptions").arg(0));

        // 两者均为空
        controller.selectOptions(null, null);
        assertNull(stub.lastCall("selectOptions").arg(0));
        controller.selectOptions(null, new JSONObject());
        assertNull(stub.lastCall("selectOptions").arg(0));
    }

    @Test
    public void testModelSetDefault() throws Exception {
        AgileAiModelController controller = new AgileAiModelController();
        Stub stub = new Stub();
        stub.on("setDefault", Boolean.TRUE);
        injectService(controller, stub);

        AgileResult<String> ok = controller.setDefault("m1");
        assertEquals(AgileResultCode.SUCCESS.getCode(), ok.getCode());
        assertEquals("设置默认成功！", ok.getMessage());
        assertNull(ok.getData());
        assertEquals("m1", stub.lastCall("setDefault").arg(0));

        stub.on("setDefault", Boolean.FALSE);
        AgileResult<String> fail = controller.setDefault("m2");
        assertEquals(AgileResultCode.FAIL_OPS_UPDATE.getCode(), fail.getCode());
        assertEquals("设置默认失败！", fail.getMessage());
        assertNull(fail.getData());
        assertEquals("m2", stub.lastCall("setDefault").arg(0));
    }

    @Test
    public void testMcpServerSaveSyncTools() throws Exception {
        AgileAiMcpServerController controller = new AgileAiMcpServerController();
        Stub stub = new Stub();
        AgileAiSyncResultVo syncResult = new AgileAiSyncResultVo().setAdded(1).setUpdated(1).setDisabled(0);
        stub.on("saveSyncTools", syncResult);
        injectService(controller, stub);

        JSONObject schema = new JSONObject();
        schema.put("type", "object");
        JSONObject toolA = new JSONObject();
        toolA.put("name", "tool_a");
        toolA.put("description", "desc");
        toolA.put("inputSchema", schema);
        JSONObject toolB = new JSONObject();
        toolB.put("name", "tool_b");
        JSONArray toolArray = new JSONArray();
        toolArray.add(toolA);
        toolArray.add(toolB);
        JSONObject body = new JSONObject();
        body.put("tools", toolArray);

        AgileResult<AgileAiSyncResultVo> result = controller.saveSyncTools("s1", body);
        assertEquals(AgileResultCode.SUCCESS.getCode(), result.getCode());
        assertSame(syncResult, result.getData());
        Invocation call = stub.lastCall("saveSyncTools");
        assertEquals(2, call.argCount());
        assertEquals("s1", call.arg(0));
        @SuppressWarnings("unchecked")
        List<AgileAiSyncToolVo> tools = (List<AgileAiSyncToolVo>) call.arg(1);
        assertEquals(2, tools.size());
        assertEquals("tool_a", tools.get(0).getName());
        assertEquals("desc", tools.get(0).getDescription());
        Object schemaValue = tools.get(0).getInputSchema();
        assertNotNull(schemaValue);
        if (schemaValue instanceof Map) {
            assertEquals("object", ((Map<?, ?>) schemaValue).get("type"));
        } else if (schemaValue instanceof JSONObject) {
            assertEquals("object", ((JSONObject) schemaValue).getString("type"));
        } else {
            fail("inputSchema 类型异常: " + schemaValue.getClass());
        }
        assertEquals("tool_b", tools.get(1).getName());
        assertNull(tools.get(1).getDescription());
        assertNull(tools.get(1).getInputSchema());

        // body 为空或无 tools 字段时传递空列表
        controller.saveSyncTools("s2", null);
        Invocation nullBodyCall = stub.lastCall("saveSyncTools");
        assertEquals("s2", nullBodyCall.arg(0));
        assertTrue(((List<?>) nullBodyCall.arg(1)).isEmpty());

        controller.saveSyncTools("s3", new JSONObject());
        Invocation noToolsCall = stub.lastCall("saveSyncTools");
        assertEquals("s3", noToolsCall.arg(0));
        assertTrue(((List<?>) noToolsCall.arg(1)).isEmpty());
    }

    @Test
    public void testWorkflowSelectDraft() throws Exception {
        AgileAiWorkflowController controller = new AgileAiWorkflowController();
        Stub stub = new Stub();
        AgileAiWorkflow workflow = new AgileAiWorkflow();
        workflow.setId("w1");
        AgileAiWorkflowDraftVo draftVo = new AgileAiWorkflowDraftVo()
                .setWorkflow(workflow)
                .setDraftDefinition("{\"nodes\":[]}")
                .setDraftLayout("{\"zoom\":1}");
        stub.on("selectDraft", draftVo);
        injectService(controller, stub);

        AgileResult<AgileAiWorkflowDraftVo> result = controller.selectDraft("w1");
        assertEquals(AgileResultCode.SUCCESS.getCode(), result.getCode());
        assertSame(draftVo, result.getData());
        assertEquals("w1", stub.lastCall("selectDraft").arg(0));
        assertEquals(1, stub.count("selectDraft"));
    }

    @Test
    public void testWorkflowSaveDraft() throws Exception {
        AgileAiWorkflowController controller = new AgileAiWorkflowController();
        Stub stub = new Stub();
        stub.on("updateDraft", Boolean.TRUE);
        injectService(controller, stub);

        // 对象型 body 自动序列化为 JSON 文本
        JSONObject definition = new JSONObject();
        definition.put("nodes", new JSONArray());
        JSONObject layout = new JSONObject();
        layout.put("zoom", 1);
        JSONObject body = new JSONObject();
        body.put("draftDefinition", definition);
        body.put("draftLayout", layout);
        AgileResult<String> ok = controller.saveDraft("w1", body);
        assertEquals(AgileResultCode.SUCCESS.getCode(), ok.getCode());
        assertEquals("工作流草稿保存成功！", ok.getMessage());
        assertNull(ok.getData());
        Invocation call = stub.lastCall("updateDraft");
        assertEquals(3, call.argCount());
        assertEquals("w1", call.arg(0));
        assertTrue(((String) call.arg(1)).contains("nodes"));
        assertTrue(((String) call.arg(2)).contains("zoom"));

        // 字符串原样透传
        JSONObject textBody = new JSONObject();
        textBody.put("draftDefinition", "yaml: test");
        textBody.put("draftLayout", "{\"x\":1}");
        controller.saveDraft("w2", textBody);
        call = stub.lastCall("updateDraft");
        assertEquals("w2", call.arg(0));
        assertEquals("yaml: test", call.arg(1));
        assertEquals("{\"x\":1}", call.arg(2));

        // null body
        controller.saveDraft("w3", null);
        call = stub.lastCall("updateDraft");
        assertEquals("w3", call.arg(0));
        assertNull(call.arg(1));
        assertNull(call.arg(2));

        // 字段值为 null
        JSONObject nullValueBody = new JSONObject();
        nullValueBody.put("draftDefinition", null);
        controller.saveDraft("w4", nullValueBody);
        call = stub.lastCall("updateDraft");
        assertNull(call.arg(1));
        assertNull(call.arg(2));

        // 更新失败
        stub.on("updateDraft", Boolean.FALSE);
        AgileResult<String> fail = controller.saveDraft("w5", textBody);
        assertEquals(AgileResultCode.FAIL_OPS_UPDATE.getCode(), fail.getCode());
        assertEquals("工作流草稿保存失败！", fail.getMessage());
        assertNull(fail.getData());
    }

    @Test
    public void testWorkflowSaveLayout() throws Exception {
        AgileAiWorkflowController controller = new AgileAiWorkflowController();
        Stub stub = new Stub();
        stub.on("updateLayout", Boolean.TRUE);
        injectService(controller, stub);

        JSONObject layout = new JSONObject();
        layout.put("a", 1);
        JSONObject body = new JSONObject();
        body.put("layout", layout);
        body.put("draftLayout", "{\"x\":1}");
        AgileResult<String> ok = controller.saveLayout("w1", body);
        assertEquals(AgileResultCode.SUCCESS.getCode(), ok.getCode());
        assertEquals("工作流布局保存成功！", ok.getMessage());
        assertNull(ok.getData());
        Invocation call = stub.lastCall("updateLayout");
        assertEquals(2, call.argCount());
        assertEquals("w1", call.arg(0));
        assertTrue(((String) call.arg(1)).contains("a"));
        assertFalse(((String) call.arg(1)).contains("\"x\""));

        // 兼容 draftLayout 字段
        JSONObject fallbackBody = new JSONObject();
        fallbackBody.put("draftLayout", "{\"x\":1}");
        controller.saveLayout("w2", fallbackBody);
        call = stub.lastCall("updateLayout");
        assertEquals("w2", call.arg(0));
        assertEquals("{\"x\":1}", call.arg(1));

        // null body
        controller.saveLayout("w3", null);
        call = stub.lastCall("updateLayout");
        assertEquals("w3", call.arg(0));
        assertNull(call.arg(1));

        // 更新失败
        stub.on("updateLayout", Boolean.FALSE);
        AgileResult<String> fail = controller.saveLayout("w4", fallbackBody);
        assertEquals(AgileResultCode.FAIL_OPS_UPDATE.getCode(), fail.getCode());
        assertEquals("工作流布局保存失败！", fail.getMessage());
        assertNull(fail.getData());
    }

    @Test
    public void testWorkflowRelease() throws Exception {
        AgileAiWorkflowController controller = new AgileAiWorkflowController();
        Stub stub = new Stub();
        AgileAiWorkflow released = new AgileAiWorkflow().setReleaseVersion(2).setWorkflowStatus("1");
        released.setId("w1");
        stub.on("updateRelease", released);
        injectService(controller, stub);

        AgileResult<AgileAiWorkflow> result = controller.release("w1");
        assertEquals(AgileResultCode.SUCCESS.getCode(), result.getCode());
        assertSame(released, result.getData());
        assertEquals("w1", stub.lastCall("updateRelease").arg(0));
        assertEquals(1, stub.count("updateRelease"));
    }

    @Test
    public void testRunControllerEndpoints() throws Exception {
        AgileAiRunController controller = new AgileAiRunController();
        Stub stub = new Stub();
        Object proxy = Proxy.newProxyInstance(IAgileAiRunService.class.getClassLoader(),
                new Class<?>[]{IAgileAiRunService.class}, stub);
        Field field = findField(AgileAiRunController.class, "agileAiRunService");
        field.setAccessible(true);
        field.set(controller, proxy);

        AgilePageable<AgileAiWorkflowRun> pageable = new AgilePageable<>();
        AgilePage<AgileAiWorkflowRun> runPage = new AgilePage<>();
        stub.on("selectRunPage", runPage);
        AgileResult<AgilePage<AgileAiWorkflowRun>> pageResult = controller.selectRunPage(pageable);
        assertEquals(AgileResultCode.SUCCESS.getCode(), pageResult.getCode());
        assertSame(runPage, pageResult.getData());
        assertEquals(1, stub.lastCall("selectRunPage").argCount());
        assertSame(pageable, stub.lastCall("selectRunPage").arg(0));

        AgileAiWorkflowRun run = new AgileAiWorkflowRun().setRunStatus("success").setWorkflowName("示例流程");
        run.setId("r1");
        stub.on("selectRunDetail", run);
        AgileResult<AgileAiWorkflowRun> detailResult = controller.selectRunDetail("r1");
        assertEquals(AgileResultCode.SUCCESS.getCode(), detailResult.getCode());
        assertSame(run, detailResult.getData());
        assertEquals("r1", stub.lastCall("selectRunDetail").arg(0));
        assertEquals(1, stub.count("selectRunDetail"));

        List<AgileAiWorkflowNodeRun> nodeRuns = Collections.singletonList(
                new AgileAiWorkflowNodeRun().setRunId("r1").setNodeId("start").setNodeStatus("success"));
        stub.on("selectRunNodes", nodeRuns);
        AgileResult<List<AgileAiWorkflowNodeRun>> nodesResult = controller.selectRunNodes("r1");
        assertEquals(AgileResultCode.SUCCESS.getCode(), nodesResult.getCode());
        assertSame(nodeRuns, nodesResult.getData());
        assertEquals("r1", stub.lastCall("selectRunNodes").arg(0));
        assertEquals(1, stub.count("selectRunNodes"));
    }
}
