package com.jeeagile.ai.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * @author JeeAgile
 * @description MCP 同步工具条目
 */
@Data
@Accessors(chain = true)
public class AgileAiSyncToolVo implements Serializable {
    /**
     * 远端工具名称
     */
    private String name;
    /**
     * 远端工具描述
     */
    private String description;
    /**
     * 远端工具输入参数 Schema
     */
    private Object inputSchema;
}
