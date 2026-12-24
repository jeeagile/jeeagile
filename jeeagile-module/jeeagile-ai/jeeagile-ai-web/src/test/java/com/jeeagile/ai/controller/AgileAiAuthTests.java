package com.jeeagile.ai.controller;

import com.jeeagile.ai.config.AgileAiProperties;
import com.jeeagile.ai.result.AgileAiResultCode;
import com.jeeagile.ai.vo.AgileAiAuthUserVo;
import com.jeeagile.core.exception.AgileAuthException;
import com.jeeagile.core.protocol.properties.AgileProtocolProperties;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.security.user.AgileBaseUser;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * AgileAiAuthController 鉴权桥单元测试（verify 的 tenantId 回退顺序、permissions/superAdmin 组装、内部 token 1102）
 */
public class AgileAiAuthTests {
    private static final String INTERNAL_TOKEN = "verify-test-internal-token";

    private AgileAiProperties properties;
    private AgileAiAuthController controller;

    @Before
    public void setUp() throws Exception {
        // 初始化 AgileSecurityContext 静态协议配置（LOCAL 模式，无 Spring 容器时回退 userThreadLocal）
        Constructor<AgileSecurityContext> constructor = AgileSecurityContext.class.getDeclaredConstructor(AgileProtocolProperties.class);
        constructor.setAccessible(true);
        constructor.newInstance(new AgileProtocolProperties());
        AgileSecurityContext.removeUser();
        AgileSecurityContext.removeTenant();

        properties = new AgileAiProperties();
        properties.setCryptoSecret("verify-test-crypto-secret");
        properties.setInternalToken(INTERNAL_TOKEN);

        controller = new AgileAiAuthController();
        Field field = AgileAiAuthController.class.getDeclaredField("agileAiProperties");
        field.setAccessible(true);
        field.set(controller, properties);
    }

    @After
    public void tearDown() {
        AgileSecurityContext.removeUser();
        AgileSecurityContext.removeTenant();
    }

    private AgileBaseUser newUser(String userId, String userName) {
        AgileBaseUser user = new AgileBaseUser() {
        };
        user.setUserId(userId);
        user.setUserName(userName);
        return user;
    }

    @Test
    public void testInvalidInternalTokenReturns1102() {
        AgileResult<AgileAiAuthUserVo> result = controller.verify("wrong-internal-token");
        assertEquals("1102", result.getCode());
        assertNotEquals("1002", result.getCode());
        assertEquals(AgileAiResultCode.INTERNAL_TOKEN_INVALID.getMessage(), result.getMessage());
        assertEquals("AI服务内部鉴权失败", result.getMessage());
    }

    @Test
    public void testMissingInternalTokenReturns1102BeforeLoginCheck() {
        AgileResult<AgileAiAuthUserVo> result = controller.verify(null);
        assertEquals("1102", result.getCode());
    }

    @Test
    public void testVerifyWithoutLoginThrows1001() {
        try {
            controller.verify(INTERNAL_TOKEN);
            fail("未登录用户 verify 应返回 1001");
        } catch (AgileAuthException ex) {
            assertEquals("1001", ex.getAgileResultCode().getCode());
        }
    }

    @Test
    public void testVerifyBlankUserIdThrows1001() {
        AgileBaseUser user = newUser("", "alice");
        AgileSecurityContext.putUserData(user);
        try {
            controller.verify(INTERNAL_TOKEN);
            fail("用户ID为空应返回 1001");
        } catch (AgileAuthException ex) {
            assertEquals("1001", ex.getAgileResultCode().getCode());
        }
    }

    @Test
    public void testTenantIdFallbackOrder() {
        AgileBaseUser user = newUser("u1", "alice");
        user.setTenantId("tenant-from-user");
        AgileSecurityContext.putUserData(user);
        AgileSecurityContext.putTenantId("tenant-from-context");
        AgileResult<AgileAiAuthUserVo> result = controller.verify(INTERNAL_TOKEN);
        assertEquals("0000", result.getCode());
        assertEquals("tenant-from-user", result.getData().getTenantId());

        // userData.tenantId 为空 → 回退 AgileSecurityContext.getTenantId()
        user.setTenantId("");
        result = controller.verify(INTERNAL_TOKEN);
        assertEquals("tenant-from-context", result.getData().getTenantId());

        // 均为空 → 回退 AgileTenantUtil.getDefaultTenant()（默认 jeeagile）
        user.setTenantId(null);
        AgileSecurityContext.removeTenant();
        result = controller.verify(INTERNAL_TOKEN);
        assertEquals("jeeagile", result.getData().getTenantId());
    }

    @Test
    public void testNormalUserPermissionsAndRolesAssembled() {
        AgileBaseUser user = newUser("10086", "alice");
        user.setTenantId("tid-acme");
        user.setTenantCode("acme");
        user.setTenantName("Acme 租户");
        user.setUserPermList(Arrays.asList("ai:chat:page", "ai:model:page"));
        user.setUserRoleList(Collections.singletonList("common"));
        AgileSecurityContext.putUserData(user);

        AgileResult<AgileAiAuthUserVo> result = controller.verify(INTERNAL_TOKEN);
        assertEquals("0000", result.getCode());
        assertNotNull(result.getData());
        AgileAiAuthUserVo vo = result.getData();
        assertEquals("10086", vo.getUserId());
        assertEquals("alice", vo.getUserName());
        assertEquals("tid-acme", vo.getTenantId());
        assertEquals("acme", vo.getTenantCode());
        assertEquals("Acme 租户", vo.getTenantName());
        assertFalse(vo.isSuperAdmin());
        assertEquals(Arrays.asList("ai:chat:page", "ai:model:page"), vo.getPermissions());
        assertEquals(Collections.singletonList("common"), vo.getRoles());
    }

    @Test
    public void testNullPermissionAndRoleListsBecomeEmpty() {
        AgileBaseUser user = newUser("10087", "bob");
        AgileSecurityContext.putUserData(user);
        AgileResult<AgileAiAuthUserVo> result = controller.verify(INTERNAL_TOKEN);
        assertEquals("0000", result.getCode());
        assertNotNull(result.getData().getPermissions());
        assertTrue(result.getData().getPermissions().isEmpty());
        assertNotNull(result.getData().getRoles());
        assertTrue(result.getData().getRoles().isEmpty());
        assertFalse(result.getData().isSuperAdmin());
    }

    @Test
    public void testSuperAdminByIdZeroGetsAllPermissions() {
        AgileBaseUser user = newUser("0", "root");
        user.setTenantId("jeeagile");
        user.setUserPermList(Collections.singletonList("ai:chat:page"));
        user.setUserRoleList(Collections.singletonList("admin"));
        AgileSecurityContext.putUserData(user);

        AgileResult<AgileAiAuthUserVo> result = controller.verify(INTERNAL_TOKEN);
        AgileAiAuthUserVo vo = result.getData();
        assertTrue(vo.isSuperAdmin());
        assertEquals(Collections.singletonList("*:*:*"), vo.getPermissions());
        assertEquals(Collections.singletonList("admin"), vo.getRoles());
    }

    @Test
    public void testSuperAdminByUserNameGetsAllPermissions() {
        AgileBaseUser user = newUser("1", "admin");
        AgileSecurityContext.putUserData(user);

        AgileResult<AgileAiAuthUserVo> result = controller.verify(INTERNAL_TOKEN);
        assertTrue(result.getData().isSuperAdmin());
        assertEquals(Collections.singletonList("*:*:*"), result.getData().getPermissions());
    }

    @Test
    public void testTenantAdminGetsAllPermissions() {
        AgileBaseUser user = newUser("2", "acme");
        user.setTenantId("tid-acme");
        user.setTenantCode("acme");
        user.setUserPermList(Collections.singletonList("ai:chat:page"));
        user.setUserRoleList(Collections.singletonList("admin"));
        AgileSecurityContext.putUserData(user);

        AgileResult<AgileAiAuthUserVo> result = controller.verify(INTERNAL_TOKEN);
        AgileAiAuthUserVo vo = result.getData();
        assertTrue(vo.isSuperAdmin());
        assertEquals(Collections.singletonList("*:*:*"), vo.getPermissions());
        assertEquals(Collections.singletonList("admin"), vo.getRoles());
    }
}
