package com.jeeagile.ai.controller;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.jeeagile.ai.entity.AgileAiMcpServer;
import com.jeeagile.ai.service.IAgileAiMcpServerService;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.ai.vo.AgileAiSyncResultVo;
import com.jeeagile.ai.vo.AgileAiSyncToolVo;
import com.jeeagile.core.constants.AgileOperateType;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.security.annotation.AgilePermissionsPrefix;
import com.jeeagile.core.security.annotation.AgileRequiresPermissions;
import com.jeeagile.core.security.annotation.AgileRequiresUser;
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
import org.springframework.web.bind.annotation.RestController;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI MCP 服务控制器（复用工具权限组 ai:tool）
 */
@RestController
@AgileLogger("AI MCP 服务")
@RequestMapping("/ai/mcp/server")
@AgilePermissionsPrefix("ai:tool")
@Api(value = "AI MCP 服务", tags = "AI MCP 服务")
public class AgileAiMcpServerController extends AgileCrudController<IAgileAiMcpServerService, AgileAiMcpServer> {
    /**
     * 查询 MCP 服务下拉选项
     */
    @RequestMapping(value = "/options", method = {RequestMethod.GET, RequestMethod.POST})
    @AgileRequiresUser
    @AgileLogger(notes = "查询 MCP 服务下拉选项", type = AgileOperateType.SELECT)
    @ApiOperation(value = "下拉选项", notes = "查询 MCP 服务下拉选项")
    public AgileResult<List<AgileAiOptionVo>> selectOptions() {
        return AgileResult.success(agileService.selectOptions());
    }

    /**
     * 保存 MCP 同步工具（新增/更新/停用）
     */
    @PostMapping("/{id}/syncTools")
    @AgileRequiresPermissions("mcp")
    @AgileDemo
    @AgileLogger(notes = "同步 MCP 工具", type = AgileOperateType.UPDATE)
    @ApiOperation(value = "同步工具", notes = "保存 MCP 服务同步工具")
    public AgileResult<AgileAiSyncResultVo> saveSyncTools(@PathVariable Serializable id,
                                                          @RequestBody(required = false) JSONObject body) {
        List<AgileAiSyncToolVo> tools = new ArrayList<>();
        if (body != null) {
            JSONArray array = body.getJSONArray("tools");
            if (array != null) {
                tools = array.toJavaList(AgileAiSyncToolVo.class);
            }
        }
        return AgileResult.success(agileService.saveSyncTools(id, tools));
    }
}
