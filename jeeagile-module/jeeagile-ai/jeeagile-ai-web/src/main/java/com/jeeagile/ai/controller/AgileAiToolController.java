package com.jeeagile.ai.controller;

import com.jeeagile.ai.entity.AgileAiTool;
import com.jeeagile.ai.service.IAgileAiToolService;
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
 * @description AI 工具控制器
 */
@RestController
@AgileLogger("AI 工具")
@RequestMapping("/ai/tool")
@AgilePermissionsPrefix("ai:tool")
@Api(value = "AI 工具", tags = "AI 工具")
public class AgileAiToolController extends AgileCrudController<IAgileAiToolService, AgileAiTool> {
    /**
     * 查询工具下拉选项
     */
    @RequestMapping(value = "/options", method = {RequestMethod.GET, RequestMethod.POST})
    @AgileRequiresUser
    @AgileLogger(notes = "查询工具下拉选项", type = AgileOperateType.SELECT)
    @ApiOperation(value = "下拉选项", notes = "查询工具下拉选项")
    public AgileResult<List<AgileAiOptionVo>> selectOptions() {
        return AgileResult.success(agileService.selectOptions());
    }
}
