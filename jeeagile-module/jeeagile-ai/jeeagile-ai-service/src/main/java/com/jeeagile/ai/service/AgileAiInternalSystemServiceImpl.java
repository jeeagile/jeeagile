package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jeeagile.core.constants.AgileNormalDisable;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.security.user.AgileOnlineUser;
import com.jeeagile.core.security.util.AgileSecurityUtil;
import com.jeeagile.core.util.tenant.AgileTenantUtil;
import com.jeeagile.frame.entity.system.AgileSysDept;
import com.jeeagile.frame.entity.system.AgileSysDictData;
import com.jeeagile.frame.entity.system.AgileSysRole;
import com.jeeagile.frame.entity.system.AgileSysUser;
import com.jeeagile.frame.service.system.IAgileSysDeptService;
import com.jeeagile.frame.service.system.IAgileSysDictDataService;
import com.jeeagile.frame.service.system.IAgileSysRoleService;
import com.jeeagile.frame.service.system.IAgileSysUserService;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * @author JeeAgile
 * @description AI 平台内部只读系统服务实现（供 Python 内置系统 MCP 工具经内部接口调用）
 */
@AgileService
public class AgileAiInternalSystemServiceImpl implements IAgileAiInternalSystemService {
    private static final int ONLINE_LIST_DEFAULT_LIMIT = 50;
    private static final int ONLINE_LIST_MAX_LIMIT = 200;
    private static final int USER_SEARCH_DEFAULT_LIMIT = 20;
    private static final int USER_SEARCH_MAX_LIMIT = 50;
    private static final int DEPT_LIST_MAX_SIZE = 500;
    private static final int ROLE_LIST_MAX_SIZE = 500;
    private static final int KEYWORD_MAX_LENGTH = 50;
    private static final Pattern DICT_TYPE_PATTERN = Pattern.compile("^[A-Za-z0-9_:-]{1,50}$");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    @Autowired
    private IAgileSysUserService agileSysUserService;
    @Autowired
    private IAgileSysDeptService agileSysDeptService;
    @Autowired
    private IAgileSysDictDataService agileSysDictDataService;
    @Autowired
    private IAgileSysRoleService agileSysRoleService;

    @Override
    public Map<String, Object> selectOnlineSummary() {
        List<AgileOnlineUser> onlineUserList = loadOnlineUserList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("onlineCount", onlineUserList == null ? 0 : onlineUserList.size());
        result.put("sessionCount", countOnlineSession());
        result.put("tenantScoped", AgileTenantUtil.isTenantEnable());
        result.put("capturedAt", OffsetDateTime.now().withNano(0).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        return result;
    }

    @Override
    public Map<String, Object> selectOnlineList(String userName, Integer limit) {
        String keyword = normalizeKeyword(userName);
        int resolvedLimit = resolveLimit(limit, ONLINE_LIST_DEFAULT_LIMIT, ONLINE_LIST_MAX_LIMIT);
        List<AgileOnlineUser> onlineUserList = loadOnlineUserList();
        List<AgileOnlineUser> matchedList = new ArrayList<>();
        if (onlineUserList != null) {
            for (AgileOnlineUser onlineUser : onlineUserList) {
                if (onlineUser == null) {
                    continue;
                }
                if (!keyword.isEmpty() && !containsIgnoreCase(onlineUser.getUserName(), keyword)) {
                    continue;
                }
                matchedList.add(onlineUser);
            }
        }
        Collections.sort(matchedList, new Comparator<AgileOnlineUser>() {
            @Override
            public int compare(AgileOnlineUser left, AgileOnlineUser right) {
                Date leftTime = left.getLastAccessTime();
                Date rightTime = right.getLastAccessTime();
                if (leftTime == null && rightTime == null) {
                    return 0;
                }
                if (leftTime == null) {
                    return 1;
                }
                if (rightTime == null) {
                    return -1;
                }
                return rightTime.compareTo(leftTime);
            }
        });
        int total = matchedList.size();
        int endIndex = Math.min(total, resolvedLimit);
        List<Map<String, Object>> users = new ArrayList<>();
        for (int index = 0; index < endIndex; index++) {
            AgileOnlineUser onlineUser = matchedList.get(index);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("userName", safeString(onlineUser.getUserName()));
            item.put("deptName", safeString(onlineUser.getDeptName()));
            item.put("loginIp", safeString(onlineUser.getLoginIp()));
            item.put("loginAddress", safeString(onlineUser.getLoginAddress()));
            item.put("browserName", safeString(onlineUser.getBrowserName()));
            item.put("osName", safeString(onlineUser.getOsName()));
            item.put("startAccessTime", formatDate(onlineUser.getStartAccessTime()));
            item.put("lastAccessTime", formatDate(onlineUser.getLastAccessTime()));
            users.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("users", users);
        return result;
    }

    @Override
    public Map<String, Object> selectUserSearch(String keyword, Integer limit) {
        String normalizedKeyword = normalizeKeyword(keyword);
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> users = new ArrayList<>();
        result.put("users", users);
        if (normalizedKeyword.isEmpty()) {
            return result;
        }
        int resolvedLimit = resolveLimit(limit, USER_SEARCH_DEFAULT_LIMIT, USER_SEARCH_MAX_LIMIT);
        LambdaQueryWrapper<AgileSysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.and(wrapper -> wrapper
                .like(AgileSysUser::getUserName, normalizedKeyword)
                .or()
                .like(AgileSysUser::getNickName, normalizedKeyword));
        queryWrapper.orderByAsc(AgileSysUser::getUserSort);
        queryWrapper.orderByAsc(AgileSysUser::getId);
        queryWrapper.last("LIMIT " + resolvedLimit);
        List<AgileSysUser> userList = agileSysUserService.list(queryWrapper);
        Map<String, String> deptNameCache = new HashMap<>();
        if (userList != null) {
            for (AgileSysUser user : userList) {
                if (user == null) {
                    continue;
                }
                String deptId = safeString(user.getDeptId());
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("userId", safeString(user.getId()));
                item.put("userName", safeString(user.getUserName()));
                item.put("nickName", safeString(user.getNickName()));
                item.put("deptId", deptId);
                item.put("deptName", resolveDeptName(deptId, user, deptNameCache));
                item.put("userPhoneMask", maskPhone(user.getUserPhone()));
                item.put("userEmailMask", maskEmail(user.getUserEmail()));
                item.put("userStatus", safeString(user.getUserStatus()));
                users.add(item);
            }
        }
        return result;
    }

    @Override
    public Map<String, Object> selectDeptList() {
        LambdaQueryWrapper<AgileSysDept> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.orderByAsc(AgileSysDept::getDeptSort);
        queryWrapper.orderByAsc(AgileSysDept::getId);
        queryWrapper.last("LIMIT " + DEPT_LIST_MAX_SIZE);
        List<AgileSysDept> deptList = agileSysDeptService.list(queryWrapper);
        List<Map<String, Object>> depts = new ArrayList<>();
        if (deptList != null) {
            for (AgileSysDept dept : deptList) {
                if (dept == null) {
                    continue;
                }
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", safeString(dept.getId()));
                item.put("parentId", safeString(dept.getParentId()));
                item.put("deptCode", safeString(dept.getDeptCode()));
                item.put("deptName", safeString(dept.getDeptName()));
                item.put("deptStatus", safeString(dept.getDeptStatus()));
                depts.add(item);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("depts", depts);
        return result;
    }

    @Override
    public Map<String, Object> selectRoleList() {
        LambdaQueryWrapper<AgileSysRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.orderByAsc(AgileSysRole::getRoleSort);
        queryWrapper.orderByAsc(AgileSysRole::getId);
        queryWrapper.last("LIMIT " + ROLE_LIST_MAX_SIZE);
        List<AgileSysRole> roleList = agileSysRoleService.list(queryWrapper);
        List<Map<String, Object>> roles = new ArrayList<>();
        if (roleList != null) {
            for (AgileSysRole role : roleList) {
                if (role == null) {
                    continue;
                }
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", safeString(role.getId()));
                item.put("roleCode", safeString(role.getRoleCode()));
                item.put("roleName", safeString(role.getRoleName()));
                item.put("roleStatus", safeString(role.getRoleStatus()));
                item.put("dataScope", safeString(role.getDataScope()));
                roles.add(item);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("roles", roles);
        return result;
    }

    @Override
    public Map<String, Object> selectDictLookup(String dictType) {
        String normalizedDictType = dictType == null ? "" : dictType.trim();
        if (!DICT_TYPE_PATTERN.matcher(normalizedDictType).matches()) {
            throw new AgileValidateException("字典类型不合法！");
        }
        LambdaQueryWrapper<AgileSysDictData> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AgileSysDictData::getDictType, normalizedDictType);
        queryWrapper.eq(AgileSysDictData::getDictStatus, AgileNormalDisable.NORMAL);
        queryWrapper.orderByAsc(AgileSysDictData::getDictSort);
        List<AgileSysDictData> dictDataList = agileSysDictDataService.list(queryWrapper);
        List<Map<String, Object>> items = new ArrayList<>();
        if (dictDataList != null) {
            for (AgileSysDictData dictData : dictDataList) {
                if (dictData == null) {
                    continue;
                }
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("dictLabel", safeString(dictData.getDictLabel()));
                item.put("dictValue", safeString(dictData.getDictValue()));
                item.put("dictSort", dictData.getDictSort() == null ? 0 : dictData.getDictSort());
                items.add(item);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dictType", normalizedDictType);
        result.put("items", items);
        return result;
    }

    /**
     * 在线用户列表（Shiro EhCache 会话，租户过滤后的已登录用户；单元测试可覆写）
     */
    protected List<AgileOnlineUser> loadOnlineUserList() {
        return AgileSecurityUtil.getOnlineUserList();
    }

    /**
     * 原始活跃会话数（单元测试可覆写）
     */
    protected long countOnlineSession() {
        return AgileSecurityUtil.countOnlineUser();
    }

    private String resolveDeptName(String deptId, AgileSysUser user, Map<String, String> deptNameCache) {
        if (deptId.isEmpty()) {
            return safeString(user.getDeptName());
        }
        if (deptNameCache.containsKey(deptId)) {
            return deptNameCache.get(deptId);
        }
        String deptName = "";
        AgileSysDept dept = agileSysDeptService.getById(deptId);
        if (dept != null && dept.getDeptName() != null) {
            deptName = dept.getDeptName();
        } else {
            deptName = safeString(user.getDeptName());
        }
        deptNameCache.put(deptId, deptName);
        return deptName;
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null) {
            return "";
        }
        String value = keyword.trim();
        if (value.length() > KEYWORD_MAX_LENGTH) {
            value = value.substring(0, KEYWORD_MAX_LENGTH);
        }
        return value;
    }

    private int resolveLimit(Integer limit, int defaultLimit, int maxLimit) {
        if (limit == null) {
            return defaultLimit;
        }
        if (limit < 1) {
            return 1;
        }
        if (limit > maxLimit) {
            return maxLimit;
        }
        return limit;
    }

    private boolean containsIgnoreCase(String source, String keyword) {
        if (source == null) {
            return false;
        }
        return source.toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT));
    }

    private String safeString(String value) {
        return value == null ? "" : value;
    }

    private String formatDate(Date date) {
        if (date == null) {
            return "";
        }
        return DATE_TIME_FORMATTER.format(date.toInstant());
    }

    /**
     * 手机号脱敏（保留前 3 后 4，短号按长度收敛）
     */
    static String maskPhone(String phone) {
        if (phone == null) {
            return "";
        }
        String value = phone.trim();
        if (value.isEmpty()) {
            return "";
        }
        int length = value.length();
        if (length >= 11) {
            return value.substring(0, 3) + "****" + value.substring(length - 4);
        }
        if (length >= 7) {
            return value.substring(0, 2) + "****" + value.substring(length - 2);
        }
        if (length >= 3) {
            return value.substring(0, 1) + "****";
        }
        return "****";
    }

    /**
     * 邮箱脱敏（本地部分保留首字符）
     */
    static String maskEmail(String email) {
        if (email == null) {
            return "";
        }
        String value = email.trim();
        if (value.isEmpty()) {
            return "";
        }
        int atIndex = value.indexOf('@');
        if (atIndex >= 0) {
            String localPart = value.substring(0, atIndex);
            String domainPart = value.substring(atIndex);
            if (localPart.length() <= 1) {
                return "*" + domainPart;
            }
            return localPart.substring(0, 1) + "***" + domainPart;
        }
        if (value.length() <= 1) {
            return "*";
        }
        return value.substring(0, 1) + "***";
    }
}
