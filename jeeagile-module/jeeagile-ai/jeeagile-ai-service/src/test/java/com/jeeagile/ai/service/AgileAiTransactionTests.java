package com.jeeagile.ai.service;

import org.junit.Test;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serializable;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * AI 写操作事务注解检查：多表写入 / 状态变更方法必须声明 @Transactional(rollbackFor = Exception.class)
 */
public class AgileAiTransactionTests {
    private void assertTransactional(Class<?> clazz, String methodName, Class<?>... params) throws Exception {
        Method method = clazz.getMethod(methodName, params);
        Transactional transactional = method.getAnnotation(Transactional.class);
        assertNotNull(clazz.getSimpleName() + "." + methodName + " 缺少 @Transactional 注解", transactional);
        boolean hasException = false;
        for (Class<? extends Throwable> rollbackClass : transactional.rollbackFor()) {
            if (rollbackClass == Exception.class) {
                hasException = true;
            }
        }
        assertTrue(clazz.getSimpleName() + "." + methodName + " 必须指定 rollbackFor = Exception.class", hasException);
    }

    @Test
    public void testMcpServerTransactionalMethods() throws Exception {
        assertTransactional(AgileAiMcpServerServiceImpl.class, "saveSyncTools", Serializable.class, List.class);
        assertTransactional(AgileAiMcpServerServiceImpl.class, "deleteModel", Serializable.class);
    }

    @Test
    public void testKnowledgeTransactionalMethods() throws Exception {
        assertTransactional(AgileAiKnowledgeServiceImpl.class, "deleteModel", Serializable.class);
    }

    @Test
    public void testAgentTransactionalMethods() throws Exception {
        assertTransactional(AgileAiAgentServiceImpl.class, "deleteModel", Serializable.class);
    }

    @Test
    public void testToolTransactionalMethods() throws Exception {
        assertTransactional(AgileAiToolServiceImpl.class, "deleteModel", Serializable.class);
    }

    @Test
    public void testDocumentTransactionalMethods() throws Exception {
        assertTransactional(AgileAiDocumentServiceImpl.class, "saveUpload", MultipartFile.class, Serializable.class, String.class);
        assertTransactional(AgileAiDocumentServiceImpl.class, "updateRetry", Serializable.class);
        assertTransactional(AgileAiDocumentServiceImpl.class, "deleteModel", Serializable.class);
    }

    @Test
    public void testChatTransactionalMethods() throws Exception {
        assertTransactional(AgileAiChatServiceImpl.class, "saveSession", String.class);
        assertTransactional(AgileAiChatServiceImpl.class, "updateSession", Serializable.class, String.class);
        assertTransactional(AgileAiChatServiceImpl.class, "deleteSession", Serializable.class);
        assertTransactional(AgileAiChatServiceImpl.class, "updateFeedback", Serializable.class, String.class);
        assertTransactional(AgileAiChatServiceImpl.class, "deleteMessage", Serializable.class);
    }

    @Test
    public void testModelTransactionalMethods() throws Exception {
        assertTransactional(AgileAiModelServiceImpl.class, "setDefault", Serializable.class);
    }

    @Test
    public void testWorkflowTransactionalMethods() throws Exception {
        assertTransactional(AgileAiWorkflowServiceImpl.class, "updateDraft", Serializable.class, String.class, String.class);
        assertTransactional(AgileAiWorkflowServiceImpl.class, "updateLayout", Serializable.class, String.class);
        assertTransactional(AgileAiWorkflowServiceImpl.class, "updateRelease", Serializable.class);
    }
}
