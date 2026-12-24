package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author JeeAgile
 * @description AI 文档分片
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_document_chunk")
public class AgileAiDocumentChunk extends AgileBaseTenantModel<AgileAiDocumentChunk> {
    /**
     * 文档ID
     */
    private String documentId;

    /**
     * 知识库ID
     */
    private String knowledgeId;

    /**
     * 分片序号
     */
    private Integer chunkIndex;

    /**
     * 分片内容
     */
    private String chunkContent;

    /**
     * token 数量
     */
    private Integer tokenCount;

    /**
     * 向量ID（等于分片ID）
     */
    private String vectorId;

    /**
     * 元数据（JSON）
     */
    private String metadata;
}
