package com.jeeagile.rabbit.config;

import com.jeeagile.rabbit.util.AgileRabbitUtil;
import org.springframework.amqp.core.Queue;

import java.util.HashMap;
import java.util.Map;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description 队列配置
 */
public class AgileRabbitQueueConfig {
    /**
     * 构造函数
     */
    public AgileRabbitQueueConfig() {
    }

    /**
     * 构造函数
     *
     * @param name
     */
    public AgileRabbitQueueConfig(String name) {
        this.name = name;
    }

    /**
     * 构造函数
     *
     * @param name
     */
    public AgileRabbitQueueConfig(String name, boolean durable, boolean autoDelete, Map<String, Object> arguments) {
        this.name = name;
        this.durable = durable;
        this.autoDelete = autoDelete;
        this.arguments = arguments;
    }

    /**
     * 创建队列
     *
     * @return
     */
    public Queue crateQueue() {
        return AgileRabbitUtil.createQueue(this);
    }

    /**
     * 队列名称
     */
    private String name;
    /**
     * 是否持久化
     */
    private boolean durable = true;
    /**
     * 是否独享、排外的
     */
    private boolean exclusive = false;
    /**
     * 是否自动删除
     */
    private boolean autoDelete = false;
    /**
     * 消息的过期时间，单位：毫秒
     * 默认60秒
     */
    private long messageTtl = 60000L;
    /**
     * 队列其他参数
     * （1）x-message-ttl：消息的过期时间，单位：毫秒；
     * （2）x-expires：队列过期时间，队列在多长时间未被访问将被删除，单位：毫秒；
     * （3）x-max-length：队列最大长度，超过该最大值，则将从队列头部开始删除消息；
     * （4）x-max-length-bytes：队列消息内容占用最大空间，受限于内存大小，超过该阈值则从队列头部开始删除消息；
     * （5）x-overflow：设置队列溢出行为。这决定了当达到队列的最大长度时消息会发生什么。有效值是drop-head、reject-publish或reject-publish-dlx。仲裁队列类型仅支持drop-head；
     * （6）x-dead-letter-exchange：死信交换器名称，过期或被删除（因队列长度超长或因空间超出阈值）的消息可指定发送到该交换器中；
     * （7）x-dead-letter-routing-key：死信消息路由键，在消息发送到死信交换器时会使用该路由键，如果不设置，则使用消息的原来的路由键值
     * （8）x-single-active-consumer：表示队列是否是单一活动消费者，true时，注册的消费组内只有一个消费者消费消息，其他被忽略，false时消息循环分发给所有消费者(默认false)
     * （9）x-max-priority：队列要支持的最大优先级数;如果未设置，队列将不支持消息优先级；
     * （10）x-queue-mode（Lazy mode）：将队列设置为延迟模式，在磁盘上保留尽可能多的消息，以减少RAM的使用;如果未设置，队列将保留内存缓存以尽可能快地传递消息；
     * （11）x-queue-master-locator：在集群模式下设置镜像队列的主节点信息。
     */
    private Map<String, Object> arguments;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isDurable() {
        return durable;
    }

    public void setDurable(boolean durable) {
        this.durable = durable;
    }

    public boolean isExclusive() {
        return exclusive;
    }

    public void setExclusive(boolean exclusive) {
        this.exclusive = exclusive;
    }

    public boolean isAutoDelete() {
        return autoDelete;
    }

    public void setAutoDelete(boolean autoDelete) {
        this.autoDelete = autoDelete;
    }

    public long getMessageTtl() {
        return messageTtl;
    }

    public void setMessageTtl(long messageTtl) {
        this.messageTtl = messageTtl;
    }

    public Map<String, Object> getArguments() {
        if (arguments == null) {
            arguments = new HashMap<>();
        }
        if (!arguments.containsKey("x-message-ttl") && messageTtl > 0) {
            arguments.put("x-message-ttl", messageTtl);
        }
        return arguments;
    }

    public void setArguments(Map<String, Object> arguments) {
        this.arguments = arguments;
    }
}
