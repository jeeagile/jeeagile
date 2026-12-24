package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author JeeAgile
 * @description AI 智能体知识库绑定
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_agent_knowledge")
public class AgileAiAgentKnowledge extends AgileBaseTenantModel<AgileAiAgentKnowledge> {
    /**
     * 智能体ID
     */
    @NotNull(message = "智能体不能为空！")
    private String agentId;

    /**
     * 知识库ID
     */
    @NotNull(message = "知识库不能为空！")
    private String knowledgeId;
}
