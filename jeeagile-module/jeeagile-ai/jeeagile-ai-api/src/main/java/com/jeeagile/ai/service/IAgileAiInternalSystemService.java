package com.jeeagile.ai.service;

import java.util.Map;

/**
 * @author JeeAgile
 * @description AI 平台内部只读系统服务（供 Python 内置系统 MCP 工具经内部接口调用，全部只读且仅返回脱敏字段）
 */
public interface IAgileAiInternalSystemService {
    /**
     * 在线人数汇总
     */
    Map<String, Object> selectOnlineSummary();

    /**
     * 在线用户列表
     */
    Map<String, Object> selectOnlineList(String userName, Integer limit);

    /**
     * 用户检索
     */
    Map<String, Object> selectUserSearch(String keyword, Integer limit);

    /**
     * 部门列表
     */
    Map<String, Object> selectDeptList();

    /**
     * 角色列表
     */
    Map<String, Object> selectRoleList();

    /**
     * 字典项查询
     */
    Map<String, Object> selectDictLookup(String dictType);
}
