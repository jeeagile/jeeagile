package com.jeeagile.ai.controller;

import com.jeeagile.ai.entity.AgileAiDocument;
import com.jeeagile.ai.entity.AgileAiDocumentChunk;
import com.jeeagile.ai.service.IAgileAiDocumentService;
import com.jeeagile.core.constants.AgileOperateType;
import com.jeeagile.core.result.AgileResult;
import com.jeeagile.core.result.AgileResultCode;
import com.jeeagile.core.security.annotation.AgilePermissionsPrefix;
import com.jeeagile.core.security.annotation.AgileRequiresPermissions;
import com.jeeagile.frame.annotation.AgileDemo;
import com.jeeagile.frame.annotation.AgileLogger;
import com.jeeagile.frame.controller.AgileBaseController;
import com.jeeagile.frame.page.AgilePage;
import com.jeeagile.frame.page.AgilePageable;
import com.jeeagile.frame.support.resolver.annotation.SingleRequestBody;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.junit.Test;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serializable;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * AgileAiDocumentController 注解规范与端点行为单元测试（基于动态代理 Stub 服务）
 */
public class AgileAiDocumentControllerTests {
    private static final String KNOWLEDGE_PAGE_PERMISSION = "ai:knowledge:page";
    private static final String DOCUMENT_UPLOAD_PERMISSION = "ai:document:upload";
    private static final String DOCUMENT_DELETE_PERMISSION = "ai:document:delete";

    private static final class Call {
        private final String name;
        private final Object[] args;

        private Call(String name, Object[] args) {
            this.name = name;
            this.args = args == null ? new Object[0] : args;
        }

        private Object arg(int index) {
            return args[index];
        }

        private int argCount() {
            return args.length;
        }
    }

    private static final class Stub implements InvocationHandler {
        private final List<Call> calls = new ArrayList<Call>();
        private final Map<String, Object> returnValues = new HashMap<String, Object>();

        private Stub on(String methodName, Object value) {
            returnValues.put(methodName, value);
            return this;
        }

        private Call last(String methodName) {
            for (int i = calls.size() - 1; i >= 0; i--) {
                if (calls.get(i).name.equals(methodName)) {
                    return calls.get(i);
                }
            }
            throw new AssertionError("未调用方法: " + methodName);
        }

        private int count(String methodName) {
            int total = 0;
            for (Call call : calls) {
                if (call.name.equals(methodName)) {
                    total++;
                }
            }
            return total;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String methodName = method.getName();
            if (method.getDeclaringClass() == Object.class) {
                if ("toString".equals(methodName)) {
                    return "DocumentStubProxy";
                }
                if ("hashCode".equals(methodName)) {
                    return System.identityHashCode(proxy);
                }
                if ("equals".equals(methodName)) {
                    return proxy == args[0];
                }
            }
            calls.add(new Call(methodName, args));
            if (returnValues.containsKey(methodName)) {
                return returnValues.get(methodName);
            }
            Class<?> returnType = method.getReturnType();
            if (returnType == boolean.class || returnType == Boolean.class) {
                return Boolean.FALSE;
            }
            if (returnType == int.class || returnType == Integer.class) {
                return Integer.valueOf(0);
            }
            if (List.class.isAssignableFrom(returnType)) {
                return new ArrayList<Object>();
            }
            return null;
        }
    }

    private AgileAiDocumentController newController(Stub stub) throws Exception {
        AgileAiDocumentController controller = new AgileAiDocumentController();
        IAgileAiDocumentService proxy = (IAgileAiDocumentService) Proxy.newProxyInstance(
                IAgileAiDocumentService.class.getClassLoader(),
                new Class<?>[]{IAgileAiDocumentService.class}, stub);
        Field field = AgileAiDocumentController.class.getDeclaredField("agileAiDocumentService");
        field.setAccessible(true);
        field.set(controller, proxy);
        return controller;
    }

    private <A extends Annotation> A findParamAnnotation(Method method, int index, Class<A> annotationType) {
        Annotation[] annotations = method.getParameterAnnotations()[index];
        for (Annotation annotation : annotations) {
            if (annotationType.isInstance(annotation)) {
                return annotationType.cast(annotation);
            }
        }
        return null;
    }

    private void assertEndpoint(String methodName, RequestMethod expectedHttp, String expectedPath,
                                String expectedPermission, String expectedType, boolean demo,
                                Class<?>... paramTypes) throws Exception {
        Method method = AgileAiDocumentController.class.getMethod(methodName, paramTypes);
        AgileRequiresPermissions permission = method.getAnnotation(AgileRequiresPermissions.class);
        assertNotNull(methodName + " 缺少 @AgileRequiresPermissions", permission);
        assertArrayEquals(methodName + " 权限码应为 " + expectedPermission,
                new String[]{expectedPermission}, permission.value());

        AgileLogger logger = method.getAnnotation(AgileLogger.class);
        assertNotNull(methodName + " 缺少 @AgileLogger", logger);
        assertEquals(methodName + " 日志类型", expectedType, logger.type());
        assertFalse(methodName + " notes 不能为空", logger.notes().trim().isEmpty());

        ApiOperation operation = method.getAnnotation(ApiOperation.class);
        assertNotNull(methodName + " 缺少 @ApiOperation", operation);
        assertFalse(methodName + " @ApiOperation value 不能为空", operation.value().trim().isEmpty());

        if (demo) {
            assertNotNull(methodName + " 写端点应标注 @AgileDemo", method.getAnnotation(AgileDemo.class));
        } else {
            assertNull(methodName + " 读端点不应标注 @AgileDemo", method.getAnnotation(AgileDemo.class));
        }

        RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
        assertNotNull(methodName + " 缺少请求映射", mapping);
        assertTrue(methodName + " 路径应为 " + expectedPath, Arrays.asList(mapping.path()).contains(expectedPath));
        assertEquals(methodName + " HTTP 方法数量", 1, mapping.method().length);
        assertEquals(methodName + " HTTP 方法应为 " + expectedHttp,
                expectedHttp, mapping.method()[0]);
    }

    @Test
    public void testControllerAnnotationsAndPlainRestController() {
        Class<?> controllerClass = AgileAiDocumentController.class;
        assertTrue(controllerClass.isAnnotationPresent(RestController.class));
        assertEquals(AgileBaseController.class, controllerClass.getSuperclass());
        assertNull("普通控制器不应标注 @AgilePermissionsPrefix",
                controllerClass.getAnnotation(AgilePermissionsPrefix.class));

        RequestMapping classMapping = controllerClass.getAnnotation(RequestMapping.class);
        assertNotNull(classMapping);
        assertTrue(Arrays.asList(classMapping.value()).contains("/ai/document"));

        AgileLogger classLogger = controllerClass.getAnnotation(AgileLogger.class);
        assertNotNull(classLogger);
        assertFalse(classLogger.value().trim().isEmpty());

        Api api = controllerClass.getAnnotation(Api.class);
        assertNotNull(api);
        assertFalse(api.value().trim().isEmpty());

        int publicMethodCount = 0;
        for (Method method : controllerClass.getDeclaredMethods()) {
            if (!Modifier.isPublic(method.getModifiers())) {
                continue;
            }
            publicMethodCount++;
            RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
            assertNotNull(method.getName() + " 缺少请求映射", mapping);
            assertEquals(method.getName() + " 必须仅声明单一 HTTP 方法", 1, mapping.method().length);
        }
        assertEquals("应仅提供 6 个文档管理端点", 6, publicMethodCount);
    }

    @Test
    public void testReadEndpointAnnotations() throws Exception {
        assertEndpoint("selectPage", RequestMethod.POST, "/page", KNOWLEDGE_PAGE_PERMISSION,
                AgileOperateType.SELECT, false, AgilePageable.class);
        assertEndpoint("selectDetail", RequestMethod.GET, "/{id}", KNOWLEDGE_PAGE_PERMISSION,
                AgileOperateType.SELECT, false, Serializable.class);
        assertEndpoint("selectChunkPage", RequestMethod.POST, "/chunks", KNOWLEDGE_PAGE_PERMISSION,
                AgileOperateType.SELECT, false, AgilePageable.class);

        Method selectPage = AgileAiDocumentController.class.getMethod("selectPage", AgilePageable.class);
        RequestBody pageBody = findParamAnnotation(selectPage, 0, RequestBody.class);
        assertNotNull("selectPage 缺少 @RequestBody", pageBody);
        assertTrue("分页请求体必填", pageBody.required());

        Method selectChunkPage = AgileAiDocumentController.class.getMethod("selectChunkPage", AgilePageable.class);
        RequestBody chunkBody = findParamAnnotation(selectChunkPage, 0, RequestBody.class);
        assertNotNull("selectChunkPage 缺少 @RequestBody", chunkBody);
        assertTrue("分片分页请求体必填", chunkBody.required());

        Method selectDetail = AgileAiDocumentController.class.getMethod("selectDetail", Serializable.class);
        PathVariable detailPath = findParamAnnotation(selectDetail, 0, PathVariable.class);
        assertNotNull("selectDetail 缺少 @PathVariable", detailPath);
    }

    @Test
    public void testWriteEndpointAnnotations() throws Exception {
        assertEndpoint("saveUpload", RequestMethod.POST, "/upload", DOCUMENT_UPLOAD_PERMISSION,
                AgileOperateType.ADD, true, MultipartFile.class, Serializable.class, String.class);
        assertEndpoint("updateRetry", RequestMethod.POST, "/{id}/retry", DOCUMENT_UPLOAD_PERMISSION,
                AgileOperateType.UPDATE, true, Serializable.class);
        assertEndpoint("deleteModel", RequestMethod.POST, "/delete", DOCUMENT_DELETE_PERMISSION,
                AgileOperateType.DELETE, true, Serializable.class);

        Method saveUpload = AgileAiDocumentController.class.getMethod("saveUpload",
                MultipartFile.class, Serializable.class, String.class);
        RequestParam fileParam = findParamAnnotation(saveUpload, 0, RequestParam.class);
        assertNotNull("saveUpload 第 0 个参数缺少 @RequestParam", fileParam);
        assertEquals("file", fileParam.value());
        assertTrue(fileParam.required());
        RequestParam knowledgeParam = findParamAnnotation(saveUpload, 1, RequestParam.class);
        assertNotNull("saveUpload 第 1 个参数缺少 @RequestParam", knowledgeParam);
        assertEquals("knowledgeId", knowledgeParam.value());
        assertTrue(knowledgeParam.required());
        RequestParam nameParam = findParamAnnotation(saveUpload, 2, RequestParam.class);
        assertNotNull("saveUpload 第 2 个参数缺少 @RequestParam", nameParam);
        assertEquals("documentName", nameParam.value());
        assertFalse(nameParam.required());

        Method updateRetry = AgileAiDocumentController.class.getMethod("updateRetry", Serializable.class);
        assertNotNull("updateRetry 缺少 @PathVariable",
                findParamAnnotation(updateRetry, 0, PathVariable.class));

        Method deleteModel = AgileAiDocumentController.class.getMethod("deleteModel", Serializable.class);
        SingleRequestBody singleBody = findParamAnnotation(deleteModel, 0, SingleRequestBody.class);
        assertNotNull("deleteModel 缺少 @SingleRequestBody", singleBody);
        assertEquals("", singleBody.value());
        assertFalse(singleBody.required());
    }

    @Test
    public void testReadEndpointsBehavior() throws Exception {
        Stub stub = new Stub();
        AgileAiDocumentController controller = newController(stub);

        AgilePageable<AgileAiDocument> pageable = new AgilePageable<>();
        AgilePage<AgileAiDocument> documentPage = new AgilePage<>();
        stub.on("selectPage", documentPage);
        AgileResult<AgilePage<AgileAiDocument>> pageResult = controller.selectPage(pageable);
        assertEquals(AgileResultCode.SUCCESS.getCode(), pageResult.getCode());
        assertSame(documentPage, pageResult.getData());
        assertEquals(1, stub.last("selectPage").argCount());
        assertSame(pageable, stub.last("selectPage").arg(0));

        AgileAiDocument document = new AgileAiDocument().setDocumentName("手册.pdf");
        document.setId("d1");
        stub.on("selectDetail", document);
        AgileResult<AgileAiDocument> detailResult = controller.selectDetail("d1");
        assertEquals(AgileResultCode.SUCCESS.getCode(), detailResult.getCode());
        assertSame(document, detailResult.getData());
        assertEquals("d1", stub.last("selectDetail").arg(0));

        AgilePageable<AgileAiDocumentChunk> chunkPageable = new AgilePageable<>();
        AgilePage<AgileAiDocumentChunk> chunkPage = new AgilePage<>();
        stub.on("selectChunkPage", chunkPage);
        AgileResult<AgilePage<AgileAiDocumentChunk>> chunkResult = controller.selectChunkPage(chunkPageable);
        assertEquals(AgileResultCode.SUCCESS.getCode(), chunkResult.getCode());
        assertSame(chunkPage, chunkResult.getData());
        assertSame(chunkPageable, stub.last("selectChunkPage").arg(0));
    }

    @Test
    public void testUploadAndRetryBehavior() throws Exception {
        Stub stub = new Stub();
        AgileAiDocumentController controller = newController(stub);

        MultipartFile file = (MultipartFile) Proxy.newProxyInstance(
                MultipartFile.class.getClassLoader(), new Class<?>[]{MultipartFile.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        return null;
                    }
                });
        AgileAiDocument created = new AgileAiDocument().setDocumentName("自定义名称");
        created.setId("d-new");
        stub.on("saveUpload", created);
        AgileResult<AgileAiDocument> uploadResult = controller.saveUpload(file, "kb1", "自定义名称");
        assertEquals(AgileResultCode.SUCCESS.getCode(), uploadResult.getCode());
        assertSame(created, uploadResult.getData());
        Call uploadCall = stub.last("saveUpload");
        assertEquals(3, uploadCall.argCount());
        assertSame(file, uploadCall.arg(0));
        assertEquals("kb1", uploadCall.arg(1));
        assertEquals("自定义名称", uploadCall.arg(2));

        controller.saveUpload(null, "kb2", null);
        uploadCall = stub.last("saveUpload");
        assertNull(uploadCall.arg(0));
        assertEquals("kb2", uploadCall.arg(1));
        assertNull(uploadCall.arg(2));

        stub.on("updateRetry", Boolean.TRUE);
        AgileResult<String> retryOk = controller.updateRetry("d1");
        assertEquals(AgileResultCode.SUCCESS.getCode(), retryOk.getCode());
        assertEquals("文档重新解析提交成功！", retryOk.getMessage());
        assertNull(retryOk.getData());
        assertEquals("d1", stub.last("updateRetry").arg(0));

        stub.on("updateRetry", Boolean.FALSE);
        AgileResult<String> retryFail = controller.updateRetry("d2");
        assertEquals(AgileResultCode.FAIL_OPS_UPDATE.getCode(), retryFail.getCode());
        assertEquals("文档重新解析提交失败！", retryFail.getMessage());
        assertNull(retryFail.getData());
        assertEquals("d2", stub.last("updateRetry").arg(0));
        assertEquals(2, stub.count("updateRetry"));
    }

    @Test
    public void testDeleteBehavior() throws Exception {
        Stub stub = new Stub();
        AgileAiDocumentController controller = newController(stub);

        stub.on("deleteModel", Boolean.TRUE);
        AgileResult<String> deleteOk = controller.deleteModel("d1");
        assertEquals(AgileResultCode.SUCCESS.getCode(), deleteOk.getCode());
        assertEquals("文档删除成功！", deleteOk.getMessage());
        assertNull(deleteOk.getData());
        assertEquals("d1", stub.last("deleteModel").arg(0));
        assertEquals(1, stub.last("deleteModel").argCount());

        stub.on("deleteModel", Boolean.FALSE);
        AgileResult<String> deleteFail = controller.deleteModel("d2");
        assertEquals(AgileResultCode.FAIL_OPS_DELETE.getCode(), deleteFail.getCode());
        assertEquals("文档删除失败！", deleteFail.getMessage());
        assertNull(deleteFail.getData());
        assertEquals("d2", stub.last("deleteModel").arg(0));
        assertEquals(2, stub.count("deleteModel"));
    }
}
