package com.jeeagile.ai.controller;

import com.alibaba.fastjson.JSONObject;
import com.jeeagile.ai.config.AgileAiProperties;
import com.jeeagile.ai.result.AgileAiResultCode;
import com.jeeagile.ai.service.IAgileAiInternalSystemService;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.security.user.AgileBaseUser;
import com.jeeagile.core.util.AgileStringUtil;
import com.jeeagile.core.util.tenant.AgileTenantUtil;
import com.jeeagile.frame.controller.AgileBaseController;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.function.Supplier;

/**
 * @author JeeAgile
 * @description AI 平台内部只读系统接口（供 Python 内置系统 MCP 工具调用；内部令牌校验，无 Shiro 权限注解）
 */
@RestController
@RequestMapping("/ai/internal/system")
@Api(value = "AI 内部系统接口", tags = "AI 内部系统接口")
public class AgileAiInternalSystemController extends AgileBaseController {
    /**
     * 服务间内部鉴权请求头
     */
    public static final String INTERNAL_TOKEN_HEADER = "X-Agile-Internal-Token";
    /**
     * 租户上下文请求头（由 Python 从鉴权上下文透传）
     */
    public static final String TENANT_HEADER = "X-Agile-Tenant-Id";
    /**
     * 用户上下文请求头（由 Python 从鉴权上下文透传）
     */
    public static final String USER_HEADER = "X-Agile-User-Id";
    /**
     * 内部只读系统调用的虚拟用户名（避免数据权限拦截器对空用户名做字符串比较）
     */
    private static final String INTERNAL_USER_NAME = "ai_internal";

    @Autowired
    private AgileAiProperties agileAiProperties;
    @Autowired
    private IAgileAiInternalSystemService agileService;

    /**
     * 在线人数汇总（内部只读接口）
     */
    @PostMapping("/online/summary")
    @ApiOperation(value = "在线人数汇总", notes = "内部只读接口：在线人数汇总")
    public AgileResult<Map<String, Object>> selectOnlineSummary(
            @RequestHeader(value = INTERNAL_TOKEN_HEADER, required = false) String internalToken,
            @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
            @RequestHeader(value = USER_HEADER, required = false) String userId,
            @RequestBody(required = false) JSONObject body) {
        return executeInternal(internalToken, tenantId, userId, () -> agileService.selectOnlineSummary());
    }

    /**
     * 在线用户列表（内部只读接口，严禁返回 userToken）
     */
    @PostMapping("/online/list")
    @ApiOperation(value = "在线用户列表", notes = "内部只读接口：在线用户列表")
    public AgileResult<Map<String, Object>> selectOnlineList(
            @RequestHeader(value = INTERNAL_TOKEN_HEADER, required = false) String internalToken,
            @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
            @RequestHeader(value = USER_HEADER, required = false) String userId,
            @RequestBody(required = false) JSONObject body) {
        final String userName = parseString(body, "userName");
        final Integer limit = parseLimit(body);
        return executeInternal(internalToken, tenantId, userId, () -> agileService.selectOnlineList(userName, limit));
    }

    /**
     * 用户检索（内部只读接口，手机号/邮箱掩码，不返回 userPwd）
     */
    @PostMapping("/user/search")
    @ApiOperation(value = "用户检索", notes = "内部只读接口：用户检索（脱敏）")
    public AgileResult<Map<String, Object>> selectUserSearch(
            @RequestHeader(value = INTERNAL_TOKEN_HEADER, required = false) String internalToken,
            @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
            @RequestHeader(value = USER_HEADER, required = false) String userId,
            @RequestBody(required = false) JSONObject body) {
        final String keyword = parseString(body, "keyword");
        final Integer limit = parseLimit(body);
        return executeInternal(internalToken, tenantId, userId, () -> agileService.selectUserSearch(keyword, limit));
    }

    /**
     * 部门列表（内部只读接口）
     */
    @PostMapping("/dept/list")
    @ApiOperation(value = "部门列表", notes = "内部只读接口：部门列表")
    public AgileResult<Map<String, Object>> selectDeptList(
            @RequestHeader(value = INTERNAL_TOKEN_HEADER, required = false) String internalToken,
            @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
            @RequestHeader(value = USER_HEADER, required = false) String userId,
            @RequestBody(required = false) JSONObject body) {
        return executeInternal(internalToken, tenantId, userId, () -> agileService.selectDeptList());
    }

    /**
     * 角色列表（内部只读接口）
     */
    @PostMapping("/role/list")
    @ApiOperation(value = "角色列表", notes = "内部只读接口：角色列表")
    public AgileResult<Map<String, Object>> selectRoleList(
            @RequestHeader(value = INTERNAL_TOKEN_HEADER, required = false) String internalToken,
            @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
            @RequestHeader(value = USER_HEADER, required = false) String userId,
            @RequestBody(required = false) JSONObject body) {
        return executeInternal(internalToken, tenantId, userId, () -> agileService.selectRoleList());
    }

    /**
     * 字典项查询（内部只读接口）
     */
    @PostMapping("/dict/lookup")
    @ApiOperation(value = "字典项查询", notes = "内部只读接口：字典项查询")
    public AgileResult<Map<String, Object>> selectDictLookup(
            @RequestHeader(value = INTERNAL_TOKEN_HEADER, required = false) String internalToken,
            @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
            @RequestHeader(value = USER_HEADER, required = false) String userId,
            @RequestBody(required = false) JSONObject body) {
        final String dictType = parseString(body, "dictType");
        return executeInternal(internalToken, tenantId, userId, () -> agileService.selectDictLookup(dictType));
    }

    /**
     * 统一内部令牌校验、租户/用户上下文设置与清理
     */
    private <T> AgileResult<T> executeInternal(String internalToken, String tenantId, String userId, Supplier<T> action) {
        if (!tokenEquals(internalToken, agileAiProperties.getInternalToken())) {
            return AgileResult.agileResult(AgileAiResultCode.INTERNAL_TOKEN_INVALID);
        }
        String trimmedTenantId = tenantId == null ? "" : tenantId.trim();
        String resolvedTenantId = trimmedTenantId.isEmpty() ? AgileTenantUtil.getDefaultTenant() : trimmedTenantId;
        String resolvedUserId = userId == null ? "" : userId.trim();
        AgileBaseUser userData = new AgileBaseUser() {
            @Override
            public boolean isSuperAdmin() {
                // 内部只读系统查询面向平台全局（租户过滤仍由租户拦截器按上下文执行），不受调用者数据权限限制
                return true;
            }
        };
        userData.setUserId(resolvedUserId);
        userData.setUserName(INTERNAL_USER_NAME);
        userData.setTenantId(resolvedTenantId);
        try {
            AgileSecurityContext.putTenantId(resolvedTenantId);
            AgileSecurityContext.putUserData(userData);
            return AgileResult.success(action.get());
        } finally {
            AgileSecurityContext.removeTenant();
            AgileSecurityContext.removeUser();
        }
    }

    /**
     * 常量时间比较内部令牌（未配置令牌时一律拒绝）
     */
    private boolean tokenEquals(String provided, String expected) {
        if (AgileStringUtil.isEmpty(expected)) {
            return false;
        }
        byte[] left = (provided == null ? "" : provided).getBytes(StandardCharsets.UTF_8);
        byte[] right = expected.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(left, right);
    }

    private Integer parseLimit(JSONObject body) {
        if (body == null) {
            return null;
        }
        Object value = body.get("limit");
        if (value == null || value instanceof Boolean) {
            return null;
        }
        if (value instanceof Number) {
            long longValue = ((Number) value).longValue();
            if (longValue > Integer.MAX_VALUE) {
                return Integer.MAX_VALUE;
            }
            if (longValue < Integer.MIN_VALUE) {
                return Integer.MIN_VALUE;
            }
            return (int) longValue;
        }
        if (value instanceof String) {
            String text = ((String) value).trim();
            if (text.isEmpty()) {
                return null;
            }
            try {
                return Integer.valueOf(text);
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    private String parseString(JSONObject body, String key) {
        if (body == null) {
            return null;
        }
        Object value = body.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof String) {
            return (String) value;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        return null;
    }
}
