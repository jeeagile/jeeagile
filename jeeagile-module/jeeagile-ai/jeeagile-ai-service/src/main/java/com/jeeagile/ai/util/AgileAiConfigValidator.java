package com.jeeagile.ai.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.jeeagile.core.exception.AgileValidateException;

import java.math.BigInteger;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * @author JeeAgile
 * @description AI 平台配置校验与编码生成工具
 */
public final class AgileAiConfigValidator {
    /**
     * 集合名称正则：小写字母开头，仅包含小写字母、数字、下划线，总长度不超过32位
     */
    public static final Pattern COLLECTION_NAME_PATTERN = Pattern.compile("^[a-z][a-z0-9_]{0,31}$");
    /**
     * 内置本地工具编码
     */
    public static final Set<String> BUILTIN_LOCAL_TOOLS = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList("get_current_time", "calc")));
    /**
     * 内置 MCP 服务编码
     */
    public static final Set<String> BUILTIN_MCP_SERVERS = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList("jeeagile_system", "jeeagile_db")));
    /**
     * 模型类型
     */
    public static final List<String> MODEL_TYPES = Collections.unmodifiableList(Arrays.asList("chat", "embedding", "rerank"));
    /**
     * 智能体类型
     */
    public static final List<String> AGENT_TYPES = Collections.unmodifiableList(Arrays.asList("react", "supervisor", "workflow"));
    /**
     * MCP 传输方式
     */
    public static final List<String> MCP_TRANSPORTS = Collections.unmodifiableList(Arrays.asList("streamable_http", "sse", "stdio", "builtin"));
    /**
     * 工具类型
     */
    public static final List<String> TOOL_TYPES = Collections.unmodifiableList(Arrays.asList("local", "http", "mcp"));
    /**
     * 文档允许扩展名
     */
    public static final List<String> DOCUMENT_EXTENSIONS = Collections.unmodifiableList(Arrays.asList("pdf", "docx", "txt", "md"));
    /**
     * MCP 超时下限（毫秒）
     */
    public static final int MIN_MCP_TIMEOUT_MS = 1000;
    /**
     * MCP 超时上限（毫秒）
     */
    public static final int MAX_MCP_TIMEOUT_MS = 120000;
    /**
     * MCP 默认超时（毫秒）
     */
    public static final int DEFAULT_MCP_TIMEOUT_MS = 30000;
    /**
     * 工具编码最大长度
     */
    public static final int MAX_TOOL_CODE_LENGTH = 50;
    private static final String COLLECTION_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Set<String> HTTP_METHODS = new LinkedHashSet<>(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH"));

    private AgileAiConfigValidator() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static boolean isNotBlank(String value) {
        return !isBlank(value);
    }

    /**
     * 判断入参是否为空、掩码值或与当前值相同（不应覆盖原密文）
     */
    public static boolean isPlaceholder(String input, String current) {
        if (isBlank(input)) {
            return true;
        }
        String trimmed = input.trim();
        if (trimmed.startsWith("****")) {
            return true;
        }
        return isNotBlank(current) && trimmed.equals(current);
    }

    /**
     * 解析 JSON 对象，失败抛业务校验异常
     */
    public static JSONObject parseJsonObject(String content, String message) {
        if (isBlank(content)) {
            throw new AgileValidateException(message);
        }
        JSONObject object = parseObjectQuietly(content);
        if (object == null) {
            throw new AgileValidateException(message);
        }
        return object;
    }

    private static JSONObject parseObjectQuietly(String content) {
        String trimmed = content.trim();
        if (trimmed.isEmpty() || trimmed.charAt(0) != '{') {
            return null;
        }
        try {
            return JSON.parseObject(trimmed);
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 是否为合法 http/https 地址
     */
    public static boolean isValidHttpUrl(String url) {
        if (isBlank(url)) {
            return false;
        }
        try {
            URI uri = URI.create(url.trim());
            String scheme = uri.getScheme();
            if (scheme == null) {
                return false;
            }
            String lower = scheme.toLowerCase();
            if (!"http".equals(lower) && !"https".equals(lower)) {
                return false;
            }
            return uri.getHost() != null && !uri.getHost().trim().isEmpty();
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 校验 HTTP 工具配置
     */
    public static void validateHttpToolConfig(String config) {
        if (isBlank(config)) {
            throw new AgileValidateException("HTTP工具配置不能为空！");
        }
        JSONObject object = parseJsonObject(config, "工具配置必须为合法的JSON对象！");
        String url = object.getString("url");
        if (!isValidHttpUrl(url)) {
            throw new AgileValidateException("工具配置url必须为合法的http/https地址！");
        }
        String method = object.getString("method");
        if (isNotBlank(method) && !HTTP_METHODS.contains(method.trim().toUpperCase())) {
            throw new AgileValidateException("工具配置method不合法！");
        }
        Object headers = object.get("headers");
        if (headers != null && !(headers instanceof JSONObject)) {
            throw new AgileValidateException("工具配置headers必须为JSON对象！");
        }
        Object timeoutMs = object.get("timeoutMs");
        if (timeoutMs != null && !isPositiveInteger(timeoutMs)) {
            throw new AgileValidateException("工具配置timeoutMs必须为正整数！");
        }
    }

    /**
     * 校验本地内置工具配置（不允许配置）
     */
    public static void validateLocalToolConfig(String config) {
        if (isNotBlank(config)) {
            throw new AgileValidateException("内置工具无需工具配置！");
        }
    }

    /**
     * 校验 MCP 服务配置
     */
    public static void validateServerConfig(String transport, String config) {
        if (isBlank(config)) {
            throw new AgileValidateException("服务配置不能为空！");
        }
        JSONObject object = parseJsonObject(config, "服务配置必须为合法的JSON对象！");
        String normalizedTransport = transport == null ? "" : transport.trim().toLowerCase();
        if ("streamable_http".equals(normalizedTransport) || "sse".equals(normalizedTransport)) {
            String url = object.getString("url");
            if (!isValidHttpUrl(url)) {
                throw new AgileValidateException("服务配置url必须为合法的http/https地址！");
            }
            Object headers = object.get("headers");
            if (headers != null && !(headers instanceof JSONObject)) {
                throw new AgileValidateException("服务配置headers必须为JSON对象！");
            }
        } else if ("stdio".equals(normalizedTransport)) {
            Object command = object.get("command");
            if (!(command instanceof String) || isBlank((String) command)) {
                throw new AgileValidateException("stdio服务配置command不能为空！");
            }
            Object args = object.get("args");
            if (!(args instanceof JSONArray)) {
                throw new AgileValidateException("stdio服务配置args必须为数组！");
            }
            Object env = object.get("env");
            if (env != null && !(env instanceof JSONObject)) {
                throw new AgileValidateException("stdio服务配置env必须为JSON对象！");
            }
            Object cwd = object.get("cwd");
            if (cwd != null && !(cwd instanceof String)) {
                throw new AgileValidateException("stdio服务配置cwd必须为字符串！");
            }
        } else {
            throw new AgileValidateException("传输方式非法！");
        }
    }

    /**
     * 非空时校验 JSON 格式（仅接受对象或数组）
     */
    public static void validateJsonIfNotEmpty(String content, String label) {
        if (isBlank(content)) {
            return;
        }
        String trimmed = content.trim();
        char first = trimmed.charAt(0);
        if (first != '{' && first != '[') {
            throw new AgileValidateException(label + "必须为合法的JSON格式！");
        }
        try {
            JSON.parse(trimmed);
        } catch (Exception ex) {
            throw new AgileValidateException(label + "必须为合法的JSON格式！");
        }
    }

    /**
     * 校验集合名称
     */
    public static void validateCollectionName(String name) {
        if (name == null || !COLLECTION_NAME_PATTERN.matcher(name).matches()) {
            throw new AgileValidateException("集合名称必须以小写字母开头，仅包含小写字母、数字、下划线且长度不超过32位！");
        }
    }

    /**
     * 生成随机集合名称（kb_ + 8位小写字母/数字）
     */
    public static String generateCollectionName() {
        StringBuilder builder = new StringBuilder("kb_");
        for (int i = 0; i < 8; i++) {
            builder.append(COLLECTION_CHARS.charAt(SECURE_RANDOM.nextInt(COLLECTION_CHARS.length())));
        }
        return builder.toString();
    }

    /**
     * 生成 MCP 工具编码（清洗非法字符、超长截断并加哈希、冲突追加序号）
     */
    public static String generateToolCode(String serverCode, String remoteName, Set<String> existingCodes) {
        String raw = "mcp_" + (serverCode == null ? "" : serverCode.trim()) + "_" + (remoteName == null ? "" : remoteName.trim());
        String cleaned = raw.replaceAll("[^a-zA-Z0-9_]", "_");
        String base;
        if (cleaned.length() > MAX_TOOL_CODE_LENGTH) {
            base = cleaned.substring(0, MAX_TOOL_CODE_LENGTH - 7) + "_" + sha256Hex(cleaned).substring(0, 6);
        } else {
            base = cleaned;
        }
        String candidate = base;
        int index = 2;
        while (existingCodes != null && existingCodes.contains(candidate)) {
            String suffix = "_" + index;
            if (base.length() + suffix.length() <= MAX_TOOL_CODE_LENGTH) {
                candidate = base + suffix;
            } else {
                candidate = base.substring(0, MAX_TOOL_CODE_LENGTH - suffix.length()) + suffix;
            }
            index++;
        }
        return candidate;
    }

    /**
     * 截断字符串
     */
    public static String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        if (maxLength < 0 || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    /**
     * SHA-256 十六进制摘要（小写）
     */
    public static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value == null ? new byte[0] : value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(bytes.length * 2);
            for (byte item : bytes) {
                builder.append(Integer.toHexString((item & 0xff) | 0x100).substring(1));
            }
            return builder.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256算法不可用", ex);
        }
    }

    private static boolean isPositiveInteger(Object value) {
        if (value instanceof Integer || value instanceof Long || value instanceof Short || value instanceof Byte || value instanceof BigInteger) {
            return ((Number) value).longValue() > 0;
        }
        if (value instanceof Number) {
            double doubleValue = ((Number) value).doubleValue();
            long longValue = ((Number) value).longValue();
            return doubleValue == (double) longValue && longValue > 0;
        }
        if (value instanceof String) {
            String trimmed = ((String) value).trim();
            if (trimmed.isEmpty()) {
                return false;
            }
            try {
                return Long.parseLong(trimmed) > 0;
            } catch (NumberFormatException ex) {
                return false;
            }
        }
        return false;
    }
}
