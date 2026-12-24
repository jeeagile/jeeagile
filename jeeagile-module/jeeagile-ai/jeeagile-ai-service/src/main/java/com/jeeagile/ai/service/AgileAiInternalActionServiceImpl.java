package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jeeagile.core.constants.AgileDataScope;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.util.AgileStringUtil;
import com.jeeagile.frame.entity.system.AgileSysDept;
import com.jeeagile.frame.entity.system.AgileSysRole;
import com.jeeagile.frame.entity.system.AgileSysUser;
import com.jeeagile.frame.service.system.IAgileSysDeptService;
import com.jeeagile.frame.service.system.IAgileSysRoleService;
import com.jeeagile.frame.service.system.IAgileSysUserService;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * @author JeeAgile
 * @description AI 平台内部受控业务动作服务实现（仅新增系统用户/部门/角色，白名单字段 + 服务端确定性校验）
 */
@AgileService
public class AgileAiInternalActionServiceImpl implements IAgileAiInternalActionService {
    private static final String NORMAL_STATUS = "0";
    private static final String DISABLED_STATUS = "1";
    private static final String DEFAULT_PARENT_ID = "0";
    private static final int REMARK_MAX_LENGTH = 150;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Autowired
    private IAgileSysUserService agileSysUserService;
    @Autowired
    private IAgileSysDeptService agileSysDeptService;
    @Autowired
    private IAgileSysRoleService agileSysRoleService;

    @Override
    public Map<String, Object> createUser(Map<String, Object> payload) {
        Map<String, Object> safePayload = payload == null ? Collections.emptyMap() : payload;
        String userName = requireString(safePayload, "userName", "用户名");
        String nickName = stringValue(safePayload, "nickName");
        if (AgileStringUtil.isEmpty(nickName)) {
            nickName = userName;
        }
        String userSex = stringValue(safePayload, "userSex");
        if (AgileStringUtil.isEmpty(userSex)) {
            userSex = "2";
        }
        if (!"0".equals(userSex) && !"1".equals(userSex) && !"2".equals(userSex)) {
            throw new AgileValidateException("用户性别值不合法（0男 1女 2未知）！");
        }
        String userEmail = stringValue(safePayload, "userEmail");
        if (AgileStringUtil.isNotEmpty(userEmail) && !EMAIL_PATTERN.matcher(userEmail).matches()) {
            throw new AgileValidateException("邮箱格式不正确！");
        }
        String deptId = requireString(safePayload, "deptId", "所属部门");
        AgileSysDept dept = agileSysDeptService.getById(deptId);
        if (dept == null || AgileStringUtil.isEmpty(dept.getId())) {
            throw new AgileValidateException("所属部门不存在！");
        }
        if (DISABLED_STATUS.equals(dept.getDeptStatus())) {
            throw new AgileValidateException("所属部门已停用，不能分配用户！");
        }
        String userStatus = stringValue(safePayload, "userStatus");
        if (AgileStringUtil.isEmpty(userStatus)) {
            userStatus = NORMAL_STATUS;
        }
        if (!NORMAL_STATUS.equals(userStatus) && !DISABLED_STATUS.equals(userStatus)) {
            throw new AgileValidateException("用户状态必须为0或1（0正常 1停用）！");
        }
        Integer userSort = intValue(safePayload, "userSort", 0);
        String remark = stringValue(safePayload, "remark");
        if (remark != null && remark.length() > REMARK_MAX_LENGTH) {
            throw new AgileValidateException("备注最大长度为150！");
        }

        List<String> roleIdList = stringList(safePayload, "roleIdList");
        Set<String> checkedRoleIds = new LinkedHashSet<>();
        for (String roleId : roleIdList) {
            AgileSysRole role = agileSysRoleService.getById(roleId);
            if (role == null || AgileStringUtil.isEmpty(role.getId())) {
                throw new AgileValidateException("角色不存在：" + roleId + "！");
            }
            checkedRoleIds.add(roleId);
        }

        AgileSysUser user = new AgileSysUser();
        user.setUserName(userName);
        user.setNickName(nickName);
        user.setUserSex(userSex);
        user.setUserPhone(stringValue(safePayload, "userPhone"));
        user.setUserEmail(userEmail);
        user.setUserSort(userSort);
        user.setDeptId(deptId);
        user.setUserStatus(userStatus);
        user.setRemark(remark);
        user.setRoleIdList(new ArrayList<>(checkedRoleIds));
        user.setPostIdList(new ArrayList<>());
        user.validate();
        // 密码不通过 AI 通道传入：saveModel 空密码时取系统默认初始密码并加密
        agileSysUserService.saveModel(user);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", safeString(user.getId()));
        result.put("userName", safeString(user.getUserName()));
        result.put("nickName", safeString(user.getNickName()));
        result.put("deptId", safeString(user.getDeptId()));
        result.put("deptName", safeString(dept.getDeptName()));
        result.put("userStatus", safeString(user.getUserStatus()));
        result.put("roleIdList", new ArrayList<>(checkedRoleIds));
        return result;
    }

    @Override
    public Map<String, Object> createDept(Map<String, Object> payload) {
        Map<String, Object> safePayload = payload == null ? Collections.emptyMap() : payload;
        String deptCode = requireString(safePayload, "deptCode", "部门编码");
        String deptName = requireString(safePayload, "deptName", "部门名称");
        String parentId = stringValue(safePayload, "parentId");
        if (AgileStringUtil.isEmpty(parentId)) {
            parentId = DEFAULT_PARENT_ID;
        }
        if (!DEFAULT_PARENT_ID.equals(parentId)) {
            AgileSysDept parentDept = agileSysDeptService.getById(parentId);
            if (parentDept == null || AgileStringUtil.isEmpty(parentDept.getId())) {
                throw new AgileValidateException("上级部门不存在！");
            }
        }
        String deptStatus = stringValue(safePayload, "deptStatus");
        if (AgileStringUtil.isEmpty(deptStatus)) {
            deptStatus = NORMAL_STATUS;
        }
        if (!NORMAL_STATUS.equals(deptStatus) && !DISABLED_STATUS.equals(deptStatus)) {
            throw new AgileValidateException("部门状态必须为0或1（0正常 1停用）！");
        }
        Integer deptSort = intValue(safePayload, "deptSort", 0);
        String remark = stringValue(safePayload, "remark");
        if (remark != null && remark.length() > REMARK_MAX_LENGTH) {
            throw new AgileValidateException("备注最大长度为150！");
        }

        AgileSysDept dept = new AgileSysDept();
        dept.setParentId(parentId);
        dept.setDeptCode(deptCode);
        dept.setDeptName(deptName);
        dept.setDeptSort(deptSort);
        dept.setDeptStatus(deptStatus);
        dept.setRemark(remark);
        dept.validate();
        agileSysDeptService.saveModel(dept);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", safeString(dept.getId()));
        result.put("parentId", safeString(dept.getParentId()));
        result.put("deptCode", safeString(dept.getDeptCode()));
        result.put("deptName", safeString(dept.getDeptName()));
        result.put("deptSort", dept.getDeptSort() == null ? 0 : dept.getDeptSort());
        result.put("deptStatus", safeString(dept.getDeptStatus()));
        return result;
    }

    @Override
    public Map<String, Object> createRole(Map<String, Object> payload) {
        Map<String, Object> safePayload = payload == null ? Collections.emptyMap() : payload;
        String roleCode = requireString(safePayload, "roleCode", "角色编码");
        String roleName = requireString(safePayload, "roleName", "角色名称");
        String roleStatus = stringValue(safePayload, "roleStatus");
        if (AgileStringUtil.isEmpty(roleStatus)) {
            roleStatus = NORMAL_STATUS;
        }
        if (!NORMAL_STATUS.equals(roleStatus) && !DISABLED_STATUS.equals(roleStatus)) {
            throw new AgileValidateException("角色状态必须为0或1（0正常 1停用）！");
        }
        Integer roleSort = intValue(safePayload, "roleSort", 0);
        String dataScope = stringValue(safePayload, "dataScope");
        if (AgileStringUtil.isEmpty(dataScope)) {
            dataScope = AgileDataScope.ALL;
        }
        if (!AgileDataScope.isValid(dataScope)) {
            throw new AgileValidateException("数据范围值不合法！");
        }
        String remark = stringValue(safePayload, "remark");
        if (remark != null && remark.length() > REMARK_MAX_LENGTH) {
            throw new AgileValidateException("备注最大长度为150！");
        }

        LambdaQueryWrapper<AgileSysRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.and(wrapper -> wrapper
                .eq(AgileSysRole::getRoleCode, roleCode)
                .or()
                .eq(AgileSysRole::getRoleName, roleName));
        if (agileSysRoleService.count(queryWrapper) > 0) {
            throw new AgileValidateException("角色编码或角色名称已存在！");
        }

        AgileSysRole role = new AgileSysRole();
        role.setRoleCode(roleCode);
        role.setRoleName(roleName);
        role.setRoleStatus(roleStatus);
        role.setRoleSort(roleSort);
        role.setDataScope(dataScope);
        role.setRemark(remark);
        role.validate();
        agileSysRoleService.saveModel(role);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", safeString(role.getId()));
        result.put("roleCode", safeString(role.getRoleCode()));
        result.put("roleName", safeString(role.getRoleName()));
        result.put("roleStatus", safeString(role.getRoleStatus()));
        result.put("roleSort", role.getRoleSort() == null ? 0 : role.getRoleSort());
        result.put("dataScope", safeString(role.getDataScope()));
        return result;
    }

    private String requireString(Map<String, Object> payload, String key, String label) {
        String value = stringValue(payload, key);
        if (AgileStringUtil.isEmpty(value)) {
            throw new AgileValidateException(label + "不能为空！");
        }
        return value;
    }

    private String stringValue(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (value == null || value instanceof Boolean || value instanceof Collection || value instanceof Map) {
            return null;
        }
        if (value instanceof String) {
            String text = ((String) value).trim();
            return text.isEmpty() ? null : text;
        }
        if (value instanceof Number) {
            String text = String.valueOf(value).trim();
            return text.isEmpty() ? null : text;
        }
        return null;
    }

    private Integer intValue(Map<String, Object> payload, String key, int defaultValue) {
        Object value = payload.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number && !(value instanceof Boolean)) {
            long longValue = ((Number) value).longValue();
            if (longValue > Integer.MAX_VALUE || longValue < Integer.MIN_VALUE) {
                throw new AgileValidateException("字段 " + key + " 超出整数范围！");
            }
            return (int) longValue;
        }
        if (value instanceof String) {
            String text = ((String) value).trim();
            if (text.isEmpty()) {
                return defaultValue;
            }
            try {
                return Integer.valueOf(text);
            } catch (NumberFormatException ex) {
                throw new AgileValidateException("字段 " + key + " 必须为整数！");
            }
        }
        throw new AgileValidateException("字段 " + key + " 必须为整数！");
    }

    private List<String> stringList(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (value == null) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        if (value instanceof Collection) {
            for (Object item : (Collection<?>) value) {
                if (item == null || item instanceof Boolean || item instanceof Collection || item instanceof Map) {
                    continue;
                }
                String text = String.valueOf(item).trim();
                if (!text.isEmpty()) {
                    result.add(text);
                }
            }
            return result;
        }
        if (value instanceof String) {
            for (String part : ((String) value).split(",")) {
                String text = part.trim();
                if (!text.isEmpty()) {
                    result.add(text);
                }
            }
            return result;
        }
        return Collections.emptyList();
    }

    private String safeString(String value) {
        return value == null ? "" : value;
    }
}
