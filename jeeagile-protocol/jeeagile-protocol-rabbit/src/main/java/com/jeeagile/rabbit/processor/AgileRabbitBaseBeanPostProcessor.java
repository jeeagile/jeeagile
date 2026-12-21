package com.jeeagile.rabbit.processor;

import com.jeeagile.core.util.StringUtil;
import com.jeeagile.rabbit.config.AgileRabbitExchangeConfig;
import com.jeeagile.rabbit.config.AgileRabbitQueueConfig;
import com.jeeagile.rabbit.enums.AgileExchangeType;
import com.jeeagile.rabbit.util.AgileRabbitUtil;
import org.springframework.beans.factory.config.BeanPostProcessor;
/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description
 */
public class AgileRabbitBaseBeanPostProcessor implements BeanPostProcessor {
    /**
     * 创建 交换机配置
     *
     * @return
     */
    protected AgileRabbitExchangeConfig createRabbitExchangeConfig() {
        AgileRabbitExchangeConfig agileRabbitExchangeConfig = new AgileRabbitExchangeConfig();
        agileRabbitExchangeConfig.setType(AgileExchangeType.DIRECT);
        agileRabbitExchangeConfig.setDurable(true);
        agileRabbitExchangeConfig.setAutoDelete(false);
        return agileRabbitExchangeConfig;
    }

    /**
     * 创建队列配置参数
     *
     * @return
     */
    protected AgileRabbitQueueConfig createRabbitQueueConfig() {
        AgileRabbitQueueConfig agileRabbitQueueConfig = new AgileRabbitQueueConfig();
        agileRabbitQueueConfig.setDurable(true);
        agileRabbitQueueConfig.setExclusive(false);
        agileRabbitQueueConfig.setAutoDelete(false);
        return agileRabbitQueueConfig;
    }

    /**
     * 获取配置接口名称
     *
     * @param interfaceClass
     * @return
     */
    protected String getInterfaceName(Class<?> interfaceClass, String interfaceName) {
        if (StringUtil.isEmpty(interfaceName)) {
            interfaceName = AgileRabbitUtil.getInterfaceName(interfaceClass);
        }
        return interfaceName;
    }

    /**
     * 获取rabbitname
     */
    protected String getRabbitName(String rabbitName, String interfaceName) {
        if (StringUtil.isEmpty(rabbitName)) {
            rabbitName = interfaceName;
        }
        return rabbitName;
    }

}
