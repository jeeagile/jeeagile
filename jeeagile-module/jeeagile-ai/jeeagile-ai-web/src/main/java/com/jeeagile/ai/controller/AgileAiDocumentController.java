package com.jeeagile.ai.controller;

import com.jeeagile.ai.entity.AgileAiDocument;
import com.jeeagile.ai.entity.AgileAiDocumentChunk;
import com.jeeagile.ai.service.IAgileAiDocumentService;
import com.jeeagile.core.constants.AgileOperateType;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.result.AgileResultCode;
import com.jeeagile.core.security.annotation.AgileRequiresPermissions;
import com.jeeagile.frame.annotation.AgileDemo;
import com.jeeagile.frame.annotation.AgileLogger;
import com.jeeagile.frame.controller.AgileBaseController;
import com.jeeagile.frame.page.AgilePage;
import com.jeeagile.frame.page.AgilePageable;
import com.jeeagile.frame.support.resolver.annotation.SingleRequestBody;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serializable;

/**
 * @author JeeAgile
 * @description AI 知识库文档控制器（文档分页/详情/分片/上传/重试/删除）
 */
@RestController
@AgileLogger("AI 知识库文档")
@RequestMapping("/ai/document")
@Api(value = "AI 知识库文档", tags = "AI 知识库文档")
public class AgileAiDocumentController extends AgileBaseController {
    @Autowired
    private IAgileAiDocumentService agileAiDocumentService;

    /**
     * 分页查询知识库文档
     */
    @PostMapping("/page")
    @AgileRequiresPermissions("ai:knowledge:page")
    @AgileLogger(notes = "分页查询知识库文档", type = AgileOperateType.SELECT)
    @ApiOperation(value = "文档分页查询", notes = "按条件分页查询知识库文档")
    public AgileResult<AgilePage<AgileAiDocument>> selectPage(@RequestBody AgilePageable<AgileAiDocument> agilePageable) {
        return AgileResult.success(agileAiDocumentService.selectPage(agilePageable));
    }

    /**
     * 查看文档详情
     */
    @GetMapping("/{id}")
    @AgileRequiresPermissions("ai:knowledge:page")
    @AgileLogger(notes = "查看知识库文档详情", type = AgileOperateType.SELECT)
    @ApiOperation(value = "文档详情", notes = "根据主键查看知识库文档详情")
    public AgileResult<AgileAiDocument> selectDetail(@PathVariable Serializable id) {
        return AgileResult.success(agileAiDocumentService.selectDetail(id));
    }

    /**
     * 分页查询文档分片
     */
    @PostMapping("/chunks")
    @AgileRequiresPermissions("ai:knowledge:page")
    @AgileLogger(notes = "分页查询文档分片", type = AgileOperateType.SELECT)
    @ApiOperation(value = "文档分片分页查询", notes = "按文档ID分页查询文档分片")
    public AgileResult<AgilePage<AgileAiDocumentChunk>> selectChunkPage(@RequestBody AgilePageable<AgileAiDocumentChunk> agilePageable) {
        return AgileResult.success(agileAiDocumentService.selectChunkPage(agilePageable));
    }

    /**
     * 上传文档（保存为 pending 状态，由 Python 数据面解析入库）
     */
    @PostMapping("/upload")
    @AgileRequiresPermissions("ai:document:upload")
    @AgileDemo
    @AgileLogger(notes = "上传知识库文档", type = AgileOperateType.ADD)
    @ApiOperation(value = "上传文档", notes = "上传文档并保存为待解析状态")
    public AgileResult<AgileAiDocument> saveUpload(@RequestParam("file") MultipartFile file,
                                                   @RequestParam("knowledgeId") Serializable knowledgeId,
                                                   @RequestParam(value = "documentName", required = false) String documentName) {
        return AgileResult.success(agileAiDocumentService.saveUpload(file, knowledgeId, documentName));
    }

    /**
     * 失败文档重新解析（fail 状态条件更新为 pending）
     */
    @PostMapping("/{id}/retry")
    @AgileRequiresPermissions("ai:document:upload")
    @AgileDemo
    @AgileLogger(notes = "重新解析知识库文档", type = AgileOperateType.UPDATE)
    @ApiOperation(value = "重新解析文档", notes = "将失败文档重置为待解析状态")
    public AgileResult<String> updateRetry(@PathVariable Serializable id) {
        if (agileAiDocumentService.updateRetry(id)) {
            return AgileResult.success("文档重新解析提交成功！");
        }
        return AgileResult.error(AgileResultCode.FAIL_OPS_UPDATE, "文档重新解析提交失败！");
    }

    /**
     * 删除文档（级联删除文档分片）
     */
    @PostMapping("/delete")
    @AgileRequiresPermissions("ai:document:delete")
    @AgileDemo
    @AgileLogger(notes = "删除知识库文档", type = AgileOperateType.DELETE)
    @ApiOperation(value = "删除文档", notes = "删除文档并级联删除文档分片")
    public AgileResult<String> deleteModel(@SingleRequestBody Serializable id) {
        if (agileAiDocumentService.deleteModel(id)) {
            return AgileResult.success("文档删除成功！");
        }
        return AgileResult.error(AgileResultCode.FAIL_OPS_DELETE, "文档删除失败！");
    }
}
