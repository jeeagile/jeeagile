package com.jeeagile.rabbit.listener;


import com.jeeagile.rabbit.factory.AgileRabbitConnFactory;
import com.jeeagile.rabbit.listener.base.AgileRabbitListenerConfig;
import com.jeeagile.rabbit.listener.base.AgileRabbitSyncListener;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description 静态同步监听
 */
public abstract class AgileRabbitStaticSyncListener extends AgileRabbitSyncListener implements InitializingBean {
    @Autowired
    private AgileRabbitConnFactory agileRabbitConnFactory;

    /**
     * 初始化监听配置参数
     * @return
     */
    protected abstract AgileRabbitListenerConfig initRabbitListenerConfig();

    @Override
    public void afterPropertiesSet() {
        AgileRabbitListenerConfig rabbitListenerConfig = initRabbitListenerConfig();
        ConnectionFactory connectionFactory = agileRabbitConnFactory.createConnectionFactory(rabbitListenerConfig.getConnFactoryName());
        this.initRabbitListener(connectionFactory, rabbitListenerConfig);
    }
}
