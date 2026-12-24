package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jeeagile.ai.entity.AgileAiSkill;
import com.jeeagile.ai.mapper.AgileAiSkillMapper;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.core.constants.AgileSwitchStatus;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.util.AgileStringUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 技能 Service 实现
 */
@AgileService
public class AgileAiSkillServiceImpl extends AgileAiBaseServiceImpl<AgileAiSkillMapper, AgileAiSkill> implements IAgileAiSkillService {
    @Override
    public LambdaQueryWrapper<AgileAiSkill> queryWrapper(AgileAiSkill agileAiSkill) {
        LambdaQueryWrapper<AgileAiSkill> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (agileAiSkill != null) {
            if (AgileStringUtil.isNotEmpty(agileAiSkill.getSkillCode())) {
                lambdaQueryWrapper.like(AgileAiSkill::getSkillCode, agileAiSkill.getSkillCode());
            }
            if (AgileStringUtil.isNotEmpty(agileAiSkill.getSkillName())) {
                lambdaQueryWrapper.like(AgileAiSkill::getSkillName, agileAiSkill.getSkillName());
            }
            if (AgileStringUtil.isNotEmpty(agileAiSkill.getSkillStatus())) {
                lambdaQueryWrapper.eq(AgileAiSkill::getSkillStatus, agileAiSkill.getSkillStatus());
            }
        }
        lambdaQueryWrapper.orderByAsc(AgileAiSkill::getSort).orderByAsc(AgileAiSkill::getSkillCode);
        return lambdaQueryWrapper;
    }

    @Override
    public void validateModel(AgileAiSkill agileAiSkill) {
        LambdaQueryWrapper<AgileAiSkill> queryWrapper = new LambdaQueryWrapper<>();
        if (AgileStringUtil.isNotEmpty(agileAiSkill.getId())) {
            queryWrapper.ne(AgileAiSkill::getId, agileAiSkill.getId());
        }
        queryWrapper.eq(AgileAiSkill::getSkillCode, agileAiSkill.getSkillCode() == null ? null : agileAiSkill.getSkillCode().trim());
        if (this.count(queryWrapper) > 0) {
            throw new AgileValidateException("技能编码已存在！");
        }
    }

    @Override
    public void saveModelBefore(AgileAiSkill agileAiSkill) {
        if (AgileStringUtil.isEmpty(agileAiSkill.getSkillStatus())) {
            agileAiSkill.setSkillStatus(AgileSwitchStatus.DISABLE);
        }
        if (agileAiSkill.getSkillCode() != null) {
            agileAiSkill.setSkillCode(agileAiSkill.getSkillCode().trim());
        }
        if (agileAiSkill.getSkillName() != null) {
            agileAiSkill.setSkillName(agileAiSkill.getSkillName().trim());
        }
    }

    @Override
    public void updateModelBefore(AgileAiSkill agileAiSkill) {
        AgileAiSkill original = this.getById(agileAiSkill.getId());
        if (original == null) {
            throw new AgileValidateException("技能不存在！");
        }
        if (AgileStringUtil.isEmpty(agileAiSkill.getSkillStatus())) {
            agileAiSkill.setSkillStatus(original.getSkillStatus());
        }
        if (agileAiSkill.getSkillCode() == null) {
            agileAiSkill.setSkillCode(original.getSkillCode());
        } else {
            agileAiSkill.setSkillCode(agileAiSkill.getSkillCode().trim());
        }
        if (agileAiSkill.getSkillName() == null) {
            agileAiSkill.setSkillName(original.getSkillName());
        } else {
            agileAiSkill.setSkillName(agileAiSkill.getSkillName().trim());
        }
        agileAiSkill.setUpdateValue();
    }

    @Override
    public List<AgileAiOptionVo> selectOptions() {
        LambdaQueryWrapper<AgileAiSkill> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AgileAiSkill::getSkillStatus, AgileSwitchStatus.ENABLE);
        queryWrapper.orderByAsc(AgileAiSkill::getSort).orderByAsc(AgileAiSkill::getSkillCode);
        List<AgileAiSkill> skillList = this.list(queryWrapper);
        List<AgileAiOptionVo> optionList = new ArrayList<>();
        if (skillList != null) {
            for (AgileAiSkill skill : skillList) {
                optionList.add(new AgileAiOptionVo()
                        .setId(skill.getId())
                        .setCode(skill.getSkillCode())
                        .setName(skill.getSkillName())
                        .setStatus(skill.getSkillStatus())
                        .setDesc(skill.getSkillDesc()));
            }
        }
        return optionList;
    }
}
