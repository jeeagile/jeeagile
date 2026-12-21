package com.jeeagile.rabbit.listener.base;

import com.jeeagile.core.util.StringUtil;
import com.jeeagile.rabbit.converter.AgileHessianMessageConverter;
import org.springframework.amqp.core.QueueInformation;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.amqp.rabbit.listener.adapter.AbstractAdaptableMessageListener;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Component;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description rabbit监听基类
 */
@Component
public abstract class AgileRabbitBaseListener extends AbstractAdaptableMessageListener implements DisposableBean {
    private SimpleMessageListenerContainer messageListenerContainer;
    private ConnectionFactory connectionFactory;
    private AgileRabbitListenerConfig rabbitListenerConfig;

    /**
     * 构造函数
     */
    public AgileRabbitBaseListener() {
        this.setMessageConverter(new AgileHessianMessageConverter());
    }

    /**
     * 构造函数
     */
    public AgileRabbitBaseListener(ConnectionFactory connectionFactory, AgileRabbitListenerConfig rabbitListenerConfig) {
        this.initRabbitListener(connectionFactory, rabbitListenerConfig);
    }

    /**
     * 初始化监听
     *
     * @param rabbitListenerConfig
     */
    public void initRabbitListener(ConnectionFactory connectionFactory, AgileRabbitListenerConfig rabbitListenerConfig) {
        this.connectionFactory = connectionFactory;
        this.rabbitListenerConfig = rabbitListenerConfig;
        this.setMandatoryPublish(false);
        this.initQueueAndBinding();
        this.initMessageListener();
    }


    /**
     * 初始化队列并进行绑定
     */
    private void initQueueAndBinding() {
        RabbitAdmin rabbitAdmin = new RabbitAdmin(connectionFactory);
        QueueInformation queueInformation = rabbitAdmin.getQueueInfo(rabbitListenerConfig.getQueueName());
        //如果队列已存在则不进行创建
        if (queueInformation == null || StringUtil.isEmpty(queueInformation.getName())) {
            this.rabbitListenerConfig.createQueueAndBinding(rabbitAdmin);
        }
    }

    /**
     * 初始化监听
     */
    private void initMessageListener() {
        messageListenerContainer = new SimpleMessageListenerContainer();
        messageListenerContainer.setConnectionFactory(connectionFactory);
        messageListenerContainer.setQueueNames(rabbitListenerConfig.getQueueName());//队列名
        messageListenerContainer.setAcknowledgeMode(rabbitListenerConfig.getAcknowledgeMode());//设置确认模式 该模式仅用于异步处理，当前是同步处理，暂时注释掉 采用确认限流模式 2019.12.11 lijun
        messageListenerContainer.setConcurrentConsumers(rabbitListenerConfig.getConcurrentConsumers());//最小并发消费者个数
        messageListenerContainer.setMaxConcurrentConsumers(rabbitListenerConfig.getMaxConcurrentConsumers());//最大并发消费者个数
        messageListenerContainer.setPrefetchCount(rabbitListenerConfig.getPrefetchCount());//指定一个请求能处理多少个消息，如果有事务的话，必须大于等于transaction数量
        messageListenerContainer.setDefaultRequeueRejected(rabbitListenerConfig.isRequeueRejected());//被拒绝的消费是否重新入列
        messageListenerContainer.setMessageListener(this);
        if (rabbitListenerConfig.getTaskExecutor() != null) {
            messageListenerContainer.setTaskExecutor(rabbitListenerConfig.getTaskExecutor());
        }
        messageListenerContainer.start();
    }

    @Override
    public void destroy() {
        messageListenerContainer.destroy();
    }
}
