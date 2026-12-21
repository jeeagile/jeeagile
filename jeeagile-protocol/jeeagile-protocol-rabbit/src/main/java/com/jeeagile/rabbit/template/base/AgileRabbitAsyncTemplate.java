package com.jeeagile.rabbit.template.base;

import com.jeeagile.core.exception.AgileBaseException;
import com.jeeagile.rabbit.exception.AgileRabbitException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;


/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description 异步请求
 */
public abstract class AgileRabbitAsyncTemplate extends AgileRabbitBaseTemplate {
    public AgileRabbitAsyncTemplate() {
        super();
    }


    public AgileRabbitAsyncTemplate(ConnectionFactory connectionFactory, AgileRabbitTemplateConfig agileRabbitTemplateConfig) {
        super(connectionFactory, agileRabbitTemplateConfig);
    }

    public void send(Message message) throws AgileBaseException {
        try {
            this.rabbitTemplate.send(this.agileRabbitTemplateConfig.getExchangeKey(), this.agileRabbitTemplateConfig.getRoutingKey(), message);
        } catch (Exception ex) {
            throw new AgileRabbitException(ex.getMessage());
        }
    }

    public void convertAndSend(Object object) throws AgileBaseException {
        this.rabbitTemplate.convertAndSend(this.agileRabbitTemplateConfig.getExchangeKey(), this.agileRabbitTemplateConfig.getRoutingKey(), object);
    }
}
