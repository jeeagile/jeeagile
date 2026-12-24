package com.jeeagile.ai.controller;

import com.alibaba.fastjson.JSONObject;
import com.jeeagile.ai.entity.AgileAiChatMessage;
import com.jeeagile.ai.entity.AgileAiChatSession;
import com.jeeagile.ai.service.IAgileAiChatService;
import com.jeeagile.core.constants.AgileOperateType;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.result.AgileResultCode;
import com.jeeagile.core.security.annotation.AgileRequiresPermissions;
import com.jeeagile.frame.annotation.AgileDemo;
import com.jeeagile.frame.annotation.AgileLogger;
import com.jeeagile.frame.controller.AgileBaseController;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @author JeeAgile
 * @description AI 对话控制器（会话/消息管理；流式对话由 Python 数据面提供）
 */
@RestController
@AgileLogger("AI 对话")
@RequestMapping("/ai/chat")
@Api(value = "AI 对话", tags = "AI 对话")
public class AgileAiChatController extends AgileBaseController {
    @Autowired
    private IAgileAiChatService agileAiChatService;

    /**
     * 查询当前用户会话列表
     */
    @GetMapping("/session/list")
    @AgileRequiresPermissions("ai:chat:page")
    @AgileLogger(notes = "查询会话列表", type = AgileOperateType.SELECT)
    @ApiOperation(value = "会话列表", notes = "查询当前用户的会话列表")
    public AgileResult<List<AgileAiChatSession>> selectSessionList() {
        return AgileResult.success(agileAiChatService.selectSessionList());
    }

    /**
     * 新建会话
     */
    @PostMapping("/session/add")
    @AgileRequiresPermissions("ai:chat:page")
    @AgileDemo
    @AgileLogger(notes = "新建会话", type = AgileOperateType.ADD)
    @ApiOperation(value = "新建会话", notes = "新建对话会话并返回会话信息")
    public AgileResult<AgileAiChatSession> addSession(@RequestBody(required = false) JSONObject body) {
        String sessionTitle = body == null ? null : body.getString("sessionTitle");
        return AgileResult.success(agileAiChatService.saveSession(sessionTitle));
    }

    /**
     * 重命名会话
     */
    @PostMapping("/session/rename")
    @AgileRequiresPermissions("ai:chat:page")
    @AgileDemo
    @AgileLogger(notes = "重命名会话", type = AgileOperateType.UPDATE)
    @ApiOperation(value = "重命名会话", notes = "修改会话标题")
    public AgileResult<String> renameSession(@RequestBody(required = false) JSONObject body) {
        String id = body == null ? null : body.getString("id");
        String sessionTitle = body == null ? null : body.getString("sessionTitle");
        if (agileAiChatService.updateSession(id, sessionTitle)) {
            return AgileResult.success("会话重命名成功！");
        }
        return AgileResult.error(AgileResultCode.FAIL_OPS_UPDATE, "会话重命名失败！");
    }

    /**
     * 删除会话（级联删除消息）
     */
    @PostMapping("/session/delete")
    @AgileRequiresPermissions("ai:chat:page")
    @AgileDemo
    @AgileLogger(notes = "删除会话", type = AgileOperateType.DELETE)
    @ApiOperation(value = "删除会话", notes = "删除会话并级联删除该会话消息")
    public AgileResult<String> deleteSession(@RequestBody(required = false) JSONObject body) {
        String id = body == null ? null : body.getString("id");
        if (agileAiChatService.deleteSession(id)) {
            return AgileResult.success("会话删除成功！");
        }
        return AgileResult.error(AgileResultCode.FAIL_OPS_DELETE, "会话删除失败！");
    }

    /**
     * 查询会话消息列表（beforeId 为更早游标）
     */
    @GetMapping("/message/list")
    @AgileRequiresPermissions("ai:chat:page")
    @AgileLogger(notes = "查询消息列表", type = AgileOperateType.SELECT)
    @ApiOperation(value = "消息列表", notes = "按会话查询消息列表，返回 create_time 正序")
    public AgileResult<List<AgileAiChatMessage>> selectMessageList(
            @RequestParam("sessionId") String sessionId,
            @RequestParam(value = "limit", required = false) Integer limit,
            @RequestParam(value = "beforeId", required = false) String beforeId) {
        return AgileResult.success(agileAiChatService.selectMessageList(sessionId, limit, beforeId));
    }

    /**
     * 消息反馈（like/dislike，空值清除反馈）
     */
    @PostMapping("/message/feedback")
    @AgileRequiresPermissions("ai:chat:page")
    @AgileDemo
    @AgileLogger(notes = "消息反馈", type = AgileOperateType.UPDATE)
    @ApiOperation(value = "消息反馈", notes = "更新消息反馈（like/dislike）")
    public AgileResult<String> feedbackMessage(@RequestBody(required = false) JSONObject body) {
        String id = body == null ? null : body.getString("id");
        String feedback = body == null ? null : body.getString("feedback");
        if (agileAiChatService.updateFeedback(id, feedback)) {
            return AgileResult.success("消息反馈成功！");
        }
        return AgileResult.error(AgileResultCode.FAIL_OPS_UPDATE, "消息反馈失败！");
    }

    /**
     * 删除消息
     */
    @PostMapping("/message/delete")
    @AgileRequiresPermissions("ai:chat:page")
    @AgileDemo
    @AgileLogger(notes = "删除消息", type = AgileOperateType.DELETE)
    @ApiOperation(value = "删除消息", notes = "删除会话中的指定消息")
    public AgileResult<String> deleteMessage(@RequestBody(required = false) JSONObject body) {
        String id = body == null ? null : body.getString("id");
        if (agileAiChatService.deleteMessage(id)) {
            return AgileResult.success("消息删除成功！");
        }
        return AgileResult.error(AgileResultCode.FAIL_OPS_DELETE, "消息删除失败！");
    }
}
