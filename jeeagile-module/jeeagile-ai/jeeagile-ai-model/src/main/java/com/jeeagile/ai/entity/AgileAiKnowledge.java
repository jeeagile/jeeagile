package com.jeeagile.ai.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jeeagile.frame.entity.AgileBaseTenantModel;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.math.BigDecimal;

/**
 * @author JeeAgile
 * @description AI 知识库
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("agile_ai_knowledge")
public class AgileAiKnowledge extends AgileBaseTenantModel<AgileAiKnowledge> {
    /**
     * 知识库编码
     */
    @NotNull(message = "知识库编码不能为空！")
    private String kbCode;

    /**
     * 知识库名称
     */
    @NotNull(message = "知识库名称不能为空！")
    private String kbName;

    /**
     * 向量化模型ID
     */
    @NotNull(message = "向量化模型不能为空！")
    private String embeddingModelId;

    /**
     * 重排模型ID
     */
    private String rerankModelId;

    /**
     * 向量库类型（pgvector）
     */
    private String vectorStoreType;

    /**
     * 集合名称
     */
    private String collectionName;

    /**
     * 向量维度
     */
    private Integer vectorDimension;

    /**
     * 分片大小
     */
    private Integer chunkSize;

    /**
     * 分片重叠
     */
    private Integer chunkOverlap;

    /**
     * 召回数量
     */
    private Integer topK;

    /**
     * 相似度阈值
     */
    private BigDecimal scoreThreshold;

    /**
     * 知识库状态（0停用 1启用）
     */
    private String kbStatus;

    /**
     * 知识库描述
     */
    private String kbDesc;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 是否存在文档（展示字段）
     */
    @TableField(exist = false)
    private Boolean hasDocument;
}
