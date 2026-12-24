package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author JeeAgile
 * @description AI 知识库文档
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_document")
public class AgileAiDocument extends AgileBaseTenantModel<AgileAiDocument> {
    /**
     * 知识库ID
     */
    private String knowledgeId;

    /**
     * 文档名称
     */
    private String documentName;

    /**
     * 文件名称
     */
    private String fileName;

    /**
     * 文件路径（相对上传根目录）
     */
    private String filePath;

    /**
     * 文件大小（字节）
     */
    private Long fileSize;

    /**
     * 文件类型（小写扩展名）
     */
    private String fileType;

    /**
     * 文档状态（pending/processing/success/fail）
     */
    private String documentStatus;

    /**
     * 分片数量
     */
    private Integer chunkCount;

    /**
     * 字符数量
     */
    private Integer charCount;

    /**
     * 错误信息
     */
    private String errorMsg;
}
