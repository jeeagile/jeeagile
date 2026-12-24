package com.jeeagile.ai.controller;

import com.alibaba.fastjson.JSONObject;
import com.jeeagile.ai.config.AgileAiProperties;
import com.jeeagile.ai.result.AgileAiResultCode;
import com.jeeagile.ai.service.IAgileAiInternalSystemService;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.properties.AgileProtocolProperties;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.security.user.AgileBaseUser;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * AgileAiInternalSystemController 内部只读系统接口单元测试（内部令牌 1102、租户/用户上下文透传与清理、body 解析、demo 配置白名单）
 */
@SuppressWarnings("unchecked")
public class AgileAiInternalSystemTests {
    private static final String INTERNAL_TOKEN = "internal-system-test-token";
    private static final String DEMO_PROPERTIES_PATH = "jeeagile-module/jeeagile-demo/jeeagile-demo-web/src/main/resources/application-demo.properties";

    private AgileAiProperties properties;
    private StubInternalSystemService stub;
    private AgileAiInternalSystemController controller;

    @Before
    public void setUp() throws Exception {
        // 初始化 AgileSecurityContext 静态协议配置（LOCAL 模式，无 Spring 容器时回退 userThreadLocal）
        Constructor<AgileSecurityContext> constructor = AgileSecurityContext.class.getDeclaredConstructor(AgileProtocolProperties.class);
        constructor.setAccessible(true);
        constructor.newInstance(new AgileProtocolProperties());
        AgileSecurityContext.removeUser();
        AgileSecurityContext.removeTenant();
        AgileSecurityContext.removeDisableTenant();

        properties = new AgileAiProperties();
        properties.setCryptoSecret("internal-system-test-crypto-secret");
        properties.setInternalToken(INTERNAL_TOKEN);

        stub = new StubInternalSystemService();
        controller = new AgileAiInternalSystemController();
        setField(controller, "agileAiProperties", properties);
        setField(controller, "agileService", stub);
    }

    @After
    public void tearDown() {
        AgileSecurityContext.removeUser();
        AgileSecurityContext.removeTenant();
        AgileSecurityContext.removeDisableTenant();
    }

    // ==================== 内部令牌校验 ====================

    @Test
    public void testInvalidOrMissingInternalTokenReturns1102() {
        for (String badToken : new String[]{null, "", "wrong-token", INTERNAL_TOKEN + "x"}) {
            stub.reset();
            JSONObject body = new JSONObject();
            AgileResult<Map<String, Object>> result = controller.selectOnlineSummary(badToken, "tid-1", "u-1", body);
            assertEquals("1102", result.getCode());
            assertNotEquals("1002", result.getCode());
            assertEquals(AgileAiResultCode.INTERNAL_TOKEN_INVALID.getMessage(), result.getMessage());
            assertNull(result.getData());

            assertEquals("1102", controller.selectOnlineList(badToken, "tid-1", "u-1", body).getCode());
            assertEquals("1102", controller.selectUserSearch(badToken, "tid-1", "u-1", body).getCode());
            assertEquals("1102", controller.selectDeptList(badToken, "tid-1", "u-1", body).getCode());
            assertEquals("1102", controller.selectRoleList(badToken, "tid-1", "u-1", body).getCode());
            assertEquals("1102", controller.selectDictLookup(badToken, "tid-1", "u-1", body).getCode());
            assertEquals("非法令牌不应调用服务", 0, stub.callCount());
            assertNull("非法令牌不应设置租户上下文", AgileSecurityContext.getTenantId());
            assertNull("非法令牌不应设置用户上下文", AgileSecurityContext.getUserData());
        }
    }

    @Test
    public void testBlankConfiguredTokenNeverPasses() {
        properties.setInternalToken("");
        assertEquals("1102", controller.selectOnlineSummary(null, null, null, null).getCode());
        assertEquals("1102", controller.selectDeptList("", null, null, null).getCode());
        assertEquals("1102", controller.selectDictLookup("  ", null, null, null).getCode());
        assertEquals(0, stub.callCount());
    }

    // ==================== 上下文透传与清理 ====================

    @Test
    public void testValidTokenPassesHeadersAndCleansContext() {
        JSONObject body = new JSONObject();
        body.put("userName", "alice");
        body.put("limit", 10);
        stub.reset();

        AgileResult<Map<String, Object>> result = controller.selectOnlineSummary(INTERNAL_TOKEN, "tid-acme", "u-100", body);
        assertEquals("0000", result.getCode());
        assertEquals("selectOnlineSummary", result.getData().get("marker"));
        assertEquals("selectOnlineSummary", stub.lastMethod);
        assertEquals("tid-acme", stub.capturedTenantId);
        assertEquals("u-100", stub.capturedUserId);
        assertEquals("内部接口虚拟用户名必须非空，避免数据权限拦截器空指针", "ai_internal", stub.capturedUserName);
        assertTrue("内部只读系统查询应放行数据权限过滤", stub.capturedSuperAdmin);
        assertNull("调用后租户上下文必须清理", AgileSecurityContext.getTenantId());
        assertNull("调用后用户上下文必须清理", AgileSecurityContext.getUserData());
        assertNull(AgileSecurityContext.getUserId());

        stub.reset();
        assertEquals("0000", controller.selectOnlineList(INTERNAL_TOKEN, "tid-acme", "u-100", body).getCode());
        assertEquals("selectOnlineList", stub.lastMethod);
        assertEquals("tid-acme", stub.capturedTenantId);
        assertEquals("u-100", stub.capturedUserId);
        assertNull(AgileSecurityContext.getTenantId());
        assertNull(AgileSecurityContext.getUserData());

        stub.reset();
        assertEquals("0000", controller.selectUserSearch(INTERNAL_TOKEN, "tid-acme", "u-100", body).getCode());
        assertEquals("selectUserSearch", stub.lastMethod);
        assertNull(AgileSecurityContext.getTenantId());
        assertNull(AgileSecurityContext.getUserData());

        stub.reset();
        assertEquals("0000", controller.selectDeptList(INTERNAL_TOKEN, "tid-acme", "u-100", body).getCode());
        assertEquals("selectDeptList", stub.lastMethod);
        assertNull(AgileSecurityContext.getTenantId());
        assertNull(AgileSecurityContext.getUserData());

        stub.reset();
        assertEquals("0000", controller.selectRoleList(INTERNAL_TOKEN, "tid-acme", "u-100", body).getCode());
        assertEquals("selectRoleList", stub.lastMethod);
        assertNull(AgileSecurityContext.getTenantId());
        assertNull(AgileSecurityContext.getUserData());

        stub.reset();
        assertEquals("0000", controller.selectDictLookup(INTERNAL_TOKEN, "tid-acme", "u-100", body).getCode());
        assertEquals("selectDictLookup", stub.lastMethod);
        assertNull(AgileSecurityContext.getTenantId());
        assertNull(AgileSecurityContext.getUserData());
    }

    @Test
    public void testDefaultTenantFallbackAndHeaderTrim() {
        controller.selectDeptList(INTERNAL_TOKEN, null, null, new JSONObject());
        assertEquals("jeeagile", stub.capturedTenantId);
        assertEquals("", stub.capturedUserId);

        controller.selectDeptList(INTERNAL_TOKEN, "   ", "   ", new JSONObject());
        assertEquals("jeeagile", stub.capturedTenantId);
        assertEquals("", stub.capturedUserId);

        controller.selectDeptList(INTERNAL_TOKEN, " tid-x ", " u-9 ", new JSONObject());
        assertEquals("tid-x", stub.capturedTenantId);
        assertEquals("u-9", stub.capturedUserId);
        assertNull(AgileSecurityContext.getTenantId());
        assertNull(AgileSecurityContext.getUserData());
    }

    @Test
    public void testContextCleanedWhenServiceThrowsRuntimeException() {
        stub.throwRuntimeException = true;
        try {
            controller.selectOnlineSummary(INTERNAL_TOKEN, "tid-x", "u-x", new JSONObject());
            fail("服务异常应向上抛出");
        } catch (IllegalStateException ex) {
            assertEquals("stub failure", ex.getMessage());
        }
        assertNull("异常后租户上下文必须清理", AgileSecurityContext.getTenantId());
        assertNull("异常后用户上下文必须清理", AgileSecurityContext.getUserData());
        assertNull(AgileSecurityContext.getUserId());
    }

    @Test
    public void testContextCleanedWhenServiceThrowsValidateException() {
        stub.throwRuntimeException = true;
        stub.runtimeException = new AgileValidateException("字典类型不合法！");
        JSONObject body = new JSONObject();
        body.put("dictType", "bad type");
        try {
            controller.selectDictLookup(INTERNAL_TOKEN, "tid-x", "u-x", body);
            fail("校验异常应向上抛出");
        } catch (AgileValidateException ex) {
            assertEquals("字典类型不合法！", ex.getMessage());
            assertEquals("3003", ex.getAgileResultCode().getCode());
        }
        assertNull(AgileSecurityContext.getTenantId());
        assertNull(AgileSecurityContext.getUserData());
    }

    // ==================== body 解析 ====================

    @Test
    public void testOnlineListParsesUserNameAndLimit() {
        JSONObject body = new JSONObject();
        body.put("userName", "  alice ");
        body.put("limit", 10);
        AgileResult<Map<String, Object>> result = controller.selectOnlineList(INTERNAL_TOKEN, "t", "u", body);
        assertEquals("0000", result.getCode());
        assertEquals("selectOnlineList", stub.lastMethod);
        assertEquals("  alice ", stub.lastArgs[0]);
        assertEquals(Integer.valueOf(10), stub.lastArgs[1]);

        body = new JSONObject();
        body.put("userName", "bob");
        body.put("limit", "25");
        controller.selectOnlineList(INTERNAL_TOKEN, "t", "u", body);
        assertEquals("bob", stub.lastArgs[0]);
        assertEquals(Integer.valueOf(25), stub.lastArgs[1]);

        controller.selectOnlineList(INTERNAL_TOKEN, "t", "u", null);
        assertNull(stub.lastArgs[0]);
        assertNull(stub.lastArgs[1]);

        JSONObject invalidLimit = new JSONObject();
        invalidLimit.put("limit", "abc");
        controller.selectOnlineList(INTERNAL_TOKEN, "t", "u", invalidLimit);
        assertNull(stub.lastArgs[1]);

        invalidLimit.put("limit", Boolean.TRUE);
        controller.selectOnlineList(INTERNAL_TOKEN, "t", "u", invalidLimit);
        assertNull(stub.lastArgs[1]);

        JSONObject invalidLimitArray = new JSONObject();
        invalidLimitArray.put("limit", new ArrayList<Object>());
        controller.selectOnlineList(INTERNAL_TOKEN, "t", "u", invalidLimitArray);
        assertNull(stub.lastArgs[1]);

        JSONObject hugeLimit = new JSONObject();
        hugeLimit.put("limit", 9999999999L);
        controller.selectOnlineList(INTERNAL_TOKEN, "t", "u", hugeLimit);
        assertEquals(Integer.valueOf(Integer.MAX_VALUE), stub.lastArgs[1]);

        JSONObject negativeLimit = new JSONObject();
        negativeLimit.put("limit", -5);
        controller.selectOnlineList(INTERNAL_TOKEN, "t", "u", negativeLimit);
        assertEquals(Integer.valueOf(-5), stub.lastArgs[1]);

        JSONObject objectUserName = new JSONObject();
        objectUserName.put("userName", new JSONObject());
        controller.selectOnlineList(INTERNAL_TOKEN, "t", "u", objectUserName);
        assertNull(stub.lastArgs[0]);
    }

    @Test
    public void testUserSearchParsesKeywordAndLimit() {
        JSONObject body = new JSONObject();
        body.put("keyword", "ali");
        body.put("limit", 5);
        AgileResult<Map<String, Object>> result = controller.selectUserSearch(INTERNAL_TOKEN, "t", "u", body);
        assertEquals("0000", result.getCode());
        assertEquals("selectUserSearch", stub.lastMethod);
        assertEquals("ali", stub.lastArgs[0]);
        assertEquals(Integer.valueOf(5), stub.lastArgs[1]);

        body = new JSONObject();
        body.put("keyword", "bob");
        body.put("limit", "7");
        controller.selectUserSearch(INTERNAL_TOKEN, "t", "u", body);
        assertEquals("bob", stub.lastArgs[0]);
        assertEquals(Integer.valueOf(7), stub.lastArgs[1]);

        controller.selectUserSearch(INTERNAL_TOKEN, "t", "u", null);
        assertNull(stub.lastArgs[0]);
        assertNull(stub.lastArgs[1]);
    }

    @Test
    public void testDictLookupParsesDictType() {
        JSONObject body = new JSONObject();
        body.put("dictType", "sys_user_sex");
        AgileResult<Map<String, Object>> result = controller.selectDictLookup(INTERNAL_TOKEN, "t", "u", body);
        assertEquals("0000", result.getCode());
        assertEquals("selectDictLookup", stub.lastMethod);
        assertEquals("sys_user_sex", stub.lastArgs[0]);

        controller.selectDictLookup(INTERNAL_TOKEN, "t", "u", null);
        assertNull(stub.lastArgs[0]);
        assertNull(AgileSecurityContext.getTenantId());
    }

    // ==================== demo 配置白名单 ====================

    @Test
    public void testDemoPropertiesAnonUrlOnlyInternal() throws Exception {
        File file = locateDemoProperties();
        Properties properties = new Properties();
        InputStreamReader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8);
        try {
            properties.load(reader);
        } finally {
            reader.close();
        }
        String anonUrl = properties.getProperty("agile.security.anon-url");
        assertNotNull("application-demo.properties 缺少 agile.security.anon-url", anonUrl);
        assertEquals("/ai/internal/**", anonUrl.trim());
        assertFalse(anonUrl.contains(","));
        assertFalse(anonUrl.contains(";"));

        int anonUrlLineCount = 0;
        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));
        try {
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.startsWith("agile.security.anon-url")) {
                    anonUrlLineCount++;
                }
            }
        } finally {
            bufferedReader.close();
        }
        assertEquals("仅允许配置一条 anon-url 放行规则", 1, anonUrlLineCount);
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

    /**
     * 内部系统服务 Stub：记录调用参数与调用瞬时的安全上下文
     */
    private static final class StubInternalSystemService implements IAgileAiInternalSystemService {
        private final List<String> calledMethods = new ArrayList<>();
        private String lastMethod;
        private Object[] lastArgs = new Object[0];
        private String capturedTenantId;
        private String capturedUserId;
        private String capturedUserName;
        private boolean capturedSuperAdmin;
        private boolean throwRuntimeException;
        private RuntimeException runtimeException;

        private void reset() {
            calledMethods.clear();
            lastMethod = null;
            lastArgs = new Object[0];
            capturedTenantId = null;
            capturedUserId = null;
            capturedUserName = null;
            capturedSuperAdmin = false;
            throwRuntimeException = false;
            runtimeException = null;
        }

        private int callCount() {
            return calledMethods.size();
        }

        private Map<String, Object> record(String methodName, Object... args) {
            calledMethods.add(methodName);
            lastMethod = methodName;
            lastArgs = args;
            capturedTenantId = AgileSecurityContext.getTenantId();
            capturedUserId = AgileSecurityContext.getUserId();
            AgileBaseUser currentUser = AgileSecurityContext.getUserData();
            capturedUserName = currentUser == null ? null : currentUser.getUserName();
            capturedSuperAdmin = currentUser != null && currentUser.isSuperAdmin();
            if (throwRuntimeException) {
                if (runtimeException != null) {
                    throw runtimeException;
                }
                throw new IllegalStateException("stub failure");
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("marker", methodName);
            return result;
        }

        @Override
        public Map<String, Object> selectOnlineSummary() {
            return record("selectOnlineSummary");
        }

        @Override
        public Map<String, Object> selectOnlineList(String userName, Integer limit) {
            return record("selectOnlineList", userName, limit);
        }

        @Override
        public Map<String, Object> selectUserSearch(String keyword, Integer limit) {
            return record("selectUserSearch", keyword, limit);
        }

        @Override
        public Map<String, Object> selectDeptList() {
            return record("selectDeptList");
        }

        @Override
        public Map<String, Object> selectRoleList() {
            return record("selectRoleList");
        }

        @Override
        public Map<String, Object> selectDictLookup(String dictType) {
            return record("selectDictLookup", dictType);
        }
    }
}
