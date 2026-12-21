package com.jeeagile.rabbit.processor;

import com.jeeagile.core.protocol.annotation.AgileProvider;
import com.jeeagile.core.protocol.annotation.rabbit.RabbitProvider;
import com.jeeagile.rabbit.config.AgileRabbitQueueConfig;
import com.jeeagile.rabbit.exception.AgileRabbitException;
import com.jeeagile.rabbit.factory.AgileRabbitConnFactory;
import com.jeeagile.rabbit.processor.support.AgileRabbitRpcTemplate;
import com.jeeagile.rabbit.processor.support.AgileRpcInvokeHandler;
import com.jeeagile.rabbit.template.base.AgileRabbitTemplateConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.AnnotationUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description AgileProvider扫描并生成代理
 */
public class AgileRabbitProviderBeanPostProcessor extends AgileRabbitBaseBeanPostProcessor implements DisposableBean {
    private static final Logger logger = LoggerFactory.getLogger(AgileRabbitProviderBeanPostProcessor.class);
    @Autowired
    private AgileRabbitConnFactory agileRabbitConnFactory;
    private List<AgileRabbitRpcTemplate> agileRabbitRpcTemplateList = Collections.synchronizedList(new ArrayList<>());

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) {
        Class<?> beanClass = bean.getClass();
//        if (!bean.getClass().getName().startsWith("com.jeeagile")) {
//            return bean;
//        }
        for (Field field : beanClass.getDeclaredFields()) {
            if (field.getAnnotation(AgileProvider.class) != null) {
                if (!field.getType().isInterface()) {
                    throw new BeanCreationException("AgileProvider  must be declared as an interface:" + field.getName() + "@Class" + beanClass.getName());
                }
                try {
                    this.handlerProxyInjected(bean, field);
                } catch (Exception ex) {
                    logger.error(ex.getMessage(), ex);
                }
            }
        }
        return bean;
    }

    /**
     * 创建代理
     *
     * @param bean
     * @param field
     */
    private void handlerProxyInjected(Object bean, Field field) throws AgileRabbitException, IllegalAccessException {
        AgileProvider agileProvider = AnnotationUtils.findAnnotation(field, AgileProvider.class);
        if (agileProvider != null) {
            Class<?> interfaceClass = agileProvider.interfaceClass();
            if (interfaceClass == null || interfaceClass == void.class) {
                interfaceClass = field.getType();
            }
            String interfaceName = getInterfaceName(interfaceClass, agileProvider.interfaceName());
            AgileRabbitRpcTemplate agileRabbitRpcTemplate = createRpcRabbitTemplate(interfaceName, agileProvider);
            Object proxy = createRabbitInvokeHandler(interfaceClass, interfaceName, agileRabbitRpcTemplate, agileProvider);
            field.setAccessible(true);
            field.set(bean, proxy);
        }
    }

    /**
     * 创建RpcRabbitTemplate
     */
    private AgileRabbitRpcTemplate createRpcRabbitTemplate(String interfaceName, AgileProvider agileProvider) {
        AgileRabbitRpcTemplate agileRabbitRpcTemplate = new AgileRabbitRpcTemplate();
        RabbitProvider rabbitProvider = agileProvider.rabbitProvider();
        String rabbitName = this.getRabbitName(rabbitProvider.rabbitName(), interfaceName);
        AgileRabbitTemplateConfig agileRabbitTemplateConfig = createRabbitTemplateConfig(rabbitName, rabbitProvider);
        ConnectionFactory connectionFactory = agileRabbitConnFactory.createConnectionFactory(agileRabbitTemplateConfig.getConnFactoryName());
        agileRabbitRpcTemplate.initRabbitTemplate(connectionFactory, agileRabbitTemplateConfig);
        agileRabbitRpcTemplateList.add(agileRabbitRpcTemplate);
        return agileRabbitRpcTemplate;
    }

    /**
     * 创建模板配置信息
     */
    private AgileRabbitTemplateConfig createRabbitTemplateConfig(String rabbitName, RabbitProvider rabbitProvider) {
        AgileRabbitTemplateConfig agileRabbitTemplateConfig = new AgileRabbitTemplateConfig();
        agileRabbitTemplateConfig.setConnFactoryName(rabbitProvider.connFactoryName());
        agileRabbitTemplateConfig.setReceiveTimeout(rabbitProvider.receiveTimeout());
        agileRabbitTemplateConfig.setReplyTimeout(rabbitProvider.replyTimeout());
        agileRabbitTemplateConfig.setRabbitName(rabbitName);
        if (rabbitProvider.taskThreadCount() > 0) {
            agileRabbitTemplateConfig.setTaskExecutor(Executors.newFixedThreadPool(rabbitProvider.taskThreadCount()));
        }
        agileRabbitTemplateConfig.setExchangeConfig(createRabbitExchangeConfig());
        agileRabbitTemplateConfig.setQueueConfig(createRabbitQueueConfig(rabbitProvider));
        return agileRabbitTemplateConfig;
    }

    /**
     * 创建队列配置参数
     *
     * @param rabbitProvider
     * @return
     */
    private AgileRabbitQueueConfig createRabbitQueueConfig(RabbitProvider rabbitProvider) {
        AgileRabbitQueueConfig agileRabbitQueueConfig = this.createRabbitQueueConfig();
        agileRabbitQueueConfig.setMessageTtl(rabbitProvider.messageTtl());
        return agileRabbitQueueConfig;
    }

    /**
     * 创建代理类
     */
    private Object createRabbitInvokeHandler(Class<?> interfaceClass, String interfaceName, AgileRabbitRpcTemplate agileRabbitRpcTemplate, AgileProvider agileProvider) throws AgileRabbitException {
        try {
            AgileRpcInvokeHandler agileRpcInvokeHandler = new AgileRpcInvokeHandler(interfaceName, agileRabbitRpcTemplate, agileProvider);
            Object proxyInstance = Proxy.newProxyInstance(interfaceClass.getClassLoader(), new Class[]{interfaceClass}, agileRpcInvokeHandler);
            return proxyInstance;
        } catch (Exception ex) {
            throw new AgileRabbitException("创建代理对象失败！", ex);
        }
    }

    @Override
    public void destroy() throws Exception {
        for (AgileRabbitRpcTemplate agileRabbitRpcTemplate : agileRabbitRpcTemplateList) {
            agileRabbitRpcTemplate.destroy();
        }
        agileRabbitRpcTemplateList.clear();
    }
}
