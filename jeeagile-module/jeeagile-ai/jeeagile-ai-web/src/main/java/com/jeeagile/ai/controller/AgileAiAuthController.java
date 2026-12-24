package com.jeeagile.ai.controller;

import com.jeeagile.ai.config.AgileAiProperties;
import com.jeeagile.ai.result.AgileAiResultCode;
import com.jeeagile.ai.vo.AgileAiAuthUserVo;
import com.jeeagile.core.exception.AgileAuthException;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.result.AgileResultCode;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.security.user.AgileBaseUser;
import com.jeeagile.core.util.AgileStringUtil;
import com.jeeagile.core.util.tenant.AgileTenantUtil;
import com.jeeagile.frame.controller.AgileBaseController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 平台鉴权桥（供 Python 回源校验用户会话与权限）
 */
@RestController
@RequestMapping("/ai/auth")
public class AgileAiAuthController extends AgileBaseController {
    /**
     * 服务间内部鉴权请求头
     */
    public static final String INTERNAL_TOKEN_HEADER = "X-Agile-Internal-Token";
    /**
     * 全量权限标识
     */
    private static final String PERMISSION_ALL = "*:*:*";

    @Autowired
    private AgileAiProperties agileAiProperties;

    /**
     * 校验用户会话并返回 AI 平台鉴权用户信息（由 Shiro 全局 user 过滤保证已登录）
     */
    @GetMapping("/verify")
    public AgileResult<AgileAiAuthUserVo> verify(@RequestHeader(value = INTERNAL_TOKEN_HEADER, required = false) String internalToken) {
        if (!tokenEquals(internalToken, agileAiProperties.getInternalToken())) {
            return AgileResult.agileResult(AgileAiResultCode.INTERNAL_TOKEN_INVALID);
        }
        AgileBaseUser userData = AgileSecurityContext.getUserData();
        if (userData == null || AgileStringUtil.isEmpty(userData.getUserId())) {
            throw new AgileAuthException(AgileResultCode.FAIL_USER_INFO);
        }
        String tenantId = userData.getTenantId();
        if (AgileStringUtil.isEmpty(tenantId)) {
            tenantId = AgileSecurityContext.getTenantId();
        }
        if (AgileStringUtil.isEmpty(tenantId)) {
            tenantId = AgileTenantUtil.getDefaultTenant();
        }
        String userName = userData.getUserName();
        String tenantCode = userData.getTenantCode();
        String tenantName = userData.getTenantName();
        boolean superAdmin = userData.isSuperAdmin() || (AgileStringUtil.isNotEmpty(userName) && userName.equals(tenantCode));
        List<String> permissions;
        if (superAdmin) {
            permissions = Collections.singletonList(PERMISSION_ALL);
        } else {
            permissions = userData.getUserPermList() == null ? new ArrayList<>() : new ArrayList<>(userData.getUserPermList());
        }
        List<String> roles = userData.getUserRoleList() == null ? new ArrayList<>() : new ArrayList<>(userData.getUserRoleList());
        AgileAiAuthUserVo authUserVo = new AgileAiAuthUserVo()
                .setUserId(userData.getUserId())
                .setUserName(userName)
                .setTenantId(tenantId)
                .setTenantCode(tenantCode)
                .setTenantName(tenantName)
                .setSuperAdmin(superAdmin)
                .setPermissions(permissions)
                .setRoles(roles);
        return AgileResult.success(authUserVo);
    }

    /**
     * 常量时间比较内部令牌
     */
    private boolean tokenEquals(String provided, String expected) {
        byte[] left = (provided == null ? "" : provided).getBytes(StandardCharsets.UTF_8);
        byte[] right = (expected == null ? "" : expected).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(left, right);
    }
}
