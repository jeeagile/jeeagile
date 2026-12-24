package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jeeagile.ai.entity.AgileAiChatMessage;
import com.jeeagile.ai.entity.AgileAiChatSession;
import com.jeeagile.ai.mapper.AgileAiChatMessageMapper;
import com.jeeagile.ai.mapper.AgileAiChatSessionMapper;
import com.jeeagile.core.exception.AgileFrameException;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.util.AgileStringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 对话会话 Service 实现
 */
@AgileService
public class AgileAiChatServiceImpl extends AgileAiBaseServiceImpl<AgileAiChatSessionMapper, AgileAiChatSession> implements IAgileAiChatService {
    private static final int MESSAGE_LIMIT_DEFAULT = 50;
    private static final int MESSAGE_LIMIT_MAX = 200;

    @Autowired
    private AgileAiChatMessageMapper agileAiChatMessageMapper;

    @Override
    public LambdaQueryWrapper<AgileAiChatSession> queryWrapper(AgileAiChatSession agileAiChatSession) {
        LambdaQueryWrapper<AgileAiChatSession> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (agileAiChatSession != null && AgileStringUtil.isNotEmpty(agileAiChatSession.getSessionTitle())) {
            lambdaQueryWrapper.like(AgileAiChatSession::getSessionTitle, agileAiChatSession.getSessionTitle());
        }
        lambdaQueryWrapper.orderByDesc(AgileAiChatSession::getUpdateTime);
        return lambdaQueryWrapper;
    }

    /**
     * 限制消息条数在 1~200 之间，默认 50
     */
    public static int clampMessageLimit(Integer limit) {
        if (limit == null) {
            return MESSAGE_LIMIT_DEFAULT;
        }
        if (limit < 1) {
            return 1;
        }
        if (limit > MESSAGE_LIMIT_MAX) {
            return MESSAGE_LIMIT_MAX;
        }
        return limit;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgileAiChatSession saveSession(String sessionTitle) {
        String title = this.normalizeTitle(sessionTitle);
        String userId = AgileSecurityContext.getUserId();
        Date now = new Date();
        AgileAiChatSession agileAiChatSession = new AgileAiChatSession();
        agileAiChatSession.setSessionTitle(title);
        agileAiChatSession.setCreateUser(userId);
        agileAiChatSession.setUpdateUser(userId);
        agileAiChatSession.setCreateTime(now);
        agileAiChatSession.setUpdateTime(now);
        if (!this.save(agileAiChatSession)) {
            throw new AgileFrameException("会话保存失败！");
        }
        return agileAiChatSession;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateSession(Serializable id, String sessionTitle) {
        String title = this.normalizeTitle(sessionTitle);
        AgileAiChatSession agileAiChatSession = this.getOwnedSession(id);
        LambdaUpdateWrapper<AgileAiChatSession> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(AgileAiChatSession::getId, agileAiChatSession.getId());
        updateWrapper.set(AgileAiChatSession::getSessionTitle, title);
        updateWrapper.set(AgileAiChatSession::getUpdateUser, AgileSecurityContext.getUserId());
        updateWrapper.set(AgileAiChatSession::getUpdateTime, new Date());
        return this.update(updateWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteSession(Serializable id) {
        AgileAiChatSession agileAiChatSession = this.getOwnedSession(id);
        agileAiChatMessageMapper.delete(new LambdaQueryWrapper<AgileAiChatMessage>()
                .eq(AgileAiChatMessage::getSessionId, agileAiChatSession.getId()));
        this.removeById(agileAiChatSession.getId());
        return true;
    }

    @Override
    public List<AgileAiChatSession> selectSessionList() {
        String userId = AgileSecurityContext.getUserId();
        if (AgileStringUtil.isEmpty(userId)) {
            return new ArrayList<>();
        }
        LambdaQueryWrapper<AgileAiChatSession> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(AgileAiChatSession::getCreateUser, userId);
        lambdaQueryWrapper.orderByDesc(AgileAiChatSession::getUpdateTime);
        lambdaQueryWrapper.orderByDesc(AgileAiChatSession::getCreateTime);
        List<AgileAiChatSession> sessionList = this.list(lambdaQueryWrapper);
        return sessionList == null ? new ArrayList<>() : sessionList;
    }

    @Override
    public List<AgileAiChatMessage> selectMessageList(String sessionId, Integer limit, String beforeId) {
        if (AgileStringUtil.isEmpty(sessionId) || sessionId.trim().isEmpty()) {
            throw new AgileValidateException("会话ID不能为空！");
        }
        String sessionIdTrimmed = sessionId.trim();
        AgileAiChatSession agileAiChatSession = this.getOwnedSession(sessionIdTrimmed);
        int messageLimit = clampMessageLimit(limit);
        LambdaQueryWrapper<AgileAiChatMessage> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(AgileAiChatMessage::getSessionId, sessionIdTrimmed);
        if (AgileStringUtil.isNotEmpty(beforeId) && !beforeId.trim().isEmpty()) {
            String cursorId = beforeId.trim();
            AgileAiChatMessage cursorMessage = agileAiChatMessageMapper.selectById(cursorId);
            if (cursorMessage == null || !agileAiChatSession.getId().equals(cursorMessage.getSessionId())) {
                throw new AgileValidateException("游标消息不存在！");
            }
            Date cursorTime = cursorMessage.getCreateTime();
            if (cursorTime != null) {
                lambdaQueryWrapper.and(wrapper -> wrapper
                        .lt(AgileAiChatMessage::getCreateTime, cursorTime)
                        .or()
                        .eq(AgileAiChatMessage::getCreateTime, cursorTime)
                        .lt(AgileAiChatMessage::getId, cursorId));
            } else {
                lambdaQueryWrapper.lt(AgileAiChatMessage::getId, cursorId);
            }
        }
        lambdaQueryWrapper.orderByDesc(AgileAiChatMessage::getCreateTime);
        lambdaQueryWrapper.orderByDesc(AgileAiChatMessage::getId);
        lambdaQueryWrapper.last("LIMIT " + messageLimit);
        List<AgileAiChatMessage> messageList = agileAiChatMessageMapper.selectList(lambdaQueryWrapper);
        List<AgileAiChatMessage> resultList = new ArrayList<>();
        if (messageList != null) {
            resultList.addAll(messageList);
        }
        Collections.reverse(resultList);
        return resultList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateFeedback(Serializable messageId, String feedback) {
        String normalizedFeedback;
        if (AgileStringUtil.isEmpty(feedback) || feedback.trim().isEmpty()) {
            normalizedFeedback = null;
        } else {
            normalizedFeedback = feedback.trim().toLowerCase();
            if (!"like".equals(normalizedFeedback) && !"dislike".equals(normalizedFeedback)) {
                throw new AgileValidateException("反馈类型非法！");
            }
        }
        if (messageId == null || String.valueOf(messageId).trim().isEmpty()) {
            throw new AgileValidateException("消息不存在！");
        }
        AgileAiChatMessage agileAiChatMessage = agileAiChatMessageMapper.selectById(messageId);
        if (agileAiChatMessage == null) {
            throw new AgileValidateException("消息不存在！");
        }
        this.getOwnedSession(agileAiChatMessage.getSessionId());
        LambdaUpdateWrapper<AgileAiChatMessage> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(AgileAiChatMessage::getId, messageId);
        updateWrapper.set(AgileAiChatMessage::getFeedback, normalizedFeedback);
        updateWrapper.set(AgileAiChatMessage::getUpdateUser, AgileSecurityContext.getUserId());
        updateWrapper.set(AgileAiChatMessage::getUpdateTime, new Date());
        return agileAiChatMessageMapper.update(null, updateWrapper) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteMessage(Serializable messageId) {
        if (messageId == null || String.valueOf(messageId).trim().isEmpty()) {
            throw new AgileValidateException("消息不存在！");
        }
        AgileAiChatMessage agileAiChatMessage = agileAiChatMessageMapper.selectById(messageId);
        if (agileAiChatMessage == null) {
            throw new AgileValidateException("消息不存在！");
        }
        this.getOwnedSession(agileAiChatMessage.getSessionId());
        agileAiChatMessageMapper.deleteById(messageId);
        return true;
    }

    private String normalizeTitle(String sessionTitle) {
        if (AgileStringUtil.isEmpty(sessionTitle) || sessionTitle.trim().isEmpty()) {
            throw new AgileValidateException("会话标题不能为空！");
        }
        String title = sessionTitle.trim();
        if (title.length() > 200) {
            throw new AgileValidateException("会话标题长度不能超过200个字符！");
        }
        return title;
    }

    private AgileAiChatSession getOwnedSession(Serializable id) {
        if (id == null || String.valueOf(id).trim().isEmpty()) {
            throw new AgileValidateException("会话不存在！");
        }
        AgileAiChatSession agileAiChatSession = this.getById(id);
        if (agileAiChatSession == null) {
            throw new AgileValidateException("会话不存在！");
        }
        String userId = AgileSecurityContext.getUserId();
        if (userId == null || !userId.equals(agileAiChatSession.getCreateUser())) {
            throw new AgileValidateException("无权操作该会话！");
        }
        return agileAiChatSession;
    }
}
