package com.jeeagile.ai.controller;

import com.alibaba.fastjson.JSONObject;
import com.jeeagile.ai.config.AgileAiProperties;
import com.jeeagile.ai.result.AgileAiResultCode;
import com.jeeagile.ai.service.IAgileAiInternalActionService;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.properties.AgileProtocolProperties;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.security.user.AgileBaseUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * AgileAiInternalActionController 内部受控写接口单元测试（令牌 1102/开关 1103/上下文透传清理/白名单注解约束/demo 开关配置）
 */
@SuppressWarnings("unchecked")
public class AgileAiInternalActionTests {
    private static final String INTERNAL_TOKEN = "internal-action-test-token";
    private static final String DEMO_PROPERTIES_PATH = "jeeagile-module/jeeagile-demo/jeeagile-demo-web/src/main/resources/application-demo.properties";

    private AgileAiProperties properties;
    private StubActionService stub;
    private AgileAiInternalActionController controller;

    @Before
    public void setUp() throws Exception {
        Constructor<AgileSecurityContext> constructor = AgileSecurityContext.class.getDeclaredConstructor(AgileProtocolProperties.class);
        constructor.setAccessible(true);
        constructor.newInstance(new AgileProtocolProperties());
        AgileSecurityContext.removeUser();
        AgileSecurityContext.removeTenant();
        AgileSecurityContext.removeDisableTenant();

        properties = new AgileAiProperties();
        properties.setCryptoSecret("internal-action-test-crypto-secret");
        properties.setInternalToken(INTERNAL_TOKEN);
        properties.setInternalActionEnabled(true);

        stub = new StubActionService();
        controller = new AgileAiInternalActionController();
        setField(controller, "agileAiProperties", properties);
        setField(controller, "agileService", stub);
    }

    @After
    public void tearDown() {
        AgileSecurityContext.removeUser();
        AgileSecurityContext.removeTenant();
        AgileSecurityContext.removeDisableTenant();
    }

    // ==================== 令牌与开关 ====================

    @Test
    public void testInvalidTokenReturns1102ForAllActions() {
        for (String badToken : new String[]{null, "", "wrong-token", INTERNAL_TOKEN + "x"}) {
            stub.reset();
            JSONObject body = new JSONObject();
            assertEquals("1102", controller.createUser(badToken, "tid-1", "u-1", body).getCode());
            assertEquals("1102", controller.createDept(badToken, "tid-1", "u-1", body).getCode());
            assertEquals("1102", controller.createRole(badToken, "tid-1", "u-1", body).getCode());
            assertEquals(0, stub.callCount());
            assertNull(AgileSecurityContext.getTenantId());
            assertNull(AgileSecurityContext.getUserData());
        }
    }

    @Test
    public void testDisabledSwitchReturns1103() {
        properties.setInternalActionEnabled(false);
        JSONObject body = new JSONObject();
        AgileResult<Map<String, Object>> result = controller.createUser(INTERNAL_TOKEN, "tid-1", "u-1", body);
        assertEquals("1103", result.getCode());
        assertEquals(AgileAiResultCode.INTERNAL_ACTION_DISABLED.getMessage(), result.getMessage());
        assertEquals("1103", controller.createDept(INTERNAL_TOKEN, "tid-1", "u-1", body).getCode());
        assertEquals("1103", controller.createRole(INTERNAL_TOKEN, "tid-1", "u-1", body).getCode());
        assertEquals("开关关闭不得调用服务", 0, stub.callCount());
        assertNull(AgileSecurityContext.getTenantId());
        assertNull(AgileSecurityContext.getUserData());
    }

    @Test
    public void testDefaultSwitchIsOff() {
        AgileAiProperties fresh = new AgileAiProperties();
        assertFalse("内部写接口默认必须关闭", fresh.isInternalActionEnabled());
    }

    // ==================== 上下文透传与清理 ====================

    @Test
    public void testValidCallPassesContextAndCleansUp() {
        JSONObject body = new JSONObject();
        body.put("userName", "alice");
        AgileResult<Map<String, Object>> result = controller.createUser(INTERNAL_TOKEN, "tid-acme", "u-100", body);
        assertEquals("0000", result.getCode());
        assertEquals("createUser", stub.lastMethod);
        assertEquals("tid-acme", stub.capturedTenantId);
        assertEquals("u-100", stub.capturedUserId);
        assertEquals("ai_internal", stub.capturedUserName);
        assertTrue(stub.capturedSuperAdmin);
        assertEquals("alice", stub.lastBody.get("userName"));
        assertNull(AgileSecurityContext.getTenantId());
        assertNull(AgileSecurityContext.getUserData());
        assertNull(AgileSecurityContext.getUserId());

        stub.reset();
        assertEquals("0000", controller.createDept(INTERNAL_TOKEN, "tid-acme", "u-100", body).getCode());
        assertEquals("createDept", stub.lastMethod);

        stub.reset();
        assertEquals("0000", controller.createRole(INTERNAL_TOKEN, "tid-acme", "u-100", body).getCode());
        assertEquals("createRole", stub.lastMethod);
    }

    @Test
    public void testDefaultTenantFallbackAndTrim() {
        controller.createUser(INTERNAL_TOKEN, null, null, null);
        assertEquals("jeeagile", stub.capturedTenantId);
        assertEquals("", stub.capturedUserId);
        assertNotNull(stub.lastBody);

        controller.createUser(INTERNAL_TOKEN, " tid-x ", " u-9 ", new JSONObject());
        assertEquals("tid-x", stub.capturedTenantId);
        assertEquals("u-9", stub.capturedUserId);
        assertNull(AgileSecurityContext.getTenantId());
    }

    @Test
    public void testContextCleanedWhenServiceThrows() {
        stub.throwValidate = true;
        JSONObject body = new JSONObject();
        try {
            controller.createUser(INTERNAL_TOKEN, "tid-x", "u-x", body);
            fail("校验异常应向上抛出");
        } catch (AgileValidateException ex) {
            assertEquals("用户名不能为空！", ex.getMessage());
        }
        assertNull(AgileSecurityContext.getTenantId());
        assertNull(AgileSecurityContext.getUserData());
    }

    // ==================== 白名单注解约束 ====================

    @Test
    public void testActionControllerWhitelistAnnotations() throws Exception {
        Class<?> controllerClass = AgileAiInternalActionController.class;
        assertTrue(controllerClass.isAnnotationPresent(RestController.class));
        assertNotNull(controllerClass.getAnnotation(Api.class));
        RequestMapping classMapping = controllerClass.getAnnotation(RequestMapping.class);
        assertNotNull(classMapping);
        assertTrue(Arrays.asList(classMapping.value()).contains("/ai/internal/action"));

        Set<String> mappedPaths = new HashSet<>();
        for (Method method : controllerClass.getDeclaredMethods()) {
            if (!Modifier.isPublic(method.getModifiers())) {
                continue;
            }
            String label = controllerClass.getSimpleName() + "." + method.getName();
            assertNotNull(label + " 缺少 @ApiOperation", method.getAnnotation(ApiOperation.class));
            PostMapping postMapping = method.getAnnotation(PostMapping.class);
            assertNotNull(label + " 必须为 POST", postMapping);
            assertEquals(1, postMapping.value().length);
            mappedPaths.add(postMapping.value()[0]);
            for (int index = 0; index < 4; index++) {
                Annotation[] annotations = method.getParameterAnnotations()[index];
                RequestHeader header = null;
                RequestBody requestBody = null;
                for (Annotation annotation : annotations) {
                    if (annotation instanceof RequestHeader) {
                        header = (RequestHeader) annotation;
                    }
                    if (annotation instanceof RequestBody) {
                        requestBody = (RequestBody) annotation;
                    }
                }
                if (index < 3) {
                    assertNotNull(label + " 第 " + index + " 个参数缺少内部头 @RequestHeader", header);
                    assertFalse(header.required());
                } else {
                    assertNotNull(label + " 缺少 @RequestBody", requestBody);
                    assertFalse(requestBody.required());
                }
            }
        }
        assertEquals(new HashSet<>(Arrays.asList("/user/add", "/dept/add", "/role/add")), mappedPaths);
    }

    @Test
    public void testDemoPropertiesEnableInternalAction() throws Exception {
        File file = locateDemoProperties();
        Properties properties = new Properties();
        InputStreamReader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8);
        try {
            properties.load(reader);
        } finally {
            reader.close();
        }
        assertEquals("true", properties.getProperty("agile.ai.internal-action-enabled"));
    }

    // ==================== 辅助 ====================

    private File locateDemoProperties() {
        File directory = new File(System.getProperty("user.dir"));
        for (int depth = 0; depth < 8 && directory != null; depth++) {
            File candidate = new File(directory, DEMO_PROPERTIES_PATH);
            if (candidate.isFile()) {
                return candidate;
            }
            File moduleRelative = new File(directory,
                    "jeeagile-demo/jeeagile-demo-web/src/main/resources/application-demo.properties");
            if (moduleRelative.isFile()) {
                return moduleRelative;
            }
            directory = directory.getParentFile();
        }
        throw new AssertionError("未找到 application-demo.properties（user.dir=" + System.getProperty("user.dir") + "）");
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static final class StubActionService implements IAgileAiInternalActionService {
        private final List<String> calledMethods = new ArrayList<>();
        private String lastMethod;
        private Map<String, Object> lastBody;
        private String capturedTenantId;
        private String capturedUserId;
        private String capturedUserName;
        private boolean capturedSuperAdmin;
        private boolean throwValidate;

        private void reset() {
            calledMethods.clear();
            lastMethod = null;
            lastBody = null;
            capturedTenantId = null;
            capturedUserId = null;
            capturedUserName = null;
            capturedSuperAdmin = false;
            throwValidate = false;
        }

        private int callCount() {
            return calledMethods.size();
        }

        private Map<String, Object> record(String methodName, Map<String, Object> body) {
            calledMethods.add(methodName);
            lastMethod = methodName;
            lastBody = body == null ? new LinkedHashMap<>() : new LinkedHashMap<>(body);
            capturedTenantId = AgileSecurityContext.getTenantId();
            capturedUserId = AgileSecurityContext.getUserId();
            AgileBaseUser currentUser = AgileSecurityContext.getUserData();
            capturedUserName = currentUser == null ? null : currentUser.getUserName();
            capturedSuperAdmin = currentUser != null && currentUser.isSuperAdmin();
            if (throwValidate) {
                throw new AgileValidateException("用户名不能为空！");
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", "new-" + methodName);
            return result;
        }

        @Override
        public Map<String, Object> createUser(Map<String, Object> payload) {
            return record("createUser", payload);
        }

        @Override
        public Map<String, Object> createDept(Map<String, Object> payload) {
            return record("createDept", payload);
        }

        @Override
        public Map<String, Object> createRole(Map<String, Object> payload) {
            return record("createRole", payload);
        }
    }
}
