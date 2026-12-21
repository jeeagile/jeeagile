package com.jeeagile.rabbit.listener.base;

import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description 异步监听基类
 */
public abstract class AgileRabbitAsyncListener extends AgileRabbitBaseListener {
    private Logger logger = LoggerFactory.getLogger(this.getClass());

    public AgileRabbitAsyncListener() {
        super();
    }

    public AgileRabbitAsyncListener(ConnectionFactory connectionFactory, AgileRabbitListenerConfig rabbitListenerConfig) {
        super(connectionFactory, rabbitListenerConfig);
    }

    protected abstract void doMessage(Object object);

    @Override
    public void onMessage(Message message, Channel channel) {
        try {
            this.doMessage(this.extractMessage(message));
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
    }
}
