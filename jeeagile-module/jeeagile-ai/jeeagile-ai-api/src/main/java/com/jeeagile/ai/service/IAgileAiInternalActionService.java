package com.jeeagile.ai.service;

import java.util.Map;

/**
 * @author JeeAgile
 * @description AI 平台内部受控业务动作服务（供 Python 交互式表单经内部接口调用，仅新增且字段白名单）
 */
public interface IAgileAiInternalActionService {
    /**
     * 新增用户（字段白名单，密码使用系统默认初始密码）
     */
    Map<String, Object> createUser(Map<String, Object> payload);

    /**
     * 新增部门（字段白名单）
     */
    Map<String, Object> createDept(Map<String, Object> payload);

    /**
     * 新增角色（字段白名单）
     */
    Map<String, Object> createRole(Map<String, Object> payload);
}
