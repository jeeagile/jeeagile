package com.jeeagile.ai.service;

import com.jeeagile.ai.entity.AgileAiProvider;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.frame.service.IAgileBaseService;

import java.util.List;

/**
 * @author JeeAgile
 * @description AI 模型供应商 Service 接口
 */
public interface IAgileAiProviderService extends IAgileBaseService<AgileAiProvider> {
    /**
     * 查询启用的供应商下拉选项
     */
    List<AgileAiOptionVo> selectOptions();
}
