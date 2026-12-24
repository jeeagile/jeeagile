package com.jeeagile.ai.service;

import com.jeeagile.ai.entity.AgileAiWorkflow;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.ai.vo.AgileAiWorkflowDraftVo;
import com.jeeagile.frame.service.IAgileBaseService;

import java.io.Serializable;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 工作流 Service 接口
 */
public interface IAgileAiWorkflowService extends IAgileBaseService<AgileAiWorkflow> {
    /**
     * 查询可用工作流下拉选项（排除停用）
     */
    List<AgileAiOptionVo> selectOptions();

    /**
     * 获取工作流草稿
     */
    AgileAiWorkflowDraftVo selectDraft(Serializable id);

    /**
     * 保存工作流草稿（定义 + 布局）
     */
    boolean updateDraft(Serializable id, String draftDefinition, String draftLayout);

    /**
     * 保存工作流画布布局
     */
    boolean updateLayout(Serializable id, String layout);

    /**
     * 发布工作流（草稿复制为发布版本，版本号 +1）
     */
    AgileAiWorkflow updateRelease(Serializable id);
}
