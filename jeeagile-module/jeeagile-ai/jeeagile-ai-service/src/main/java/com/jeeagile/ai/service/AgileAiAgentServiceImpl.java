package com.jeeagile.ai.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jeeagile.ai.entity.AgileAiAgent;
import com.jeeagile.ai.entity.AgileAiAgentKnowledge;
import com.jeeagile.ai.entity.AgileAiAgentTool;
import com.jeeagile.ai.mapper.AgileAiAgentKnowledgeMapper;
import com.jeeagile.ai.mapper.AgileAiAgentMapper;
import com.jeeagile.ai.mapper.AgileAiAgentToolMapper;
import com.jeeagile.ai.mapper.AgileAiKnowledgeMapper;
import com.jeeagile.ai.mapper.AgileAiModelMapper;
import com.jeeagile.ai.mapper.AgileAiToolMapper;
import com.jeeagile.ai.mapper.AgileAiWorkflowMapper;
import com.jeeagile.ai.util.AgileAiConfigValidator;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.core.constants.AgileSwitchStatus;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.util.AgileStringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 智能体 Service 实现
 */
@AgileService
public class AgileAiAgentServiceImpl extends AgileAiBaseServiceImpl<AgileAiAgentMapper, AgileAiAgent> implements IAgileAiAgentService {
    @Autowired
    private AgileAiAgentToolMapper agileAiAgentToolMapper;
    @Autowired
    private AgileAiAgentKnowledgeMapper agileAiAgentKnowledgeMapper;
    @Autowired
    private AgileAiToolMapper agileAiToolMapper;
    @Autowired
    private AgileAiKnowledgeMapper agileAiKnowledgeMapper;
    @Autowired
    private AgileAiWorkflowMapper agileAiWorkflowMapper;
    @Autowired
    private AgileAiModelMapper agileAiModelMapper;

    @Override
    public LambdaQueryWrapper<AgileAiAgent> queryWrapper(AgileAiAgent agileAiAgent) {
        LambdaQueryWrapper<AgileAiAgent> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (agileAiAgent != null) {
            if (AgileStringUtil.isNotEmpty(agileAiAgent.getAgentCode())) {
                lambdaQueryWrapper.like(AgileAiAgent::getAgentCode, agileAiAgent.getAgentCode());
            }
            if (AgileStringUtil.isNotEmpty(agileAiAgent.getAgentName())) {
                lambdaQueryWrapper.like(AgileAiAgent::getAgentName, agileAiAgent.getAgentName());
            }
            if (AgileStringUtil.isNotEmpty(agileAiAgent.getAgentType())) {
                lambdaQueryWrapper.eq(AgileAiAgent::getAgentType, agileAiAgent.getAgentType());
            }
            if (AgileStringUtil.isNotEmpty(agileAiAgent.getAgentStatus())) {
                lambdaQueryWrapper.eq(AgileAiAgent::getAgentStatus, agileAiAgent.getAgentStatus());
            }
        }
        lambdaQueryWrapper.orderByAsc(AgileAiAgent::getSort).orderByAsc(AgileAiAgent::getAgentCode);
        return lambdaQueryWrapper;
    }

    @Override
    public void validateModel(AgileAiAgent agileAiAgent) {
        LambdaQueryWrapper<AgileAiAgent> queryWrapper = new LambdaQueryWrapper<>();
        if (AgileStringUtil.isNotEmpty(agileAiAgent.getId())) {
            queryWrapper.ne(AgileAiAgent::getId, agileAiAgent.getId());
        }
        queryWrapper.eq(AgileAiAgent::getAgentCode, agileAiAgent.getAgentCode() == null ? null : agileAiAgent.getAgentCode().trim());
        if (this.count(queryWrapper) > 0) {
            throw new AgileValidateException("智能体编码已存在！");
        }
        String agentType = agileAiAgent.getAgentType() == null ? null : agileAiAgent.getAgentType().trim();
        if (agentType == null || !AgileAiConfigValidator.AGENT_TYPES.contains(agentType)) {
            throw new AgileValidateException("智能体类型非法！");
        }
        if (AgileStringUtil.isNotEmpty(agileAiAgent.getModelId())) {
            if (agileAiModelMapper.selectById(agileAiAgent.getModelId().trim()) == null) {
                throw new AgileValidateException("模型不存在！");
            }
        }
        if ("workflow".equals(agentType)) {
            if (AgileStringUtil.isEmpty(agileAiAgent.getWorkflowId())) {
                throw new AgileValidateException("工作流类型智能体必须选择工作流！");
            }
            if (agileAiWorkflowMapper.selectById(agileAiAgent.getWorkflowId().trim()) == null) {
                throw new AgileValidateException("工作流不存在！");
            }
        }
        JSONObject config = null;
        if (AgileStringUtil.isNotEmpty(agileAiAgent.getAgentConfig())) {
            config = AgileAiConfigValidator.parseJsonObject(agileAiAgent.getAgentConfig(), "智能体配置必须为合法的JSON对象！");
        }
        if ("supervisor".equals(agentType)) {
            Object rawSubAgents = config == null ? null : config.get("subAgents");
            if (!(rawSubAgents instanceof JSONArray) || ((JSONArray) rawSubAgents).isEmpty()) {
                throw new AgileValidateException("supervisor类型智能体必须配置子智能体！");
            }
            JSONArray subAgents = (JSONArray) rawSubAgents;
            for (int i = 0; i < subAgents.size(); i++) {
                Object item = subAgents.get(i);
                if (!(item instanceof String) || AgileStringUtil.isEmpty(((String) item).trim())) {
                    throw new AgileValidateException("supervisor类型智能体必须配置子智能体！");
                }
                String subAgentId = ((String) item).trim();
                if (AgileStringUtil.isNotEmpty(agileAiAgent.getId()) && subAgentId.equals(agileAiAgent.getId())) {
                    throw new AgileValidateException("子智能体不能包含自身！");
                }
            }
        }
        if (agileAiAgent.getToolIds() != null) {
            LinkedHashSet<String> distinct = new LinkedHashSet<>();
            for (String toolId : agileAiAgent.getToolIds()) {
                if (AgileStringUtil.isNotEmpty(toolId)) {
                    distinct.add(toolId.trim());
                }
            }
            for (String toolId : distinct) {
                if (agileAiToolMapper.selectById(toolId) == null) {
                    throw new AgileValidateException("工具不存在！");
                }
            }
            agileAiAgent.setToolIds(new ArrayList<>(distinct));
        }
        if (agileAiAgent.getKnowledgeIds() != null) {
            LinkedHashSet<String> distinct = new LinkedHashSet<>();
            for (String knowledgeId : agileAiAgent.getKnowledgeIds()) {
                if (AgileStringUtil.isNotEmpty(knowledgeId)) {
                    distinct.add(knowledgeId.trim());
                }
            }
            for (String knowledgeId : distinct) {
                if (agileAiKnowledgeMapper.selectById(knowledgeId) == null) {
                    throw new AgileValidateException("知识库不存在！");
                }
            }
            agileAiAgent.setKnowledgeIds(new ArrayList<>(distinct));
        }
    }

    @Override
    public void saveModelBefore(AgileAiAgent agileAiAgent) {
        if (AgileStringUtil.isEmpty(agileAiAgent.getAgentStatus())) {
            agileAiAgent.setAgentStatus(AgileSwitchStatus.DISABLE);
        }
        if (agileAiAgent.getAgentCode() != null) {
            agileAiAgent.setAgentCode(agileAiAgent.getAgentCode().trim());
        }
        if (agileAiAgent.getAgentName() != null) {
            agileAiAgent.setAgentName(agileAiAgent.getAgentName().trim());
        }
        if (agileAiAgent.getAgentType() != null) {
            agileAiAgent.setAgentType(agileAiAgent.getAgentType().trim());
        }
        if (agileAiAgent.getModelId() != null) {
            agileAiAgent.setModelId(agileAiAgent.getModelId().trim());
        }
        if (agileAiAgent.getWorkflowId() != null) {
            agileAiAgent.setWorkflowId(agileAiAgent.getWorkflowId().trim());
        }
    }

    @Override
    public void saveModelAfter(AgileAiAgent agileAiAgent) {
        if (agileAiAgent.getToolIds() != null) {
            this.replaceAgentTools(agileAiAgent.getId(), agileAiAgent.getToolIds());
        }
        if (agileAiAgent.getKnowledgeIds() != null) {
            this.replaceAgentKnowledges(agileAiAgent.getId(), agileAiAgent.getKnowledgeIds());
        }
    }

    @Override
    public void updateModelBefore(AgileAiAgent agileAiAgent) {
        AgileAiAgent original = this.getById(agileAiAgent.getId());
        if (original == null) {
            throw new AgileValidateException("智能体不存在！");
        }
        if (AgileStringUtil.isEmpty(agileAiAgent.getAgentStatus())) {
            agileAiAgent.setAgentStatus(original.getAgentStatus());
        }
        if (agileAiAgent.getAgentCode() == null) {
            agileAiAgent.setAgentCode(original.getAgentCode());
        } else {
            agileAiAgent.setAgentCode(agileAiAgent.getAgentCode().trim());
        }
        if (agileAiAgent.getAgentName() == null) {
            agileAiAgent.setAgentName(original.getAgentName());
        } else {
            agileAiAgent.setAgentName(agileAiAgent.getAgentName().trim());
        }
        agileAiAgent.setUpdateValue();
    }

    @Override
    public boolean updateModelAfter(AgileAiAgent agileAiAgent, boolean updateFlag) {
        if (updateFlag) {
            if (agileAiAgent.getToolIds() != null) {
                this.replaceAgentTools(agileAiAgent.getId(), agileAiAgent.getToolIds());
            }
            if (agileAiAgent.getKnowledgeIds() != null) {
                this.replaceAgentKnowledges(agileAiAgent.getId(), agileAiAgent.getKnowledgeIds());
            }
        }
        return updateFlag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteModel(Serializable id) {
        agileAiAgentToolMapper.delete(new LambdaQueryWrapper<AgileAiAgentTool>()
                .eq(AgileAiAgentTool::getAgentId, id));
        agileAiAgentKnowledgeMapper.delete(new LambdaQueryWrapper<AgileAiAgentKnowledge>()
                .eq(AgileAiAgentKnowledge::getAgentId, id));
        this.removeById(id);
        return true;
    }

    @Override
    protected void fillTransient(AgileAiAgent agileAiAgent) {
        if (agileAiAgent == null || AgileStringUtil.isEmpty(agileAiAgent.getId())) {
            return;
        }
        List<AgileAiAgentTool> agentToolList = agileAiAgentToolMapper.selectList(new LambdaQueryWrapper<AgileAiAgentTool>()
                .eq(AgileAiAgentTool::getAgentId, agileAiAgent.getId()));
        List<String> toolIds = new ArrayList<>();
        if (agentToolList != null) {
            for (AgileAiAgentTool agentTool : agentToolList) {
                if (agentTool != null && AgileStringUtil.isNotEmpty(agentTool.getToolId())
                        && !agentTool.getToolId().trim().isEmpty()) {
                    toolIds.add(agentTool.getToolId());
                }
            }
        }
        agileAiAgent.setToolIds(toolIds);
        List<AgileAiAgentKnowledge> agentKnowledgeList = agileAiAgentKnowledgeMapper.selectList(new LambdaQueryWrapper<AgileAiAgentKnowledge>()
                .eq(AgileAiAgentKnowledge::getAgentId, agileAiAgent.getId()));
        List<String> knowledgeIds = new ArrayList<>();
        if (agentKnowledgeList != null) {
            for (AgileAiAgentKnowledge agentKnowledge : agentKnowledgeList) {
                if (agentKnowledge != null && AgileStringUtil.isNotEmpty(agentKnowledge.getKnowledgeId())
                        && !agentKnowledge.getKnowledgeId().trim().isEmpty()) {
                    knowledgeIds.add(agentKnowledge.getKnowledgeId());
                }
            }
        }
        agileAiAgent.setKnowledgeIds(knowledgeIds);
    }

    @Override
    protected void fillTransientBatch(List<AgileAiAgent> records) {
        // 列表不逐条回填关联，避免 N+1
    }

    @Override
    public List<AgileAiOptionVo> selectOptions() {
        LambdaQueryWrapper<AgileAiAgent> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AgileAiAgent::getAgentStatus, AgileSwitchStatus.ENABLE);
        queryWrapper.orderByAsc(AgileAiAgent::getSort).orderByAsc(AgileAiAgent::getAgentCode);
        List<AgileAiAgent> agentList = this.list(queryWrapper);
        List<AgileAiOptionVo> optionList = new ArrayList<>();
        if (agentList != null) {
            for (AgileAiAgent agent : agentList) {
                optionList.add(new AgileAiOptionVo()
                        .setId(agent.getId())
                        .setCode(agent.getAgentCode())
                        .setName(agent.getAgentName())
                        .setType(agent.getAgentType())
                        .setStatus(agent.getAgentStatus())
                        .setDesc(agent.getAgentDesc()));
            }
        }
        return optionList;
    }

    private void replaceAgentTools(String agentId, List<String> toolIds) {
        agileAiAgentToolMapper.delete(new LambdaQueryWrapper<AgileAiAgentTool>()
                .eq(AgileAiAgentTool::getAgentId, agentId));
        if (toolIds != null) {
            for (String toolId : toolIds) {
                if (AgileStringUtil.isNotEmpty(toolId)) {
                    AgileAiAgentTool agentTool = new AgileAiAgentTool();
                    agentTool.setAgentId(agentId);
                    agentTool.setToolId(toolId.trim());
                    agileAiAgentToolMapper.insert(agentTool);
                }
            }
        }
    }

    private void replaceAgentKnowledges(String agentId, List<String> knowledgeIds) {
        agileAiAgentKnowledgeMapper.delete(new LambdaQueryWrapper<AgileAiAgentKnowledge>()
                .eq(AgileAiAgentKnowledge::getAgentId, agentId));
        if (knowledgeIds != null) {
            for (String knowledgeId : knowledgeIds) {
                if (AgileStringUtil.isNotEmpty(knowledgeId)) {
                    AgileAiAgentKnowledge agentKnowledge = new AgileAiAgentKnowledge();
                    agentKnowledge.setAgentId(agentId);
                    agentKnowledge.setKnowledgeId(knowledgeId.trim());
                    agileAiAgentKnowledgeMapper.insert(agentKnowledge);
                }
            }
        }
    }
}
