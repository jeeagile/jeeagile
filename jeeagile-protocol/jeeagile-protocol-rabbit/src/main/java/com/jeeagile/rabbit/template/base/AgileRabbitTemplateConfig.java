package com.jeeagile.rabbit.template.base;


import com.jeeagile.rabbit.config.AgileRabbitConfig;

import java.util.concurrent.Executor;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description
 */
public class AgileRabbitTemplateConfig extends AgileRabbitConfig {

    /**
     * 连接工厂名称
     */
    private String connFactoryName = "default";

    /**
     * 接收超时时间
     */
    private volatile long receiveTimeout = 60000L;

    /**
     * 响应超时时间
     */
    private volatile long replyTimeout = 60000L;

    /**
     * 消息持久化 默认持久化
     */
    private boolean messageDelivery = true;
    /**
     * 线程池
     */
    private Executor taskExecutor;



    public long getReceiveTimeout() {
        return receiveTimeout;
    }

    public void setReceiveTimeout(long receiveTimeout) {
        this.receiveTimeout = receiveTimeout;
    }

    public long getReplyTimeout() {
        return replyTimeout;
    }

    public void setReplyTimeout(long replyTimeout) {
        this.replyTimeout = replyTimeout;
    }

    public String getConnFactoryName() {
        return connFactoryName;
    }

    public void setConnFactoryName(String connFactoryName) {
        this.connFactoryName = connFactoryName;
    }

    public Executor getTaskExecutor() {
        return taskExecutor;
    }

    public void setTaskExecutor(Executor taskExecutor) {
        this.taskExecutor = taskExecutor;
    }

    public boolean isMessageDelivery() {
        return messageDelivery;
    }

    public void setMessageDelivery(boolean messageDelivery) {
        this.messageDelivery = messageDelivery;
    }
}
