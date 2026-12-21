package com.jeeagile.rabbit.autoconfigure;


import com.jeeagile.core.constants.AgileConstants;
import com.jeeagile.core.protocol.properties.AgileProtocolProperties;
import com.jeeagile.rabbit.factory.AgileRabbitConnFactory;
import com.jeeagile.rabbit.processor.AgileRabbitProviderBeanPostProcessor;
import com.jeeagile.rabbit.processor.AgileRabbitServiceBeanPostProcessor;
import org.springframework.beans.factory.annotation.Configurable;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description
 */
@Configurable
@EnableConfigurationProperties(AgileProtocolProperties.class)
@AutoConfigureAfter(RabbitAutoConfiguration.class)
public class AgileRabbitAutoConfiguration {

    @Bean
    public AgileRabbitConnFactory agileRabbitConnFactory() {
        return new AgileRabbitConnFactory();
    }

    @Bean
    @ConditionalOnProperty(prefix = AgileConstants.AGILE_PROTOCOL, name = AgileConstants.AGILE_PROTOCOL_TYPE, havingValue = "rabbit")
    public AgileRabbitProviderBeanPostProcessor rabbitProviderBeanPostProcessor() {
        return new AgileRabbitProviderBeanPostProcessor();
    }

    @Bean
    @ConditionalOnProperty(prefix = AgileConstants.AGILE_PROTOCOL, name = AgileConstants.AGILE_PROTOCOL_TYPE, havingValue = "rabbit")
    public AgileRabbitServiceBeanPostProcessor rabbitServiceBeanPostProcessor() {
        return new AgileRabbitServiceBeanPostProcessor();
    }
}
