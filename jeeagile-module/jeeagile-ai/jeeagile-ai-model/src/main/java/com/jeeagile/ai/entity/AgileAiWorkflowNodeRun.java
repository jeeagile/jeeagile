package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * @author JeeAgile
 * @description AI 工作流节点执行记录
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_workflow_node_run")
public class AgileAiWorkflowNodeRun extends AgileBaseTenantModel<AgileAiWorkflowNodeRun> {
    /**
     * 执行记录ID
     */
    private String runId;

    /**
     * 节点ID
     */
    private String nodeId;

    /**
     * 节点名称
     */
    private String nodeName;

    /**
     * 节点类型
     */
    private String nodeType;

    /**
     * 节点输入
     */
    private String nodeInput;

    /**
     * 节点输出
     */
    private String nodeOutput;

    /**
     * 节点状态（running/success/fail/skip）
     */
    private String nodeStatus;

    /**
     * 错误信息
     */
    private String errorMsg;

    /**
     * 开始时间
     */
    private Date startTime;

    /**
     * 结束时间
     */
    private Date endTime;

    /**
     * 耗时（毫秒）
     */
    private Integer durationMs;
}
