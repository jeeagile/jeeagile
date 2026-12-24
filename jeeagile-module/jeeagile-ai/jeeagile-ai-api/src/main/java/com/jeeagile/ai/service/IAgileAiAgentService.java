package com.jeeagile.ai.service;

import com.jeeagile.ai.entity.AgileAiAgent;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.frame.service.IAgileBaseService;

import java.util.List;

/**
 * @author JeeAgile
 * @description AI 智能体 Service 接口
 */
public interface IAgileAiAgentService extends IAgileBaseService<AgileAiAgent> {
    /**
     * 查询启用的智能体下拉选项
     */
    List<AgileAiOptionVo> selectOptions();
}
