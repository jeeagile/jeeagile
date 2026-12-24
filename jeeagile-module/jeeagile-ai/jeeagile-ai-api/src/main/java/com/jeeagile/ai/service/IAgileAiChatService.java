package com.jeeagile.ai.service;

import com.jeeagile.ai.entity.AgileAiChatMessage;
import com.jeeagile.ai.entity.AgileAiChatSession;
import com.jeeagile.frame.service.IAgileBaseService;

import java.io.Serializable;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 对话会话 Service 接口
 */
public interface IAgileAiChatService extends IAgileBaseService<AgileAiChatSession> {
    /**
     * 新建会话（归属当前登录用户）
     */
    AgileAiChatSession saveSession(String sessionTitle);

    /**
     * 重命名会话（校验归属）
     */
    boolean updateSession(Serializable id, String sessionTitle);

    /**
     * 删除会话（校验归属并级联删除消息）
     */
    boolean deleteSession(Serializable id);

    /**
     * 查询当前用户的会话列表（update_time 倒序）
     */
    List<AgileAiChatSession> selectSessionList();

    /**
     * 查询会话消息（按 create_time 正序返回最近 limit 条，beforeId 为更早游标）
     */
    List<AgileAiChatMessage> selectMessageList(String sessionId, Integer limit, String beforeId);

    /**
     * 更新消息反馈（like/dislike/null，校验会话归属）
     */
    boolean updateFeedback(Serializable messageId, String feedback);

    /**
     * 删除消息（校验会话归属）
     */
    boolean deleteMessage(Serializable messageId);
}
