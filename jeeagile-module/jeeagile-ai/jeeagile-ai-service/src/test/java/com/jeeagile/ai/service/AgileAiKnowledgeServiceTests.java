package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jeeagile.ai.entity.AgileAiKnowledge;
import com.jeeagile.ai.entity.AgileAiModel;
import com.jeeagile.ai.mapper.AgileAiAgentKnowledgeMapper;
import com.jeeagile.ai.mapper.AgileAiDocumentChunkMapper;
import com.jeeagile.ai.mapper.AgileAiDocumentMapper;
import com.jeeagile.ai.mapper.AgileAiKnowledgeMapper;
import com.jeeagile.ai.mapper.AgileAiModelMapper;
import com.jeeagile.ai.service.AgileAiServiceTestSupport.FakeMapper;
import com.jeeagile.ai.util.AgileAiConfigValidator;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.core.exception.AgileFrameException;
import com.jeeagile.core.security.context.AgileSecurityContext;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.jeeagile.ai.service.AgileAiServiceTestSupport.expectThrows;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.expectValidate;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.putUser;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.setField;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static com.jeeagile.ai.service.AgileAiServiceTestSupport.withId;

/**
 * AI 知识库 Service 单元测试（向量化模型校验、集合名称全局唯一、文档锁定、级联删除、展示字段）
 */
public class AgileAiKnowledgeServiceTests {
    private FakeMapper<AgileAiKnowledgeMapper> knowledgeMapper;
    private FakeMapper<AgileAiModelMapper> modelMapper;
    private FakeMapper<AgileAiDocumentMapper> documentMapper;
    private FakeMapper<AgileAiDocumentChunkMapper> chunkMapper;
    private FakeMapper<AgileAiAgentKnowledgeMapper> agentKnowledgeMapper;
    private AgileAiKnowledgeServiceImpl knowledgeService;

    @Before
    public void setUp() {
        putUser("u1");
        knowledgeMapper = FakeMapper.of(AgileAiKnowledgeMapper.class);
        modelMapper = FakeMapper.of(AgileAiModelMapper.class);
        documentMapper = FakeMapper.of(AgileAiDocumentMapper.class);
        chunkMapper = FakeMapper.of(AgileAiDocumentChunkMapper.class);
        agentKnowledgeMapper = FakeMapper.of(AgileAiAgentKnowledgeMapper.class);
        knowledgeService = new AgileAiKnowledgeServiceImpl();
        setField(knowledgeService, "baseMapper", knowledgeMapper.proxy());
        setField(knowledgeService, "agileAiModelMapper", modelMapper.proxy());
        setField(knowledgeService, "agileAiDocumentMapper", documentMapper.proxy());
        setField(knowledgeService, "agileAiDocumentChunkMapper", chunkMapper.proxy());
        setField(knowledgeService, "agileAiAgentKnowledgeMapper", agentKnowledgeMapper.proxy());
        modelMapper.on("selectById", args -> {
            String id = (String) args[0];
            if ("em1".equals(id)) {
                return withId(new AgileAiModel().setModelType("embedding").setDimension(1536), "em1");
            }
            if ("em_other".equals(id)) {
                return withId(new AgileAiModel().setModelType("embedding").setDimension(768), "em_other");
            }
            if ("em_null_dim".equals(id)) {
                return withId(new AgileAiModel().setModelType("embedding"), "em_null_dim");
            }
            if ("em_zero_dim".equals(id)) {
                return withId(new AgileAiModel().setModelType("embedding").setDimension(0), "em_zero_dim");
            }
            if ("em_big_dim".equals(id)) {
                return withId(new AgileAiModel().setModelType("embedding").setDimension(2001), "em_big_dim");
            }
            if ("chat".equals(id)) {
                return withId(new AgileAiModel().setModelType("chat"), "chat");
            }
            if ("chat2".equals(id)) {
                return withId(new AgileAiModel().setModelType("chat"), "chat2");
            }
            if ("rr1".equals(id)) {
                return withId(new AgileAiModel().setModelType("rerank"), "rr1");
            }
            return null;
        });
    }

    private AgileAiKnowledge newValidKnowledge(String embeddingModelId) {
        return new AgileAiKnowledge()
                .setKbCode("kb1")
                .setKbName("KB1")
                .setEmbeddingModelId(embeddingModelId);
    }

    // ==================== validateModel ====================

    @Test
    public void testValidateModelSuccessBackfill() {
        AgileAiKnowledge knowledge = new AgileAiKnowledge()
                .setKbCode("kb1")
                .setKbName("KB1")
                .setEmbeddingModelId(" em1 ")
                .setRerankModelId(" rr1 ")
                .setCollectionName(" kb_abc ");
        knowledgeService.validateModel(knowledge);
        assertEquals("em1", knowledge.getEmbeddingModelId());
        assertEquals(Integer.valueOf(1536), knowledge.getVectorDimension());
        assertEquals("rr1", knowledge.getRerankModelId());
        assertEquals("kb_abc", knowledge.getCollectionName());
        // kbCode 唯一 + 集合名称唯一 共 2 次
        assertEquals(2, knowledgeMapper.count("selectCount"));
        assertTrue(((LambdaQueryWrapper<AgileAiKnowledge>) knowledgeMapper.calls("selectCount").get(0).arg(0))
                .getSqlSegment().contains("kb_code"));
        assertTrue(((LambdaQueryWrapper<AgileAiKnowledge>) knowledgeMapper.calls("selectCount").get(1).arg(0))
                .getSqlSegment().contains("collection_name"));
        assertFalse(AgileSecurityContext.getDisableTenant());
    }

    @Test
    public void testValidateModelRejections() {
        knowledgeMapper.on("selectCount", args -> 1L);
        assertEquals("知识库编码已存在！", expectValidate(() -> knowledgeService.validateModel(newValidKnowledge("em1"))));
        knowledgeMapper.on("selectCount", args -> 0L);

        assertEquals("向量化模型不能为空！", expectValidate(() -> knowledgeService.validateModel(newValidKnowledge(null))));
        assertEquals("向量化模型不能为空！", expectValidate(() -> knowledgeService.validateModel(newValidKnowledge("  "))));
        assertEquals("向量化模型不存在！", expectValidate(() -> knowledgeService.validateModel(newValidKnowledge("missing"))));
        assertEquals("向量化模型类型必须为embedding！", expectValidate(() -> knowledgeService.validateModel(newValidKnowledge("chat"))));
        assertEquals("向量化模型维度配置缺失或超过范围（1~2000）！",
                expectValidate(() -> knowledgeService.validateModel(newValidKnowledge("em_null_dim"))));
        assertEquals("向量化模型维度配置缺失或超过范围（1~2000）！",
                expectValidate(() -> knowledgeService.validateModel(newValidKnowledge("em_zero_dim"))));
        assertEquals("向量化模型维度配置缺失或超过范围（1~2000）！",
                expectValidate(() -> knowledgeService.validateModel(newValidKnowledge("em_big_dim"))));

        AgileAiKnowledge badRerankMissing = newValidKnowledge("em1").setRerankModelId("missing");
        assertEquals("重排模型不存在或类型不正确！", expectValidate(() -> knowledgeService.validateModel(badRerankMissing)));
        AgileAiKnowledge badRerankType = newValidKnowledge("em1").setRerankModelId("chat2");
        assertEquals("重排模型不存在或类型不正确！", expectValidate(() -> knowledgeService.validateModel(badRerankType)));

        AgileAiKnowledge badVectorStore = newValidKnowledge("em1").setVectorStoreType("milvus");
        assertEquals("向量库类型仅支持pgvector！", expectValidate(() -> knowledgeService.validateModel(badVectorStore)));

        AgileAiKnowledge badCollection = newValidKnowledge("em1").setCollectionName("Kb-Bad");
        int countBeforeBadCollection = knowledgeMapper.count("selectCount");
        assertEquals("集合名称必须以小写字母开头，仅包含小写字母、数字、下划线且长度不超过32位！",
                expectValidate(() -> knowledgeService.validateModel(badCollection)));
        // 集合名称非法时在 kbCode 唯一校验后立即抛出，不进入全局重名查询
        assertEquals(countBeforeBadCollection + 1, knowledgeMapper.count("selectCount"));

        AgileAiKnowledge badChunkSize = newValidKnowledge("em1").setChunkSize(0);
        assertEquals("分片大小必须在1~5000之间！", expectValidate(() -> knowledgeService.validateModel(badChunkSize)));
        AgileAiKnowledge bigChunkSize = newValidKnowledge("em1").setChunkSize(5001);
        assertEquals("分片大小必须在1~5000之间！", expectValidate(() -> knowledgeService.validateModel(bigChunkSize)));

        AgileAiKnowledge negativeOverlap = newValidKnowledge("em1").setChunkOverlap(-1);
        assertEquals("分片重叠不能小于0！", expectValidate(() -> knowledgeService.validateModel(negativeOverlap)));
        AgileAiKnowledge overlapTooLarge = newValidKnowledge("em1").setChunkSize(100).setChunkOverlap(100);
        assertEquals("分片重叠必须小于分片大小！", expectValidate(() -> knowledgeService.validateModel(overlapTooLarge)));
        // 默认分片 500 / 重叠 50，显式 chunkSize=50 时 50>=50
        AgileAiKnowledge sizeEqualsDefaultOverlap = newValidKnowledge("em1").setChunkSize(50);
        assertEquals("分片重叠必须小于分片大小！", expectValidate(() -> knowledgeService.validateModel(sizeEqualsDefaultOverlap)));

        AgileAiKnowledge badTopK = newValidKnowledge("em1").setTopK(0);
        assertEquals("召回数量必须在1~100之间！", expectValidate(() -> knowledgeService.validateModel(badTopK)));
        AgileAiKnowledge bigTopK = newValidKnowledge("em1").setTopK(101);
        assertEquals("召回数量必须在1~100之间！", expectValidate(() -> knowledgeService.validateModel(bigTopK)));

        AgileAiKnowledge lowThreshold = newValidKnowledge("em1").setScoreThreshold(new BigDecimal("-0.01"));
        assertEquals("相似度阈值必须在0~1之间！", expectValidate(() -> knowledgeService.validateModel(lowThreshold)));
        AgileAiKnowledge highThreshold = newValidKnowledge("em1").setScoreThreshold(new BigDecimal("1.01"));
        assertEquals("相似度阈值必须在0~1之间！", expectValidate(() -> knowledgeService.validateModel(highThreshold)));
    }

    @Test
    public void testValidateModelBoundaryValuesPass() {
        // 边界值通过（chunkSize=1 且 overlap=0；topK=1/100；threshold=0/1）
        AgileAiKnowledge knowledge = newValidKnowledge("em1")
                .setChunkSize(1)
                .setChunkOverlap(0)
                .setTopK(100)
                .setScoreThreshold(BigDecimal.ONE);
        knowledgeService.validateModel(knowledge);
        assertEquals(Integer.valueOf(1536), knowledge.getVectorDimension());

        AgileAiKnowledge lower = newValidKnowledge("em1")
                .setChunkSize(5000)
                .setChunkOverlap(4999)
                .setTopK(1)
                .setScoreThreshold(BigDecimal.ZERO);
        knowledgeService.validateModel(lower);
    }

    @Test
    public void testCollectionNameGlobalUniqueSetsDisableTenant() {
        final int[] count = {0};
        final List<Boolean> disabledFlags = new ArrayList<>();
        knowledgeMapper.on("selectCount", args -> {
            count[0]++;
            if (count[0] == 1) {
                return 0L;
            }
            disabledFlags.add(AgileSecurityContext.getDisableTenant());
            return 1L;
        });
        AgileAiKnowledge knowledge = newValidKnowledge("em1").setCollectionName("kb_dup");
        assertEquals("集合名称已存在！", expectValidate(() -> knowledgeService.validateModel(knowledge)));
        assertEquals(2, count[0]);
        assertEquals(1, disabledFlags.size());
        assertTrue(disabledFlags.get(0));
        // 抛出后恢复租户开关
        assertFalse(AgileSecurityContext.getDisableTenant());
        assertTrue(((LambdaQueryWrapper<AgileAiKnowledge>) knowledgeMapper.calls("selectCount").get(1).arg(0))
                .getSqlSegment().contains("collection_name"));
    }

    @Test
    public void testCollectionNameGlobalUniqueKeepsPreviousDisableTenant() {
        AgileSecurityContext.putDisableTenant(true);
        try {
            knowledgeMapper.onSequence("selectCount", 0L, 1L);
            AgileAiKnowledge knowledge = newValidKnowledge("em1").setCollectionName("kb_dup");
            assertEquals("集合名称已存在！", expectValidate(() -> knowledgeService.validateModel(knowledge)));
            // 之前已禁用租户时，finally 不应清除该开关
            assertTrue(AgileSecurityContext.getDisableTenant());
        } finally {
            AgileSecurityContext.removeDisableTenant();
        }
        assertFalse(AgileSecurityContext.getDisableTenant());
    }

    @Test
    public void testValidateModelNoCollectionNameSkipsGlobalCheck() {
        knowledgeService.validateModel(newValidKnowledge("em1"));
        assertEquals(1, knowledgeMapper.count("selectCount"));
        assertFalse(AgileSecurityContext.getDisableTenant());
    }

    // ==================== saveModelBefore ====================

    @Test
    public void testSaveModelBeforeDefaults() {
        AgileAiKnowledge knowledge = new AgileAiKnowledge()
                .setKbCode(" kb1 ")
                .setKbName(" KB1 ")
                .setEmbeddingModelId("em1");
        knowledgeService.saveModelBefore(knowledge);
        assertEquals("0", knowledge.getKbStatus());
        assertEquals("pgvector", knowledge.getVectorStoreType());
        assertNotNull(knowledge.getCollectionName());
        assertTrue(knowledge.getCollectionName().startsWith("kb_"));
        assertEquals(11, knowledge.getCollectionName().length());
        assertTrue(AgileAiConfigValidator.COLLECTION_NAME_PATTERN.matcher(knowledge.getCollectionName()).matches());
        assertEquals(Integer.valueOf(500), knowledge.getChunkSize());
        assertEquals(Integer.valueOf(50), knowledge.getChunkOverlap());
        assertEquals(Integer.valueOf(5), knowledge.getTopK());
        assertEquals(new BigDecimal("0.500"), knowledge.getScoreThreshold());
        assertEquals("kb1", knowledge.getKbCode());
        assertEquals("KB1", knowledge.getKbName());
        assertEquals(1, knowledgeMapper.count("selectCount"));

        // 已提供集合名称等参数时保留并 trim，不触发全局查询
        AgileAiKnowledge custom = new AgileAiKnowledge()
                .setKbCode("kb2")
                .setKbName("KB2")
                .setEmbeddingModelId("em1")
                .setVectorStoreType(" pgvector ")
                .setCollectionName(" kb_custom ")
                .setChunkSize(800)
                .setChunkOverlap(80)
                .setTopK(8)
                .setScoreThreshold(new BigDecimal("0.800"));
        knowledgeService.saveModelBefore(custom);
        assertEquals("pgvector", custom.getVectorStoreType());
        assertEquals("kb_custom", custom.getCollectionName());
        assertEquals(Integer.valueOf(800), custom.getChunkSize());
        assertEquals(Integer.valueOf(80), custom.getChunkOverlap());
        assertEquals(Integer.valueOf(8), custom.getTopK());
        assertEquals(new BigDecimal("0.800"), custom.getScoreThreshold());
        assertEquals(1, knowledgeMapper.count("selectCount"));
    }

    @Test
    public void testSaveModelBeforeCollectionNameGenerationFailure() {
        knowledgeMapper.on("selectCount", args -> 1L);
        AgileAiKnowledge knowledge = new AgileAiKnowledge()
                .setKbCode("kb1")
                .setKbName("KB1")
                .setEmbeddingModelId("em1");
        AgileFrameException ex = expectThrows(AgileFrameException.class, () -> knowledgeService.saveModelBefore(knowledge));
        assertEquals("集合名称生成失败，请重试！", ex.getMessage());
        assertEquals(20, knowledgeMapper.count("selectCount"));
        assertFalse(AgileSecurityContext.getDisableTenant());
    }

    // ==================== updateModelValidate（文档锁定） ====================

    private AgileAiKnowledge newOriginalKnowledge() {
        return withId(new AgileAiKnowledge().setKbCode("kb1").setKbName("KB1").setEmbeddingModelId("em1").setVectorStoreType("pgvector").setCollectionName("kb_orig").setVectorDimension(1536).setChunkSize(500).setChunkOverlap(50).setTopK(5).setScoreThreshold(new BigDecimal("0.500")).setKbStatus("1"), "k1");
    }

    @Test
    public void testUpdateModelValidateDocumentLock() {
        knowledgeMapper.on("selectById", args -> newOriginalKnowledge());
        documentMapper.on("selectCount", args -> 1L);

        // 同值更新通过
        AgileAiKnowledge same = withId(newValidKnowledge("em1")
                .setVectorStoreType("pgvector")
                .setCollectionName("kb_orig")
                .setChunkSize(500)
                .setChunkOverlap(50)
                .setTopK(5)
                .setScoreThreshold(new BigDecimal("0.500")), "k1");
        knowledgeService.updateModelValidate(same);
        assertEquals(Integer.valueOf(1536), same.getVectorDimension());

        // 修改向量化模型被锁定
        AgileAiKnowledge changeEmbedding = withId(newValidKnowledge("em_other")
                .setVectorStoreType("pgvector")
                .setCollectionName("kb_orig")
                .setChunkSize(500)
                .setChunkOverlap(50), "k1");
        assertEquals("知识库已存在文档，禁止修改向量化模型、向量维度、集合名称和向量库类型！",
                expectValidate(() -> knowledgeService.updateModelValidate(changeEmbedding)));

        // 修改集合名称被锁定
        AgileAiKnowledge changeCollection = withId(newValidKnowledge("em1")
                .setVectorStoreType("pgvector")
                .setCollectionName("kb_new")
                .setChunkSize(500)
                .setChunkOverlap(50), "k1");
        assertEquals("知识库已存在文档，禁止修改向量化模型、向量维度、集合名称和向量库类型！",
                expectValidate(() -> knowledgeService.updateModelValidate(changeCollection)));

        // 显式篡改向量维度（即使向量化模型维度未变）被锁定
        AgileAiKnowledge changeDimension = withId(newValidKnowledge("em1")
                .setVectorStoreType("pgvector")
                .setCollectionName("kb_orig")
                .setVectorDimension(768)
                .setChunkSize(500)
                .setChunkOverlap(50), "k1");
        assertEquals("知识库已存在文档，禁止修改向量化模型、向量维度、集合名称和向量库类型！",
                expectValidate(() -> knowledgeService.updateModelValidate(changeDimension)));

        // 原记录维度与模型维度不一致时（向量维度变化）被锁定
        knowledgeMapper.on("selectById", args -> newOriginalKnowledge().setVectorDimension(1024));
        AgileAiKnowledge sameModelButDimChanged = withId(newValidKnowledge("em1")
                .setVectorStoreType("pgvector")
                .setCollectionName("kb_orig")
                .setChunkSize(500)
                .setChunkOverlap(50), "k1");
        assertEquals("知识库已存在文档，禁止修改向量化模型、向量维度、集合名称和向量库类型！",
                expectValidate(() -> knowledgeService.updateModelValidate(sameModelButDimChanged)));

        // 无文档时允许修改
        knowledgeMapper.on("selectById", args -> newOriginalKnowledge());
        documentMapper.on("selectCount", args -> 0L);
        AgileAiKnowledge allowed = withId(newValidKnowledge("em_other")
                .setVectorStoreType("pgvector")
                .setCollectionName("kb_new")
                .setChunkSize(500)
                .setChunkOverlap(50), "k1");
        knowledgeService.updateModelValidate(allowed);
        assertEquals(Integer.valueOf(768), allowed.getVectorDimension());
    }

    @Test
    public void testUpdateModelValidateOriginalMissing() {
        knowledgeMapper.on("selectById", args -> null);
        AgileAiKnowledge update = withId(newValidKnowledge("em1")
                .setVectorStoreType("pgvector")
                .setCollectionName("kb_orig"), "missing");
        assertEquals("知识库不存在！", expectValidate(() -> knowledgeService.updateModelValidate(update)));
    }

    // ==================== updateModelBefore ====================

    @Test
    public void testUpdateModelBeforeFillAndTrim() {
        AgileAiKnowledge original = newOriginalKnowledge()
                .setRerankModelId("rr1")
                .setChunkSize(null)
                .setChunkOverlap(null)
                .setTopK(null)
                .setScoreThreshold(null);
        knowledgeMapper.on("selectById", args -> original);

        AgileAiKnowledge update = withId(new AgileAiKnowledge().setKbCode(" kb1_new ").setKbName(" KB1 New ").setVectorStoreType("  ").setCollectionName(" "), "k1");
        knowledgeService.updateModelBefore(update);
        assertEquals("1", update.getKbStatus());
        assertEquals("pgvector", update.getVectorStoreType());
        assertEquals("kb_orig", update.getCollectionName());
        // 原记录分片参数为 null 时回退默认值
        assertEquals(Integer.valueOf(500), update.getChunkSize());
        assertEquals(Integer.valueOf(50), update.getChunkOverlap());
        assertEquals(Integer.valueOf(5), update.getTopK());
        assertEquals(new BigDecimal("0.500"), update.getScoreThreshold());
        assertEquals("kb1_new", update.getKbCode());
        assertEquals("KB1 New", update.getKbName());
        assertEquals("em1", update.getEmbeddingModelId());
        assertEquals("rr1", update.getRerankModelId());
        assertEquals("u1", update.getUpdateUser());
        assertNotNull(update.getUpdateTime());

        // 原记录分片参数非空时保留原值；未传 code/name 回填原值；显式值 trim
        AgileAiKnowledge originalWithChunk = newOriginalKnowledge()
                .setChunkSize(800)
                .setChunkOverlap(80)
                .setTopK(8)
                .setScoreThreshold(new BigDecimal("0.800"))
                .setEmbeddingModelId("em_other");
        knowledgeMapper.on("selectById", args -> originalWithChunk);
        AgileAiKnowledge update2 = withId(new AgileAiKnowledge().setVectorStoreType(" pgvector ").setCollectionName(" kb_new "), "k1");
        knowledgeService.updateModelBefore(update2);
        assertEquals("kb1", update2.getKbCode());
        assertEquals("KB1", update2.getKbName());
        assertEquals(Integer.valueOf(800), update2.getChunkSize());
        assertEquals(Integer.valueOf(80), update2.getChunkOverlap());
        assertEquals(Integer.valueOf(8), update2.getTopK());
        assertEquals(new BigDecimal("0.800"), update2.getScoreThreshold());
        assertEquals("kb_new", update2.getCollectionName());
        assertEquals("pgvector", update2.getVectorStoreType());
        assertEquals("em_other", update2.getEmbeddingModelId());
    }

    @Test
    public void testUpdateModelBeforeOriginalMissing() {
        knowledgeMapper.on("selectById", args -> null);
        assertEquals("知识库不存在！", expectValidate(() -> knowledgeService.updateModelBefore(withId(new AgileAiKnowledge(), "missing"))));
    }

    // ==================== deleteModel / fillTransient / selectOptions ====================

    @Test
    public void testDeleteModelCascades() {
        final List<String> events = new ArrayList<>();
        chunkMapper.on("delete", args -> {
            events.add("chunk.delete");
            return 1;
        });
        documentMapper.on("delete", args -> {
            events.add("document.delete");
            return 1;
        });
        agentKnowledgeMapper.on("delete", args -> {
            events.add("agentKnowledge.delete");
            return 1;
        });
        knowledgeMapper.on("deleteById", args -> {
            events.add("knowledge.deleteById");
            return 1;
        });
        assertTrue(knowledgeService.deleteModel("k1"));
        assertEquals(Arrays.asList("chunk.delete", "document.delete", "agentKnowledge.delete", "knowledge.deleteById"), events);
        assertTrue(((LambdaQueryWrapper<Object>) chunkMapper.lastCall("delete").arg(0)).getSqlSegment().contains("knowledge_id"));
        assertTrue(((LambdaQueryWrapper<Object>) documentMapper.lastCall("delete").arg(0)).getSqlSegment().contains("knowledge_id"));
        assertTrue(((LambdaQueryWrapper<Object>) agentKnowledgeMapper.lastCall("delete").arg(0)).getSqlSegment().contains("knowledge_id"));
        assertEquals("k1", knowledgeMapper.lastCall("deleteById").arg(0));
    }

    @Test
    public void testFillTransientHasDocument() {
        AgileAiKnowledge docKb = withId(new AgileAiKnowledge().setKbCode("kb1"), "k1");
        knowledgeMapper.on("selectById", args -> docKb);
        documentMapper.on("selectCount", args -> 2L);
        assertEquals(Boolean.TRUE, knowledgeService.selectModel("k1").getHasDocument());

        knowledgeMapper.on("selectById", args -> withId(new AgileAiKnowledge(), "k2"));
        documentMapper.on("selectCount", args -> 0L);
        assertEquals(Boolean.FALSE, knowledgeService.selectModel("k2").getHasDocument());

        knowledgeMapper.on("selectById", args -> withId(new AgileAiKnowledge(), "k3"));
        documentMapper.on("selectCount", args -> null);
        assertEquals(Boolean.FALSE, knowledgeService.selectModel("k3").getHasDocument());

        // id 为空时跳过回填
        int before = documentMapper.count("selectCount");
        knowledgeMapper.on("selectById", args -> new AgileAiKnowledge());
        AgileAiKnowledge noId = knowledgeService.selectModel("none");
        assertNull(noId.getHasDocument());
        assertEquals(before, documentMapper.count("selectCount"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testSelectOptions() {
        AgileAiKnowledge k1 = withId(new AgileAiKnowledge().setKbCode("kb1").setKbName("KB One").setVectorStoreType("pgvector").setKbStatus("1").setKbDesc("desc1"), "k1");
        knowledgeMapper.onReturn("selectList", Arrays.asList(k1));
        List<AgileAiOptionVo> options = knowledgeService.selectOptions();
        assertEquals(1, options.size());
        assertEquals("k1", options.get(0).getId());
        assertEquals("kb1", options.get(0).getCode());
        assertEquals("KB One", options.get(0).getName());
        assertEquals("pgvector", options.get(0).getType());
        assertEquals("1", options.get(0).getStatus());
        assertEquals("desc1", options.get(0).getDesc());
        assertTrue(((LambdaQueryWrapper<AgileAiKnowledge>) knowledgeMapper.lastCall("selectList").arg(0))
                .getSqlSegment().contains("kb_status"));

        knowledgeMapper.onReturn("selectList", null);
        assertTrue(knowledgeService.selectOptions().isEmpty());
    }
}
