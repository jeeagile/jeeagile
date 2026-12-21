package com.jeeagile.rabbit.util;


import com.jeeagile.core.util.StringUtil;
import com.jeeagile.rabbit.config.AgileRabbitExchangeConfig;
import com.jeeagile.rabbit.config.AgileRabbitQueueConfig;
import org.springframework.amqp.core.*;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description Rabbit工具类
 */
public class AgileRabbitUtil {
    private AgileRabbitUtil() {
    }

    /**
     * 获取接口名称并进行驼峰转下划线
     *
     * @param interfaceClass
     * @return
     */
    public static String getInterfaceName(Class<?> interfaceClass) {
        String interfaceName = interfaceClass.getSimpleName();
        if (interfaceName.startsWith("I")) {
            interfaceName = interfaceName.substring(1);
        }
        if (interfaceName.endsWith("Service")) {
            interfaceName = interfaceName.replace("Service", "");
        }
        return StringUtil.toUnderlineCase(interfaceName);
    }


    /**
     * 创建队列
     *
     * @param queueConfig
     * @return
     */
    public static Queue createQueue(AgileRabbitQueueConfig queueConfig) {
        return new Queue(queueConfig.getName(), queueConfig.isDurable(), queueConfig.isExclusive(), queueConfig.isAutoDelete(), queueConfig.getArguments());
    }

    /**
     * 创建交换机
     *
     * @param exchangeConfig
     * @return
     */
    public static AbstractExchange createExchange(AgileRabbitExchangeConfig exchangeConfig) {
        AbstractExchange exchange = null;
        switch (exchangeConfig.getType()) {
            case DIRECT:
                exchange = new DirectExchange(exchangeConfig.getName(), exchangeConfig.isDurable(), exchangeConfig.isAutoDelete(), exchangeConfig.getArguments());
                break;
            case TOPIC:
                exchange = new TopicExchange(exchangeConfig.getName(), exchangeConfig.isDurable(), exchangeConfig.isAutoDelete(), exchangeConfig.getArguments());
                break;
            case FANOUT:
                exchange = new FanoutExchange(exchangeConfig.getName(), exchangeConfig.isDurable(), exchangeConfig.isAutoDelete(), exchangeConfig.getArguments());
                break;
            default:
        }

        return exchange;
    }

    public static Binding createBinding(Exchange exchange, Queue queue, String routingKey) {
        Binding binding = null;
        switch (exchange.getType()) {
            case "direct":
                binding = BindingBuilder.bind(queue).to((DirectExchange) exchange).with(routingKey);
                break;
            case "topic":
                binding = BindingBuilder.bind(queue).to((TopicExchange) exchange).with(routingKey);
                break;
            case "fanout":
                binding = BindingBuilder.bind(queue).to((FanoutExchange) exchange);
                break;
            default:
        }
        return binding;
    }
}
