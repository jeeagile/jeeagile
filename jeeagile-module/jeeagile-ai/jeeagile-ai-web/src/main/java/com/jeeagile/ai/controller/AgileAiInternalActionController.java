package com.jeeagile.ai.controller;

import com.alibaba.fastjson.JSONObject;
import com.jeeagile.ai.config.AgileAiProperties;
import com.jeeagile.ai.result.AgileAiResultCode;
import com.jeeagile.ai.service.IAgileAiInternalActionService;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.security.user.AgileBaseUser;
import com.jeeagile.core.util.AgileStringUtil;
import com.jeeagile.core.util.tenant.AgileTenantUtil;
import com.jeeagile.frame.controller.AgileBaseController;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 * @description AI 平台内部受控业务动作接口（供 Python 交互式表单确认后调用；内部令牌校验 + 开关 + 字段白名单 + 审计日志）
 */
@RestController
@RequestMapping("/ai/internal/action")
@Api(value = "AI 内部业务动作接口", tags = "AI 内部业务动作接口")
public class AgileAiInternalActionController extends AgileBaseController {
    private static final Logger logger = LoggerFactory.getLogger(AgileAiInternalActionController.class);
    /**
     * 服务间内部鉴权请求头
     */
    public static final String INTERNAL_TOKEN_HEADER = "X-Agile-Internal-Token";
    /**
     * 租户上下文请求头（由 Python 从鉴权上下文透传）
     */
    public static final String TENANT_HEADER = "X-Agile-Tenant-Id";
    /**
     * 用户上下文请求头（由 Python 从鉴权上下文透传，用于创建/修改人留痕）
     */
    public static final String USER_HEADER = "X-Agile-User-Id";
    /**
     * 内部动作调用的虚拟用户名（避免数据权限拦截器对空用户名做字符串比较）
     */
    private static final String INTERNAL_USER_NAME = "ai_internal";

    @Autowired
    private AgileAiProperties agileAiProperties;
    @Autowired
    private IAgileAiInternalActionService agileService;

    /**
     * 新增用户（内部受控写接口）
     */
    @PostMapping("/user/add")
    @ApiOperation(value = "新增用户", notes = "内部受控写接口：新增系统用户（字段白名单，密码取系统默认初始密码）")
    public AgileResult<Map<String, Object>> createUser(
            @RequestHeader(value = INTERNAL_TOKEN_HEADER, required = false) String internalToken,
            @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
            @RequestHeader(value = USER_HEADER, required = false) String userId,
            @RequestBody(required = false) JSONObject body) {
        return executeAction(internalToken, tenantId, userId, "user.add", () -> agileService.createUser(body));
    }

    /**
     * 新增部门（内部受控写接口）
     */
    @PostMapping("/dept/add")
    @ApiOperation(value = "新增部门", notes = "内部受控写接口：新增系统部门（字段白名单）")
    public AgileResult<Map<String, Object>> createDept(
            @RequestHeader(value = INTERNAL_TOKEN_HEADER, required = false) String internalToken,
            @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
            @RequestHeader(value = USER_HEADER, required = false) String userId,
            @RequestBody(required = false) JSONObject body) {
        return executeAction(internalToken, tenantId, userId, "dept.add", () -> agileService.createDept(body));
    }

    /**
     * 新增角色（内部受控写接口）
     */
    @PostMapping("/role/add")
    @ApiOperation(value = "新增角色", notes = "内部受控写接口：新增系统角色（字段白名单）")
    public AgileResult<Map<String, Object>> createRole(
            @RequestHeader(value = INTERNAL_TOKEN_HEADER, required = false) String internalToken,
            @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
            @RequestHeader(value = USER_HEADER, required = false) String userId,
            @RequestBody(required = false) JSONObject body) {
        return executeAction(internalToken, tenantId, userId, "role.add", () -> agileService.createRole(body));
    }

    /**
     * 统一内部令牌校验、开关校验、租户/用户上下文设置与清理、审计日志
     */
    private <T> AgileResult<T> executeAction(String internalToken, String tenantId, String userId, String action, Supplier<T> supplier) {
        if (!tokenEquals(internalToken, agileAiProperties.getInternalToken())) {
            return AgileResult.agileResult(AgileAiResultCode.INTERNAL_TOKEN_INVALID);
        }
        if (!agileAiProperties.isInternalActionEnabled()) {
            logger.warn("AI 内部写接口未启用，拒绝动作：{}", action);
            return AgileResult.agileResult(AgileAiResultCode.INTERNAL_ACTION_DISABLED);
        }
        String trimmedTenantId = tenantId == null ? "" : tenantId.trim();
        String resolvedTenantId = trimmedTenantId.isEmpty() ? AgileTenantUtil.getDefaultTenant() : trimmedTenantId;
        String resolvedUserId = userId == null ? "" : userId.trim();
        AgileBaseUser userData = new AgileBaseUser() {
            @Override
            public boolean isSuperAdmin() {
                return true;
            }
        };
        userData.setUserId(resolvedUserId);
        userData.setUserName(INTERNAL_USER_NAME);
        userData.setTenantId(resolvedTenantId);
        try {
            AgileSecurityContext.putTenantId(resolvedTenantId);
            AgileSecurityContext.putUserData(userData);
            T data = supplier.get();
            Object resultId = data instanceof Map ? ((Map<?, ?>) data).get("id") : null;
            logger.info("AI 内部受控动作成功：action={} tenant={} user={} id={}", action, resolvedTenantId, resolvedUserId, resultId);
            return AgileResult.success(data);
        } catch (RuntimeException ex) {
            logger.warn("AI 内部受控动作失败：action={} tenant={} user={} reason={}", action, resolvedTenantId, resolvedUserId, ex.getMessage());
            throw ex;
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
}
