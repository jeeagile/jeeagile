package com.jeeagile.rabbit.processor.support;

import com.jeeagile.core.constants.AgileConstants;
import com.jeeagile.core.protocol.annotation.AgileMethod;
import com.jeeagile.core.protocol.annotation.AgileProvider;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.security.user.AgileBaseUser;
import com.jeeagile.core.util.StringUtil;
import com.jeeagile.rabbit.constants.AgileRabbitConstants;
import com.jeeagile.rabbit.exception.AgileRabbitException;
import com.jeeagile.rabbit.util.AgileHessianUtil;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description processor invoke handler
 */
public class AgileRpcInvokeHandler implements InvocationHandler {
    private String interfaceName;
    private AgileRabbitRpcTemplate agileRabbitRpcTemplate;
    private AgileProvider agileProvider;
    private Map<String, AgileMethod> agileMethodMap = new HashMap<>();

    public AgileRpcInvokeHandler(String interfaceName, AgileRabbitRpcTemplate agileRabbitRpcTemplate, AgileProvider agileProvider) {
        this.interfaceName = interfaceName;
        this.agileRabbitRpcTemplate = agileRabbitRpcTemplate;
        this.agileProvider = agileProvider;
        this.initAgileMethod();
    }

    /**
     * 添加方法配置
     */
    public void initAgileMethod() {
        if (this.agileProvider.method() != null) {
            for (AgileMethod agileMethod : this.agileProvider.method()) {
                agileMethodMap.put(agileMethod.name(), agileMethod);
            }
        }
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        boolean asyncSendFlag = agileProvider.async();
        AgileMethod agileMethod = agileMethodMap.get(method.getName());
        if (agileMethod != null) {
            asyncSendFlag = agileMethod.async();
        }
        byte[] payload = AgileHessianUtil.clientRequestBody(method, args, true);
        MessageProperties messageProperties = new MessageProperties();
        messageProperties.setContentType("x-application/hessian");
        messageProperties.setContentEncoding("deflate");
        if (!agileProvider.rabbitProvider().messageDelivery()) {
            messageProperties.setDeliveryMode(MessageDeliveryMode.NON_PERSISTENT);
            messageProperties.setReceivedDeliveryMode(MessageDeliveryMode.NON_PERSISTENT);
        }
        messageProperties.setHeader(AgileRabbitConstants.UUID, UUID.randomUUID());
        messageProperties.setHeader(AgileRabbitConstants.INTERFACE_NAME, interfaceName);
        messageProperties.setHeader(AgileRabbitConstants.INTERFACE_VERSION, agileProvider.version());
        messageProperties.setHeader(AgileRabbitConstants.METHOD_NAME, method.getName());
        messageProperties.setHeader(AgileRabbitConstants.REQUEST_TIME, System.currentTimeMillis());
        messageProperties.setHeader(AgileRabbitConstants.METHOD_ASYNC, asyncSendFlag);
        AgileBaseUser userData = AgileSecurityContext.getCurrentUser();
        if (userData != null && StringUtil.isNotEmpty(userData.getUserId())) {
            messageProperties.setHeader(AgileConstants.AGILE_USER_DATA, userData);
        }
        Message message = new Message(payload, messageProperties);
        if (asyncSendFlag) {
            this.agileRabbitRpcTemplate.send(message);
            return null;
        } else {
            Message resMessage = this.agileRabbitRpcTemplate.sendAndReceive(message);
            if (resMessage == null) {
                throw new AgileRabbitException("服务请求超时！");
            }
            MessageProperties props = resMessage.getMessageProperties();
            boolean compressed = "deflate".equals(props.getContentEncoding());//是否使用defate算法压缩消息
            return AgileHessianUtil.clientResponseBody(resMessage.getBody(), method, compressed);
        }
    }
}
