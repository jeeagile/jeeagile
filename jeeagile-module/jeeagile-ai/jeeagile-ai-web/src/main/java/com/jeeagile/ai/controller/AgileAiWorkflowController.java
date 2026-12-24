package com.jeeagile.ai.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.jeeagile.ai.entity.AgileAiWorkflow;
import com.jeeagile.ai.service.IAgileAiWorkflowService;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.ai.vo.AgileAiWorkflowDraftVo;
import com.jeeagile.core.constants.AgileOperateType;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.result.AgileResultCode;
import com.jeeagile.core.security.annotation.AgilePermissionsPrefix;
import com.jeeagile.core.security.annotation.AgileRequiresPermissions;
import com.jeeagile.core.security.annotation.AgileRequiresUser;
import com.jeeagile.frame.annotation.AgileDemo;
import com.jeeagile.frame.annotation.AgileLogger;
import com.jeeagile.frame.controller.AgileCrudController;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.io.Serializable;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 工作流控制器
 */
@RestController
@AgileLogger("AI 工作流")
@RequestMapping("/ai/workflow")
@AgilePermissionsPrefix("ai:workflow")
@Api(value = "AI 工作流", tags = "AI 工作流")
public class AgileAiWorkflowController extends AgileCrudController<IAgileAiWorkflowService, AgileAiWorkflow> {
    /**
     * 查询工作流下拉选项
     */
    @RequestMapping(value = "/options", method = {RequestMethod.GET, RequestMethod.POST})
    @AgileRequiresUser
    @AgileLogger(notes = "查询工作流下拉选项", type = AgileOperateType.SELECT)
    @ApiOperation(value = "下拉选项", notes = "查询工作流下拉选项")
    public AgileResult<List<AgileAiOptionVo>> selectOptions() {
        return AgileResult.success(agileService.selectOptions());
    }

    /**
     * 获取工作流草稿
     */
    @GetMapping("/{id}/draft")
    @AgileRequiresPermissions("page")
    @AgileLogger(notes = "获取工作流草稿", type = AgileOperateType.SELECT)
    @ApiOperation(value = "获取草稿", notes = "获取工作流草稿定义与布局")
    public AgileResult<AgileAiWorkflowDraftVo> selectDraft(@PathVariable Serializable id) {
        return AgileResult.success(agileService.selectDraft(id));
    }

    /**
     * 保存工作流草稿
     */
    @PostMapping("/{id}/draft")
    @AgileRequiresPermissions("design")
    @AgileDemo
    @AgileLogger(notes = "保存工作流草稿", type = AgileOperateType.UPDATE)
    @ApiOperation(value = "保存草稿", notes = "保存工作流草稿定义与布局")
    public AgileResult<String> saveDraft(@PathVariable Serializable id,
                                         @RequestBody(required = false) JSONObject body) {
        String draftDefinition = toJsonText(body, "draftDefinition");
        String draftLayout = toJsonText(body, "draftLayout");
        if (agileService.updateDraft(id, draftDefinition, draftLayout)) {
            return AgileResult.success("工作流草稿保存成功！");
        }
        return AgileResult.error(AgileResultCode.FAIL_OPS_UPDATE, "工作流草稿保存失败！");
    }

    /**
     * 保存工作流画布布局
     */
    @PostMapping("/{id}/layout")
    @AgileRequiresPermissions("design")
    @AgileDemo
    @AgileLogger(notes = "保存工作流布局", type = AgileOperateType.UPDATE)
    @ApiOperation(value = "保存布局", notes = "保存工作流画布布局")
    public AgileResult<String> saveLayout(@PathVariable Serializable id,
                                          @RequestBody(required = false) JSONObject body) {
        String layout = toJsonText(body, "layout");
        if (layout == null) {
            layout = toJsonText(body, "draftLayout");
        }
        if (agileService.updateLayout(id, layout)) {
            return AgileResult.success("工作流布局保存成功！");
        }
        return AgileResult.error(AgileResultCode.FAIL_OPS_UPDATE, "工作流布局保存失败！");
    }

    /**
     * 发布工作流
     */
    @PostMapping("/{id}/release")
    @AgileRequiresPermissions("release")
    @AgileDemo
    @AgileLogger(notes = "发布工作流", type = AgileOperateType.UPDATE)
    @ApiOperation(value = "发布工作流", notes = "将工作流草稿发布为正式版本")
    public AgileResult<AgileAiWorkflow> release(@PathVariable Serializable id) {
        return AgileResult.success(agileService.updateRelease(id));
    }

    private String toJsonText(JSONObject body, String key) {
        if (body == null || !body.containsKey(key)) {
            return null;
        }
        Object value = body.get(key);
        if (value == null) {
            return null;
        }
        return value instanceof String ? (String) value : JSON.toJSONString(value);
    }
}
