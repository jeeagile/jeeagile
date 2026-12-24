package com.jeeagile.ai.controller;

import com.jeeagile.ai.entity.AgileAiAgent;
import com.jeeagile.ai.entity.AgileAiKnowledge;
import com.jeeagile.ai.entity.AgileAiMcpServer;
import com.jeeagile.ai.entity.AgileAiModel;
import com.jeeagile.ai.entity.AgileAiProvider;
import com.jeeagile.ai.entity.AgileAiSkill;
import com.jeeagile.ai.entity.AgileAiTool;
import com.jeeagile.ai.entity.AgileAiWorkflow;
import com.jeeagile.ai.service.IAgileAiAgentService;
import com.jeeagile.ai.service.IAgileAiInternalSystemService;
import com.jeeagile.ai.service.IAgileAiKnowledgeService;
import com.jeeagile.ai.service.IAgileAiMcpServerService;
import com.jeeagile.ai.service.IAgileAiModelService;
import com.jeeagile.ai.service.IAgileAiProviderService;
import com.jeeagile.ai.service.IAgileAiSkillService;
import com.jeeagile.ai.service.IAgileAiToolService;
import com.jeeagile.ai.service.IAgileAiWorkflowService;
import com.jeeagile.core.constants.AgileOperateType;
import com.jeeagile.core.security.annotation.AgilePermissionsPrefix;
import com.jeeagile.core.security.annotation.AgileRequiresPermissions;
import com.jeeagile.core.security.annotation.AgileRequiresUser;
import com.jeeagile.frame.annotation.AgileDemo;
import com.jeeagile.frame.annotation.AgileLogger;
import com.jeeagile.frame.controller.AgileBaseController;
import com.jeeagile.frame.page.AgilePageable;
import com.jeeagile.frame.support.resolver.annotation.SingleRequestBody;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.junit.Test;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * AI 控制器权限前缀、安全注解、接口映射与日志注解规范检查
 */
public class AgileAiPermissionTests {
    private static final class ControllerSpec {
        private final Class<?> controllerClass;
        private final String prefix;
        private final String path;
        private final Class<?> serviceInterface;
        private final Class<?> entityClass;

        private ControllerSpec(Class<?> controllerClass, String prefix, String path,
                               Class<?> serviceInterface, Class<?> entityClass) {
            this.controllerClass = controllerClass;
            this.prefix = prefix;
            this.path = path;
            this.serviceInterface = serviceInterface;
            this.entityClass = entityClass;
        }
    }

    private static final List<ControllerSpec> SPECS = Arrays.asList(
            new ControllerSpec(AgileAiProviderController.class, "ai:provider", "/ai/provider",
                    IAgileAiProviderService.class, AgileAiProvider.class),
            new ControllerSpec(AgileAiModelController.class, "ai:model", "/ai/model",
                    IAgileAiModelService.class, AgileAiModel.class),
            new ControllerSpec(AgileAiKnowledgeController.class, "ai:knowledge", "/ai/knowledge",
                    IAgileAiKnowledgeService.class, AgileAiKnowledge.class),
            new ControllerSpec(AgileAiAgentController.class, "ai:agent", "/ai/agent",
                    IAgileAiAgentService.class, AgileAiAgent.class),
            new ControllerSpec(AgileAiToolController.class, "ai:tool", "/ai/tool",
                    IAgileAiToolService.class, AgileAiTool.class),
            // MCP 服务复用工具权限前缀
            new ControllerSpec(AgileAiMcpServerController.class, "ai:tool", "/ai/mcp/server",
                    IAgileAiMcpServerService.class, AgileAiMcpServer.class),
            new ControllerSpec(AgileAiSkillController.class, "ai:skill", "/ai/skill",
                    IAgileAiSkillService.class, AgileAiSkill.class),
            new ControllerSpec(AgileAiWorkflowController.class, "ai:workflow", "/ai/workflow",
                    IAgileAiWorkflowService.class, AgileAiWorkflow.class)
    );

    @Test
    public void testControllerAnnotationsAndGenerics() {
        assertEquals(8, SPECS.size());
        for (ControllerSpec spec : SPECS) {
            Class<?> controller = spec.controllerClass;
            assertTrue(controller.getSimpleName() + " 缺少 @RestController", controller.isAnnotationPresent(RestController.class));

            AgilePermissionsPrefix prefix = controller.getAnnotation(AgilePermissionsPrefix.class);
            assertNotNull(controller.getSimpleName() + " 缺少 @AgilePermissionsPrefix", prefix);
            assertEquals(spec.prefix, prefix.value());

            RequestMapping classMapping = controller.getAnnotation(RequestMapping.class);
            assertNotNull(controller.getSimpleName() + " 缺少 @RequestMapping", classMapping);
            assertTrue(controller.getSimpleName() + " 路径不匹配", Arrays.asList(classMapping.value()).contains(spec.path));

            AgileLogger classLogger = controller.getAnnotation(AgileLogger.class);
            assertNotNull(controller.getSimpleName() + " 缺少类级 @AgileLogger", classLogger);
            assertFalse(classLogger.value().isEmpty());

            Api api = controller.getAnnotation(Api.class);
            assertNotNull(controller.getSimpleName() + " 缺少 @Api", api);
            assertFalse(api.value().isEmpty());

            Type superclass = controller.getGenericSuperclass();
            assertTrue(controller.getSimpleName() + " 应继承参数化基类", superclass instanceof ParameterizedType);
            Type[] arguments = ((ParameterizedType) superclass).getActualTypeArguments();
            assertEquals(2, arguments.length);
            assertEquals(spec.serviceInterface, arguments[0]);
            assertEquals(spec.entityClass, arguments[1]);
        }
    }

    @Test
    public void testDeclaredEndpointsHaveSecurityAndLogAnnotations() {
        for (ControllerSpec spec : SPECS) {
            for (Method method : spec.controllerClass.getDeclaredMethods()) {
                if (!Modifier.isPublic(method.getModifiers())) {
                    continue;
                }
                String label = spec.controllerClass.getSimpleName() + "." + method.getName();
                boolean secured = method.isAnnotationPresent(AgileRequiresUser.class)
                        || method.isAnnotationPresent(AgileRequiresPermissions.class);
                assertTrue(label + " 缺少用户/权限安全注解", secured);

                AgileLogger logger = method.getAnnotation(AgileLogger.class);
                assertNotNull(label + " 缺少方法级 @AgileLogger", logger);
                assertFalse(label + " 日志类型不能为空", logger.type().isEmpty());

                assertNotNull(label + " 缺少 @ApiOperation", method.getAnnotation(ApiOperation.class));

                RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
                assertNotNull(label + " 缺少请求映射注解", mapping);
                assertTrue(label + " 映射路径不能为空", mapping.path().length > 0);
                assertTrue(label + " HTTP方法不能为空", mapping.method().length > 0);
            }
        }
    }

    @Test
    public void testOptionsEndpoints() throws Exception {
        for (ControllerSpec spec : SPECS) {
            Method method;
            if (spec.controllerClass == AgileAiModelController.class) {
                method = spec.controllerClass.getMethod("selectOptions", String.class, com.alibaba.fastjson.JSONObject.class);
                assertRequestParam(method, 0, false);
                assertRequestBody(method, 1, false);
            } else {
                method = spec.controllerClass.getMethod("selectOptions");
            }
            String label = spec.controllerClass.getSimpleName() + ".selectOptions";
            assertNotNull(label + " 应允许匿名以外用户访问", method.getAnnotation(AgileRequiresUser.class));
            assertNull(label + " 下拉选项不应要求具体权限码", method.getAnnotation(AgileRequiresPermissions.class));
            assertEquals(AgileOperateType.SELECT, method.getAnnotation(AgileLogger.class).type());
            assertRequestMapping(method, "/options", RequestMethod.GET, RequestMethod.POST);
            assertTrue(label + " options 为只读操作，不应标注 @AgileDemo", !method.isAnnotationPresent(AgileDemo.class));
        }
    }

    @Test
    public void testModelSetDefaultEndpoint() throws Exception {
        Method method = AgileAiModelController.class.getMethod("setDefault", java.io.Serializable.class);
        assertRequestMapping(method, "/{id}/setDefault", RequestMethod.POST);
        assertArrayEquals(new String[]{"update"}, method.getAnnotation(AgileRequiresPermissions.class).value());
        assertNotNull(method.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.UPDATE, method.getAnnotation(AgileLogger.class).type());
        assertPathVariable(method, 0);
    }

    @Test
    public void testMcpServerEndpoints() throws Exception {
        AgilePermissionsPrefix prefix = AgileAiMcpServerController.class.getAnnotation(AgilePermissionsPrefix.class);
        assertEquals("ai:tool", prefix.value());

        Method syncTools = AgileAiMcpServerController.class.getMethod("saveSyncTools",
                java.io.Serializable.class, com.alibaba.fastjson.JSONObject.class);
        assertRequestMapping(syncTools, "/{id}/syncTools", RequestMethod.POST);
        assertArrayEquals(new String[]{"mcp"}, syncTools.getAnnotation(AgileRequiresPermissions.class).value());
        assertNotNull(syncTools.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.UPDATE, syncTools.getAnnotation(AgileLogger.class).type());
        assertPathVariable(syncTools, 0);
        assertRequestBody(syncTools, 1, false);
    }

    @Test
    public void testWorkflowEndpoints() throws Exception {
        Method selectDraft = AgileAiWorkflowController.class.getMethod("selectDraft", java.io.Serializable.class);
        assertRequestMapping(selectDraft, "/{id}/draft", RequestMethod.GET);
        assertArrayEquals(new String[]{"page"}, selectDraft.getAnnotation(AgileRequiresPermissions.class).value());
        assertNull(selectDraft.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.SELECT, selectDraft.getAnnotation(AgileLogger.class).type());
        assertPathVariable(selectDraft, 0);

        Method saveDraft = AgileAiWorkflowController.class.getMethod("saveDraft",
                java.io.Serializable.class, com.alibaba.fastjson.JSONObject.class);
        assertRequestMapping(saveDraft, "/{id}/draft", RequestMethod.POST);
        assertArrayEquals(new String[]{"design"}, saveDraft.getAnnotation(AgileRequiresPermissions.class).value());
        assertNotNull(saveDraft.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.UPDATE, saveDraft.getAnnotation(AgileLogger.class).type());
        assertPathVariable(saveDraft, 0);
        assertRequestBody(saveDraft, 1, false);

        Method saveLayout = AgileAiWorkflowController.class.getMethod("saveLayout",
                java.io.Serializable.class, com.alibaba.fastjson.JSONObject.class);
        assertRequestMapping(saveLayout, "/{id}/layout", RequestMethod.POST);
        assertArrayEquals(new String[]{"design"}, saveLayout.getAnnotation(AgileRequiresPermissions.class).value());
        assertNotNull(saveLayout.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.UPDATE, saveLayout.getAnnotation(AgileLogger.class).type());
        assertPathVariable(saveLayout, 0);
        assertRequestBody(saveLayout, 1, false);

        Method release = AgileAiWorkflowController.class.getMethod("release", java.io.Serializable.class);
        assertRequestMapping(release, "/{id}/release", RequestMethod.POST);
        assertArrayEquals(new String[]{"release"}, release.getAnnotation(AgileRequiresPermissions.class).value());
        assertNotNull(release.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.UPDATE, release.getAnnotation(AgileLogger.class).type());
        assertPathVariable(release, 0);
    }

    @Test
    public void testRunEndpoints() throws Exception {
        Class<?> controller = AgileAiRunController.class;
        assertTrue(controller.isAnnotationPresent(RestController.class));
        assertEquals(AgileBaseController.class, controller.getSuperclass());
        assertNull("执行日志控制器为普通控制器，不应标注 @AgilePermissionsPrefix",
                controller.getAnnotation(AgilePermissionsPrefix.class));
        RequestMapping classMapping = controller.getAnnotation(RequestMapping.class);
        assertNotNull(classMapping);
        assertTrue(Arrays.asList(classMapping.value()).contains("/ai/run"));
        assertNotNull(controller.getAnnotation(AgileLogger.class));
        assertNotNull(controller.getAnnotation(Api.class));

        int publicMethodCount = 0;
        for (Method method : controller.getDeclaredMethods()) {
            if (!Modifier.isPublic(method.getModifiers())) {
                continue;
            }
            publicMethodCount++;
            String label = controller.getSimpleName() + "." + method.getName();
            assertNotNull(label + " 缺少 @AgileRequiresPermissions",
                    method.getAnnotation(AgileRequiresPermissions.class));
            assertNull(label + " 只读控制器不应标注 @AgileDemo", method.getAnnotation(AgileDemo.class));
            AgileLogger logger = method.getAnnotation(AgileLogger.class);
            assertNotNull(label + " 缺少方法级 @AgileLogger", logger);
            assertEquals(label + " 日志类型", AgileOperateType.SELECT, logger.type());
            assertNotNull(label + " 缺少 @ApiOperation", method.getAnnotation(ApiOperation.class));
            RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
            assertNotNull(label + " 缺少请求映射", mapping);
            assertEquals(label + " 仅允许单一 HTTP 方法", 1, mapping.method().length);
        }
        assertEquals("应仅提供 3 个执行日志只读端点", 3, publicMethodCount);

        Method selectRunPage = controller.getMethod("selectRunPage", AgilePageable.class);
        assertRequestMapping(selectRunPage, "/page", RequestMethod.POST);
        assertArrayEquals(new String[]{"ai:run:page"},
                selectRunPage.getAnnotation(AgileRequiresPermissions.class).value());
        assertNull(selectRunPage.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.SELECT, selectRunPage.getAnnotation(AgileLogger.class).type());
        assertRequestBody(selectRunPage, 0, true);

        Method selectRunDetail = controller.getMethod("selectRunDetail", java.io.Serializable.class);
        assertRequestMapping(selectRunDetail, "/{runId}", RequestMethod.GET);
        assertArrayEquals(new String[]{"ai:run:detail"},
                selectRunDetail.getAnnotation(AgileRequiresPermissions.class).value());
        assertNull(selectRunDetail.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.SELECT, selectRunDetail.getAnnotation(AgileLogger.class).type());
        assertPathVariable(selectRunDetail, 0);

        Method selectRunNodes = controller.getMethod("selectRunNodes", java.io.Serializable.class);
        assertRequestMapping(selectRunNodes, "/{runId}/nodes", RequestMethod.GET);
        assertArrayEquals(new String[]{"ai:run:detail"},
                selectRunNodes.getAnnotation(AgileRequiresPermissions.class).value());
        assertNull(selectRunNodes.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.SELECT, selectRunNodes.getAnnotation(AgileLogger.class).type());
        assertPathVariable(selectRunNodes, 0);
    }

    @Test
    public void testDocumentEndpoints() throws Exception {
        Class<?> controller = AgileAiDocumentController.class;
        assertTrue(controller.isAnnotationPresent(RestController.class));
        assertEquals(AgileBaseController.class, controller.getSuperclass());
        assertNull("文档控制器为普通控制器，不应标注 @AgilePermissionsPrefix",
                controller.getAnnotation(AgilePermissionsPrefix.class));
        RequestMapping classMapping = controller.getAnnotation(RequestMapping.class);
        assertNotNull(classMapping);
        assertTrue(Arrays.asList(classMapping.value()).contains("/ai/document"));
        assertNotNull(controller.getAnnotation(AgileLogger.class));
        assertNotNull(controller.getAnnotation(Api.class));

        Method selectPage = controller.getMethod("selectPage", AgilePageable.class);
        assertRequestMapping(selectPage, "/page", RequestMethod.POST);
        assertArrayEquals(new String[]{"ai:knowledge:page"},
                selectPage.getAnnotation(AgileRequiresPermissions.class).value());
        assertNull(selectPage.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.SELECT, selectPage.getAnnotation(AgileLogger.class).type());
        assertRequestBody(selectPage, 0, true);

        Method detail = controller.getMethod("selectDetail", java.io.Serializable.class);
        assertRequestMapping(detail, "/{id}", RequestMethod.GET);
        assertArrayEquals(new String[]{"ai:knowledge:page"},
                detail.getAnnotation(AgileRequiresPermissions.class).value());
        assertNull(detail.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.SELECT, detail.getAnnotation(AgileLogger.class).type());
        assertPathVariable(detail, 0);

        Method chunks = controller.getMethod("selectChunkPage", AgilePageable.class);
        assertRequestMapping(chunks, "/chunks", RequestMethod.POST);
        assertArrayEquals(new String[]{"ai:knowledge:page"},
                chunks.getAnnotation(AgileRequiresPermissions.class).value());
        assertNull(chunks.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.SELECT, chunks.getAnnotation(AgileLogger.class).type());
        assertRequestBody(chunks, 0, true);

        Method upload = controller.getMethod("saveUpload", MultipartFile.class, java.io.Serializable.class, String.class);
        assertRequestMapping(upload, "/upload", RequestMethod.POST);
        assertArrayEquals(new String[]{"ai:document:upload"},
                upload.getAnnotation(AgileRequiresPermissions.class).value());
        assertNotNull(upload.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.ADD, upload.getAnnotation(AgileLogger.class).type());
        assertRequestParam(upload, 0, true);
        assertRequestParam(upload, 1, true);
        assertRequestParam(upload, 2, false);

        Method retry = controller.getMethod("updateRetry", java.io.Serializable.class);
        assertRequestMapping(retry, "/{id}/retry", RequestMethod.POST);
        assertArrayEquals(new String[]{"ai:document:upload"},
                retry.getAnnotation(AgileRequiresPermissions.class).value());
        assertNotNull(retry.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.UPDATE, retry.getAnnotation(AgileLogger.class).type());
        assertPathVariable(retry, 0);

        Method delete = controller.getMethod("deleteModel", java.io.Serializable.class);
        assertRequestMapping(delete, "/delete", RequestMethod.POST);
        assertArrayEquals(new String[]{"ai:document:delete"},
                delete.getAnnotation(AgileRequiresPermissions.class).value());
        assertNotNull(delete.getAnnotation(AgileDemo.class));
        assertEquals(AgileOperateType.DELETE, delete.getAnnotation(AgileLogger.class).type());
        assertNotNull(findParamAnnotation(delete, 0, SingleRequestBody.class));
    }

    @Test
    public void testAuthAndInternalSystemWhitelist() throws Exception {
        // 鉴权桥：普通控制器，无权限前缀/权限注解，方法内自校验内部令牌
        Class<?> authController = AgileAiAuthController.class;
        assertTrue(authController.isAnnotationPresent(RestController.class));
        assertEquals(AgileBaseController.class, authController.getSuperclass());
        assertNull("鉴权桥不应标注 @AgilePermissionsPrefix", authController.getAnnotation(AgilePermissionsPrefix.class));
        assertNull(authController.getAnnotation(AgileDemo.class));
        RequestMapping authMapping = authController.getAnnotation(RequestMapping.class);
        assertNotNull(authMapping);
        assertTrue(Arrays.asList(authMapping.value()).contains("/ai/auth"));

        Method verify = authController.getMethod("verify", String.class);
        assertRequestMapping(verify, "/verify", RequestMethod.GET);
        assertNull("verify 不挂具体权限码", verify.getAnnotation(AgileRequiresPermissions.class));
        assertNull("verify 不要求登录注解（由 Shiro 全局 user 过滤保证）", verify.getAnnotation(AgileRequiresUser.class));
        assertInternalTokenHeader(verify, 0, AgileAiAuthController.INTERNAL_TOKEN_HEADER);

        // 内部只读系统接口：白名单（无 Shiro 权限注解、无 @AgileDemo/@AgileLogger），6 个 POST 端点均自校验 token
        assertEquals("X-Agile-Internal-Token", AgileAiAuthController.INTERNAL_TOKEN_HEADER);
        assertEquals("X-Agile-Internal-Token", AgileAiInternalSystemController.INTERNAL_TOKEN_HEADER);

        Class<?> controller = AgileAiInternalSystemController.class;
        assertTrue(controller.isAnnotationPresent(RestController.class));
        assertEquals(AgileBaseController.class, controller.getSuperclass());
        assertNull("内部接口为白名单，不应标注 @AgilePermissionsPrefix",
                controller.getAnnotation(AgilePermissionsPrefix.class));
        assertNull(controller.getAnnotation(AgileRequiresPermissions.class));
        assertNull(controller.getAnnotation(AgileRequiresUser.class));
        assertNull("内部只读接口不应标注 @AgileDemo", controller.getAnnotation(AgileDemo.class));
        assertNull("内部只读接口不应标注 @AgileLogger", controller.getAnnotation(AgileLogger.class));
        RequestMapping classMapping = controller.getAnnotation(RequestMapping.class);
        assertNotNull(classMapping);
        assertTrue(Arrays.asList(classMapping.value()).contains("/ai/internal/system"));
        assertNotNull(controller.getAnnotation(Api.class));

        Set<String> mappedPaths = new HashSet<>();
        for (Method method : controller.getDeclaredMethods()) {
            if (!Modifier.isPublic(method.getModifiers())) {
                continue;
            }
            String label = controller.getSimpleName() + "." + method.getName();
            assertNull(label + " 不应标注 @AgileRequiresPermissions",
                    method.getAnnotation(AgileRequiresPermissions.class));
            assertNull(label + " 不应标注 @AgileRequiresUser", method.getAnnotation(AgileRequiresUser.class));
            assertNull(label + " 不应标注 @AgileDemo", method.getAnnotation(AgileDemo.class));
            assertNull(label + " 不应标注 @AgileLogger", method.getAnnotation(AgileLogger.class));
            assertNotNull(label + " 缺少 @ApiOperation", method.getAnnotation(ApiOperation.class));

            RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
            assertNotNull(label + " 缺少请求映射注解", mapping);
            assertArrayEquals(label + " 仅允许 POST", new RequestMethod[]{RequestMethod.POST}, mapping.method());
            assertEquals(1, mapping.path().length);
            mappedPaths.add(mapping.path()[0]);

            assertInternalTokenHeader(method, 0, AgileAiInternalSystemController.INTERNAL_TOKEN_HEADER);
            assertHeaderParam(method, 1, AgileAiInternalSystemController.TENANT_HEADER);
            assertHeaderParam(method, 2, AgileAiInternalSystemController.USER_HEADER);
            assertRequestBody(method, 3, false);
        }
        Set<String> expectedPaths = new HashSet<>(Arrays.asList(
                "/online/summary", "/online/list", "/user/search", "/dept/list", "/role/list", "/dict/lookup"));
        assertEquals("内部接口仅允许 6 个只读端点", expectedPaths, mappedPaths);

        String[][] endpointMethods = new String[][]{
                {"selectOnlineSummary", "/online/summary"},
                {"selectOnlineList", "/online/list"},
                {"selectUserSearch", "/user/search"},
                {"selectDeptList", "/dept/list"},
                {"selectRoleList", "/role/list"},
                {"selectDictLookup", "/dict/lookup"}
        };
        for (String[] endpointMethod : endpointMethods) {
            Method method = controller.getMethod(endpointMethod[0],
                    String.class, String.class, String.class, com.alibaba.fastjson.JSONObject.class);
            assertRequestMapping(method, endpointMethod[1], RequestMethod.POST);
        }

        // 内部只读服务接口：全部方法以 select 开头（无任何写方法）
        for (Method method : IAgileAiInternalSystemService.class.getDeclaredMethods()) {
            assertTrue("内部只读服务方法必须以 select 开头: " + method.getName(),
                    method.getName().startsWith("select"));
        }
    }

    private void assertInternalTokenHeader(Method method, int index, String expectedHeader) {
        RequestHeader header = findParamAnnotation(method, index, RequestHeader.class);
        assertNotNull(method.getName() + " 第 " + index + " 个参数缺少内部令牌 @RequestHeader", header);
        assertEquals(expectedHeader, header.value());
        assertEquals("X-Agile-Internal-Token", header.value());
        assertFalse(method.getName() + " 内部令牌头必须可选以便返回 1102", header.required());
    }

    private void assertHeaderParam(Method method, int index, String expectedName) {
        RequestHeader header = findParamAnnotation(method, index, RequestHeader.class);
        assertNotNull(method.getName() + " 第 " + index + " 个参数缺少 @RequestHeader", header);
        assertEquals(expectedName, header.value());
        assertFalse(header.required());
    }

    private void assertRequestMapping(Method method, String expectedPath, RequestMethod... expectedMethods) {
        RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
        assertNotNull(method.getName() + " 缺少请求映射", mapping);
        assertTrue(method.getName() + " 路径应为 " + expectedPath, Arrays.asList(mapping.path()).contains(expectedPath));
        List<RequestMethod> methods = Arrays.asList(mapping.method());
        for (RequestMethod expected : expectedMethods) {
            assertTrue(method.getName() + " 缺少 HTTP 方法 " + expected, methods.contains(expected));
        }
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

    private void assertPathVariable(Method method, int index) {
        assertNotNull(method.getName() + " 第 " + index + " 个参数缺少 @PathVariable",
                findParamAnnotation(method, index, PathVariable.class));
    }

    private void assertRequestBody(Method method, int index, boolean required) {
        RequestBody body = findParamAnnotation(method, index, RequestBody.class);
        assertNotNull(method.getName() + " 第 " + index + " 个参数缺少 @RequestBody", body);
        assertEquals(required, body.required());
    }

    private void assertRequestParam(Method method, int index, boolean required) {
        RequestParam param = findParamAnnotation(method, index, RequestParam.class);
        assertNotNull(method.getName() + " 第 " + index + " 个参数缺少 @RequestParam", param);
        assertEquals(required, param.required());
    }
}
