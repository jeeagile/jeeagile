package com.jeeagile.ai.service;

import com.jeeagile.ai.entity.AgileAiKnowledge;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.frame.service.IAgileBaseService;

import java.util.List;

/**
 * @author JeeAgile
 * @description AI 知识库 Service 接口
 */
public interface IAgileAiKnowledgeService extends IAgileBaseService<AgileAiKnowledge> {
    /**
     * 查询启用的知识库下拉选项
     */
    List<AgileAiOptionVo> selectOptions();
}
