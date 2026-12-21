package com.jeeagile.rabbit.factory;

import com.jeeagile.core.util.StringUtil;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.connection.RabbitConnectionFactoryBean;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.amqp.RabbitProperties;
import org.springframework.boot.context.properties.PropertyMapper;

import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description Rabbit连接工厂类
 */
public class AgileRabbitConnFactory implements DisposableBean {

    @Autowired
    private RabbitProperties rabbitProperties;
    /**
     * 存放rabbit连接工厂使用
     */
    private static Map<String, CachingConnectionFactory> connectionFactoryMap = Collections.synchronizedMap(new HashMap<>());

    /**
     * 创建Rabbit连接工厂
     *
     * @return
     */
    public ConnectionFactory createConnectionFactory() {
        return createConnectionFactory(null);
    }

    /**
     * 创建Rabbit连接工厂
     *
     * @param connFactoryName
     * @return
     */
    public ConnectionFactory createConnectionFactory(String connFactoryName) {
        try {
            if (StringUtil.isEmpty(connFactoryName)) {
                connFactoryName = StringUtil.getUuid();
            }
            if (connectionFactoryMap.containsKey(connFactoryName)) {
                return connectionFactoryMap.get(connFactoryName);
            } else {
                CachingConnectionFactory cachingConnectionFactory = new CachingConnectionFactory(getRabbitConnectionFactoryBean().getObject());
                cachingConnectionFactory.setBeanName(connFactoryName);
                connectionFactoryMap.put(connFactoryName, cachingConnectionFactory);
                return cachingConnectionFactory;
            }
        } catch (Exception ex) {
            throw new BeanCreationException("Rabbit连接工厂创建失败！", ex);
        }
    }

    /**
     * 根据属性文件创建mq连接bean
     *
     * @return
     * @throws Exception
     */
    private RabbitConnectionFactoryBean getRabbitConnectionFactoryBean() {
        PropertyMapper propertyMapper = PropertyMapper.get();
        RabbitConnectionFactoryBean rabbitConnectionFactory = new RabbitConnectionFactoryBean();
        propertyMapper.from(rabbitProperties::determineHost).whenNonNull().to(rabbitConnectionFactory::setHost);
        propertyMapper.from(rabbitProperties::determinePort).to(rabbitConnectionFactory::setPort);
        propertyMapper.from(rabbitProperties::determineUsername).whenNonNull().to(rabbitConnectionFactory::setUsername);
        propertyMapper.from(rabbitProperties::determinePassword).whenNonNull().to(rabbitConnectionFactory::setPassword);
        propertyMapper.from(rabbitProperties::determineVirtualHost).whenNonNull().to(rabbitConnectionFactory::setVirtualHost);
        propertyMapper.from(rabbitProperties::getRequestedHeartbeat).whenNonNull().asInt(Duration::getSeconds).to(rabbitConnectionFactory::setRequestedHeartbeat);
        RabbitProperties.Ssl ssl = rabbitProperties.getSsl();
        if (ssl != null && Boolean.TRUE.equals(ssl.getEnabled())) {
            rabbitConnectionFactory.setUseSSL(true);
            propertyMapper.from(ssl::getAlgorithm).whenNonNull().to(rabbitConnectionFactory::setSslAlgorithm);
            propertyMapper.from(ssl::getKeyStoreType).to(rabbitConnectionFactory::setKeyStoreType);
            propertyMapper.from(ssl::getKeyStore).to(rabbitConnectionFactory::setKeyStore);
            propertyMapper.from(ssl::getKeyStorePassword).to(rabbitConnectionFactory::setKeyStorePassphrase);
            propertyMapper.from(ssl::getTrustStoreType).to(rabbitConnectionFactory::setTrustStoreType);
            propertyMapper.from(ssl::getTrustStore).to(rabbitConnectionFactory::setTrustStore);
            propertyMapper.from(ssl::getTrustStorePassword).to(rabbitConnectionFactory::setTrustStorePassphrase);
        }
        propertyMapper.from(rabbitProperties::getConnectionTimeout).whenNonNull().asInt(Duration::toMillis).to(rabbitConnectionFactory::setConnectionTimeout);
        rabbitConnectionFactory.afterPropertiesSet();
        return rabbitConnectionFactory;
    }

    @Override
    public void destroy() {
        for (CachingConnectionFactory cachingConnectionFactory : connectionFactoryMap.values()) {
            if (cachingConnectionFactory != null) {
                cachingConnectionFactory.destroy();
            }
        }
    }
}
