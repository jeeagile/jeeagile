package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author JeeAgile
 * @description AI 模型
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_model")
public class AgileAiModel extends AgileBaseTenantModel<AgileAiModel> {
    /**
     * 供应商ID
     */
    @NotNull(message = "供应商不能为空！")
    private String providerId;

    /**
     * 模型编码
     */
    @NotNull(message = "模型编码不能为空！")
    private String modelCode;

    /**
     * 模型名称
     */
    @NotNull(message = "模型名称不能为空！")
    private String modelName;

    /**
     * 模型类型（chat/embedding/rerank）
     */
    @NotNull(message = "模型类型不能为空！")
    private String modelType;

    /**
     * 上下文长度
     */
    private Integer contextLength;

    /**
     * 向量维度
     */
    private Integer dimension;

    /**
     * 能力标签
     */
    private String capabilities;

    /**
     * 默认参数（JSON）
     */
    private String defaultParams;

    /**
     * 默认模型（0否 1是）
     */
    private String modelDefault;

    /**
     * 模型状态（0停用 1启用）
     */
    private String modelStatus;

    /**
     * 模型描述
     */
    private String modelDesc;

    /**
     * 排序
     */
    private Integer sort;
}
