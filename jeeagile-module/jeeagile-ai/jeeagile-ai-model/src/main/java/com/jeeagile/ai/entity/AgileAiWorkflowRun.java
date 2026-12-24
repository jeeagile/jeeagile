package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * @author JeeAgile
 * @description AI 工作流执行记录
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_workflow_run")
public class AgileAiWorkflowRun extends AgileBaseTenantModel<AgileAiWorkflowRun> {
    /**
     * 工作流ID
     */
    private String workflowId;

    /**
     * 工作流版本（发布版本号；草稿为 0）
     */
    private Integer workflowVersion;

    /**
     * 运行模式（draft/release）
     */
    private String runMode;

    /**
     * 会话ID
     */
    private String sessionId;

    /**
     * 运行输入
     */
    private String runInput;

    /**
     * 运行输出
     */
    private String runOutput;

    /**
     * 运行状态（running/success/fail）
     */
    private String runStatus;

    /**
     * 错误信息
     */
    private String errorMsg;

    /**
     * 提示词 tokens
     */
    private Integer tokensPrompt;

    /**
     * 补全 tokens
     */
    private Integer tokensCompletion;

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

    /**
     * 工作流名称（展示字段）
     */
    @TableField(exist = false)
    private String workflowName;
}
