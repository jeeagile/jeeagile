package com.jeeagile.rabbit.template.base;

import com.jeeagile.core.exception.AgileBaseException;
import com.jeeagile.rabbit.exception.AgileRabbitException;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description 同步请求
 */
public abstract class AgileRabbitSyncTemplate extends AgileRabbitBaseTemplate {
    public AgileRabbitSyncTemplate() {
        super();
    }

    public AgileRabbitSyncTemplate(ConnectionFactory connectionFactory, AgileRabbitTemplateConfig agileRabbitTemplateConfig) {
        super(connectionFactory, agileRabbitTemplateConfig);
    }

    /**
     * @param message
     * @return
     * @throws AmqpException
     */
    public Message sendAndReceive(Message message) throws AgileBaseException {
        try {
            return this.rabbitTemplate.sendAndReceive(this.agileRabbitTemplateConfig.getExchangeKey(), this.agileRabbitTemplateConfig.getRoutingKey(), message);
        } catch (Exception ex) {
            throw new AgileRabbitException(ex.getMessage());
        }
    }

    /**
     * @param message
     * @return
     * @throws AmqpException
     */
    public Object convertSendAndReceive(Object message) throws AgileBaseException {
        Message requestMessage = convertMessageIfNecessary(message);
        Object rtnObject = this.rabbitTemplate.convertSendAndReceive(this.agileRabbitTemplateConfig.getExchangeKey(), this.agileRabbitTemplateConfig.getRoutingKey(), requestMessage);

        if (rtnObject == null) {
            throw new AgileRabbitException("rabbit同步请求超时！");
        }
        if (rtnObject instanceof Throwable) {
            if (rtnObject instanceof AgileBaseException) {
                throw (AgileBaseException) rtnObject;
            } else {
                throw new AgileRabbitException((Throwable) rtnObject);
            }
        }
        return rtnObject;
    }

    protected Message convertMessageIfNecessary(Object object) {
        if (object instanceof Message) {
            return (Message) object;
        } else {
            MessageProperties messageProperties = new MessageProperties();
            if (!this.agileRabbitTemplateConfig.isMessageDelivery()) {
                messageProperties.setDeliveryMode(MessageDeliveryMode.NON_PERSISTENT);
                messageProperties.setReceivedDeliveryMode(MessageDeliveryMode.NON_PERSISTENT);
            }
            return this.getMessageConverter().toMessage(object, messageProperties);
        }
    }
}
