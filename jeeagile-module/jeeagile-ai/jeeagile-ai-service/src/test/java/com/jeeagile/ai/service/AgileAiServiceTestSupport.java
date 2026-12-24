package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jeeagile.ai.config.AgileAiProperties;
import com.jeeagile.ai.entity.AgileAiAgent;
import com.jeeagile.ai.entity.AgileAiAgentKnowledge;
import com.jeeagile.ai.entity.AgileAiAgentTool;
import com.jeeagile.ai.entity.AgileAiChatMessage;
import com.jeeagile.ai.entity.AgileAiChatSession;
import com.jeeagile.ai.entity.AgileAiDocument;
import com.jeeagile.ai.entity.AgileAiDocumentChunk;
import com.jeeagile.ai.entity.AgileAiKnowledge;
import com.jeeagile.ai.entity.AgileAiMcpServer;
import com.jeeagile.ai.entity.AgileAiModel;
import com.jeeagile.ai.entity.AgileAiProvider;
import com.jeeagile.ai.entity.AgileAiSkill;
import com.jeeagile.ai.entity.AgileAiTool;
import com.jeeagile.ai.entity.AgileAiWorkflow;
import com.jeeagile.ai.entity.AgileAiWorkflowNodeRun;
import com.jeeagile.ai.entity.AgileAiWorkflowRun;
import com.jeeagile.ai.util.AgileAiCryptoUtil;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.properties.AgileProtocolProperties;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.security.user.AgileBaseUser;
import com.jeeagile.frame.entity.AgileBaseModel;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Service 单元测试支撑：安全上下文、反射注入、FakeMapper、FakeMultipartFile 与异常断言辅助
 */
public final class AgileAiServiceTestSupport {
    private static volatile boolean securityContextInitialized = false;

    static {
        initTableInfoCache();
    }

    /**
     * 初始化 MyBatis-Plus 实体元数据缓存（单元测试无 Spring 容器，Lambda 条件构造依赖该缓存）
     */
    private static void initTableInfoCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        Class<?>[] entityClasses = new Class<?>[]{
                AgileAiProvider.class, AgileAiModel.class,
                AgileAiKnowledge.class, AgileAiAgent.class, AgileAiTool.class,
                AgileAiMcpServer.class, AgileAiSkill.class, AgileAiWorkflow.class,
                AgileAiChatSession.class, AgileAiChatMessage.class,
                AgileAiWorkflowRun.class, AgileAiWorkflowNodeRun.class,
                AgileAiDocument.class, AgileAiDocumentChunk.class,
                AgileAiAgentTool.class, AgileAiAgentKnowledge.class
        };
        for (Class<?> entityClass : entityClasses) {
            TableInfoHelper.initTableInfo(assistant, entityClass);
        }
    }

    private AgileAiServiceTestSupport() {
    }

    /**
     * 构造测试用加解密工具
     */
    public static AgileAiCryptoUtil newCryptoUtil() {
        AgileAiProperties properties = new AgileAiProperties();
        properties.setCryptoSecret("unit-test-crypto-secret");
        properties.setInternalToken("unit-test-internal-token");
        return new AgileAiCryptoUtil(properties);
    }

    /**
     * 链式构造辅助：主键（基类 Lombok 链式 setter 返回父类型，无法继续链式调用）
     */
    public static <T extends AgileBaseModel<T>> T withId(T entity, String id) {
        entity.setId(id);
        return entity;
    }

    /**
     * 链式构造辅助：创建人
     */
    public static <T extends AgileBaseModel<T>> T withCreateUser(T entity, String createUser) {
        entity.setCreateUser(createUser);
        return entity;
    }

    /**
     * 链式构造辅助：创建时间
     */
    public static <T extends AgileBaseModel<T>> T withCreateTime(T entity, Date createTime) {
        entity.setCreateTime(createTime);
        return entity;
    }

    /**
     * 链式构造辅助：更新人
     */
    public static <T extends AgileBaseModel<T>> T withUpdateUser(T entity, String updateUser) {
        entity.setUpdateUser(updateUser);
        return entity;
    }

    /**
     * 链式构造辅助：更新时间
     */
    public static <T extends AgileBaseModel<T>> T withUpdateTime(T entity, Date updateTime) {
        entity.setUpdateTime(updateTime);
        return entity;
    }

    /**
     * 链式构造辅助：导出名称
     */
    public static <T extends AgileBaseModel<T>> T withExcelName(T entity, String excelName) {
        entity.setExcelName(excelName);
        return entity;
    }

    /**
     * 初始化 AgileSecurityContext 的静态协议配置（LOCAL 模式）
     */
    public static synchronized void ensureSecurityContext() {
        if (securityContextInitialized) {
            return;
        }
        try {
            Constructor<AgileSecurityContext> constructor = AgileSecurityContext.class.getDeclaredConstructor(AgileProtocolProperties.class);
            constructor.setAccessible(true);
            constructor.newInstance(new AgileProtocolProperties());
            securityContextInitialized = true;
        } catch (Exception ex) {
            throw new IllegalStateException("初始化安全上下文失败", ex);
        }
    }

    /**
     * 以指定用户ID初始化当前线程上下文
     */
    public static void putUser(String userId) {
        ensureSecurityContext();
        AgileBaseUser user = new AgileBaseUser() {
        };
        user.setUserId(userId);
        user.setUserName("user-" + userId);
        AgileSecurityContext.removeTenant();
        AgileSecurityContext.removeDisableTenant();
        AgileSecurityContext.putUserData(user);
    }

    /**
     * 清理当前线程用户上下文
     */
    public static void clearUser() {
        ensureSecurityContext();
        AgileSecurityContext.removeUser();
        AgileSecurityContext.removeTenant();
        AgileSecurityContext.removeDisableTenant();
    }

    /**
     * 沿父类链反射设置字段（baseMapper 声明在 MyBatis-Plus 的 CrudRepository 中）
     */
    public static void setField(Object target, String fieldName, Object value) {
        Class<?> clazz = target.getClass();
        while (clazz != null && clazz != Object.class) {
            try {
                Field field = clazz.getDeclaredField(fieldName);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException ex) {
                clazz = clazz.getSuperclass();
            } catch (IllegalAccessException ex) {
                throw new IllegalStateException("设置字段失败：" + fieldName, ex);
            }
        }
        throw new IllegalArgumentException("字段不存在：" + fieldName);
    }

    public interface Action {
        void run();
    }

    public interface Answer {
        Object answer(Object[] args);
    }

    /**
     * 断言抛出 AgileValidateException 并返回其 message
     */
    public static String expectValidate(Action action) {
        try {
            action.run();
        } catch (AgileValidateException ex) {
            return ex.getMessage();
        }
        throw new AssertionError("预期抛出 AgileValidateException，但未抛出");
    }

    /**
     * 断言抛出指定类型异常
     */
    public static <E extends Throwable> E expectThrows(Class<E> type, Action action) {
        try {
            action.run();
        } catch (Throwable ex) {
            if (type.isInstance(ex)) {
                return type.cast(ex);
            }
            throw new AssertionError("预期异常类型 " + type.getName() + "，实际为 " + ex.getClass().getName() + "：" + ex.getMessage(), ex);
        }
        throw new AssertionError("预期抛出 " + type.getName() + "，但未抛出");
    }

    /**
     * 方法调用记录
     */
    public static class MethodCall {
        private final String name;
        private final Object[] args;

        MethodCall(String name, Object[] args) {
            this.name = name;
            this.args = args;
        }

        public String getName() {
            return name;
        }

        public Object[] getArgs() {
            return args;
        }

        public Object arg(int index) {
            return args[index];
        }

        public int argCount() {
            return args.length;
        }
    }

    /**
     * 基于动态代理的 Mapper 假实现：记录调用、支持按方法名定制返回值与默认返回值
     */
    public static class FakeMapper<T> implements InvocationHandler {
        private final Class<T> mapperInterface;
        private final List<MethodCall> calls = new ArrayList<>();
        private final Map<String, Answer> answers = new LinkedHashMap<>();

        private FakeMapper(Class<T> mapperInterface) {
            this.mapperInterface = mapperInterface;
        }

        public static <T> FakeMapper<T> of(Class<T> mapperInterface) {
            return new FakeMapper<>(mapperInterface);
        }

        public T proxy() {
            return mapperInterface.cast(Proxy.newProxyInstance(mapperInterface.getClassLoader(), new Class<?>[]{mapperInterface}, this));
        }

        public FakeMapper<T> on(String methodName, Answer answer) {
            answers.put(methodName, answer);
            return this;
        }

        public FakeMapper<T> onReturn(String methodName, final Object value) {
            return on(methodName, new Answer() {
                @Override
                public Object answer(Object[] args) {
                    return value;
                }
            });
        }

        /**
         * 按调用顺序依次返回结果，最后一个结果重复返回
         */
        public FakeMapper<T> onSequence(final String methodName, final Object... results) {
            final int[] index = {0};
            return on(methodName, new Answer() {
                @Override
                public Object answer(Object[] args) {
                    int current = Math.min(index[0], results.length - 1);
                    index[0]++;
                    return results[current];
                }
            });
        }

        public List<MethodCall> calls() {
            return calls;
        }

        public List<MethodCall> calls(String methodName) {
            List<MethodCall> matched = new ArrayList<>();
            for (MethodCall call : calls) {
                if (call.getName().equals(methodName)) {
                    matched.add(call);
                }
            }
            return matched;
        }

        public int count(String methodName) {
            return calls(methodName).size();
        }

        public MethodCall lastCall(String methodName) {
            List<MethodCall> matched = calls(methodName);
            return matched.isEmpty() ? null : matched.get(matched.size() - 1);
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            String name = method.getName();
            if (method.getDeclaringClass() == Object.class) {
                if ("toString".equals(name)) {
                    return "FakeMapper(" + mapperInterface.getSimpleName() + ")";
                }
                if ("hashCode".equals(name)) {
                    return System.identityHashCode(proxy);
                }
                if ("equals".equals(name)) {
                    return proxy == args[0];
                }
                return null;
            }
            Object[] actualArgs = args == null ? new Object[0] : args;
            calls.add(new MethodCall(name, actualArgs));
            Answer answer = answers.get(name);
            if (answer != null) {
                return answer.answer(actualArgs);
            }
            return defaultValue(method, actualArgs);
        }

        private Object defaultValue(Method method, Object[] args) {
            String name = method.getName();
            if ("insert".equals(name) || "updateById".equals(name) || "update".equals(name)
                    || "delete".equals(name) || "deleteById".equals(name) || "deleteByIds".equals(name) || "deleteByMap".equals(name)) {
                return 1;
            }
            if ("selectCount".equals(name)) {
                return 0L;
            }
            if ("selectList".equals(name) || "selectBatchIds".equals(name) || "selectByIds".equals(name) || "selectObjs".equals(name)) {
                return new ArrayList<>();
            }
            if ("selectPage".equals(name)) {
                if (args.length > 0 && args[0] instanceof IPage) {
                    @SuppressWarnings("unchecked")
                    IPage<Object> page = (IPage<Object>) args[0];
                    page.setRecords(new ArrayList<>());
                    return page;
                }
                return null;
            }
            if ("selectOne".equals(name) || "selectById".equals(name)) {
                return null;
            }
            Class<?> returnType = method.getReturnType();
            if (returnType == boolean.class || returnType == Boolean.class) {
                return Boolean.TRUE;
            }
            if (returnType == int.class || returnType == Integer.class) {
                return 0;
            }
            if (returnType == long.class || returnType == Long.class) {
                return 0L;
            }
            return null;
        }
    }

    /**
     * 测试用 MultipartFile
     */
    public static class FakeMultipartFile implements MultipartFile {
        private final String originalFilename;
        private final byte[] content;
        private final long size;
        private final boolean empty;

        public FakeMultipartFile(String originalFilename, byte[] content) {
            this(originalFilename, content, content == null ? 0L : content.length, content == null || content.length == 0);
        }

        public FakeMultipartFile(String originalFilename, byte[] content, long size, boolean empty) {
            this.originalFilename = originalFilename;
            this.content = content;
            this.size = size;
            this.empty = empty;
        }

        @Override
        public String getName() {
            return "file";
        }

        @Override
        public String getOriginalFilename() {
            return originalFilename;
        }

        @Override
        public String getContentType() {
            return "application/octet-stream";
        }

        @Override
        public boolean isEmpty() {
            return empty;
        }

        @Override
        public long getSize() {
            return size;
        }

        @Override
        public byte[] getBytes() throws IOException {
            return content == null ? new byte[0] : content;
        }

        @Override
        public InputStream getInputStream() throws IOException {
            return new ByteArrayInputStream(getBytes());
        }

        @Override
        public void transferTo(File dest) throws IOException, IllegalStateException {
            // no-op
        }
    }
}
