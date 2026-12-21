package com.jeeagile.rabbit.config;

import com.jeeagile.rabbit.enums.AgileExchangeType;
import com.jeeagile.rabbit.util.AgileRabbitUtil;
import org.springframework.amqp.core.Exchange;

import java.util.Map;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description 交换机配置
 */
public class AgileRabbitExchangeConfig {
    /**
     * 构造函数
     */
    public AgileRabbitExchangeConfig() {
    }

    /**
     * 构造函数
     *
     * @param name
     */
    public AgileRabbitExchangeConfig(String name) {
        this.name = name;
    }

    /**
     * 构造函数
     *
     * @param name
     */
    public AgileRabbitExchangeConfig(String name, AgileExchangeType type, boolean durable, boolean autoDelete, Map<String, Object> arguments) {
        this.name = name;
        this.type = type;
        this.durable = durable;
        this.autoDelete = autoDelete;
        this.arguments = arguments;
    }

    /**
     * 创建交换机
     *
     * @return
     */
    public Exchange createExchange() {
        return AgileRabbitUtil.createExchange(this);
    }


    /**
     * 交换机名称
     */
    private String name;

    /**
     * 交换机类型
     */
    private AgileExchangeType type = AgileExchangeType.DIRECT;
    /**
     * 是否持久化
     */
    private boolean durable = true;
    /**
     * 是否自动删除
     */
    private boolean autoDelete = false;
    /**
     * 交换机其他参数
     */
    private Map<String, Object> arguments;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public AgileExchangeType getType() {
        return type;
    }

    public void setType(AgileExchangeType type) {
        this.type = type;
    }

    public boolean isDurable() {
        return durable;
    }

    public void setDurable(boolean durable) {
        this.durable = durable;
    }

    public boolean isAutoDelete() {
        return autoDelete;
    }

    public void setAutoDelete(boolean autoDelete) {
        this.autoDelete = autoDelete;
    }

    public Map<String, Object> getArguments() {
        return arguments;
    }

    public void setArguments(Map<String, Object> arguments) {
        this.arguments = arguments;
    }
}
