package com.jeeagile.rabbit.listener.base;


import com.jeeagile.rabbit.config.AgileRabbitConfig;
import org.springframework.amqp.core.AcknowledgeMode;

import java.util.concurrent.Executor;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description 监听配置参数
 */
public class AgileRabbitListenerConfig extends AgileRabbitConfig {
    /**
     * 消息确认模式
     */
    private AcknowledgeMode acknowledgeMode = AcknowledgeMode.AUTO;

    /**
     * 连接工厂名称
     */
    private String connFactoryName="default";

    /**
     * 并发消费者个数
     */
    private int concurrentConsumers = 50;

    /**
     * 最大消费者个数
     */
    private int maxConcurrentConsumers = 100;

    /**
     * 待消费消息个数
     */
    private int prefetchCount = 30;

    /**
     * 被拒绝的消费是否重新入列
     */
    private boolean requeueRejected = false;
    /**
     * 线程池
     */
    private Executor taskExecutor;

    public AcknowledgeMode getAcknowledgeMode() {
        return acknowledgeMode;
    }

    public void setAcknowledgeMode(AcknowledgeMode acknowledgeMode) {
        this.acknowledgeMode = acknowledgeMode;
    }

    public int getConcurrentConsumers() {
        return concurrentConsumers;
    }

    public void setConcurrentConsumers(int concurrentConsumers) {
        this.concurrentConsumers = concurrentConsumers;
    }

    public int getMaxConcurrentConsumers() {
        return maxConcurrentConsumers;
    }

    public void setMaxConcurrentConsumers(int maxConcurrentConsumers) {
        this.maxConcurrentConsumers = maxConcurrentConsumers;
    }

    public int getPrefetchCount() {
        return prefetchCount;
    }

    public void setPrefetchCount(int prefetchCount) {
        this.prefetchCount = prefetchCount;
    }

    public boolean isRequeueRejected() {
        return requeueRejected;
    }

    public void setRequeueRejected(boolean requeueRejected) {
        this.requeueRejected = requeueRejected;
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
}
