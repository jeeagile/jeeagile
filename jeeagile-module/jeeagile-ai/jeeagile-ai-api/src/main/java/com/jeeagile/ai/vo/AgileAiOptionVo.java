package com.jeeagile.ai.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * @author JeeAgile
 * @description AI 平台下拉选项统一模型
 */
@Data
@Accessors(chain = true)
public class AgileAiOptionVo implements Serializable {
    /**
     * 主键ID
     */
    private String id;
    /**
     * 编码
     */
    private String code;
    /**
     * 名称
     */
    private String name;
    /**
     * 类型
     */
    private String type;
    /**
     * 状态
     */
    private String status;
    /**
     * MCP 服务ID（工具选项）
     */
    private String serverId;
    /**
     * MCP 服务名称（工具选项）
     */
    private String serverName;
    /**
     * 描述
     */
    private String desc;
}
