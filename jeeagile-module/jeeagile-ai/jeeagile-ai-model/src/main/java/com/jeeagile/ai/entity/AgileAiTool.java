package com.jeeagile.ai.entity;

import com.alibaba.fastjson.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author JeeAgile
 * @description AI 工具
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_tool")
public class AgileAiTool extends AgileBaseTenantModel<AgileAiTool> {
    /**
     * 工具编码
     */
    @NotNull(message = "工具编码不能为空！")
    private String toolCode;

    /**
     * 工具名称
     */
    @NotNull(message = "工具名称不能为空！")
    private String toolName;

    /**
     * 工具类型（local/http/mcp）
     */
    @NotNull(message = "工具类型不能为空！")
    private String toolType;

    /**
     * MCP 服务ID（mcp 工具）
     */
    private String serverId;

    /**
     * MCP 远端工具名（mcp 工具）
     */
    private String remoteName;

    /**
     * 工具 Schema（JSON）
     */
    private String toolSchema;

    /**
     * 工具配置（AES 密文 JSON）
     */
    @JSONField(serialize = false)
    private String toolConfig;

    /**
     * 工具状态（0停用 1启用）
     */
    private String toolStatus;

    /**
     * 工具描述
     */
    private String toolDesc;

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
     * 所属 MCP 服务名称（展示字段）
     */
    @TableField(exist = false)
    private String serverName;
}
