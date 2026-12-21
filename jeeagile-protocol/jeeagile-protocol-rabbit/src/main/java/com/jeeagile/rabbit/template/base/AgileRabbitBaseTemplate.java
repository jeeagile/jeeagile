package com.jeeagile.rabbit.template.base;

import com.jeeagile.core.util.StringUtil;
import com.jeeagile.rabbit.converter.AgileHessianMessageConverter;
import org.springframework.amqp.core.QueueInformation;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.DisposableBean;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description
 */
public abstract class AgileRabbitBaseTemplate implements DisposableBean {
    private ConnectionFactory connectionFactory;
    protected AgileRabbitTemplateConfig agileRabbitTemplateConfig;
    protected RabbitTemplate rabbitTemplate;
    private MessageConverter messageConverter = new AgileHessianMessageConverter();

    /**
     * 构造函数
     */
    public AgileRabbitBaseTemplate() {
        //
    }


    /**
     * 构造函数
     *
     * @param connectionFactory
     * @param agileRabbitTemplateConfig
     */
    public AgileRabbitBaseTemplate(ConnectionFactory connectionFactory, AgileRabbitTemplateConfig agileRabbitTemplateConfig) {
        this.initRabbitTemplate(connectionFactory, agileRabbitTemplateConfig);
    }

    /**
     * 初始化模板
     *
     * @param agileRabbitTemplateConfig
     */
    public void initRabbitTemplate(ConnectionFactory connectionFactory, AgileRabbitTemplateConfig agileRabbitTemplateConfig) {
        this.connectionFactory = connectionFactory;
        this.agileRabbitTemplateConfig = agileRabbitTemplateConfig;
        this.initQueueAndBinding();
        this.initRabbitTemplate();
    }

    /**
     * 初始化队列并进行绑定
     */
    private void initQueueAndBinding() {
        RabbitAdmin rabbitAdmin = new RabbitAdmin(connectionFactory);
        QueueInformation queueInformation = rabbitAdmin.getQueueInfo(agileRabbitTemplateConfig.getQueueName());
        //如果队列已存在则不进行创建
        if (queueInformation == null || StringUtil.isEmpty(queueInformation.getName())) {
            this.agileRabbitTemplateConfig.createQueueAndBinding(rabbitAdmin);
        }
    }

    /**
     * 初始化Rabbit模板
     */
    private void initRabbitTemplate() {
        this.rabbitTemplate = new RabbitTemplate(connectionFactory);
        this.rabbitTemplate.setMessageConverter(this.getMessageConverter());
        this.rabbitTemplate.setReplyTimeout(this.agileRabbitTemplateConfig.getReplyTimeout());
        this.rabbitTemplate.setReceiveTimeout(this.agileRabbitTemplateConfig.getReceiveTimeout());

        if (this.agileRabbitTemplateConfig.getTaskExecutor() != null) {
            this.rabbitTemplate.setTaskExecutor(this.agileRabbitTemplateConfig.getTaskExecutor());
        }
    }

    protected void setMessageConverter(MessageConverter messageConverter) {
        this.messageConverter = messageConverter;
    }

    protected MessageConverter getMessageConverter() {
        return this.messageConverter;
    }

    @Override
    public void destroy() {
        this.rabbitTemplate.destroy();
    }


}
