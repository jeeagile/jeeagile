package com.jeeagile.ai.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 平台鉴权用户信息
 */
@Data
@Accessors(chain = true)
public class AgileAiAuthUserVo implements Serializable {
    /**
     * 用户ID
     */
    private String userId;
    /**
     * 用户名
     */
    private String userName;
    /**
     * 租户ID
     */
    private String tenantId;
    /**
     * 租户编码
     */
    private String tenantCode;
    /**
     * 租户名称
     */
    private String tenantName;
    /**
     * 是否超级管理员（含租户管理员）
     */
    private boolean superAdmin;
    /**
     * 权限标识列表
     */
    private List<String> permissions;
    /**
     * 角色标识列表
     */
    private List<String> roles;
}
