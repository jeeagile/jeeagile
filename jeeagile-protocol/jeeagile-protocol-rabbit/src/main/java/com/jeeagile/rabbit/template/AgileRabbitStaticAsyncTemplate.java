package com.jeeagile.rabbit.template;


import com.jeeagile.rabbit.factory.AgileRabbitConnFactory;
import com.jeeagile.rabbit.template.base.AgileRabbitAsyncTemplate;
import com.jeeagile.rabbit.template.base.AgileRabbitTemplateConfig;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description 静态异步模板
 */
public abstract class AgileRabbitStaticAsyncTemplate extends AgileRabbitAsyncTemplate implements InitializingBean {
    @Autowired
    private AgileRabbitConnFactory agileRabbitConnFactory;


    protected abstract AgileRabbitTemplateConfig initRabbitTemplateConfig();

    @Override
    public void afterPropertiesSet() {
        AgileRabbitTemplateConfig agileRabbitTemplateConfig = initRabbitTemplateConfig();
        ConnectionFactory connectionFactory = agileRabbitConnFactory.createConnectionFactory(agileRabbitTemplateConfig.getConnFactoryName());
        this.initRabbitTemplate(connectionFactory, agileRabbitTemplateConfig);
    }
}
