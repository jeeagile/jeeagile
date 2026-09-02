package com.jeeagile.frame.mapper.system;

import com.jeeagile.frame.annotation.AgileMapper;
import com.jeeagile.frame.mapper.AgileTreeMapper;
import com.jeeagile.frame.entity.system.AgileSysMenu;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description
 */
@AgileMapper
public interface AgileSysMenuMapper extends AgileTreeMapper<AgileSysMenu> {

    /**
     * 查询角色的叶子节点菜单ID（没有子节点的菜单）
     * @param roleId 角色ID
     * @return 叶子节点菜单ID列表
     */
    List<String> selectLeafMenuIdsByRoleId(@Param("roleId") String roleId);
}
