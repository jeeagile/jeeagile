package com.jeeagile.rabbit.processor.support;

import com.jeeagile.core.constants.AgileConstants;
import com.jeeagile.core.protocol.annotation.AgileMethod;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.security.user.AgileBaseUser;
import com.jeeagile.core.util.StringUtil;
import com.jeeagile.rabbit.constants.AgileRabbitConstants;
import com.jeeagile.rabbit.exception.AgileRabbitException;
import com.jeeagile.rabbit.listener.base.AgileRabbitBaseListener;
import com.jeeagile.rabbit.util.AgileHessianUtil;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.listener.adapter.InvocationResult;
import org.springframework.expression.Expression;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description processor rabbit 监听
 */
public class AgileRabbitRpcListener extends AgileRabbitBaseListener {
    private static final String RPC_SERVICE_API = "RPC_SERVICE_API";
    private static final String RPC_SERVICE_IMPL = "RPC_SERVICE_IMPL";
    private Map<String, AgileService> rpcServiceMap = Collections.synchronizedMap(new HashMap<>());
    private Map<String, Map<String, Object>> rpcServiceApiMap = Collections.synchronizedMap(new HashMap<>());
    private Map<String, Map<String, AgileMethod>> rpcServiceMethodMap = Collections.synchronizedMap(new HashMap<>());

    public void addRpcService(Class<?> serviceApi, String serviceName, Object serviceImpl, AgileService agileService) {
        if (StringUtil.isNotEmpty(agileService.version())) {
            serviceName = serviceName + ":" + agileService.version();
        }
        Map<String, Object> handleMap = new HashMap<>();
        handleMap.put(RPC_SERVICE_API, serviceApi);
        handleMap.put(RPC_SERVICE_IMPL, serviceImpl);
        rpcServiceApiMap.put(serviceName, handleMap);
        rpcServiceMap.put(serviceName, agileService);
        this.addRpcServiceMethod(serviceName, agileService);
    }

    private void addRpcServiceMethod(String rpcServiceName, AgileService agileService) {
        if (agileService.method() != null) {
            Map<String, AgileMethod> agileMethodMap = new HashMap<>();
            if (rpcServiceMethodMap.containsKey(rpcServiceName)) {
                agileMethodMap = rpcServiceMethodMap.get(rpcServiceName);
            }
            for (AgileMethod agileMethod : agileService.method()) {
                agileMethodMap.put(agileMethod.name(), agileMethod);
            }
            rpcServiceMethodMap.put(rpcServiceName, agileMethodMap);
        }
    }

    @Override
    public void onMessage(Message message, Channel channel) {
        handleAgileUserData(message.getMessageProperties());
        if (isAsync(message.getMessageProperties())) {
            doAsyncMessage(message);
        } else {
            doSyncMessage(message, channel);
        }
    }

    /**
     * @param messageProperties
     */
    private void handleAgileUserData(MessageProperties messageProperties) {
        AgileBaseUser userData = messageProperties.getHeader(AgileConstants.AGILE_USER_DATA);
        if (userData != null && StringUtil.isNotEmpty(userData.getUserId())) {
            AgileSecurityContext.putCurrentUser(userData);
        }
    }

    /**
     * 是否为异步调用
     *
     * @param messageProperties
     * @return
     */
    private boolean isAsync(MessageProperties messageProperties) {
        boolean asyncFlag = messageProperties.getHeader(AgileRabbitConstants.METHOD_ASYNC);
        if (!asyncFlag) {
            String rpcServiceName = getRpcServiceName(messageProperties);
            AgileService agileService = rpcServiceMap.get(rpcServiceName);
            String methodName = (String) messageProperties.getHeader(AgileRabbitConstants.METHOD_NAME);
            Map<String, AgileMethod> agileMethodMap = rpcServiceMethodMap.get(rpcServiceName);
            asyncFlag = agileService.async();
            if (agileMethodMap != null) {
                AgileMethod agileMethod = agileMethodMap.get(methodName);
                if (agileMethod != null) {
                    asyncFlag = agileMethod.async();
                }
            }
            return asyncFlag;
        }
        return true;
    }

    /**
     * 组装RPC接口名用于获取接口和实现类
     *
     * @param messageProperties
     * @return
     */
    private String getRpcServiceName(MessageProperties messageProperties) {
        String serviceName = messageProperties.getHeader(AgileRabbitConstants.INTERFACE_NAME);
        String version = messageProperties.getHeader(AgileRabbitConstants.INTERFACE_VERSION);
        if (StringUtil.isNotEmpty(version)) {
            return serviceName + ":" + version;
        }
        return serviceName;
    }

    /**
     * 获取RPC接口和实现类
     *
     * @param messageProperties
     * @return
     * @throws AgileRabbitException
     */
    private Map<String, Object> getRpcServiceMap(MessageProperties messageProperties) throws AgileRabbitException {
        String rpcServiceName = getRpcServiceName(messageProperties);
        Map<String, Object> rpcServiceMap = rpcServiceApiMap.get(rpcServiceName);
        if (rpcServiceMap == null) {
            throw new AgileRabbitException("请检查接口:" + rpcServiceName + "配置是否正确！");
        }
        return rpcServiceMap;

    }

    /**
     * 异步处理消息
     *
     * @param message
     */
    public void doAsyncMessage(Message message) {
        MessageProperties messageProperties = message.getMessageProperties();
        boolean compressed = "deflate".equals(messageProperties.getContentEncoding());
        try {
            Map<String, Object> rpcServiceMap = getRpcServiceMap(messageProperties);
            Class<?> serviceApi = (Class<?>) rpcServiceMap.get(RPC_SERVICE_API);
            Object serviceImpl = rpcServiceMap.get(RPC_SERVICE_IMPL);
            AgileHessianUtil.serverResponseBody(message.getBody(), compressed, serviceImpl, serviceApi);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
    }

    /**
     * 同步处理信息
     *
     * @param message
     * @param channel
     */
    public void doSyncMessage(Message message, Channel channel) {
        MessageProperties messageProperties = message.getMessageProperties();
        boolean compressed = "deflate".equals(messageProperties.getContentEncoding());
        byte[] resBodyByte;
        try {
            Map<String, Object> rpcServiceMap = getRpcServiceMap(messageProperties);
            Class<?> serviceApi = (Class<?>) rpcServiceMap.get(RPC_SERVICE_API);
            Object serviceImpl = rpcServiceMap.get(RPC_SERVICE_IMPL);
            resBodyByte = AgileHessianUtil.serverResponseBody(message.getBody(), compressed, serviceImpl, serviceApi);
        } catch (AgileRabbitException e) {
            compressed = false;
            resBodyByte = AgileHessianUtil.serverFaultBody(message.getBody(), e);
        } catch (Exception e) {
            logger.error("Exception occurs during method call", e);
            compressed = false;
            resBodyByte = AgileHessianUtil.serverFaultBody(message.getBody(), e);
        }
        messageProperties.setContentType("x-application/hessian");
        if (compressed) {
            messageProperties.setContentEncoding("deflate");
        }
        Message resMessage = new Message(resBodyByte, messageProperties);
        InvocationResult invocationResult = new InvocationResult(resMessage, (Expression) null, null, (Object) null, (Method) null);
        this.handleResult(invocationResult, message, channel);
    }
}
