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
 * @description AI 模型供应商
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_provider")
public class AgileAiProvider extends AgileBaseTenantModel<AgileAiProvider> {
    /**
     * 供应商编码
     */
    @NotNull(message = "供应商编码不能为空！")
    private String providerCode;

    /**
     * 供应商名称
     */
    @NotNull(message = "供应商名称不能为空！")
    private String providerName;

    /**
     * 供应商类型（openai/deepseek/zhipu/qwen/minimax/volc/ollama/custom）
     */
    @NotNull(message = "供应商类型不能为空！")
    private String providerType;

    /**
     * 接口地址
     */
    private String baseUrl;

    /**
     * API 密钥（AES-GCM 密文）
     */
    @JSONField(serialize = false)
    private String apiKey;

    /**
     * 供应商状态（0停用 1启用）
     */
    private String providerStatus;

    /**
     * 供应商描述
     */
    private String providerDesc;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * API 密钥掩码（展示字段）
     */
    @TableField(exist = false)
    private String apiKeyMask;
}
