package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jeeagile.ai.entity.AgileAiWorkflow;
import com.jeeagile.ai.mapper.AgileAiWorkflowMapper;
import com.jeeagile.ai.util.AgileAiConfigValidator;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.ai.vo.AgileAiWorkflowDraftVo;
import com.jeeagile.core.exception.AgileFrameException;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.util.AgileStringUtil;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 工作流 Service 实现
 */
@AgileService
public class AgileAiWorkflowServiceImpl extends AgileAiBaseServiceImpl<AgileAiWorkflowMapper, AgileAiWorkflow> implements IAgileAiWorkflowService {
    @Override
    public LambdaQueryWrapper<AgileAiWorkflow> queryWrapper(AgileAiWorkflow agileAiWorkflow) {
        LambdaQueryWrapper<AgileAiWorkflow> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (agileAiWorkflow != null) {
            if (AgileStringUtil.isNotEmpty(agileAiWorkflow.getWorkflowCode())) {
                lambdaQueryWrapper.like(AgileAiWorkflow::getWorkflowCode, agileAiWorkflow.getWorkflowCode());
            }
            if (AgileStringUtil.isNotEmpty(agileAiWorkflow.getWorkflowName())) {
                lambdaQueryWrapper.like(AgileAiWorkflow::getWorkflowName, agileAiWorkflow.getWorkflowName());
            }
            if (AgileStringUtil.isNotEmpty(agileAiWorkflow.getWorkflowStatus())) {
                lambdaQueryWrapper.eq(AgileAiWorkflow::getWorkflowStatus, agileAiWorkflow.getWorkflowStatus());
            }
        }
        lambdaQueryWrapper.orderByAsc(AgileAiWorkflow::getSort).orderByAsc(AgileAiWorkflow::getWorkflowCode);
        return lambdaQueryWrapper;
    }

    @Override
    public void validateModel(AgileAiWorkflow agileAiWorkflow) {
        LambdaQueryWrapper<AgileAiWorkflow> queryWrapper = new LambdaQueryWrapper<>();
        if (AgileStringUtil.isNotEmpty(agileAiWorkflow.getId())) {
            queryWrapper.ne(AgileAiWorkflow::getId, agileAiWorkflow.getId());
        }
        queryWrapper.eq(AgileAiWorkflow::getWorkflowCode, agileAiWorkflow.getWorkflowCode() == null ? null : agileAiWorkflow.getWorkflowCode().trim());
        if (this.count(queryWrapper) > 0) {
            throw new AgileValidateException("工作流编码已存在！");
        }
    }

    @Override
    public void saveModelBefore(AgileAiWorkflow agileAiWorkflow) {
        if (AgileStringUtil.isEmpty(agileAiWorkflow.getWorkflowStatus())) {
            agileAiWorkflow.setWorkflowStatus("0");
        }
        agileAiWorkflow.setReleaseVersion(0);
        if (agileAiWorkflow.getWorkflowCode() != null) {
            agileAiWorkflow.setWorkflowCode(agileAiWorkflow.getWorkflowCode().trim());
        }
        if (agileAiWorkflow.getWorkflowName() != null) {
            agileAiWorkflow.setWorkflowName(agileAiWorkflow.getWorkflowName().trim());
        }
    }

    @Override
    public void updateModelBefore(AgileAiWorkflow agileAiWorkflow) {
        AgileAiWorkflow original = this.getById(agileAiWorkflow.getId());
        if (original == null) {
            throw new AgileValidateException("工作流不存在！");
        }
        agileAiWorkflow.setDraftDefinition(original.getDraftDefinition());
        agileAiWorkflow.setDraftLayout(original.getDraftLayout());
        agileAiWorkflow.setReleaseDefinition(original.getReleaseDefinition());
        agileAiWorkflow.setReleaseLayout(original.getReleaseLayout());
        agileAiWorkflow.setReleaseVersion(original.getReleaseVersion());
        if (AgileStringUtil.isEmpty(agileAiWorkflow.getWorkflowStatus())) {
            agileAiWorkflow.setWorkflowStatus(original.getWorkflowStatus());
        }
        if (agileAiWorkflow.getWorkflowCode() == null) {
            agileAiWorkflow.setWorkflowCode(original.getWorkflowCode());
        } else {
            agileAiWorkflow.setWorkflowCode(agileAiWorkflow.getWorkflowCode().trim());
        }
        if (agileAiWorkflow.getWorkflowName() == null) {
            agileAiWorkflow.setWorkflowName(original.getWorkflowName());
        } else {
            agileAiWorkflow.setWorkflowName(agileAiWorkflow.getWorkflowName().trim());
        }
        agileAiWorkflow.setUpdateValue();
    }

    @Override
    public AgileAiWorkflowDraftVo selectDraft(Serializable id) {
        AgileAiWorkflow agileAiWorkflow = this.getById(id);
        if (agileAiWorkflow == null) {
            throw new AgileValidateException("工作流不存在！");
        }
        return new AgileAiWorkflowDraftVo()
                .setWorkflow(agileAiWorkflow)
                .setDraftDefinition(agileAiWorkflow.getDraftDefinition())
                .setDraftLayout(agileAiWorkflow.getDraftLayout());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateDraft(Serializable id, String draftDefinition, String draftLayout) {
        AgileAiWorkflow agileAiWorkflow = this.getById(id);
        if (agileAiWorkflow == null) {
            throw new AgileValidateException("工作流不存在！");
        }
        LambdaUpdateWrapper<AgileAiWorkflow> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(AgileAiWorkflow::getId, id);
        updateWrapper.set(AgileAiWorkflow::getDraftDefinition, draftDefinition);
        updateWrapper.set(AgileAiWorkflow::getDraftLayout, draftLayout);
        updateWrapper.set(AgileAiWorkflow::getUpdateUser, AgileSecurityContext.getUserId());
        updateWrapper.set(AgileAiWorkflow::getUpdateTime, new Date());
        return this.update(updateWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateLayout(Serializable id, String layout) {
        AgileAiWorkflow agileAiWorkflow = this.getById(id);
        if (agileAiWorkflow == null) {
            throw new AgileValidateException("工作流不存在！");
        }
        LambdaUpdateWrapper<AgileAiWorkflow> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(AgileAiWorkflow::getId, id);
        updateWrapper.set(AgileAiWorkflow::getDraftLayout, layout);
        updateWrapper.set(AgileAiWorkflow::getUpdateUser, AgileSecurityContext.getUserId());
        updateWrapper.set(AgileAiWorkflow::getUpdateTime, new Date());
        return this.update(updateWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgileAiWorkflow updateRelease(Serializable id) {
        AgileAiWorkflow agileAiWorkflow = this.getById(id);
        if (agileAiWorkflow == null) {
            throw new AgileValidateException("工作流不存在！");
        }
        String draftDefinition = agileAiWorkflow.getDraftDefinition();
        if (AgileStringUtil.isEmpty(draftDefinition) || draftDefinition.trim().isEmpty()) {
            throw new AgileValidateException("草稿定义为空，无法发布！");
        }
        int nextVersion = (agileAiWorkflow.getReleaseVersion() == null ? 0 : agileAiWorkflow.getReleaseVersion()) + 1;
        String userId = AgileSecurityContext.getUserId();
        Date now = new Date();
        LambdaUpdateWrapper<AgileAiWorkflow> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(AgileAiWorkflow::getId, id);
        updateWrapper.set(AgileAiWorkflow::getReleaseDefinition, agileAiWorkflow.getDraftDefinition());
        updateWrapper.set(AgileAiWorkflow::getReleaseLayout, agileAiWorkflow.getDraftLayout());
        updateWrapper.set(AgileAiWorkflow::getReleaseVersion, nextVersion);
        updateWrapper.set(AgileAiWorkflow::getWorkflowStatus, "1");
        updateWrapper.set(AgileAiWorkflow::getUpdateUser, userId);
        updateWrapper.set(AgileAiWorkflow::getUpdateTime, now);
        if (!this.update(updateWrapper)) {
            throw new AgileFrameException("工作流发布失败！");
        }
        agileAiWorkflow.setReleaseDefinition(agileAiWorkflow.getDraftDefinition());
        agileAiWorkflow.setReleaseLayout(agileAiWorkflow.getDraftLayout());
        agileAiWorkflow.setReleaseVersion(nextVersion);
        agileAiWorkflow.setWorkflowStatus("1");
        agileAiWorkflow.setUpdateUser(userId);
        agileAiWorkflow.setUpdateTime(now);
        return agileAiWorkflow;
    }

    @Override
    public List<AgileAiOptionVo> selectOptions() {
        LambdaQueryWrapper<AgileAiWorkflow> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.ne(AgileAiWorkflow::getWorkflowStatus, "2");
        queryWrapper.orderByAsc(AgileAiWorkflow::getSort).orderByAsc(AgileAiWorkflow::getWorkflowCode);
        List<AgileAiWorkflow> workflowList = this.list(queryWrapper);
        List<AgileAiOptionVo> optionList = new ArrayList<>();
        if (workflowList != null) {
            for (AgileAiWorkflow workflow : workflowList) {
                optionList.add(new AgileAiOptionVo()
                        .setId(workflow.getId())
                        .setCode(workflow.getWorkflowCode())
                        .setName(workflow.getWorkflowName())
                        .setType(workflow.getWorkflowStatus())
                        .setStatus(workflow.getWorkflowStatus())
                        .setDesc(workflow.getWorkflowDesc()));
            }
        }
        return optionList;
    }
}
