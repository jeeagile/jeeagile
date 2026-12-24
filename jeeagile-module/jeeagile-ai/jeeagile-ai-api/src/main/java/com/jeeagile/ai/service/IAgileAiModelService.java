package com.jeeagile.ai.service;

import com.jeeagile.ai.entity.AgileAiModel;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.frame.service.IAgileBaseService;

import java.io.Serializable;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 模型 Service 接口
 */
public interface IAgileAiModelService extends IAgileBaseService<AgileAiModel> {
    /**
     * 查询启用的模型下拉选项
     *
     * @param modelType 模型类型过滤（可空）
     */
    List<AgileAiOptionVo> selectOptions(String modelType);

    /**
     * 设为默认模型（同租户同类型仅保留一个默认）
     */
    boolean setDefault(Serializable id);
}
