package com.jeeagile.ai.service;

import com.jeeagile.ai.entity.AgileAiDocument;
import com.jeeagile.ai.entity.AgileAiDocumentChunk;
import com.jeeagile.frame.page.AgilePage;
import com.jeeagile.frame.page.AgilePageable;
import com.jeeagile.frame.service.IAgileBaseService;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serializable;

/**
 * @author JeeAgile
 * @description AI 知识库文档 Service 接口
 */
public interface IAgileAiDocumentService extends IAgileBaseService<AgileAiDocument> {
    /**
     * 上传文档（校验知识库/扩展名/大小，落盘后写入 pending 文档）
     */
    AgileAiDocument saveUpload(MultipartFile file, Serializable knowledgeId, String documentName);

    /**
     * 失败文档重试解析（仅 fail 状态置为 pending 并清空错误）
     */
    boolean updateRetry(Serializable id);

    /**
     * 查询文档详情
     */
    AgileAiDocument selectDetail(Serializable id);

    /**
     * 分页查询文档分片（按 queryCond.documentId，chunk_index 升序）
     */
    AgilePage<AgileAiDocumentChunk> selectChunkPage(AgilePageable<AgileAiDocumentChunk> agilePageable);
}
