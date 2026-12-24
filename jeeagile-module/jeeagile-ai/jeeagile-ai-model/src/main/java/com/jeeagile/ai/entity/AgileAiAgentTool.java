package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author JeeAgile
 * @description AI 智能体工具绑定
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_agent_tool")
public class AgileAiAgentTool extends AgileBaseTenantModel<AgileAiAgentTool> {
    /**
     * 智能体ID
     */
    @NotNull(message = "智能体不能为空！")
    private String agentId;

    /**
     * 工具ID
     */
    @NotNull(message = "工具不能为空！")
    private String toolId;
}
