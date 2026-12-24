package com.jeeagile.ai.controller;

import com.jeeagile.ai.entity.AgileAiKnowledge;
import com.jeeagile.ai.service.IAgileAiKnowledgeService;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.core.constants.AgileOperateType;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.security.annotation.AgilePermissionsPrefix;
import com.jeeagile.core.security.annotation.AgileRequiresUser;
import com.jeeagile.frame.annotation.AgileLogger;
import com.jeeagile.frame.controller.AgileCrudController;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @author JeeAgile
 * @description AI 知识库控制器
 */
@RestController
@AgileLogger("AI 知识库")
@RequestMapping("/ai/knowledge")
@AgilePermissionsPrefix("ai:knowledge")
@Api(value = "AI 知识库", tags = "AI 知识库")
public class AgileAiKnowledgeController extends AgileCrudController<IAgileAiKnowledgeService, AgileAiKnowledge> {
    /**
     * 查询知识库下拉选项
     */
    @RequestMapping(value = "/options", method = {RequestMethod.GET, RequestMethod.POST})
    @AgileRequiresUser
    @AgileLogger(notes = "查询知识库下拉选项", type = AgileOperateType.SELECT)
    @ApiOperation(value = "下拉选项", notes = "查询知识库下拉选项")
    public AgileResult<List<AgileAiOptionVo>> selectOptions() {
        return AgileResult.success(agileService.selectOptions());
    }
}
