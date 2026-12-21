package com.jeeagile.rabbit.config;

import com.jeeagile.core.util.StringUtil;
import com.jeeagile.rabbit.util.AgileRabbitUtil;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Exchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitAdmin;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description
 */
public abstract class AgileRabbitConfig {
    /**
     * 用于生产交换机 、路由、队列名称使用
     */
    private String rabbitName;
    /**
     * 交换机名称
     */
    private String exchangeKey;
    /**
     * 路由名称
     */
    private String routingKey;
    /**
     * 队列名称
     */
    private String queueName;

    /**
     * 交换机配置
     */
    private AgileRabbitExchangeConfig exchangeConfig;

    /**
     * 队列配置
     */
    private AgileRabbitQueueConfig queueConfig;

    /**
     * 创建队列并进行绑定
     *
     * @param rabbitAdmin
     */
    public void createQueueAndBinding(RabbitAdmin rabbitAdmin) {
        Queue queue = this.getQueueConfig().crateQueue();
        Exchange exchange = this.getExchangeConfig().createExchange();
        Binding binding = AgileRabbitUtil.createBinding(exchange, queue, this.getRoutingKey());
        rabbitAdmin.declareQueue(queue);
        rabbitAdmin.declareExchange(exchange);
        rabbitAdmin.declareBinding(binding);
    }

    public AgileRabbitExchangeConfig getExchangeConfig() {
        if (exchangeConfig == null) {
            exchangeConfig = new AgileRabbitExchangeConfig();
        }
        if (StringUtil.isEmpty(exchangeConfig.getName())) {
            exchangeConfig.setName(this.getExchangeKey());
        }
        return exchangeConfig;
    }

    public void setExchangeConfig(AgileRabbitExchangeConfig exchangeConfig) {
        this.exchangeConfig = exchangeConfig;
    }

    public AgileRabbitQueueConfig getQueueConfig() {
        if (queueConfig == null) {
            queueConfig = new AgileRabbitQueueConfig();
        }
        if (StringUtil.isEmpty(queueConfig.getName())) {
            queueConfig.setName(this.getQueueName());
        }
        return queueConfig;
    }

    public void setQueueConfig(AgileRabbitQueueConfig queueConfig) {
        this.queueConfig = queueConfig;
    }

    public String getRabbitName() {
        return rabbitName.toLowerCase();
    }

    public void setRabbitName(String rabbitName) {
        this.rabbitName = rabbitName;
    }

    public String getExchangeKey() {
        if (StringUtil.isEmpty(exchangeKey)) {
            return "ex_" + getRabbitName();
        }
        return exchangeKey.toLowerCase();
    }

    public void setExchangeKey(String exchangeKey) {
        this.exchangeKey = exchangeKey;
    }

    public String getRoutingKey() {
        if (StringUtil.isEmpty(routingKey)) {
            return "r_" + getRabbitName();
        }
        return routingKey.toLowerCase();
    }

    public void setRoutingKey(String routingKey) {
        this.routingKey = routingKey;
    }

    public String getQueueName() {
        if (StringUtil.isEmpty(queueName)) {
            return "q_" + getRabbitName();
        }
        return queueName.toLowerCase();
    }

    public void setQueueName(String queueName) {
        this.queueName = queueName;
    }

}
