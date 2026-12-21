package com.jeeagile.rabbit.listener.base;

import com.jeeagile.core.exception.AgileBaseException;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.listener.adapter.InvocationResult;
import org.springframework.expression.Expression;

import java.lang.reflect.Method;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description 同步监听基类
 */
public abstract class AgileRabbitSyncListener extends AgileRabbitBaseListener {
    public AgileRabbitSyncListener() {
        super();
    }

    public AgileRabbitSyncListener(ConnectionFactory connectionFactory, AgileRabbitListenerConfig rabbitListenerConfig) {
        super(connectionFactory, rabbitListenerConfig);
    }

    protected abstract Object doMessage(Object object) throws AgileBaseException;


    @Override
    public void onMessage(Message message, Channel channel) throws Exception {
        Object object = this.extractMessage(message);
        Object resObject;
        try {
            resObject = this.doMessage(object);
        } catch (Exception ex) {
            resObject = ex;
        }
        if (resObject == null) {
            logger.error("消息处理返回为null");
            resObject = new NullPointerException("消息处理返回信息为null！");
        }
        this.handleResult(new InvocationResult(resObject, (Expression) null, null, (Object) null, (Method) null), message, channel);
    }
}
