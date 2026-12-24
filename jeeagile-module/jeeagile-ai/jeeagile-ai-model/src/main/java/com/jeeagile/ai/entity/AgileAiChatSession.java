package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author JeeAgile
 * @description AI 对话会话
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_chat_session")
public class AgileAiChatSession extends AgileBaseTenantModel<AgileAiChatSession> {
    /**
     * 会话标题
     */
    private String sessionTitle;

    /**
     * 模型ID
     */
    private String modelId;

    /**
     * 智能体ID
     */
    private String agentId;

    /**
     * 知识库ID
     */
    private String knowledgeId;

    /**
     * 系统提示词
     */
    private String systemPrompt;
}
