package com.jeeagile.ai.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * @author JeeAgile
 * @description MCP 工具同步结果
 */
@Data
@Accessors(chain = true)
public class AgileAiSyncResultVo implements Serializable {
    /**
     * 新增数量
     */
    private int added;
    /**
     * 更新数量
     */
    private int updated;
    /**
     * 停用数量
     */
    private int disabled;
}
