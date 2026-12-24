package com.jeeagile.ai.vo;

import com.jeeagile.ai.entity.AgileAiWorkflow;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * @author JeeAgile
 * @description 工作流草稿信息
 */
@Data
@Accessors(chain = true)
public class AgileAiWorkflowDraftVo implements Serializable {
    /**
     * 工作流基础信息
     */
    private AgileAiWorkflow workflow;
    /**
     * 草稿定义（YAML）
     */
    private String draftDefinition;
    /**
     * 草稿布局（JSON）
     */
    private String draftLayout;
}
