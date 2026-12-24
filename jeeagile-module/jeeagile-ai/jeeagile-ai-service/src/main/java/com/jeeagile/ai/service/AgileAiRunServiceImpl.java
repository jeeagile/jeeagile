package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jeeagile.ai.entity.AgileAiWorkflow;
import com.jeeagile.ai.entity.AgileAiWorkflowNodeRun;
import com.jeeagile.ai.entity.AgileAiWorkflowRun;
import com.jeeagile.ai.mapper.AgileAiWorkflowMapper;
import com.jeeagile.ai.mapper.AgileAiWorkflowNodeRunMapper;
import com.jeeagile.ai.mapper.AgileAiWorkflowRunMapper;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.util.AgileStringUtil;
import com.jeeagile.frame.page.AgilePage;
import com.jeeagile.frame.page.AgilePageable;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author JeeAgile
 * @description AI 工作流执行记录 Service 实现
 */
@AgileService
public class AgileAiRunServiceImpl extends AgileAiBaseServiceImpl<AgileAiWorkflowRunMapper, AgileAiWorkflowRun> implements IAgileAiRunService {
    @Autowired
    private AgileAiWorkflowMapper agileAiWorkflowMapper;
    @Autowired
    private AgileAiWorkflowNodeRunMapper agileAiWorkflowNodeRunMapper;

    @Override
    public LambdaQueryWrapper<AgileAiWorkflowRun> queryWrapper(AgileAiWorkflowRun agileAiWorkflowRun) {
        LambdaQueryWrapper<AgileAiWorkflowRun> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (agileAiWorkflowRun != null) {
            if (AgileStringUtil.isNotEmpty(agileAiWorkflowRun.getWorkflowId())) {
                lambdaQueryWrapper.eq(AgileAiWorkflowRun::getWorkflowId, agileAiWorkflowRun.getWorkflowId());
            }
            if (AgileStringUtil.isNotEmpty(agileAiWorkflowRun.getRunStatus())) {
                lambdaQueryWrapper.eq(AgileAiWorkflowRun::getRunStatus, agileAiWorkflowRun.getRunStatus());
            }
            if (AgileStringUtil.isNotEmpty(agileAiWorkflowRun.getRunMode())) {
                lambdaQueryWrapper.eq(AgileAiWorkflowRun::getRunMode, agileAiWorkflowRun.getRunMode());
            }
        }
        lambdaQueryWrapper.orderByDesc(AgileAiWorkflowRun::getStartTime);
        lambdaQueryWrapper.orderByDesc(AgileAiWorkflowRun::getId);
        return lambdaQueryWrapper;
    }

    @Override
    public AgilePage<AgileAiWorkflowRun> selectRunPage(AgilePageable<AgileAiWorkflowRun> agilePageable) {
        if (agilePageable == null) {
            agilePageable = new AgilePageable<>();
        }
        AgileAiWorkflowRun queryCond = agilePageable.getQueryCond();
        LambdaQueryWrapper<AgileAiWorkflowRun> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (queryCond != null) {
            if (AgileStringUtil.isNotEmpty(queryCond.getWorkflowId())) {
                lambdaQueryWrapper.eq(AgileAiWorkflowRun::getWorkflowId, queryCond.getWorkflowId());
            }
            if (AgileStringUtil.isNotEmpty(queryCond.getRunStatus())) {
                lambdaQueryWrapper.eq(AgileAiWorkflowRun::getRunStatus, queryCond.getRunStatus());
            }
            if (AgileStringUtil.isNotEmpty(queryCond.getRunMode())) {
                lambdaQueryWrapper.eq(AgileAiWorkflowRun::getRunMode, queryCond.getRunMode());
            }
            if (queryCond.getStartTime() != null) {
                lambdaQueryWrapper.ge(AgileAiWorkflowRun::getStartTime, queryCond.getStartTime());
            }
            if (queryCond.getEndTime() != null) {
                lambdaQueryWrapper.le(AgileAiWorkflowRun::getStartTime, queryCond.getEndTime());
            }
        }
        lambdaQueryWrapper.orderByDesc(AgileAiWorkflowRun::getStartTime);
        lambdaQueryWrapper.orderByDesc(AgileAiWorkflowRun::getId);
        AgilePage<AgileAiWorkflowRun> agilePage = this.page(new AgilePage<>(agilePageable.getCurrentPage(),
                AgileAiBaseServiceImpl.clampPageSize(agilePageable.getPageSize())), lambdaQueryWrapper);
        if (agilePage != null && agilePage.getRecords() != null && !agilePage.getRecords().isEmpty()) {
            Set<String> workflowIds = new LinkedHashSet<>();
            for (AgileAiWorkflowRun run : agilePage.getRecords()) {
                if (run != null && AgileStringUtil.isNotEmpty(run.getWorkflowId())) {
                    workflowIds.add(run.getWorkflowId());
                }
            }
            if (!workflowIds.isEmpty()) {
                List<AgileAiWorkflow> workflowList = agileAiWorkflowMapper.selectBatchIds(workflowIds);
                Map<String, String> workflowNameMap = new HashMap<>();
                if (workflowList != null) {
                    for (AgileAiWorkflow workflow : workflowList) {
                        if (workflow != null && workflow.getId() != null) {
                            workflowNameMap.put(workflow.getId(), workflow.getWorkflowName());
                        }
                    }
                }
                for (AgileAiWorkflowRun run : agilePage.getRecords()) {
                    if (run != null && AgileStringUtil.isNotEmpty(run.getWorkflowId())) {
                        run.setWorkflowName(workflowNameMap.get(run.getWorkflowId()));
                    }
                }
            }
        }
        return agilePage;
    }

    @Override
    public AgileAiWorkflowRun selectRunDetail(Serializable runId) {
        AgileAiWorkflowRun agileAiWorkflowRun = this.getById(runId);
        if (agileAiWorkflowRun == null) {
            throw new AgileValidateException("运行记录不存在！");
        }
        if (AgileStringUtil.isNotEmpty(agileAiWorkflowRun.getWorkflowId())) {
            AgileAiWorkflow workflow = agileAiWorkflowMapper.selectById(agileAiWorkflowRun.getWorkflowId());
            if (workflow != null) {
                agileAiWorkflowRun.setWorkflowName(workflow.getWorkflowName());
            }
        }
        return agileAiWorkflowRun;
    }

    @Override
    public List<AgileAiWorkflowNodeRun> selectRunNodes(Serializable runId) {
        if (this.getById(runId) == null) {
            throw new AgileValidateException("运行记录不存在！");
        }
        LambdaQueryWrapper<AgileAiWorkflowNodeRun> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(AgileAiWorkflowNodeRun::getRunId, runId);
        lambdaQueryWrapper.orderByAsc(AgileAiWorkflowNodeRun::getStartTime);
        lambdaQueryWrapper.orderByAsc(AgileAiWorkflowNodeRun::getId);
        List<AgileAiWorkflowNodeRun> nodeRunList = agileAiWorkflowNodeRunMapper.selectList(lambdaQueryWrapper);
        return nodeRunList == null ? new ArrayList<>() : nodeRunList;
    }
}
