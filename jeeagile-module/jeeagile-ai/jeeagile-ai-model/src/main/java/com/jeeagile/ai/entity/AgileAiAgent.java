package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * @author JeeAgile
 * @description AI 智能体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_agent")
public class AgileAiAgent extends AgileBaseTenantModel<AgileAiAgent> {
    /**
     * 智能体编码
     */
    @NotNull(message = "智能体编码不能为空！")
    private String agentCode;

    /**
     * 智能体名称
     */
    @NotNull(message = "智能体名称不能为空！")
    private String agentName;

    /**
     * 智能体类型（react/supervisor/workflow）
     */
    @NotNull(message = "智能体类型不能为空！")
    private String agentType;

    /**
     * 模型ID
     */
    private String modelId;

    /**
     * 系统提示词
     */
    private String systemPrompt;

    /**
     * 工作流ID（workflow 类型）
     */
    private String workflowId;

    /**
     * 智能体配置（JSON：maxIterations、skillCodes、subAgents 等）
     */
    private String agentConfig;

    /**
     * 智能体状态（0停用 1启用）
     */
    private String agentStatus;

    /**
     * 智能体描述
     */
    private String agentDesc;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 绑定工具ID列表（非表字段）
     */
    @TableField(exist = false)
    private List<String> toolIds;

    /**
     * 绑定知识库ID列表（非表字段）
     */
    @TableField(exist = false)
    private List<String> knowledgeIds;
}
