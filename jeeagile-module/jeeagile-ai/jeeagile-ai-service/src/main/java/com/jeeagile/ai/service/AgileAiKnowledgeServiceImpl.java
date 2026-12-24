package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jeeagile.ai.entity.AgileAiAgentKnowledge;
import com.jeeagile.ai.entity.AgileAiDocument;
import com.jeeagile.ai.entity.AgileAiDocumentChunk;
import com.jeeagile.ai.entity.AgileAiKnowledge;
import com.jeeagile.ai.entity.AgileAiModel;
import com.jeeagile.ai.mapper.AgileAiAgentKnowledgeMapper;
import com.jeeagile.ai.mapper.AgileAiDocumentChunkMapper;
import com.jeeagile.ai.mapper.AgileAiDocumentMapper;
import com.jeeagile.ai.mapper.AgileAiKnowledgeMapper;
import com.jeeagile.ai.mapper.AgileAiModelMapper;
import com.jeeagile.ai.util.AgileAiConfigValidator;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.core.constants.AgileSwitchStatus;
import com.jeeagile.core.exception.AgileFrameException;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.util.AgileStringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 知识库 Service 实现
 */
@AgileService
public class AgileAiKnowledgeServiceImpl extends AgileAiBaseServiceImpl<AgileAiKnowledgeMapper, AgileAiKnowledge> implements IAgileAiKnowledgeService {
    private static final int DEFAULT_CHUNK_SIZE = 500;
    private static final int DEFAULT_CHUNK_OVERLAP = 50;
    private static final int DEFAULT_TOP_K = 5;
    private static final BigDecimal DEFAULT_SCORE_THRESHOLD = new BigDecimal("0.500");
    private static final String DEFAULT_VECTOR_STORE = "pgvector";

    @Autowired
    private AgileAiModelMapper agileAiModelMapper;
    @Autowired
    private AgileAiDocumentMapper agileAiDocumentMapper;
    @Autowired
    private AgileAiDocumentChunkMapper agileAiDocumentChunkMapper;
    @Autowired
    private AgileAiAgentKnowledgeMapper agileAiAgentKnowledgeMapper;

    @Override
    public LambdaQueryWrapper<AgileAiKnowledge> queryWrapper(AgileAiKnowledge agileAiKnowledge) {
        LambdaQueryWrapper<AgileAiKnowledge> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (agileAiKnowledge != null) {
            if (AgileStringUtil.isNotEmpty(agileAiKnowledge.getKbCode())) {
                lambdaQueryWrapper.like(AgileAiKnowledge::getKbCode, agileAiKnowledge.getKbCode());
            }
            if (AgileStringUtil.isNotEmpty(agileAiKnowledge.getKbName())) {
                lambdaQueryWrapper.like(AgileAiKnowledge::getKbName, agileAiKnowledge.getKbName());
            }
            if (AgileStringUtil.isNotEmpty(agileAiKnowledge.getKbStatus())) {
                lambdaQueryWrapper.eq(AgileAiKnowledge::getKbStatus, agileAiKnowledge.getKbStatus());
            }
            if (AgileStringUtil.isNotEmpty(agileAiKnowledge.getEmbeddingModelId())) {
                lambdaQueryWrapper.eq(AgileAiKnowledge::getEmbeddingModelId, agileAiKnowledge.getEmbeddingModelId());
            }
        }
        lambdaQueryWrapper.orderByAsc(AgileAiKnowledge::getSort).orderByAsc(AgileAiKnowledge::getKbCode);
        return lambdaQueryWrapper;
    }

    @Override
    public void validateModel(AgileAiKnowledge agileAiKnowledge) {
        LambdaQueryWrapper<AgileAiKnowledge> queryWrapper = new LambdaQueryWrapper<>();
        if (AgileStringUtil.isNotEmpty(agileAiKnowledge.getId())) {
            queryWrapper.ne(AgileAiKnowledge::getId, agileAiKnowledge.getId());
        }
        queryWrapper.eq(AgileAiKnowledge::getKbCode, agileAiKnowledge.getKbCode() == null ? null : agileAiKnowledge.getKbCode().trim());
        if (this.count(queryWrapper) > 0) {
            throw new AgileValidateException("知识库编码已存在！");
        }
        String embeddingModelId = agileAiKnowledge.getEmbeddingModelId() == null ? null : agileAiKnowledge.getEmbeddingModelId().trim();
        if (AgileStringUtil.isEmpty(embeddingModelId)) {
            throw new AgileValidateException("向量化模型不能为空！");
        }
        AgileAiModel embeddingModel = agileAiModelMapper.selectById(embeddingModelId);
        if (embeddingModel == null) {
            throw new AgileValidateException("向量化模型不存在！");
        }
        if (!"embedding".equals(embeddingModel.getModelType())) {
            throw new AgileValidateException("向量化模型类型必须为embedding！");
        }
        Integer dimension = embeddingModel.getDimension();
        if (dimension == null || dimension < 1 || dimension > 2000) {
            throw new AgileValidateException("向量化模型维度配置缺失或超过范围（1~2000）！");
        }
        agileAiKnowledge.setEmbeddingModelId(embeddingModelId);
        agileAiKnowledge.setVectorDimension(dimension);
        String rerankModelId = agileAiKnowledge.getRerankModelId() == null ? null : agileAiKnowledge.getRerankModelId().trim();
        if (AgileStringUtil.isNotEmpty(rerankModelId)) {
            AgileAiModel rerankModel = agileAiModelMapper.selectById(rerankModelId);
            if (rerankModel == null || !"rerank".equals(rerankModel.getModelType())) {
                throw new AgileValidateException("重排模型不存在或类型不正确！");
            }
            agileAiKnowledge.setRerankModelId(rerankModelId);
        }
        if (AgileStringUtil.isNotEmpty(agileAiKnowledge.getVectorStoreType())
                && !DEFAULT_VECTOR_STORE.equals(agileAiKnowledge.getVectorStoreType().trim())) {
            throw new AgileValidateException("向量库类型仅支持pgvector！");
        }
        if (AgileStringUtil.isNotEmpty(agileAiKnowledge.getCollectionName())) {
            String collectionName = agileAiKnowledge.getCollectionName().trim();
            AgileAiConfigValidator.validateCollectionName(collectionName);
            if (this.existsCollectionNameGlobal(collectionName, agileAiKnowledge.getId())) {
                throw new AgileValidateException("集合名称已存在！");
            }
            agileAiKnowledge.setCollectionName(collectionName);
        }
        if (agileAiKnowledge.getChunkSize() != null && (agileAiKnowledge.getChunkSize() < 1 || agileAiKnowledge.getChunkSize() > 5000)) {
            throw new AgileValidateException("分片大小必须在1~5000之间！");
        }
        if (agileAiKnowledge.getChunkOverlap() != null && agileAiKnowledge.getChunkOverlap() < 0) {
            throw new AgileValidateException("分片重叠不能小于0！");
        }
        int chunkSize = agileAiKnowledge.getChunkSize() == null ? DEFAULT_CHUNK_SIZE : agileAiKnowledge.getChunkSize();
        int chunkOverlap = agileAiKnowledge.getChunkOverlap() == null ? DEFAULT_CHUNK_OVERLAP : agileAiKnowledge.getChunkOverlap();
        if (chunkOverlap >= chunkSize) {
            throw new AgileValidateException("分片重叠必须小于分片大小！");
        }
        if (agileAiKnowledge.getTopK() != null && (agileAiKnowledge.getTopK() < 1 || agileAiKnowledge.getTopK() > 100)) {
            throw new AgileValidateException("召回数量必须在1~100之间！");
        }
        if (agileAiKnowledge.getScoreThreshold() != null
                && (agileAiKnowledge.getScoreThreshold().compareTo(BigDecimal.ZERO) < 0 || agileAiKnowledge.getScoreThreshold().compareTo(BigDecimal.ONE) > 0)) {
            throw new AgileValidateException("相似度阈值必须在0~1之间！");
        }
    }

    @Override
    public void updateModelValidate(AgileAiKnowledge agileAiKnowledge) {
        Integer requestVectorDimension = agileAiKnowledge.getVectorDimension();
        this.validateModel(agileAiKnowledge);
        AgileAiKnowledge original = this.getById(agileAiKnowledge.getId());
        if (original == null) {
            throw new AgileValidateException("知识库不存在！");
        }
        Long docCount = agileAiDocumentMapper.selectCount(new LambdaQueryWrapper<AgileAiDocument>()
                .eq(AgileAiDocument::getKnowledgeId, agileAiKnowledge.getId()));
        boolean hasDocument = docCount != null && docCount > 0;
        if (hasDocument) {
            String newEmbeddingModelId = AgileStringUtil.isNotEmpty(agileAiKnowledge.getEmbeddingModelId())
                    ? agileAiKnowledge.getEmbeddingModelId().trim() : original.getEmbeddingModelId();
            String newCollectionName = AgileStringUtil.isNotEmpty(agileAiKnowledge.getCollectionName())
                    ? agileAiKnowledge.getCollectionName().trim() : original.getCollectionName();
            String newVectorStoreType = AgileStringUtil.isNotEmpty(agileAiKnowledge.getVectorStoreType())
                    ? agileAiKnowledge.getVectorStoreType().trim() : original.getVectorStoreType();
            if (!this.equalsValue(newEmbeddingModelId, original.getEmbeddingModelId())
                    || !this.equalsValue(newVectorStoreType, original.getVectorStoreType())
                    || !this.equalsValue(newCollectionName, original.getCollectionName())
                    || !this.equalsValue(agileAiKnowledge.getVectorDimension(), original.getVectorDimension())
                    || (requestVectorDimension != null && !this.equalsValue(requestVectorDimension, original.getVectorDimension()))) {
                throw new AgileValidateException("知识库已存在文档，禁止修改向量化模型、向量维度、集合名称和向量库类型！");
            }
        }
    }

    @Override
    public void saveModelBefore(AgileAiKnowledge agileAiKnowledge) {
        if (AgileStringUtil.isEmpty(agileAiKnowledge.getKbStatus())) {
            agileAiKnowledge.setKbStatus(AgileSwitchStatus.DISABLE);
        }
        String saveVectorStoreType = agileAiKnowledge.getVectorStoreType() == null ? null : agileAiKnowledge.getVectorStoreType().trim();
        if (AgileStringUtil.isEmpty(saveVectorStoreType)) {
            agileAiKnowledge.setVectorStoreType(DEFAULT_VECTOR_STORE);
        } else {
            agileAiKnowledge.setVectorStoreType(saveVectorStoreType);
        }
        String saveCollectionName = agileAiKnowledge.getCollectionName() == null ? null : agileAiKnowledge.getCollectionName().trim();
        if (AgileStringUtil.isEmpty(saveCollectionName)) {
            agileAiKnowledge.setCollectionName(this.generateUniqueCollectionName());
        } else {
            agileAiKnowledge.setCollectionName(saveCollectionName);
        }
        if (agileAiKnowledge.getChunkSize() == null) {
            agileAiKnowledge.setChunkSize(DEFAULT_CHUNK_SIZE);
        }
        if (agileAiKnowledge.getChunkOverlap() == null) {
            agileAiKnowledge.setChunkOverlap(DEFAULT_CHUNK_OVERLAP);
        }
        if (agileAiKnowledge.getTopK() == null) {
            agileAiKnowledge.setTopK(DEFAULT_TOP_K);
        }
        if (agileAiKnowledge.getScoreThreshold() == null) {
            agileAiKnowledge.setScoreThreshold(DEFAULT_SCORE_THRESHOLD);
        }
        if (agileAiKnowledge.getKbCode() != null) {
            agileAiKnowledge.setKbCode(agileAiKnowledge.getKbCode().trim());
        }
        if (agileAiKnowledge.getKbName() != null) {
            agileAiKnowledge.setKbName(agileAiKnowledge.getKbName().trim());
        }
    }

    @Override
    public void updateModelBefore(AgileAiKnowledge agileAiKnowledge) {
        AgileAiKnowledge original = this.getById(agileAiKnowledge.getId());
        if (original == null) {
            throw new AgileValidateException("知识库不存在！");
        }
        if (AgileStringUtil.isEmpty(agileAiKnowledge.getKbStatus())) {
            agileAiKnowledge.setKbStatus(original.getKbStatus());
        }
        String updateVectorStoreType = agileAiKnowledge.getVectorStoreType() == null ? null : agileAiKnowledge.getVectorStoreType().trim();
        if (AgileStringUtil.isEmpty(updateVectorStoreType)) {
            agileAiKnowledge.setVectorStoreType(original.getVectorStoreType());
        } else {
            agileAiKnowledge.setVectorStoreType(updateVectorStoreType);
        }
        String updateCollectionName = agileAiKnowledge.getCollectionName() == null ? null : agileAiKnowledge.getCollectionName().trim();
        if (AgileStringUtil.isEmpty(updateCollectionName)) {
            agileAiKnowledge.setCollectionName(original.getCollectionName());
        } else {
            agileAiKnowledge.setCollectionName(updateCollectionName);
        }
        if (agileAiKnowledge.getChunkSize() == null) {
            agileAiKnowledge.setChunkSize(original.getChunkSize() == null ? DEFAULT_CHUNK_SIZE : original.getChunkSize());
        }
        if (agileAiKnowledge.getChunkOverlap() == null) {
            agileAiKnowledge.setChunkOverlap(original.getChunkOverlap() == null ? DEFAULT_CHUNK_OVERLAP : original.getChunkOverlap());
        }
        if (agileAiKnowledge.getTopK() == null) {
            agileAiKnowledge.setTopK(original.getTopK() == null ? DEFAULT_TOP_K : original.getTopK());
        }
        if (agileAiKnowledge.getScoreThreshold() == null) {
            agileAiKnowledge.setScoreThreshold(original.getScoreThreshold() == null ? DEFAULT_SCORE_THRESHOLD : original.getScoreThreshold());
        }
        if (agileAiKnowledge.getKbCode() == null) {
            agileAiKnowledge.setKbCode(original.getKbCode());
        } else {
            agileAiKnowledge.setKbCode(agileAiKnowledge.getKbCode().trim());
        }
        if (agileAiKnowledge.getKbName() == null) {
            agileAiKnowledge.setKbName(original.getKbName());
        } else {
            agileAiKnowledge.setKbName(agileAiKnowledge.getKbName().trim());
        }
        if (agileAiKnowledge.getEmbeddingModelId() == null) {
            agileAiKnowledge.setEmbeddingModelId(original.getEmbeddingModelId());
        }
        if (agileAiKnowledge.getRerankModelId() == null) {
            agileAiKnowledge.setRerankModelId(original.getRerankModelId());
        }
        agileAiKnowledge.setUpdateValue();
    }

    @Override
    protected void fillTransient(AgileAiKnowledge agileAiKnowledge) {
        if (agileAiKnowledge == null || AgileStringUtil.isEmpty(agileAiKnowledge.getId())) {
            return;
        }
        Long docCount = agileAiDocumentMapper.selectCount(new LambdaQueryWrapper<AgileAiDocument>()
                .eq(AgileAiDocument::getKnowledgeId, agileAiKnowledge.getId()));
        agileAiKnowledge.setHasDocument(docCount != null && docCount > 0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteModel(Serializable id) {
        agileAiDocumentChunkMapper.delete(new LambdaQueryWrapper<AgileAiDocumentChunk>()
                .eq(AgileAiDocumentChunk::getKnowledgeId, id));
        agileAiDocumentMapper.delete(new LambdaQueryWrapper<AgileAiDocument>()
                .eq(AgileAiDocument::getKnowledgeId, id));
        agileAiAgentKnowledgeMapper.delete(new LambdaQueryWrapper<AgileAiAgentKnowledge>()
                .eq(AgileAiAgentKnowledge::getKnowledgeId, id));
        this.removeById(id);
        return true;
    }

    @Override
    public List<AgileAiOptionVo> selectOptions() {
        LambdaQueryWrapper<AgileAiKnowledge> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AgileAiKnowledge::getKbStatus, AgileSwitchStatus.ENABLE);
        queryWrapper.orderByAsc(AgileAiKnowledge::getSort).orderByAsc(AgileAiKnowledge::getKbCode);
        List<AgileAiKnowledge> knowledgeList = this.list(queryWrapper);
        List<AgileAiOptionVo> optionList = new ArrayList<>();
        if (knowledgeList != null) {
            for (AgileAiKnowledge knowledge : knowledgeList) {
                optionList.add(new AgileAiOptionVo()
                        .setId(knowledge.getId())
                        .setCode(knowledge.getKbCode())
                        .setName(knowledge.getKbName())
                        .setType(knowledge.getVectorStoreType())
                        .setStatus(knowledge.getKbStatus())
                        .setDesc(knowledge.getKbDesc()));
            }
        }
        return optionList;
    }

    /**
     * 忽略租户校验集合名称全局唯一
     */
    private boolean existsCollectionNameGlobal(String collectionName, String excludeId) {
        boolean previous = AgileSecurityContext.getDisableTenant();
        AgileSecurityContext.putDisableTenant(true);
        try {
            LambdaQueryWrapper<AgileAiKnowledge> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AgileAiKnowledge::getCollectionName, collectionName);
            if (AgileStringUtil.isNotEmpty(excludeId)) {
                queryWrapper.ne(AgileAiKnowledge::getId, excludeId);
            }
            return this.count(queryWrapper) > 0;
        } finally {
            if (!previous) {
                AgileSecurityContext.removeDisableTenant();
            }
        }
    }

    /**
     * 生成全局唯一集合名称
     */
    private String generateUniqueCollectionName() {
        for (int i = 0; i < 20; i++) {
            String collectionName = AgileAiConfigValidator.generateCollectionName();
            if (!this.existsCollectionNameGlobal(collectionName, null)) {
                return collectionName;
            }
        }
        throw new AgileFrameException("集合名称生成失败，请重试！");
    }

    private boolean equalsValue(Object left, Object right) {
        return left == null ? right == null : left.equals(right);
    }
}
