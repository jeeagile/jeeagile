package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author JeeAgile
 * @description AI 工作流
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_workflow")
public class AgileAiWorkflow extends AgileBaseTenantModel<AgileAiWorkflow> {
    /**
     * 工作流编码
     */
    @NotNull(message = "工作流编码不能为空！")
    private String workflowCode;

    /**
     * 工作流名称
     */
    @NotNull(message = "工作流名称不能为空！")
    private String workflowName;

    /**
     * 工作流状态（0草稿 1已发布 2停用）
     */
    private String workflowStatus;

    /**
     * 发布版本号
     */
    private Integer releaseVersion;

    /**
     * 草稿定义（YAML）
     */
    private String draftDefinition;

    /**
     * 草稿布局（JSON）
     */
    private String draftLayout;

    /**
     * 发布定义（YAML）
     */
    private String releaseDefinition;

    /**
     * 发布布局（JSON）
     */
    private String releaseLayout;

    /**
     * 工作流描述
     */
    private String workflowDesc;

    /**
     * 排序
     */
    private Integer sort;
}
