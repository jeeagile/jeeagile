package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author JeeAgile
 * @description AI 对话消息
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_chat_message")
public class AgileAiChatMessage extends AgileBaseTenantModel<AgileAiChatMessage> {
    /**
     * 会话ID
     */
    private String sessionId;

    /**
     * 消息角色（user/assistant/system/tool）
     */
    private String messageRole;

    /**
     * 消息内容
     */
    private String messageContent;

    /**
     * 推理内容
     */
    private String reasoningContent;

    /**
     * 模型ID
     */
    private String modelId;

    /**
     * 提示词 tokens
     */
    private Integer tokensPrompt;

    /**
     * 补全 tokens
     */
    private Integer tokensCompletion;

    /**
     * 耗时（毫秒）
     */
    private Integer latencyMs;

    /**
     * 消息状态（success/error/stopped）
     */
    private String messageStatus;

    /**
     * 错误信息
     */
    private String errorMsg;

    /**
     * 反馈（like/dislike）
     */
    private String feedback;

    /**
     * 请求ID
     */
    private String requestId;

    /**
     * 消息元数据（JSON）
     */
    private String messageMeta;
}
