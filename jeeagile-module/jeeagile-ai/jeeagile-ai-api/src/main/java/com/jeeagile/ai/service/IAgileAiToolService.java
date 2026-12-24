package com.jeeagile.ai.service;

import com.jeeagile.ai.entity.AgileAiTool;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.frame.service.IAgileBaseService;

import java.util.List;

/**
 * @author JeeAgile
 * @description AI 工具 Service 接口
 */
public interface IAgileAiToolService extends IAgileBaseService<AgileAiTool> {
    /**
     * 查询启用的工具下拉选项
     */
    List<AgileAiOptionVo> selectOptions();
}
