package com.jeeagile.ai.controller;

import com.jeeagile.ai.entity.AgileAiWorkflowNodeRun;
import com.jeeagile.ai.entity.AgileAiWorkflowRun;
import com.jeeagile.ai.service.IAgileAiRunService;
import com.jeeagile.core.constants.AgileOperateType;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.security.annotation.AgileRequiresPermissions;
import com.jeeagile.frame.annotation.AgileLogger;
import com.jeeagile.frame.controller.AgileBaseController;
import com.jeeagile.frame.page.AgilePage;
import com.jeeagile.frame.page.AgilePageable;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.Serializable;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 工作流执行日志控制器（只读：分页/详情/节点）
 */
@RestController
@AgileLogger("AI 执行日志")
@RequestMapping("/ai/run")
@Api(value = "AI 执行日志", tags = "AI 执行日志")
public class AgileAiRunController extends AgileBaseController {
    @Autowired
    private IAgileAiRunService agileAiRunService;

    /**
     * 分页查询执行日志
     */
    @PostMapping("/page")
    @AgileRequiresPermissions("ai:run:page")
    @AgileLogger(notes = "分页查询执行日志", type = AgileOperateType.SELECT)
    @ApiOperation(value = "执行日志分页查询", notes = "按条件分页查询工作流执行日志")
    public AgileResult<AgilePage<AgileAiWorkflowRun>> selectRunPage(@RequestBody AgilePageable<AgileAiWorkflowRun> agilePageable) {
        return AgileResult.success(agileAiRunService.selectRunPage(agilePageable));
    }

    /**
     * 查看执行日志详情
     */
    @GetMapping("/{runId}")
    @AgileRequiresPermissions("ai:run:detail")
    @AgileLogger(notes = "查看执行日志详情", type = AgileOperateType.SELECT)
    @ApiOperation(value = "执行日志详情", notes = "根据主键查看工作流执行日志详情")
    public AgileResult<AgileAiWorkflowRun> selectRunDetail(@PathVariable("runId") Serializable runId) {
        return AgileResult.success(agileAiRunService.selectRunDetail(runId));
    }

    /**
     * 查询执行节点日志
     */
    @GetMapping("/{runId}/nodes")
    @AgileRequiresPermissions("ai:run:detail")
    @AgileLogger(notes = "查询执行节点日志", type = AgileOperateType.SELECT)
    @ApiOperation(value = "执行节点日志", notes = "按主键查询工作流执行节点日志（start_time 升序）")
    public AgileResult<List<AgileAiWorkflowNodeRun>> selectRunNodes(@PathVariable("runId") Serializable runId) {
        return AgileResult.success(agileAiRunService.selectRunNodes(runId));
    }
}
