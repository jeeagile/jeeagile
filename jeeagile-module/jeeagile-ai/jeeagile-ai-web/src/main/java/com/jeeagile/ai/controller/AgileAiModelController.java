package com.jeeagile.ai.controller;

import com.alibaba.fastjson.JSONObject;
import com.jeeagile.ai.entity.AgileAiModel;
import com.jeeagile.ai.service.IAgileAiModelService;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.core.constants.AgileOperateType;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.result.AgileResultCode;
import com.jeeagile.core.security.annotation.AgilePermissionsPrefix;
import com.jeeagile.core.security.annotation.AgileRequiresPermissions;
import com.jeeagile.core.security.annotation.AgileRequiresUser;
import com.jeeagile.core.util.AgileStringUtil;
import com.jeeagile.frame.annotation.AgileDemo;
import com.jeeagile.frame.annotation.AgileLogger;
import com.jeeagile.frame.controller.AgileCrudController;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.Serializable;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 模型控制器
 */
@RestController
@AgileLogger("AI 模型")
@RequestMapping("/ai/model")
@AgilePermissionsPrefix("ai:model")
@Api(value = "AI 模型", tags = "AI 模型")
public class AgileAiModelController extends AgileCrudController<IAgileAiModelService, AgileAiModel> {
    /**
     * 查询模型下拉选项（支持 modelType 过滤）
     */
    @RequestMapping(value = "/options", method = {RequestMethod.GET, RequestMethod.POST})
    @AgileRequiresUser
    @AgileLogger(notes = "查询模型下拉选项", type = AgileOperateType.SELECT)
    @ApiOperation(value = "下拉选项", notes = "查询模型下拉选项")
    public AgileResult<List<AgileAiOptionVo>> selectOptions(@RequestParam(value = "modelType", required = false) String modelType,
                                                            @RequestBody(required = false) JSONObject body) {
        String effectiveModelType = modelType;
        if (AgileStringUtil.isEmpty(effectiveModelType) && body != null) {
            effectiveModelType = body.getString("modelType");
        }
        return AgileResult.success(agileService.selectOptions(effectiveModelType));
    }

    /**
     * 设为默认模型
     */
    @PostMapping("/{id}/setDefault")
    @AgileRequiresPermissions("update")
    @AgileDemo
    @AgileLogger(notes = "设为默认模型", type = AgileOperateType.UPDATE)
    @ApiOperation(value = "设为默认", notes = "设为默认模型")
    public AgileResult<String> setDefault(@PathVariable Serializable id) {
        if (agileService.setDefault(id)) {
            return AgileResult.success("设置默认成功！");
        }
        return AgileResult.error(AgileResultCode.FAIL_OPS_UPDATE, "设置默认失败！");
    }
}
