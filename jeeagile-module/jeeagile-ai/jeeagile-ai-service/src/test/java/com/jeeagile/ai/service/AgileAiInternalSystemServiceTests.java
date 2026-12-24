package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.FakeMapper;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.MethodCall;
import com.jeeagile.core.security.user.AgileOnlineUser;
import com.jeeagile.core.util.tenant.AgileTenantUtil;
import com.jeeagile.frame.entity.system.AgileSysDept;
import com.jeeagile.frame.entity.system.AgileSysDictData;
import com.jeeagile.frame.entity.system.AgileSysUser;
import com.jeeagile.frame.service.system.IAgileSysDeptService;
import com.jeeagile.frame.service.system.IAgileSysDictDataService;
import com.jeeagile.frame.service.system.IAgileSysUserService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.jeeagile.ai.service.AgileAiServiceTestSupport.expectValidate;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.setField;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * AI 平台内部只读系统服务单元测试（在线汇总/在线列表/用户检索脱敏/部门列表/字典查询）
 */
@SuppressWarnings("unchecked")
public class AgileAiInternalSystemServiceTests {
    static {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, AgileSysUser.class);
        TableInfoHelper.initTableInfo(assistant, AgileSysDept.class);
        TableInfoHelper.initTableInfo(assistant, AgileSysDictData.class);
    }

    private FakeMapper<IAgileSysUserService> userServiceFake;
    private FakeMapper<IAgileSysDeptService> deptServiceFake;
    private FakeMapper<IAgileSysDictDataService> dictDataServiceFake;
    private TestableInternalSystemService internalSystemService;

    @Before
    public void setUp() {
        AgileTenantUtil.getAgileTenantProperties().setEnable(false);
        userServiceFake = FakeMapper.of(IAgileSysUserService.class);
        deptServiceFake = FakeMapper.of(IAgileSysDeptService.class);
        dictDataServiceFake = FakeMapper.of(IAgileSysDictDataService.class);
        internalSystemService = new TestableInternalSystemService();
        setField(internalSystemService, "agileSysUserService", userServiceFake.proxy());
        setField(internalSystemService, "agileSysDeptService", deptServiceFake.proxy());
        setField(internalSystemService, "agileSysDictDataService", dictDataServiceFake.proxy());
    }

    @After
    public void tearDown() {
        AgileTenantUtil.getAgileTenantProperties().setEnable(false);
    }

    // ==================== 在线汇总 / 列表 ====================

    @Test
    public void testSelectOnlineSummaryCountsAndTenantScoped() {
        List<AgileOnlineUser> onlineUsers = new ArrayList<>();
        onlineUsers.add(newOnlineUser("alice", null));
        onlineUsers.add(newOnlineUser("bob", null));
        internalSystemService.setOnlineUsers(onlineUsers);
        internalSystemService.setOnlineSessionCount(7L);

        AgileTenantUtil.getAgileTenantProperties().setEnable(true);
        Map<String, Object> result = internalSystemService.selectOnlineSummary();
        assertEquals(2, result.get("onlineCount"));
        assertEquals(7L, result.get("sessionCount"));
        assertEquals(Boolean.TRUE, result.get("tenantScoped"));
        assertNotNull(result.get("capturedAt"));
        OffsetDateTime.parse(String.valueOf(result.get("capturedAt")));

        AgileTenantUtil.getAgileTenantProperties().setEnable(false);
        result = internalSystemService.selectOnlineSummary();
        assertEquals(Boolean.FALSE, result.get("tenantScoped"));
        assertEquals(2, result.get("onlineCount"));

        internalSystemService.setOnlineUsers(null);
        result = internalSystemService.selectOnlineSummary();
        assertEquals(0, result.get("onlineCount"));
    }

    @Test
    public void testSelectOnlineListWhitelistWithoutUserToken() {
        List<AgileOnlineUser> onlineUsers = new ArrayList<>();
        onlineUsers.add(newOnlineUser("alice", new Date(2000L)));
        internalSystemService.setOnlineUsers(onlineUsers);

        Map<String, Object> result = internalSystemService.selectOnlineList("  ", 10);
        assertEquals(1, result.get("total"));
        List<Map<String, Object>> users = (List<Map<String, Object>>) result.get("users");
        assertEquals(1, users.size());
        Map<String, Object> item = users.get(0);
        Set<String> expectedKeys = new HashSet<>(Arrays.asList(
                "userName", "deptName", "loginIp", "loginAddress",
                "browserName", "osName", "startAccessTime", "lastAccessTime"));
        assertEquals(expectedKeys, item.keySet());
        assertFalse(item.containsKey("userToken"));
        assertFalse(item.containsKey("userId"));
        assertEquals("alice", item.get("userName"));
        assertEquals("研发部", item.get("deptName"));
        assertEquals("10.0.0.1", item.get("loginIp"));
        assertEquals("北京", item.get("loginAddress"));
        assertEquals("Chrome", item.get("browserName"));
        assertEquals("macOS", item.get("osName"));
        assertFalse(String.valueOf(item.get("startAccessTime")).isEmpty());
        assertFalse(String.valueOf(item.get("lastAccessTime")).isEmpty());
    }

    @Test
    public void testSelectOnlineListFilterSortAndLimitClamp() {
        List<AgileOnlineUser> onlineUsers = new ArrayList<>();
        onlineUsers.add(newOnlineUser("Alice-null", null));
        onlineUsers.add(newOnlineUser("alice-old", new Date(1000L)));
        onlineUsers.add(newOnlineUser("ALICE-new", new Date(5000L)));
        onlineUsers.add(newOnlineUser("bob", new Date(9000L)));
        internalSystemService.setOnlineUsers(onlineUsers);

        // userName 过滤（trim + 大小写不敏感），total 为过滤后总数；lastAccessTime 降序且 null 最后
        Map<String, Object> filtered = internalSystemService.selectOnlineList("  alice ", null);
        assertEquals(3, filtered.get("total"));
        List<Map<String, Object>> filteredUsers = (List<Map<String, Object>>) filtered.get("users");
        assertEquals(3, filteredUsers.size());
        assertEquals("ALICE-new", filteredUsers.get(0).get("userName"));
        assertEquals("alice-old", filteredUsers.get(1).get("userName"));
        assertEquals("Alice-null", filteredUsers.get(2).get("userName"));
        assertEquals("", filteredUsers.get(2).get("lastAccessTime"));

        // 无过滤时按 lastAccessTime 降序
        List<Map<String, Object>> allUsers = (List<Map<String, Object>>) internalSystemService.selectOnlineList(null, 10).get("users");
        assertEquals("bob", allUsers.get(0).get("userName"));
        assertEquals("ALICE-new", allUsers.get(1).get("userName"));
        assertEquals("alice-old", allUsers.get(2).get("userName"));
        assertEquals("Alice-null", allUsers.get(3).get("userName"));

        // limit clamp 1~200，null 取默认 50
        assertEquals(1, ((List<Map<String, Object>>) internalSystemService.selectOnlineList(null, 0).get("users")).size());
        assertEquals(4, ((List<Map<String, Object>>) internalSystemService.selectOnlineList(null, 500).get("users")).size());

        List<AgileOnlineUser> manyUsers = new ArrayList<>();
        for (int index = 0; index < 205; index++) {
            manyUsers.add(newOnlineUser("user-" + index, new Date(1000L + index)));
        }
        internalSystemService.setOnlineUsers(manyUsers);

        Map<String, Object> defaultResult = internalSystemService.selectOnlineList(null, null);
        assertEquals(205, defaultResult.get("total"));
        assertEquals(50, ((List<Map<String, Object>>) defaultResult.get("users")).size());
        assertEquals(1, ((List<Map<String, Object>>) internalSystemService.selectOnlineList(null, -3).get("users")).size());
        assertEquals(200, ((List<Map<String, Object>>) internalSystemService.selectOnlineList(null, 999).get("users")).size());
        assertEquals(10, ((List<Map<String, Object>>) internalSystemService.selectOnlineList(null, 10).get("users")).size());
    }

    // ==================== 用户检索 ====================

    @Test
    public void testSelectUserSearchProjectionMaskingAndNoPassword() {
        AgileSysUser user1 = newSysUser("u1", "alice", "爱丽丝", "d1", "13800000000", "alice@example.com", "0");
        user1.setUserPwd("hashed-password");
        user1.setUserSort(1);
        AgileSysUser user2 = newSysUser("u2", "alice2", "爱丽丝2", "d1", "1234567", "a@example.com", "1");
        user2.setUserPwd("another-hashed-password");
        AgileSysUser user3 = newSysUser("u3", "alice3", "爱丽丝3", "d2", "12345", "", "0");
        userServiceFake.onReturn("list", Arrays.asList(user1, user2, user3));
        deptServiceFake.on("getById", args -> {
            if ("d1".equals(args[0])) {
                AgileSysDept dept = new AgileSysDept();
                dept.setId("d1");
                dept.setDeptName("研发部");
                return dept;
            }
            return null;
        });

        Map<String, Object> result = internalSystemService.selectUserSearch("  ali  ", 10);
        List<Map<String, Object>> users = (List<Map<String, Object>>) result.get("users");
        assertEquals(3, users.size());
        Set<String> expectedKeys = new HashSet<>(Arrays.asList(
                "userId", "userName", "nickName", "deptId", "deptName",
                "userPhoneMask", "userEmailMask", "userStatus"));
        for (Map<String, Object> item : users) {
            assertEquals(expectedKeys, item.keySet());
            assertFalse(item.containsKey("userPwd"));
            assertFalse(item.containsKey("userPhone"));
            assertFalse(item.containsKey("userEmail"));
        }
        Map<String, Object> first = users.get(0);
        assertEquals("u1", first.get("userId"));
        assertEquals("alice", first.get("userName"));
        assertEquals("爱丽丝", first.get("nickName"));
        assertEquals("d1", first.get("deptId"));
        assertEquals("研发部", first.get("deptName"));
        assertEquals("138****0000", first.get("userPhoneMask"));
        assertEquals("a***@example.com", first.get("userEmailMask"));
        assertEquals("0", first.get("userStatus"));
        assertEquals("12****67", users.get(1).get("userPhoneMask"));
        assertEquals("*@example.com", users.get(1).get("userEmailMask"));
        assertEquals("1****", users.get(2).get("userPhoneMask"));
        assertEquals("", users.get(2).get("userEmailMask"));
        assertEquals("", users.get(2).get("deptName"));
        // 同 deptId 缓存：d1 与 d2 各查一次
        assertEquals(2, deptServiceFake.count("getById"));

        LambdaQueryWrapper<AgileSysUser> wrapper = (LambdaQueryWrapper<AgileSysUser>) userServiceFake.lastCall("list").arg(0);
        String sql = normalizedSql(wrapper);
        assertTrue("sql=" + sql, sql.contains("user_name LIKE"));
        assertTrue("sql=" + sql, sql.contains("nick_name LIKE"));
        assertTrue("sql=" + sql, sql.indexOf("user_name LIKE") < sql.indexOf("nick_name LIKE"));
        assertTrue("sql=" + sql, sql.contains("ORDER BY"));
        assertTrue("sql=" + sql, sql.contains("user_sort ASC"));
        assertTrue("sql=" + sql, sql.contains("LIMIT 10"));
        assertTrue("params=" + wrapper.getParamNameValuePairs(), wrapper.getParamNameValuePairs().containsValue("%ali%"));
    }

    @Test
    public void testSelectUserSearchEmptyKeywordSkipsQuery() {
        userServiceFake.onReturn("list", Collections.singletonList(
                newSysUser("u1", "alice", "爱丽丝", "d1", "13800000000", "alice@example.com", "0")));
        for (String keyword : new String[]{null, "", "   "}) {
            Map<String, Object> result = internalSystemService.selectUserSearch(keyword, 10);
            assertTrue(((List<?>) result.get("users")).isEmpty());
        }
        assertEquals(0, userServiceFake.count("list"));
        assertEquals(0, deptServiceFake.count("getById"));
    }

    @Test
    public void testSelectUserSearchLimitClampAndKeywordTruncate() {
        userServiceFake.onReturn("list", new ArrayList<AgileSysUser>());

        internalSystemService.selectUserSearch("k", null);
        assertTrue(sqlOfLastUserListCall().contains("LIMIT 20"));

        internalSystemService.selectUserSearch("k", 0);
        assertTrue(sqlOfLastUserListCall().contains("LIMIT 1"));

        internalSystemService.selectUserSearch("k", -5);
        assertTrue(sqlOfLastUserListCall().contains("LIMIT 1"));

        internalSystemService.selectUserSearch("k", 999);
        assertTrue(sqlOfLastUserListCall().contains("LIMIT 50"));

        internalSystemService.selectUserSearch("k", 5);
        assertTrue(sqlOfLastUserListCall().contains("LIMIT 5"));

        StringBuilder longKeyword = new StringBuilder("  ");
        for (int index = 0; index < 60; index++) {
            longKeyword.append('a');
        }
        longKeyword.append("  ");
        internalSystemService.selectUserSearch(longKeyword.toString(), null);
        LambdaQueryWrapper<AgileSysUser> wrapper = (LambdaQueryWrapper<AgileSysUser>) userServiceFake.lastCall("list").arg(0);
        String sql = normalizedSql(wrapper);
        assertTrue("sql=" + sql, sql.contains("LIMIT 20"));
        String expectedParam = "%" + repeat('a', 50) + "%";
        assertTrue("params=" + wrapper.getParamNameValuePairs(), wrapper.getParamNameValuePairs().containsValue(expectedParam));
    }

    @Test
    public void testSelectUserSearchHandlesNullRows() {
        userServiceFake.onReturn("list", null);
        Map<String, Object> result = internalSystemService.selectUserSearch("ali", 10);
        assertTrue(((List<?>) result.get("users")).isEmpty());

        userServiceFake.onReturn("list", Collections.singletonList(new AgileSysUser()));
        result = internalSystemService.selectUserSearch("ali", 10);
        List<Map<String, Object>> users = (List<Map<String, Object>>) result.get("users");
        assertEquals(1, users.size());
        assertEquals("", users.get(0).get("userId"));
        assertEquals("", users.get(0).get("deptName"));
        assertEquals("", users.get(0).get("userPhoneMask"));
        assertEquals("", users.get(0).get("userEmailMask"));
        assertEquals(0, deptServiceFake.count("getById"));
    }

    // ==================== 部门列表 ====================

    @Test
    public void testSelectDeptListProjectionAndOrdering() {
        AgileSysDept dept1 = new AgileSysDept();
        dept1.setId("d1");
        dept1.setParentId("0");
        dept1.setDeptCode("D001");
        dept1.setDeptName("研发部");
        dept1.setDeptStatus("0");
        deptServiceFake.onReturn("list", Collections.singletonList(dept1));

        Map<String, Object> result = internalSystemService.selectDeptList();
        List<Map<String, Object>> depts = (List<Map<String, Object>>) result.get("depts");
        assertEquals(1, depts.size());
        Map<String, Object> item = depts.get(0);
        Set<String> expectedKeys = new HashSet<>(Arrays.asList("id", "parentId", "deptCode", "deptName", "deptStatus"));
        assertEquals(expectedKeys, item.keySet());
        assertEquals("d1", item.get("id"));
        assertEquals("0", item.get("parentId"));
        assertEquals("D001", item.get("deptCode"));
        assertEquals("研发部", item.get("deptName"));
        assertEquals("0", item.get("deptStatus"));

        LambdaQueryWrapper<AgileSysDept> wrapper = (LambdaQueryWrapper<AgileSysDept>) deptServiceFake.lastCall("list").arg(0);
        String sql = normalizedSql(wrapper);
        assertTrue("sql=" + sql, sql.contains("ORDER BY"));
        assertTrue("sql=" + sql, sql.contains("dept_sort ASC"));
        assertTrue("sql=" + sql, sql.contains("LIMIT 500"));

        deptServiceFake.onReturn("list", null);
        assertTrue(((List<?>) internalSystemService.selectDeptList().get("depts")).isEmpty());
    }

    // ==================== 字典查询 ====================

    @Test
    public void testSelectDictLookupFiltersNormalStatusAndValidatesType() {
        AgileSysDictData normal = new AgileSysDictData("1", "sys_user_sex", "男", "0", 1, "0", "1");
        AgileSysDictData noSort = new AgileSysDictData("2", "sys_user_sex", "女", "1", null, "0", "1");
        dictDataServiceFake.onReturn("list", Arrays.asList(normal, noSort));

        Map<String, Object> result = internalSystemService.selectDictLookup("  sys_user_sex  ");
        assertEquals("sys_user_sex", result.get("dictType"));
        List<Map<String, Object>> items = (List<Map<String, Object>>) result.get("items");
        assertEquals(2, items.size());
        Set<String> expectedKeys = new HashSet<>(Arrays.asList("dictLabel", "dictValue", "dictSort"));
        assertEquals(expectedKeys, items.get(0).keySet());
        assertEquals("男", items.get(0).get("dictLabel"));
        assertEquals("0", items.get(0).get("dictValue"));
        assertEquals(1, items.get(0).get("dictSort"));
        assertEquals("女", items.get(1).get("dictLabel"));
        assertEquals(0, items.get(1).get("dictSort"));

        LambdaQueryWrapper<AgileSysDictData> wrapper = (LambdaQueryWrapper<AgileSysDictData>) dictDataServiceFake.lastCall("list").arg(0);
        String sql = normalizedSql(wrapper);
        assertTrue("sql=" + sql, sql.contains("dict_type"));
        assertTrue("sql=" + sql, sql.contains("dict_status"));
        assertTrue("sql=" + sql, sql.contains("ORDER BY"));
        assertTrue("sql=" + sql, sql.contains("dict_sort ASC"));
        assertTrue("params=" + wrapper.getParamNameValuePairs(),
                wrapper.getParamNameValuePairs().containsValue("sys_user_sex"));
        assertTrue("params=" + wrapper.getParamNameValuePairs(),
                wrapper.getParamNameValuePairs().containsValue("0"));

        dictDataServiceFake.onReturn("list", null);
        assertTrue(((List<?>) internalSystemService.selectDictLookup("sys_user_sex").get("items")).isEmpty());

        // 非法 dictType 抛校验异常且不查库
        dictDataServiceFake.onReturn("list", new ArrayList<AgileSysDictData>());
        String[] invalidTypes = new String[]{null, "", "   ", "sys user", "sys!type", "中文", repeat('a', 51)};
        int before = dictDataServiceFake.count("list");
        for (String invalidType : invalidTypes) {
            assertEquals("字典类型不合法！", expectValidate(() -> internalSystemService.selectDictLookup(invalidType)));
        }
        assertEquals(before, dictDataServiceFake.count("list"));

        // 合法字符集（字母/数字/_/:/ -，长度 1~50）
        for (String validType : new String[]{"sys_user_sex", "A1-b:c_9", repeat('b', 50)}) {
            internalSystemService.selectDictLookup(validType);
        }
        assertEquals(before + 3, dictDataServiceFake.count("list"));
    }

    // ==================== 脱敏工具 ====================

    @Test
    public void testMaskPhoneAndMaskEmail() {
        assertEquals("", AgileAiInternalSystemServiceImpl.maskPhone(null));
        assertEquals("", AgileAiInternalSystemServiceImpl.maskPhone("   "));
        assertEquals("138****0000", AgileAiInternalSystemServiceImpl.maskPhone("13800000000"));
        assertEquals("138****8000", AgileAiInternalSystemServiceImpl.maskPhone(" 13800138000 "));
        assertEquals("12****67", AgileAiInternalSystemServiceImpl.maskPhone("1234567"));
        assertEquals("1****", AgileAiInternalSystemServiceImpl.maskPhone("12345"));
        assertEquals("****", AgileAiInternalSystemServiceImpl.maskPhone("12"));
        assertEquals("****", AgileAiInternalSystemServiceImpl.maskPhone("1"));

        assertEquals("", AgileAiInternalSystemServiceImpl.maskEmail(null));
        assertEquals("", AgileAiInternalSystemServiceImpl.maskEmail("  "));
        assertEquals("a***@example.com", AgileAiInternalSystemServiceImpl.maskEmail("alice@example.com"));
        assertEquals("a***@example.com", AgileAiInternalSystemServiceImpl.maskEmail(" ab@example.com "));
        assertEquals("*@example.com", AgileAiInternalSystemServiceImpl.maskEmail("a@example.com"));
        assertEquals("a***", AgileAiInternalSystemServiceImpl.maskEmail("alice"));
        assertEquals("*", AgileAiInternalSystemServiceImpl.maskEmail("a"));
    }

    // ==================== 辅助 ====================

    private String sqlOfLastUserListCall() {
        MethodCall call = userServiceFake.lastCall("list");
        LambdaQueryWrapper<AgileSysUser> wrapper = (LambdaQueryWrapper<AgileSysUser>) call.arg(0);
        return normalizedSql(wrapper);
    }

    private String normalizedSql(LambdaQueryWrapper<?> wrapper) {
        return wrapper.getSqlSegment().replaceAll("\\s+", " ");
    }

    private String repeat(char value, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            builder.append(value);
        }
        return builder.toString();
    }

    private AgileOnlineUser newOnlineUser(String userName, Date lastAccessTime) {
        AgileOnlineUser onlineUser = new AgileOnlineUser();
        onlineUser.setUserId("uid-" + userName);
        onlineUser.setUserToken("secret-token-" + userName);
        onlineUser.setUserName(userName);
        onlineUser.setDeptName("研发部");
        onlineUser.setLoginIp("10.0.0.1");
        onlineUser.setLoginAddress("北京");
        onlineUser.setBrowserName("Chrome");
        onlineUser.setOsName("macOS");
        onlineUser.setDeviceName("PC");
        onlineUser.setStartAccessTime(new Date(1000L));
        onlineUser.setLastAccessTime(lastAccessTime);
        return onlineUser;
    }

    private AgileSysUser newSysUser(String id, String userName, String nickName, String deptId,
                                    String phone, String email, String status) {
        AgileSysUser user = new AgileSysUser();
        user.setId(id);
        user.setUserName(userName);
        user.setNickName(nickName);
        user.setDeptId(deptId);
        user.setUserPhone(phone);
        user.setUserEmail(email);
        user.setUserStatus(status);
        return user;
    }

    /**
     * 可覆写在线会话钩子的测试实现（无 Spring 容器时不调用 AgileSecurityUtil 静态入口）
     */
    private static final class TestableInternalSystemService extends AgileAiInternalSystemServiceImpl {
        private List<AgileOnlineUser> onlineUsers = new ArrayList<>();
        private long onlineSessionCount;

        private void setOnlineUsers(List<AgileOnlineUser> onlineUsers) {
            this.onlineUsers = onlineUsers;
        }

        private void setOnlineSessionCount(long onlineSessionCount) {
            this.onlineSessionCount = onlineSessionCount;
        }

        @Override
        protected List<AgileOnlineUser> loadOnlineUserList() {
            return onlineUsers;
        }

        @Override
        protected long countOnlineSession() {
            return onlineSessionCount;
        }
    }
}
