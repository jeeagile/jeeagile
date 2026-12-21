package com.jeeagile.rabbit.processor;

import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.protocol.annotation.rabbit.RabbitService;
import com.jeeagile.rabbit.config.AgileRabbitQueueConfig;
import com.jeeagile.rabbit.factory.AgileRabbitConnFactory;
import com.jeeagile.rabbit.listener.base.AgileRabbitListenerConfig;
import com.jeeagile.rabbit.processor.support.AgileRabbitRpcListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AcknowledgeMode;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.beans.factory.BeanExpressionException;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.core.annotation.AnnotationUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;


/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description AgileService扫描并生成代理
 */
public class AgileRabbitServiceBeanPostProcessor extends AgileRabbitBaseBeanPostProcessor implements DisposableBean, ExitCodeGenerator {
    private static final Logger logger = LoggerFactory.getLogger(AgileRabbitServiceBeanPostProcessor.class);
    private Map<String, AgileRabbitRpcListener> rpcRabbitListenerMap = Collections.synchronizedMap(new HashMap<>());

    @Autowired
    private AgileRabbitConnFactory agileRabbitConnFactory;

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) {
//        if (!bean.getClass().getName().startsWith("com.jeeagile")) {
//            return bean;
//        }
        AgileService agileService = AnnotationUtils.findAnnotation(bean.getClass(), AgileService.class);
        if (agileService != null) {
            createRpcListener(agileService, bean);
        }
        return bean;
    }

    /**
     * 创建MessageListenerAdapter
     *
     * @param agileService
     * @param objectImpl
     * @return
     * @throws Exception
     */
    private void createRpcListener(AgileService agileService, Object objectImpl) {
        Class<?> interfaceClass;
        if (agileService.interfaceClass() != null && agileService.interfaceClass() != void.class) {
            interfaceClass = agileService.interfaceClass();
        } else {
            Class<?>[] interfaceClassList = objectImpl.getClass().getInterfaces();
            if (interfaceClassList.length > 0) {
                interfaceClass = objectImpl.getClass().getInterfaces()[0];
            } else {
                throw new BeanExpressionException(objectImpl.getClass().getName() + "需指定接口类型！");
            }
        }
        try {
            String interfaceName = this.getInterfaceName(interfaceClass, agileService.interfaceName());
            RabbitService rabbitService = agileService.rabbitService();
            String rabbitName = this.getRabbitName(rabbitService.rabbitName(), interfaceName);
            AgileRabbitRpcListener agileRabbitRpcListener;
            if (rpcRabbitListenerMap.containsKey(rabbitName)) {
                agileRabbitRpcListener = rpcRabbitListenerMap.get(rabbitName);
                agileRabbitRpcListener.addRpcService(interfaceClass, interfaceName, objectImpl, agileService);
            } else {
                agileRabbitRpcListener = new AgileRabbitRpcListener();
                agileRabbitRpcListener.addRpcService(interfaceClass, interfaceName, objectImpl, agileService);
                AgileRabbitListenerConfig rabbitListenerConfig = createRabbitListenerConfig(rabbitName, rabbitService);
                String connFactoryName = rabbitListenerConfig.getConnFactoryName();
                ConnectionFactory connectionFactory = agileRabbitConnFactory.createConnectionFactory(connFactoryName);
                agileRabbitRpcListener.initRabbitListener(connectionFactory, rabbitListenerConfig);
                rpcRabbitListenerMap.put(rabbitName, agileRabbitRpcListener);
            }
        } catch (Exception e) {
            logger.error("创建监听失败！", e);
        }
    }

    /**
     * 创建rabbit配置
     */
    private AgileRabbitListenerConfig createRabbitListenerConfig(String rabbitName, RabbitService rabbitService) {
        AgileRabbitListenerConfig rabbitListenerConfig = new AgileRabbitListenerConfig();
        rabbitListenerConfig.setRabbitName(rabbitName);
        rabbitListenerConfig.setConnFactoryName(rabbitService.connFactoryName());
        rabbitListenerConfig.setAcknowledgeMode(AcknowledgeMode.AUTO);
        rabbitListenerConfig.setConcurrentConsumers(rabbitService.concurrentConsumers());
        rabbitListenerConfig.setMaxConcurrentConsumers(rabbitService.maxConcurrentConsumers());
        rabbitListenerConfig.setPrefetchCount(rabbitService.prefetchCount());
        rabbitListenerConfig.setRequeueRejected(false);
        rabbitListenerConfig.setExchangeConfig(createRabbitExchangeConfig());
        if (rabbitService.taskThreadCount() > rabbitService.concurrentConsumers()) {
            rabbitListenerConfig.setTaskExecutor(Executors.newFixedThreadPool(rabbitService.taskThreadCount()));
        }
        rabbitListenerConfig.setQueueConfig(createRabbitQueueConfig(rabbitService));
        return rabbitListenerConfig;
    }

    /**
     * 创建队列配置参数
     */
    private AgileRabbitQueueConfig createRabbitQueueConfig(RabbitService rabbitService) {
        AgileRabbitQueueConfig agileRabbitQueueConfig = this.createRabbitQueueConfig();
        agileRabbitQueueConfig.setMessageTtl(rabbitService.messageTtl());
        return agileRabbitQueueConfig;
    }


    @Override
    public void destroy() {
        for (AgileRabbitRpcListener agileRabbitRpcListener : rpcRabbitListenerMap.values()) {
            agileRabbitRpcListener.destroy();
        }
        rpcRabbitListenerMap.clear();
    }

    @Override
    public int getExitCode() {
        return 5;
    }
}
