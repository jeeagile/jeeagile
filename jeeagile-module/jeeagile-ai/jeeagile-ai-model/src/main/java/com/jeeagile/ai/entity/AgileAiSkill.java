package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author JeeAgile
 * @description AI 技能
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_skill")
public class AgileAiSkill extends AgileBaseTenantModel<AgileAiSkill> {
    /**
     * 技能编码
     */
    @NotNull(message = "技能编码不能为空！")
    private String skillCode;

    /**
     * 技能名称
     */
    @NotNull(message = "技能名称不能为空！")
    private String skillName;

    /**
     * 技能内容
     */
    private String skillContent;

    /**
     * 技能状态（0停用 1启用）
     */
    private String skillStatus;

    /**
     * 技能描述
     */
    private String skillDesc;

    /**
     * 排序
     */
    private Integer sort;
}
