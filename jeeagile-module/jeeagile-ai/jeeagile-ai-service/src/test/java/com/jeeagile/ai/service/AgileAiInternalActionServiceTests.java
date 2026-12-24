package com.jeeagile.ai.service;

import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.frame.entity.system.AgileSysDept;
import com.jeeagile.frame.entity.system.AgileSysRole;
import com.jeeagile.frame.entity.system.AgileSysUser;
import com.jeeagile.frame.service.system.IAgileSysDeptService;
import com.jeeagile.frame.service.system.IAgileSysRoleService;
import com.jeeagile.frame.service.system.IAgileSysUserService;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * AI 平台内部受控业务动作服务单元测试（字段白名单/默认值/校验/唯一性/密码不落地）
 */
public class AgileAiInternalActionServiceTests {
    private AgileAiInternalActionServiceImpl actionService;
    private FakeServiceHandler userServiceFake;
    private FakeServiceHandler deptServiceFake;
    private FakeServiceHandler roleServiceFake;

    @Before
    public void setUp() throws Exception {
        userServiceFake = new FakeServiceHandler("u-new");
        deptServiceFake = new FakeServiceHandler("d-new");
        roleServiceFake = new FakeServiceHandler("r-new");
        actionService = new AgileAiInternalActionServiceImpl();
        inject(actionService, "agileSysUserService", proxy(IAgileSysUserService.class, userServiceFake));
        inject(actionService, "agileSysDeptService", proxy(IAgileSysDeptService.class, deptServiceFake));
        inject(actionService, "agileSysRoleService", proxy(IAgileSysRoleService.class, roleServiceFake));

        deptServiceFake.entities.put("d1", newDept("d1", "研发部", "0"));
        deptServiceFake.entities.put("d-disabled", newDept("d-disabled", "停用部门", "1"));
        roleServiceFake.entities.put("r1", newRole("r1", "DEV", "开发"));
    }

    // ==================== 新增用户 ====================

    @Test
    public void testCreateUserDefaultsAndRoleAssignment() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("userName", "  alice ");
        payload.put("deptId", "d1");
        payload.put("roleIdList", Arrays.asList("r1", "r1", " r1 "));
        Map<String, Object> result = actionService.createUser(payload);

        assertEquals("u-new", result.get("id"));
        assertEquals("alice", result.get("userName"));
        assertEquals("alice", result.get("nickName"));
        assertEquals("d1", result.get("deptId"));
        assertEquals("研发部", result.get("deptName"));
        assertEquals("0", result.get("userStatus"));
        assertEquals(Collections.singletonList("r1"), result.get("roleIdList"));

        AgileSysUser saved = (AgileSysUser) userServiceFake.saved;
        assertNotNull(saved);
        assertEquals("alice", saved.getUserName());
        assertEquals("alice", saved.getNickName());
        assertEquals("d1", saved.getDeptId());
        assertEquals("0", saved.getUserStatus());
        assertEquals("2", saved.getUserSex());
        assertEquals(Integer.valueOf(0), saved.getUserSort());
        assertEquals(Collections.singletonList("r1"), saved.getRoleIdList());
        assertTrue(saved.getPostIdList().isEmpty());
        assertNull("密码不通过 AI 通道传入", saved.getUserPwd());
    }

    @Test
    public void testCreateUserIgnoresNonWhitelistFields() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("userName", "bob");
        payload.put("nickName", " 鲍勃 ");
        payload.put("deptId", "d1");
        payload.put("userPwd", "hacked-pwd");
        payload.put("id", "forged-id");
        payload.put("postIdList", Collections.singletonList("p1"));
        payload.put("userStatus", "1");
        payload.put("userSort", "5");
        payload.put("userPhone", "13800000000");
        payload.put("userEmail", "bob@example.com");
        payload.put("remark", "备注");
        actionService.createUser(payload);

        AgileSysUser saved = (AgileSysUser) userServiceFake.saved;
        assertEquals("bob", saved.getUserName());
        assertEquals(" 鲍勃 ".trim(), saved.getNickName());
        assertEquals("1", saved.getUserStatus());
        assertEquals(Integer.valueOf(5), saved.getUserSort());
        assertEquals("13800000000", saved.getUserPhone());
        assertEquals("bob@example.com", saved.getUserEmail());
        assertEquals("备注", saved.getRemark());
        assertNull("不得透传主键", userServiceFake.idBeforeSave);
        assertTrue("不得透传岗位", saved.getPostIdList().isEmpty());
        assertNull("不得透传密码", saved.getUserPwd());
    }

    @Test
    public void testCreateUserValidationFailures() {
        Map<String, Object> base = new HashMap<>();
        base.put("userName", "alice");
        base.put("deptId", "d1");

        Map<String, Object> missingName = new HashMap<>(base);
        missingName.remove("userName");
        assertEquals("用户名不能为空！", expectValidate(() -> actionService.createUser(missingName)));

        Map<String, Object> blankName = new HashMap<>(base);
        blankName.put("userName", "   ");
        assertEquals("用户名不能为空！", expectValidate(() -> actionService.createUser(blankName)));

        Map<String, Object> missingDept = new HashMap<>(base);
        missingDept.put("deptId", "");
        assertEquals("所属部门不能为空！", expectValidate(() -> actionService.createUser(missingDept)));

        Map<String, Object> unknownDept = new HashMap<>(base);
        unknownDept.put("deptId", "d404");
        assertEquals("所属部门不存在！", expectValidate(() -> actionService.createUser(unknownDept)));

        Map<String, Object> disabledDept = new HashMap<>(base);
        disabledDept.put("deptId", "d-disabled");
        assertEquals("所属部门已停用，不能分配用户！", expectValidate(() -> actionService.createUser(disabledDept)));

        Map<String, Object> badSex = new HashMap<>(base);
        badSex.put("userSex", "9");
        assertEquals("用户性别值不合法（0男 1女 2未知）！", expectValidate(() -> actionService.createUser(badSex)));

        Map<String, Object> badEmail = new HashMap<>(base);
        badEmail.put("userEmail", "not-an-email");
        assertEquals("邮箱格式不正确！", expectValidate(() -> actionService.createUser(badEmail)));

        Map<String, Object> badStatus = new HashMap<>(base);
        badStatus.put("userStatus", "2");
        assertEquals("用户状态必须为0或1（0正常 1停用）！", expectValidate(() -> actionService.createUser(badStatus)));

        Map<String, Object> badSort = new HashMap<>(base);
        badSort.put("userSort", "abc");
        assertEquals("字段 userSort 必须为整数！", expectValidate(() -> actionService.createUser(badSort)));

        Map<String, Object> badRemark = new HashMap<>(base);
        StringBuilder longRemark = new StringBuilder();
        for (int index = 0; index < 151; index++) {
            longRemark.append('a');
        }
        badRemark.put("remark", longRemark.toString());
        assertEquals("备注最大长度为150！", expectValidate(() -> actionService.createUser(badRemark)));

        Map<String, Object> unknownRole = new HashMap<>(base);
        unknownRole.put("roleIdList", Collections.singletonList("r404"));
        assertEquals("角色不存在：r404！", expectValidate(() -> actionService.createUser(unknownRole)));

        Map<String, Object> tooLongName = new HashMap<>(base);
        StringBuilder longName = new StringBuilder();
        for (int index = 0; index < 31; index++) {
            longName.append('a');
        }
        tooLongName.put("userName", longName.toString());
        String message = expectValidate(() -> actionService.createUser(tooLongName));
        assertTrue("message=" + message, message.contains("用户名最大"));
        assertNull("校验失败不得保存", userServiceFake.saved);
    }

    // ==================== 新增部门 ====================

    @Test
    public void testCreateDeptDefaultsAndParent() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("deptCode", " rd ");
        payload.put("deptName", "研发部");
        Map<String, Object> result = actionService.createDept(payload);

        assertEquals("d-new", result.get("id"));
        assertEquals("rd", result.get("deptCode"));
        assertEquals("研发部", result.get("deptName"));
        assertEquals("0", result.get("parentId"));
        assertEquals(Integer.valueOf(0), result.get("deptSort"));
        assertEquals("0", result.get("deptStatus"));

        AgileSysDept saved = (AgileSysDept) deptServiceFake.saved;
        assertNotNull(saved);
        assertEquals("0", saved.getParentId());
        assertEquals("0", saved.getDeptStatus());
        assertEquals(Integer.valueOf(0), saved.getDeptSort());
        assertNull("不得透传主键", deptServiceFake.idBeforeSave);

        deptServiceFake.saved = null;
        payload.put("parentId", "d1");
        payload.put("deptSort", 3);
        payload.put("deptStatus", "1");
        payload.put("remark", "子部门");
        actionService.createDept(payload);
        saved = (AgileSysDept) deptServiceFake.saved;
        assertEquals("d1", saved.getParentId());
        assertEquals(Integer.valueOf(3), saved.getDeptSort());
        assertEquals("1", saved.getDeptStatus());
        assertEquals("子部门", saved.getRemark());
    }

    @Test
    public void testCreateDeptValidationFailures() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("deptCode", "rd");
        payload.put("deptName", "研发部");
        Map<String, Object> missingCode = new HashMap<>(payload);
        missingCode.remove("deptCode");
        assertEquals("部门编码不能为空！", expectValidate(() -> actionService.createDept(missingCode)));

        Map<String, Object> missingName = new HashMap<>(payload);
        missingName.put("deptName", " ");
        assertEquals("部门名称不能为空！", expectValidate(() -> actionService.createDept(missingName)));

        Map<String, Object> missingParent = new HashMap<>(payload);
        missingParent.put("parentId", "d404");
        assertEquals("上级部门不存在！", expectValidate(() -> actionService.createDept(missingParent)));

        Map<String, Object> badStatus = new HashMap<>(payload);
        badStatus.put("deptStatus", "3");
        assertEquals("部门状态必须为0或1（0正常 1停用）！", expectValidate(() -> actionService.createDept(badStatus)));

        assertNull(deptServiceFake.saved);
    }

    // ==================== 新增角色 ====================

    @Test
    public void testCreateRoleDefaultsAndUniqueness() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("roleCode", " ops ");
        payload.put("roleName", "运维");
        Map<String, Object> result = actionService.createRole(payload);

        assertEquals("r-new", result.get("id"));
        assertEquals("ops", result.get("roleCode"));
        assertEquals("运维", result.get("roleName"));
        assertEquals("0", result.get("roleStatus"));
        assertEquals(Integer.valueOf(0), result.get("roleSort"));
        assertEquals("01", result.get("dataScope"));

        AgileSysRole saved = (AgileSysRole) roleServiceFake.saved;
        assertNotNull(saved);
        assertEquals("ops", saved.getRoleCode());
        assertEquals("运维", saved.getRoleName());
        assertEquals("0", saved.getRoleStatus());
        assertEquals(Integer.valueOf(0), saved.getRoleSort());
        assertEquals("01", saved.getDataScope());
        assertNull("不得透传主键", roleServiceFake.idBeforeSave);

        roleServiceFake.saved = null;
        roleServiceFake.countValue = 1L;
        assertEquals("角色编码或角色名称已存在！", expectValidate(() -> actionService.createRole(payload)));
        assertNull(roleServiceFake.saved);
    }

    @Test
    public void testCreateRoleValidationFailures() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("roleCode", "ops");
        payload.put("roleName", "运维");

        Map<String, Object> missingCode = new HashMap<>(payload);
        missingCode.remove("roleCode");
        assertEquals("角色编码不能为空！", expectValidate(() -> actionService.createRole(missingCode)));

        Map<String, Object> missingName = new HashMap<>(payload);
        missingName.put("roleName", "");
        assertEquals("角色名称不能为空！", expectValidate(() -> actionService.createRole(missingName)));

        Map<String, Object> badStatus = new HashMap<>(payload);
        badStatus.put("roleStatus", "9");
        assertEquals("角色状态必须为0或1（0正常 1停用）！", expectValidate(() -> actionService.createRole(badStatus)));

        Map<String, Object> badScope = new HashMap<>(payload);
        badScope.put("dataScope", "99");
        assertEquals("数据范围值不合法！", expectValidate(() -> actionService.createRole(badScope)));

        Map<String, Object> badSort = new HashMap<>(payload);
        badSort.put("roleSort", "x");
        assertEquals("字段 roleSort 必须为整数！", expectValidate(() -> actionService.createRole(badSort)));
        assertNull(roleServiceFake.saved);
    }

    // ==================== 辅助 ====================

    private static AgileSysDept newDept(String id, String name, String status) {
        AgileSysDept dept = new AgileSysDept();
        dept.setId(id);
        dept.setDeptName(name);
        dept.setDeptStatus(status);
        return dept;
    }

    private static AgileSysRole newRole(String id, String code, String name) {
        AgileSysRole role = new AgileSysRole();
        role.setId(id);
        role.setRoleCode(code);
        role.setRoleName(name);
        return role;
    }

    private String expectValidate(Runnable action) {
        try {
            action.run();
            fail("应抛出 AgileValidateException");
            return "";
        } catch (AgileValidateException ex) {
            return ex.getMessage();
        }
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    @SuppressWarnings("unchecked")
    private <T> T proxy(Class<T> interfaceType, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(interfaceType.getClassLoader(), new Class<?>[]{interfaceType}, handler);
    }

    /**
     * 系统服务接口最小替身：实现 getById / count / saveModel
     */
    private static final class FakeServiceHandler implements InvocationHandler {
        private final String newId;
        private final Map<String, Object> entities = new LinkedHashMap<>();
        private Object saved;
        private Object idBeforeSave;
        private long countValue;

        private FakeServiceHandler(String newId) {
            this.newId = newId;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            String name = method.getName();
            if ("toString".equals(name)) {
                return "FakeService";
            }
            if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
            }
            if ("equals".equals(name)) {
                return proxy == args[0];
            }
            if ("getById".equals(name)) {
                return entities.get(String.valueOf(args[0]));
            }
            if ("count".equals(name)) {
                return countValue;
            }
            if ("saveModel".equals(name)) {
                saved = args[0];
                idBeforeSave = readId(saved);
                setId(saved, newId);
                return saved;
            }
            if ("save".equals(name)) {
                saved = args[0];
                idBeforeSave = readId(saved);
                setId(saved, newId);
                return Boolean.TRUE;
            }
            if (method.getReturnType() == boolean.class) {
                return false;
            }
            if (method.getReturnType() == long.class) {
                return 0L;
            }
            if (List.class.isAssignableFrom(method.getReturnType())) {
                return new ArrayList<>();
            }
            return null;
        }

        @SuppressWarnings("rawtypes")
        private void setId(Object entity, String id) {
            if (entity instanceof com.jeeagile.frame.entity.AgileBaseModel) {
                ((com.jeeagile.frame.entity.AgileBaseModel) entity).setId(id);
            }
        }

        @SuppressWarnings("rawtypes")
        private Object readId(Object entity) {
            if (entity instanceof com.jeeagile.frame.entity.AgileBaseModel) {
                return ((com.jeeagile.frame.entity.AgileBaseModel) entity).getId();
            }
            return null;
        }
    }
}
