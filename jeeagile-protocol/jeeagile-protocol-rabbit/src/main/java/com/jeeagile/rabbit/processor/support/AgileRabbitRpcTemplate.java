package com.jeeagile.rabbit.processor.support;

import com.jeeagile.core.exception.AgileBaseException;
import com.jeeagile.core.exception.AgileFrameException;
import com.jeeagile.rabbit.template.base.AgileRabbitBaseTemplate;
import org.springframework.amqp.core.Message;


/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description processor rabbit 模板
 */
public class AgileRabbitRpcTemplate extends AgileRabbitBaseTemplate {
    public void send(Message message) throws AgileBaseException {
        try {
            this.rabbitTemplate.send(this.agileRabbitTemplateConfig.getExchangeKey(), this.agileRabbitTemplateConfig.getRoutingKey(), message);
        } catch (Exception ex) {
            throw new AgileFrameException(ex.getMessage());
        }
    }

    public Message sendAndReceive(Message message) throws AgileBaseException {
        try {
            return this.rabbitTemplate.sendAndReceive(this.agileRabbitTemplateConfig.getExchangeKey(), this.agileRabbitTemplateConfig.getRoutingKey(), message);
        } catch (Exception ex) {
            throw new AgileFrameException(ex.getMessage());
        }
    }
}
