package com.jeeagile.ai.entity;

import com.alibaba.fastjson.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * @author JeeAgile
 * @description AI MCP 服务
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_mcp_server")
public class AgileAiMcpServer extends AgileBaseTenantModel<AgileAiMcpServer> {
    /**
     * 服务编码
     */
    @NotNull(message = "服务编码不能为空！")
    private String serverCode;

    /**
     * 服务名称
     */
    @NotNull(message = "服务名称不能为空！")
    private String serverName;

    /**
     * 传输方式（streamable_http/sse/stdio/builtin）
     */
    @NotNull(message = "传输方式不能为空！")
    private String transport;

    /**
     * 服务配置（AES 密文 JSON）
     */
    @JSONField(serialize = false)
    private String serverConfig;

    /**
     * 超时时间（毫秒）
     */
    private Integer timeoutMs;

    /**
     * 服务状态（0停用 1启用）
     */
    private String serverStatus;

    /**
     * 健康状态（unknown/healthy/unhealthy，Python 写）
     */
    private String healthStatus;

    /**
     * 协议版本（Python 写）
     */
    private String protocolVersion;

    /**
     * 最近同步时间（Python 写）
     */
    private Date lastSyncTime;

    /**
     * 最近同步错误（Python 写）
     */
    private String lastSyncError;

    /**
     * 服务描述
     */
    private String serverDesc;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 配置摘要（展示字段）
     */
    @TableField(exist = false)
    private String configSummary;

    /**
     * 传输方式是否变更（更新内部标记，用于清空协议版本）
     */
    @TableField(exist = false)
    @JSONField(serialize = false)
    private Boolean transportChanged;
}
