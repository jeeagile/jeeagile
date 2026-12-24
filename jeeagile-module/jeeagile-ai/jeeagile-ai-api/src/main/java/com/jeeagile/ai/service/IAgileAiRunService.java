package com.jeeagile.ai.service;

import com.jeeagile.ai.entity.AgileAiWorkflowNodeRun;
import com.jeeagile.ai.entity.AgileAiWorkflowRun;
import com.jeeagile.frame.page.AgilePage;
import com.jeeagile.frame.page.AgilePageable;
import com.jeeagile.frame.service.IAgileBaseService;

import java.io.Serializable;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 工作流执行记录 Service 接口
 */
public interface IAgileAiRunService extends IAgileBaseService<AgileAiWorkflowRun> {
    /**
     * 分页查询执行记录（支持 workflowId/runStatus/runMode/startTime 范围，映射工作流名称）
     */
    AgilePage<AgileAiWorkflowRun> selectRunPage(AgilePageable<AgileAiWorkflowRun> agilePageable);

    /**
     * 查询执行记录详情（映射工作流名称）
     */
    AgileAiWorkflowRun selectRunDetail(Serializable runId);

    /**
     * 查询执行记录节点（start_time 升序）
     */
    List<AgileAiWorkflowNodeRun> selectRunNodes(Serializable runId);
}
