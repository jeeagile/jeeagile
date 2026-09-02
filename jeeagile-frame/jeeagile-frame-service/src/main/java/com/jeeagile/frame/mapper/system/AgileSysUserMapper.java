package com.jeeagile.frame.mapper.system;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jeeagile.frame.annotation.AgileDataScope;
import com.jeeagile.frame.annotation.AgileMapper;
import com.jeeagile.frame.mapper.AgileBaseMapper;
import com.jeeagile.frame.entity.system.AgileSysUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description
 */
@AgileMapper
public interface AgileSysUserMapper extends AgileBaseMapper<AgileSysUser> {
    /**
     * 分页查询（带数据权限）
     * 参考 BaseMapper 的 default 实现，通过 selectList 实现分页
     */
    @AgileDataScope
    default <P extends IPage<AgileSysUser>> P selectPage(P page, @Param("ew") Wrapper<AgileSysUser> queryWrapper) {
        page.setRecords(selectList(page, queryWrapper));
        return page;
    }
}
