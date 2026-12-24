package com.jeeagile.ai.service;

import com.jeeagile.ai.entity.AgileAiSkill;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.frame.service.IAgileBaseService;

import java.util.List;

/**
 * @author JeeAgile
 * @description AI 技能 Service 接口
 */
public interface IAgileAiSkillService extends IAgileBaseService<AgileAiSkill> {
    /**
     * 查询启用的技能下拉选项
     */
    List<AgileAiOptionVo> selectOptions();
}
