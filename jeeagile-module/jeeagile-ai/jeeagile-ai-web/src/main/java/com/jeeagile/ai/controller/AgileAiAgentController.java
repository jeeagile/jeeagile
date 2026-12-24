package com.jeeagile.ai.controller;

import com.jeeagile.ai.entity.AgileAiAgent;
import com.jeeagile.ai.service.IAgileAiAgentService;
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
 * @description AI 智能体控制器
 */
@RestController
@AgileLogger("AI 智能体")
@RequestMapping("/ai/agent")
@AgilePermissionsPrefix("ai:agent")
@Api(value = "AI 智能体", tags = "AI 智能体")
public class AgileAiAgentController extends AgileCrudController<IAgileAiAgentService, AgileAiAgent> {
    /**
     * 查询智能体下拉选项
     */
    @RequestMapping(value = "/options", method = {RequestMethod.GET, RequestMethod.POST})
    @AgileRequiresUser
    @AgileLogger(notes = "查询智能体下拉选项", type = AgileOperateType.SELECT)
    @ApiOperation(value = "下拉选项", notes = "查询智能体下拉选项")
    public AgileResult<List<AgileAiOptionVo>> selectOptions() {
        return AgileResult.success(agileService.selectOptions());
    }
}
