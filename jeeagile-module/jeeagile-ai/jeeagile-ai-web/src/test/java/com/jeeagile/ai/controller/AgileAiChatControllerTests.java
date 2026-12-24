package com.jeeagile.ai.controller;

import com.alibaba.fastjson.JSONObject;
import com.jeeagile.ai.entity.AgileAiChatMessage;
import com.jeeagile.ai.entity.AgileAiChatSession;
import com.jeeagile.ai.service.IAgileAiChatService;
import com.jeeagile.core.constants.AgileOperateType;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.result.AgileResultCode;
import com.jeeagile.core.security.annotation.AgilePermissionsPrefix;
import com.jeeagile.core.security.annotation.AgileRequiresPermissions;
import com.jeeagile.frame.annotation.AgileDemo;
import com.jeeagile.frame.annotation.AgileLogger;
import com.jeeagile.frame.controller.AgileBaseController;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.junit.Test;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * AgileAiChatController 注解规范与端点行为单元测试（基于动态代理 Stub 服务）
 */
public class AgileAiChatControllerTests {
    private static final String PERMISSION_CODE = "ai:chat:page";

    private static final class Call {
        private final String name;
        private final Object[] args;

        private Call(String name, Object[] args) {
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
        private final List<Call> calls = new ArrayList<Call>();
        private final Map<String, Object> returnValues = new HashMap<String, Object>();

        private Stub on(String methodName, Object value) {
            returnValues.put(methodName, value);
            return this;
        }

        private Call last(String methodName) {
            for (int i = calls.size() - 1; i >= 0; i--) {
                if (calls.get(i).name.equals(methodName)) {
                    return calls.get(i);
                }
            }
            throw new AssertionError("未调用方法: " + methodName);
        }

        private int count(String methodName) {
            int total = 0;
            for (Call call : calls) {
                if (call.name.equals(methodName)) {
                    total++;
                }
            }
            return total;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String methodName = method.getName();
            if (method.getDeclaringClass() == Object.class) {
                if ("toString".equals(methodName)) {
                    return "ChatStubProxy";
                }
                if ("hashCode".equals(methodName)) {
                    return System.identityHashCode(proxy);
                }
                if ("equals".equals(methodName)) {
                    return proxy == args[0];
                }
            }
            calls.add(new Call(methodName, args));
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
            if (List.class.isAssignableFrom(returnType)) {
                return new ArrayList<Object>();
            }
            return null;
        }
    }

    private AgileAiChatController newController(Stub stub) throws Exception {
        AgileAiChatController controller = new AgileAiChatController();
        IAgileAiChatService proxy = (IAgileAiChatService) Proxy.newProxyInstance(
                IAgileAiChatService.class.getClassLoader(),
                new Class<?>[]{IAgileAiChatService.class}, stub);
        Field field = AgileAiChatController.class.getDeclaredField("agileAiChatService");
        field.setAccessible(true);
        field.set(controller, proxy);
        return controller;
    }

    private <A extends Annotation> A findParamAnnotation(Method method, int index, Class<A> annotationType) {
        Annotation[] annotations = method.getParameterAnnotations()[index];
        for (Annotation annotation : annotations) {
            if (annotationType.isInstance(annotation)) {
                return annotationType.cast(annotation);
            }
        }
        return null;
    }

    private void assertEndpoint(String methodName, RequestMethod expectedHttp, String expectedPath,
                                String expectedType, boolean demo, Class<?>... paramTypes) throws Exception {
        Method method = AgileAiChatController.class.getMethod(methodName, paramTypes);
        AgileRequiresPermissions permission = method.getAnnotation(AgileRequiresPermissions.class);
        assertNotNull(methodName + " 缺少 @AgileRequiresPermissions", permission);
        assertArrayEquals(methodName + " 权限码应为 " + PERMISSION_CODE,
                new String[]{PERMISSION_CODE}, permission.value());

        AgileLogger logger = method.getAnnotation(AgileLogger.class);
        assertNotNull(methodName + " 缺少 @AgileLogger", logger);
        assertEquals(methodName + " 日志类型", expectedType, logger.type());
        assertFalse(methodName + " notes 不能为空", logger.notes().trim().isEmpty());

        ApiOperation operation = method.getAnnotation(ApiOperation.class);
        assertNotNull(methodName + " 缺少 @ApiOperation", operation);
        assertFalse(methodName + " @ApiOperation value 不能为空", operation.value().trim().isEmpty());

        if (demo) {
            assertNotNull(methodName + " 写端点应标注 @AgileDemo", method.getAnnotation(AgileDemo.class));
        } else {
            assertNull(methodName + " 读端点不应标注 @AgileDemo", method.getAnnotation(AgileDemo.class));
        }

        RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
        assertNotNull(methodName + " 缺少请求映射", mapping);
        assertTrue(methodName + " 路径应为 " + expectedPath, Arrays.asList(mapping.path()).contains(expectedPath));
        assertEquals(methodName + " HTTP 方法数量", 1, mapping.method().length);
        assertEquals(methodName + " HTTP 方法应为 " + expectedHttp,
                expectedHttp, mapping.method()[0]);
    }

    @Test
    public void testControllerAnnotationsAndNoStreamEndpoint() {
        Class<?> controllerClass = AgileAiChatController.class;
        assertTrue(controllerClass.isAnnotationPresent(RestController.class));
        assertEquals(AgileBaseController.class, controllerClass.getSuperclass());
        assertNull("普通控制器不应标注 @AgilePermissionsPrefix",
                controllerClass.getAnnotation(AgilePermissionsPrefix.class));

        RequestMapping classMapping = controllerClass.getAnnotation(RequestMapping.class);
        assertNotNull(classMapping);
        assertTrue(Arrays.asList(classMapping.value()).contains("/ai/chat"));

        AgileLogger classLogger = controllerClass.getAnnotation(AgileLogger.class);
        assertNotNull(classLogger);
        assertFalse(classLogger.value().trim().isEmpty());

        Api api = controllerClass.getAnnotation(Api.class);
        assertNotNull(api);
        assertFalse(api.value().trim().isEmpty());

        int publicMethodCount = 0;
        for (Method method : controllerClass.getDeclaredMethods()) {
            if (!Modifier.isPublic(method.getModifiers())) {
                continue;
            }
            publicMethodCount++;
            assertFalse("Java 控制面不提供流式接口: " + method.getName(),
                    method.getName().toLowerCase().contains("stream"));
            RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
            assertNotNull(method.getName() + " 缺少请求映射", mapping);
            for (String path : mapping.path()) {
                assertFalse("Java 控制面不提供流式路径: " + path, path.toLowerCase().contains("stream"));
            }
        }
        assertEquals("应仅提供 7 个会话/消息管理端点", 7, publicMethodCount);
    }

    @Test
    public void testSessionEndpointsAnnotations() throws Exception {
        assertEndpoint("selectSessionList", RequestMethod.GET, "/session/list",
                AgileOperateType.SELECT, false);
        assertEndpoint("addSession", RequestMethod.POST, "/session/add",
                AgileOperateType.ADD, true, JSONObject.class);
        assertEndpoint("renameSession", RequestMethod.POST, "/session/rename",
                AgileOperateType.UPDATE, true, JSONObject.class);
        assertEndpoint("deleteSession", RequestMethod.POST, "/session/delete",
                AgileOperateType.DELETE, true, JSONObject.class);

        Method add = AgileAiChatController.class.getMethod("addSession", JSONObject.class);
        RequestBody addBody = findParamAnnotation(add, 0, RequestBody.class);
        assertNotNull(addBody);
        assertFalse("请求体应允许为空（由服务校验）", addBody.required());
        Method rename = AgileAiChatController.class.getMethod("renameSession", JSONObject.class);
        assertNotNull(findParamAnnotation(rename, 0, RequestBody.class));
        Method delete = AgileAiChatController.class.getMethod("deleteSession", JSONObject.class);
        assertNotNull(findParamAnnotation(delete, 0, RequestBody.class));
    }

    @Test
    public void testMessageEndpointsAnnotations() throws Exception {
        assertEndpoint("selectMessageList", RequestMethod.GET, "/message/list",
                AgileOperateType.SELECT, false, String.class, Integer.class, String.class);
        assertEndpoint("feedbackMessage", RequestMethod.POST, "/message/feedback",
                AgileOperateType.UPDATE, true, JSONObject.class);
        assertEndpoint("deleteMessage", RequestMethod.POST, "/message/delete",
                AgileOperateType.DELETE, true, JSONObject.class);

        Method messageList = AgileAiChatController.class.getMethod("selectMessageList",
                String.class, Integer.class, String.class);
        RequestParam sessionId = findParamAnnotation(messageList, 0, RequestParam.class);
        assertNotNull("第 0 个参数缺少 @RequestParam", sessionId);
        assertEquals("sessionId", sessionId.value());
        assertTrue(sessionId.required());
        RequestParam limit = findParamAnnotation(messageList, 1, RequestParam.class);
        assertNotNull("第 1 个参数缺少 @RequestParam", limit);
        assertEquals("limit", limit.value());
        assertFalse(limit.required());
        RequestParam beforeId = findParamAnnotation(messageList, 2, RequestParam.class);
        assertNotNull("第 2 个参数缺少 @RequestParam", beforeId);
        assertEquals("beforeId", beforeId.value());
        assertFalse(beforeId.required());

        Method feedback = AgileAiChatController.class.getMethod("feedbackMessage", JSONObject.class);
        RequestBody feedbackBody = findParamAnnotation(feedback, 0, RequestBody.class);
        assertNotNull(feedbackBody);
        assertFalse(feedbackBody.required());
        Method delete = AgileAiChatController.class.getMethod("deleteMessage", JSONObject.class);
        assertNotNull(findParamAnnotation(delete, 0, RequestBody.class));
    }

    @Test
    public void testSessionEndpointsBehavior() throws Exception {
        Stub stub = new Stub();
        AgileAiChatController controller = newController(stub);

        List<AgileAiChatSession> sessions = Collections.singletonList(
                new AgileAiChatSession().setSessionTitle("会话一"));
        stub.on("selectSessionList", sessions);
        AgileResult<List<AgileAiChatSession>> listResult = controller.selectSessionList();
        assertEquals(AgileResultCode.SUCCESS.getCode(), listResult.getCode());
        assertSame(sessions, listResult.getData());
        assertEquals(0, stub.last("selectSessionList").argCount());

        AgileAiChatSession created = new AgileAiChatSession().setSessionTitle("新会话");
        created.setId("s-new");
        stub.on("saveSession", created);
        JSONObject addBody = new JSONObject();
        addBody.put("sessionTitle", "新会话");
        AgileResult<AgileAiChatSession> addResult = controller.addSession(addBody);
        assertEquals(AgileResultCode.SUCCESS.getCode(), addResult.getCode());
        assertSame(created, addResult.getData());
        assertEquals("新会话", stub.last("saveSession").arg(0));
        controller.addSession(null);
        assertNull(stub.last("saveSession").arg(0));

        stub.on("updateSession", Boolean.TRUE);
        JSONObject renameBody = new JSONObject();
        renameBody.put("id", "s1");
        renameBody.put("sessionTitle", "改名");
        AgileResult<String> renameOk = controller.renameSession(renameBody);
        assertEquals(AgileResultCode.SUCCESS.getCode(), renameOk.getCode());
        assertEquals("会话重命名成功！", renameOk.getMessage());
        assertEquals("s1", stub.last("updateSession").arg(0));
        assertEquals("改名", stub.last("updateSession").arg(1));

        stub.on("updateSession", Boolean.FALSE);
        AgileResult<String> renameFail = controller.renameSession(renameBody);
        assertEquals(AgileResultCode.FAIL_OPS_UPDATE.getCode(), renameFail.getCode());
        assertEquals("会话重命名失败！", renameFail.getMessage());
        controller.renameSession(null);
        assertNull(stub.last("updateSession").arg(0));
        assertNull(stub.last("updateSession").arg(1));

        stub.on("deleteSession", Boolean.TRUE);
        JSONObject deleteBody = new JSONObject();
        deleteBody.put("id", "s1");
        AgileResult<String> deleteOk = controller.deleteSession(deleteBody);
        assertEquals(AgileResultCode.SUCCESS.getCode(), deleteOk.getCode());
        assertEquals("会话删除成功！", deleteOk.getMessage());
        assertEquals("s1", stub.last("deleteSession").arg(0));
        controller.deleteSession(null);
        assertNull(stub.last("deleteSession").arg(0));

        stub.on("deleteSession", Boolean.FALSE);
        AgileResult<String> deleteFail = controller.deleteSession(deleteBody);
        assertEquals(AgileResultCode.FAIL_OPS_DELETE.getCode(), deleteFail.getCode());
        assertEquals("会话删除失败！", deleteFail.getMessage());
    }

    @Test
    public void testMessageEndpointsBehavior() throws Exception {
        Stub stub = new Stub();
        AgileAiChatController controller = newController(stub);

        List<AgileAiChatMessage> messages = Collections.singletonList(
                new AgileAiChatMessage().setMessageContent("回答"));
        stub.on("selectMessageList", messages);
        AgileResult<List<AgileAiChatMessage>> listResult = controller.selectMessageList("s1", 50, "m0");
        assertEquals(AgileResultCode.SUCCESS.getCode(), listResult.getCode());
        assertSame(messages, listResult.getData());
        Call listCall = stub.last("selectMessageList");
        assertEquals(3, listCall.argCount());
        assertEquals("s1", listCall.arg(0));
        assertEquals(Integer.valueOf(50), listCall.arg(1));
        assertEquals("m0", listCall.arg(2));

        stub.on("updateFeedback", Boolean.TRUE);
        JSONObject feedbackBody = new JSONObject();
        feedbackBody.put("id", "m1");
        feedbackBody.put("feedback", "like");
        AgileResult<String> feedbackOk = controller.feedbackMessage(feedbackBody);
        assertEquals(AgileResultCode.SUCCESS.getCode(), feedbackOk.getCode());
        assertEquals("消息反馈成功！", feedbackOk.getMessage());
        assertEquals("m1", stub.last("updateFeedback").arg(0));
        assertEquals("like", stub.last("updateFeedback").arg(1));

        JSONObject clearFeedbackBody = new JSONObject();
        clearFeedbackBody.put("id", "m1");
        controller.feedbackMessage(clearFeedbackBody);
        assertNull(stub.last("updateFeedback").arg(1));
        controller.feedbackMessage(null);
        assertNull(stub.last("updateFeedback").arg(0));
        assertNull(stub.last("updateFeedback").arg(1));

        stub.on("updateFeedback", Boolean.FALSE);
        AgileResult<String> feedbackFail = controller.feedbackMessage(feedbackBody);
        assertEquals(AgileResultCode.FAIL_OPS_UPDATE.getCode(), feedbackFail.getCode());
        assertEquals("消息反馈失败！", feedbackFail.getMessage());

        stub.on("deleteMessage", Boolean.TRUE);
        JSONObject deleteBody = new JSONObject();
        deleteBody.put("id", "m1");
        AgileResult<String> deleteOk = controller.deleteMessage(deleteBody);
        assertEquals(AgileResultCode.SUCCESS.getCode(), deleteOk.getCode());
        assertEquals("消息删除成功！", deleteOk.getMessage());
        assertEquals("m1", stub.last("deleteMessage").arg(0));
        controller.deleteMessage(null);
        assertNull(stub.last("deleteMessage").arg(0));

        stub.on("deleteMessage", Boolean.FALSE);
        AgileResult<String> deleteFail = controller.deleteMessage(deleteBody);
        assertEquals(AgileResultCode.FAIL_OPS_DELETE.getCode(), deleteFail.getCode());
        assertEquals("消息删除失败！", deleteFail.getMessage());
        assertEquals(8, stub.count("selectMessageList") + stub.count("updateFeedback")
                + stub.count("deleteMessage"));
    }
}
