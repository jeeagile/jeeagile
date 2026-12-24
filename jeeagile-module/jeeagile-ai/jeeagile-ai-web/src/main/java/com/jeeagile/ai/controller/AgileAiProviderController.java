package com.jeeagile.ai.controller;

import com.jeeagile.ai.entity.AgileAiProvider;
import com.jeeagile.ai.service.IAgileAiProviderService;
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
 * @description AI 模型供应商控制器
 */
@RestController
@AgileLogger("AI 模型供应商")
@RequestMapping("/ai/provider")
@AgilePermissionsPrefix("ai:provider")
@Api(value = "AI 模型供应商", tags = "AI 模型供应商")
public class AgileAiProviderController extends AgileCrudController<IAgileAiProviderService, AgileAiProvider> {
    /**
     * 查询供应商下拉选项
     */
    @RequestMapping(value = "/options", method = {RequestMethod.GET, RequestMethod.POST})
    @AgileRequiresUser
    @AgileLogger(notes = "查询供应商下拉选项", type = AgileOperateType.SELECT)
    @ApiOperation(value = "下拉选项", notes = "查询供应商下拉选项")
    public AgileResult<List<AgileAiOptionVo>> selectOptions() {
        return AgileResult.success(agileService.selectOptions());
    }
}
