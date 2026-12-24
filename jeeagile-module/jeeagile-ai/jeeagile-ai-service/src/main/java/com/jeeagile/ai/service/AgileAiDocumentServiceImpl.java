package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jeeagile.ai.entity.AgileAiDocument;
import com.jeeagile.ai.entity.AgileAiDocumentChunk;
import com.jeeagile.ai.mapper.AgileAiDocumentChunkMapper;
import com.jeeagile.ai.mapper.AgileAiDocumentMapper;
import com.jeeagile.ai.mapper.AgileAiKnowledgeMapper;
import com.jeeagile.ai.util.AgileAiConfigValidator;
import com.jeeagile.core.exception.AgileFrameException;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.util.AgileStringUtil;
import com.jeeagile.core.util.AgileUtil;
import com.jeeagile.core.util.file.AgileFileUtil;
import com.jeeagile.frame.page.AgilePage;
import com.jeeagile.frame.page.AgilePageable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Date;

/**
 * @author JeeAgile
 * @description AI 知识库文档 Service 实现
 */
@AgileService
public class AgileAiDocumentServiceImpl extends AgileAiBaseServiceImpl<AgileAiDocumentMapper, AgileAiDocument> implements IAgileAiDocumentService {
    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;

    @Autowired
    private AgileAiDocumentChunkMapper agileAiDocumentChunkMapper;
    @Autowired
    private AgileAiKnowledgeMapper agileAiKnowledgeMapper;

    @Override
    public LambdaQueryWrapper<AgileAiDocument> queryWrapper(AgileAiDocument agileAiDocument) {
        LambdaQueryWrapper<AgileAiDocument> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (agileAiDocument != null) {
            if (AgileStringUtil.isNotEmpty(agileAiDocument.getKnowledgeId())) {
                lambdaQueryWrapper.eq(AgileAiDocument::getKnowledgeId, agileAiDocument.getKnowledgeId());
            }
            if (AgileStringUtil.isNotEmpty(agileAiDocument.getDocumentName())) {
                lambdaQueryWrapper.like(AgileAiDocument::getDocumentName, agileAiDocument.getDocumentName());
            }
            if (AgileStringUtil.isNotEmpty(agileAiDocument.getDocumentStatus())) {
                lambdaQueryWrapper.eq(AgileAiDocument::getDocumentStatus, agileAiDocument.getDocumentStatus());
            }
            if (AgileStringUtil.isNotEmpty(agileAiDocument.getFileType())) {
                lambdaQueryWrapper.eq(AgileAiDocument::getFileType, agileAiDocument.getFileType());
            }
        }
        lambdaQueryWrapper.orderByDesc(AgileAiDocument::getCreateTime).orderByDesc(AgileAiDocument::getId);
        return lambdaQueryWrapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgileAiDocument saveUpload(MultipartFile file, Serializable knowledgeId, String documentName) {
        if (file == null || file.isEmpty()) {
            throw new AgileValidateException("上传文件不能为空！");
        }
        if (knowledgeId == null || AgileStringUtil.isEmpty(String.valueOf(knowledgeId).trim())) {
            throw new AgileValidateException("知识库不能为空！");
        }
        String knowledgeIdStr = String.valueOf(knowledgeId).trim();
        if (agileAiKnowledgeMapper.selectById(knowledgeIdStr) == null) {
            throw new AgileValidateException("知识库不存在！");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.trim().isEmpty()) {
            throw new AgileValidateException("文件名不能为空！");
        }
        originalName = originalName.trim();
        int slashIndex = Math.max(originalName.lastIndexOf('/'), originalName.lastIndexOf('\\'));
        if (slashIndex >= 0) {
            originalName = originalName.substring(slashIndex + 1);
        }
        if (originalName.isEmpty()) {
            throw new AgileValidateException("文件名不能为空！");
        }
        String fileType = this.extractExtension(originalName);
        if (!AgileAiConfigValidator.DOCUMENT_EXTENSIONS.contains(fileType)) {
            throw new AgileValidateException("仅支持 pdf、docx、txt、md 格式的文件！");
        }
        long fileSize = file.getSize();
        if (fileSize <= 0) {
            throw new AgileValidateException("文件内容不能为空！");
        }
        if (fileSize > MAX_FILE_SIZE) {
            throw new AgileValidateException("文件大小不能超过50MB！");
        }
        String filePath = this.storeFile(file);
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new AgileValidateException("文件上传失败！");
        }
        String finalName = (documentName == null || documentName.trim().isEmpty()) ? originalName : documentName.trim();
        AgileAiDocument agileAiDocument = new AgileAiDocument();
        agileAiDocument.setKnowledgeId(knowledgeIdStr);
        agileAiDocument.setDocumentName(AgileAiConfigValidator.truncate(finalName, 200));
        agileAiDocument.setFileName(AgileAiConfigValidator.truncate(originalName, 200));
        agileAiDocument.setFilePath(filePath);
        agileAiDocument.setFileSize(fileSize);
        agileAiDocument.setFileType(fileType);
        agileAiDocument.setDocumentStatus("pending");
        agileAiDocument.setChunkCount(0);
        agileAiDocument.setCharCount(0);
        try {
            if (!this.save(agileAiDocument)) {
                throw new AgileFrameException("文档保存失败！");
            }
        } catch (RuntimeException ex) {
            this.deleteFileQuietly(filePath);
            throw ex;
        } catch (Exception ex) {
            this.deleteFileQuietly(filePath);
            throw new AgileFrameException("文档保存失败！", ex);
        }
        return agileAiDocument;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateRetry(Serializable id) {
        AgileAiDocument agileAiDocument = this.getById(id);
        if (agileAiDocument == null) {
            throw new AgileValidateException("文档不存在！");
        }
        LambdaUpdateWrapper<AgileAiDocument> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(AgileAiDocument::getId, id);
        updateWrapper.eq(AgileAiDocument::getDocumentStatus, "fail");
        updateWrapper.set(AgileAiDocument::getDocumentStatus, "pending");
        updateWrapper.set(AgileAiDocument::getErrorMsg, null);
        updateWrapper.set(AgileAiDocument::getUpdateUser, AgileSecurityContext.getUserId());
        updateWrapper.set(AgileAiDocument::getUpdateTime, new Date());
        return this.update(updateWrapper);
    }

    @Override
    public AgileAiDocument selectDetail(Serializable id) {
        return this.getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteModel(Serializable id) {
        agileAiDocumentChunkMapper.delete(new LambdaQueryWrapper<AgileAiDocumentChunk>()
                .eq(AgileAiDocumentChunk::getDocumentId, id));
        this.removeById(id);
        return true;
    }

    @Override
    public AgilePage<AgileAiDocumentChunk> selectChunkPage(AgilePageable<AgileAiDocumentChunk> agilePageable) {
        if (agilePageable == null) {
            agilePageable = new AgilePageable<>();
        }
        AgileAiDocumentChunk queryCond = agilePageable.getQueryCond();
        String documentId = queryCond == null ? null : queryCond.getDocumentId();
        if (AgileStringUtil.isEmpty(documentId) || documentId.trim().isEmpty()) {
            throw new AgileValidateException("文档ID不能为空！");
        }
        String documentIdTrimmed = documentId.trim();
        if (this.getById(documentIdTrimmed) == null) {
            throw new AgileValidateException("文档不存在！");
        }
        AgilePage<AgileAiDocumentChunk> agilePage = new AgilePage<>(agilePageable.getCurrentPage(),
                AgileAiBaseServiceImpl.clampPageSize(agilePageable.getPageSize()));
        LambdaQueryWrapper<AgileAiDocumentChunk> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(AgileAiDocumentChunk::getDocumentId, documentIdTrimmed);
        lambdaQueryWrapper.orderByAsc(AgileAiDocumentChunk::getChunkIndex);
        lambdaQueryWrapper.orderByAsc(AgileAiDocumentChunk::getId);
        return agileAiDocumentChunkMapper.selectPage(agilePage, lambdaQueryWrapper);
    }

    /**
     * 文件落盘（抽离便于测试覆写）
     */
    protected String storeFile(MultipartFile file) {
        return AgileFileUtil.upload(file, AgileUtil.getUploadPath());
    }

    private String extractExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dotIndex + 1).toLowerCase();
    }

    private void deleteFileQuietly(String filePath) {
        try {
            Files.deleteIfExists(Paths.get(filePath));
        } catch (Exception ex) {
            logger.warn("清理上传文件失败：{}", ex.getMessage());
        }
    }
}
