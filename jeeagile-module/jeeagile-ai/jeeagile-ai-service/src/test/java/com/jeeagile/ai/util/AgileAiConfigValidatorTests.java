package com.jeeagile.ai.util;

import com.alibaba.fastjson.JSONObject;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

import static com.jeeagile.ai.service.AgileAiServiceTestSupport.expectValidate;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * AgileAiConfigValidator 单元测试
 */
public class AgileAiConfigValidatorTests {

    @Test
    public void testIsBlankAndNotBlank() {
        assertTrue(AgileAiConfigValidator.isBlank(null));
        assertTrue(AgileAiConfigValidator.isBlank(""));
        assertTrue(AgileAiConfigValidator.isBlank("   "));
        assertFalse(AgileAiConfigValidator.isBlank("a"));
        assertTrue(AgileAiConfigValidator.isNotBlank(" a "));
        assertFalse(AgileAiConfigValidator.isNotBlank(null));
    }

    @Test
    public void testIsPlaceholder() {
        assertTrue(AgileAiConfigValidator.isPlaceholder(null, "****1234"));
        assertTrue(AgileAiConfigValidator.isPlaceholder("", "****1234"));
        assertTrue(AgileAiConfigValidator.isPlaceholder("   ", "****1234"));
        assertTrue(AgileAiConfigValidator.isPlaceholder("****1234", "****1234"));
        assertTrue(AgileAiConfigValidator.isPlaceholder(" ****ab ", ""));
        assertTrue(AgileAiConfigValidator.isPlaceholder("sk-current-value", "sk-current-value"));
        assertTrue(AgileAiConfigValidator.isPlaceholder(" sk-current-value ", "sk-current-value"));
        assertFalse(AgileAiConfigValidator.isPlaceholder("sk-new-value", "sk-current-value"));
        assertFalse(AgileAiConfigValidator.isPlaceholder("sk-new-value", ""));
        assertFalse(AgileAiConfigValidator.isPlaceholder("sk-new-value", null));
    }

    @Test
    public void testParseJsonObject() {
        JSONObject object = AgileAiConfigValidator.parseJsonObject(" {\"a\":1} ", "配置非法！");
        assertNotNull(object);
        assertEquals(1, object.getIntValue("a"));
        assertEquals("配置非法！", expectValidate(() -> AgileAiConfigValidator.parseJsonObject(null, "配置非法！")));
        assertEquals("配置非法！", expectValidate(() -> AgileAiConfigValidator.parseJsonObject("  ", "配置非法！")));
        assertEquals("配置非法！", expectValidate(() -> AgileAiConfigValidator.parseJsonObject("[1,2]", "配置非法！")));
        assertEquals("配置非法！", expectValidate(() -> AgileAiConfigValidator.parseJsonObject("{bad", "配置非法！")));
        assertEquals("配置非法！", expectValidate(() -> AgileAiConfigValidator.parseJsonObject("abc", "配置非法！")));
    }

    @Test
    public void testIsValidHttpUrl() {
        assertTrue(AgileAiConfigValidator.isValidHttpUrl("http://example.com"));
        assertTrue(AgileAiConfigValidator.isValidHttpUrl("https://example.com:8443/api?x=1"));
        assertTrue(AgileAiConfigValidator.isValidHttpUrl(" https://example.com "));
        assertTrue(AgileAiConfigValidator.isValidHttpUrl("HTTP://EXAMPLE.COM/path"));
        assertFalse(AgileAiConfigValidator.isValidHttpUrl(null));
        assertFalse(AgileAiConfigValidator.isValidHttpUrl(""));
        assertFalse(AgileAiConfigValidator.isValidHttpUrl("ftp://example.com"));
        assertFalse(AgileAiConfigValidator.isValidHttpUrl("http://"));
        assertFalse(AgileAiConfigValidator.isValidHttpUrl("http:///path"));
        assertFalse(AgileAiConfigValidator.isValidHttpUrl("not a uri"));
        assertFalse(AgileAiConfigValidator.isValidHttpUrl("example.com"));
    }

    @Test
    public void testValidateHttpToolConfig() {
        assertEquals("HTTP工具配置不能为空！", expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig(null)));
        assertEquals("HTTP工具配置不能为空！", expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("  ")));
        assertEquals("工具配置必须为合法的JSON对象！", expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("[]")));
        assertEquals("工具配置必须为合法的JSON对象！", expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("abc")));
        assertEquals("工具配置url必须为合法的http/https地址！",
                expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("{\"method\":\"GET\"}")));
        assertEquals("工具配置url必须为合法的http/https地址！",
                expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"ftp://bad.example.com\"}")));
        assertEquals("工具配置method不合法！",
                expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"https://a.com\",\"method\":\"TRACE\"}")));
        assertEquals("工具配置headers必须为JSON对象！",
                expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"https://a.com\",\"headers\":\"x\"}")));
        assertEquals("工具配置headers必须为JSON对象！",
                expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"https://a.com\",\"headers\":[]}")));
        assertEquals("工具配置timeoutMs必须为正整数！",
                expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"https://a.com\",\"timeoutMs\":0}")));
        assertEquals("工具配置timeoutMs必须为正整数！",
                expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"https://a.com\",\"timeoutMs\":-1}")));
        assertEquals("工具配置timeoutMs必须为正整数！",
                expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"https://a.com\",\"timeoutMs\":1.5}")));
        assertEquals("工具配置timeoutMs必须为正整数！",
                expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"https://a.com\",\"timeoutMs\":\"abc\"}")));
        assertEquals("工具配置timeoutMs必须为正整数！",
                expectValidate(() -> AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"https://a.com\",\"timeoutMs\":true}")));

        // 合法配置
        AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"https://a.com/path\",\"method\":\"post\",\"headers\":{\"X-A\":\"1\"},\"timeoutMs\":5000}");
        AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"http://127.0.0.1:8080/api\"}");
        AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"https://a.com\",\"method\":\"\",\"headers\":null,\"timeoutMs\":null}");
        AgileAiConfigValidator.validateHttpToolConfig("{\"url\":\"https://a.com\",\"timeoutMs\":\"3000\"}");
    }

    @Test
    public void testValidateLocalToolConfig() {
        AgileAiConfigValidator.validateLocalToolConfig(null);
        AgileAiConfigValidator.validateLocalToolConfig("");
        AgileAiConfigValidator.validateLocalToolConfig("   ");
        assertEquals("内置工具无需工具配置！", expectValidate(() -> AgileAiConfigValidator.validateLocalToolConfig("{}")));
    }

    @Test
    public void testValidateServerConfigRemote() {
        assertEquals("服务配置不能为空！", expectValidate(() -> AgileAiConfigValidator.validateServerConfig("sse", null)));
        assertEquals("服务配置不能为空！", expectValidate(() -> AgileAiConfigValidator.validateServerConfig("sse", " ")));
        assertEquals("服务配置必须为合法的JSON对象！", expectValidate(() -> AgileAiConfigValidator.validateServerConfig("sse", "abc")));
        assertEquals("服务配置必须为合法的JSON对象！", expectValidate(() -> AgileAiConfigValidator.validateServerConfig("sse", "[]")));
        assertEquals("服务配置url必须为合法的http/https地址！",
                expectValidate(() -> AgileAiConfigValidator.validateServerConfig("streamable_http", "{}")));
        assertEquals("服务配置url必须为合法的http/https地址！",
                expectValidate(() -> AgileAiConfigValidator.validateServerConfig("sse", "{\"url\":\"ws://bad\"}")));
        assertEquals("服务配置headers必须为JSON对象！",
                expectValidate(() -> AgileAiConfigValidator.validateServerConfig("streamable_http", "{\"url\":\"https://a.com\",\"headers\":[]}")));

        AgileAiConfigValidator.validateServerConfig("streamable_http", "{\"url\":\"https://a.com/mcp\",\"headers\":{\"Authorization\":\"Bearer x\"}}");
        AgileAiConfigValidator.validateServerConfig("sse", "{\"url\":\"http://127.0.0.1:3000/sse\",\"headers\":null}");
    }

    @Test
    public void testValidateServerConfigStdio() {
        assertEquals("传输方式非法！", expectValidate(() -> AgileAiConfigValidator.validateServerConfig("http", "{\"url\":\"https://a.com\"}")));
        assertEquals("传输方式非法！", expectValidate(() -> AgileAiConfigValidator.validateServerConfig("builtin", "{}")));
        assertEquals("传输方式非法！", expectValidate(() -> AgileAiConfigValidator.validateServerConfig(null, "{}")));

        assertEquals("stdio服务配置command不能为空！", expectValidate(() -> AgileAiConfigValidator.validateServerConfig("stdio", "{}")));
        assertEquals("stdio服务配置command不能为空！", expectValidate(() -> AgileAiConfigValidator.validateServerConfig("stdio", "{\"command\":\"  \"}")));
        assertEquals("stdio服务配置command不能为空！", expectValidate(() -> AgileAiConfigValidator.validateServerConfig("stdio", "{\"command\":123}")));
        assertEquals("stdio服务配置args必须为数组！", expectValidate(() -> AgileAiConfigValidator.validateServerConfig("stdio", "{\"command\":\"npx\"}")));
        assertEquals("stdio服务配置args必须为数组！", expectValidate(() -> AgileAiConfigValidator.validateServerConfig("stdio", "{\"command\":\"npx\",\"args\":\"x\"}")));
        assertEquals("stdio服务配置env必须为JSON对象！",
                expectValidate(() -> AgileAiConfigValidator.validateServerConfig("stdio", "{\"command\":\"npx\",\"args\":[],\"env\":\"x\"}")));
        assertEquals("stdio服务配置cwd必须为字符串！",
                expectValidate(() -> AgileAiConfigValidator.validateServerConfig("stdio", "{\"command\":\"npx\",\"args\":[],\"cwd\":123}")));

        AgileAiConfigValidator.validateServerConfig("stdio", "{\"command\":\"npx\",\"args\":[]}");
        AgileAiConfigValidator.validateServerConfig("stdio", "{\"command\":\"npx\",\"args\":[\"-y\",\"pkg\"],\"env\":null,\"cwd\":null}");
        AgileAiConfigValidator.validateServerConfig("stdio", "{\"command\":\"npx\",\"args\":[],\"env\":{\"API_KEY\":\"k\"},\"cwd\":\"/data\"}");
    }

    @Test
    public void testValidateJsonIfNotEmpty() {
        AgileAiConfigValidator.validateJsonIfNotEmpty(null, "工具参数Schema");
        AgileAiConfigValidator.validateJsonIfNotEmpty("   ", "工具参数Schema");
        AgileAiConfigValidator.validateJsonIfNotEmpty("{\"a\":1}", "工具参数Schema");
        AgileAiConfigValidator.validateJsonIfNotEmpty(" [1,2] ", "工具参数Schema");
        assertEquals("工具参数Schema必须为合法的JSON格式！",
                expectValidate(() -> AgileAiConfigValidator.validateJsonIfNotEmpty("{bad", "工具参数Schema")));
        assertEquals("工具参数Schema必须为合法的JSON格式！",
                expectValidate(() -> AgileAiConfigValidator.validateJsonIfNotEmpty("abc", "工具参数Schema")));
        assertEquals("工具参数Schema必须为合法的JSON格式！",
                expectValidate(() -> AgileAiConfigValidator.validateJsonIfNotEmpty("123", "工具参数Schema")));
        assertEquals("工具参数Schema必须为合法的JSON格式！",
                expectValidate(() -> AgileAiConfigValidator.validateJsonIfNotEmpty("\"str\"", "工具参数Schema")));
    }

    @Test
    public void testValidateCollectionName() {
        assertEquals("集合名称必须以小写字母开头，仅包含小写字母、数字、下划线且长度不超过32位！",
                expectValidate(() -> AgileAiConfigValidator.validateCollectionName(null)));
        assertEquals("集合名称必须以小写字母开头，仅包含小写字母、数字、下划线且长度不超过32位！",
                expectValidate(() -> AgileAiConfigValidator.validateCollectionName("")));
        assertEquals("集合名称必须以小写字母开头，仅包含小写字母、数字、下划线且长度不超过32位！",
                expectValidate(() -> AgileAiConfigValidator.validateCollectionName("Abc")));
        assertEquals("集合名称必须以小写字母开头，仅包含小写字母、数字、下划线且长度不超过32位！",
                expectValidate(() -> AgileAiConfigValidator.validateCollectionName("1abc")));
        assertEquals("集合名称必须以小写字母开头，仅包含小写字母、数字、下划线且长度不超过32位！",
                expectValidate(() -> AgileAiConfigValidator.validateCollectionName("abc-def")));
        assertEquals("集合名称必须以小写字母开头，仅包含小写字母、数字、下划线且长度不超过32位！",
                expectValidate(() -> AgileAiConfigValidator.validateCollectionName("kb 1")));
        StringBuilder tooLong = new StringBuilder("a");
        for (int i = 0; i < 32; i++) {
            tooLong.append("b");
        }
        String invalidLength = tooLong.toString();
        assertEquals("集合名称必须以小写字母开头，仅包含小写字母、数字、下划线且长度不超过32位！",
                expectValidate(() -> AgileAiConfigValidator.validateCollectionName(invalidLength)));

        AgileAiConfigValidator.validateCollectionName("a");
        AgileAiConfigValidator.validateCollectionName("kb_123");
        AgileAiConfigValidator.validateCollectionName(tooLong.substring(0, 32));
    }

    @Test
    public void testGenerateCollectionName() {
        Set<String> generated = new HashSet<>();
        for (int i = 0; i < 30; i++) {
            String name = AgileAiConfigValidator.generateCollectionName();
            assertTrue(name.startsWith("kb_"));
            assertEquals(11, name.length());
            assertTrue(AgileAiConfigValidator.COLLECTION_NAME_PATTERN.matcher(name).matches());
            generated.add(name);
        }
        assertTrue(generated.size() > 1);
    }

    @Test
    public void testGenerateToolCodeCleansAndDeduplicates() {
        assertEquals("mcp_srv_tool_a", AgileAiConfigValidator.generateToolCode("srv", "tool-a", null));
        assertEquals("mcp_srv_my_tool_", AgileAiConfigValidator.generateToolCode(" srv ", "my tool!", new HashSet<>()));
        assertEquals("mcp_srv_tool_a_2",
                AgileAiConfigValidator.generateToolCode("srv", "tool_a", new HashSet<>(Arrays.asList("mcp_srv_tool_a"))));
        assertEquals("mcp_srv_tool_a_3",
                AgileAiConfigValidator.generateToolCode("srv", "tool_a",
                        new HashSet<>(Arrays.asList("mcp_srv_tool_a", "mcp_srv_tool_a_2"))));
        assertEquals("mcp__", AgileAiConfigValidator.generateToolCode(null, null, null));
    }

    @Test
    public void testGenerateToolCodeHashesLongNames() {
        StringBuilder remoteName = new StringBuilder();
        for (int i = 0; i < 80; i++) {
            remoteName.append('x');
        }
        String remote = remoteName.toString();
        String cleaned = "mcp_srv_" + remote;
        String expected = cleaned.substring(0, 43) + "_" + AgileAiConfigValidator.sha256Hex(cleaned).substring(0, 6);
        String code = AgileAiConfigValidator.generateToolCode("srv", remote, new HashSet<>());
        assertEquals(50, code.length());
        assertEquals(expected, code);

        // 超长基础编码冲突时截断保长
        Set<String> existing = new LinkedHashSet<>();
        existing.add(expected);
        String conflictCode = AgileAiConfigValidator.generateToolCode("srv", remote, existing);
        assertEquals(50, conflictCode.length());
        assertEquals(expected.substring(0, 48) + "_2", conflictCode);
        existing.add(conflictCode);
        String conflictCode3 = AgileAiConfigValidator.generateToolCode("srv", remote, existing);
        assertEquals(50, conflictCode3.length());
        assertEquals(expected.substring(0, 48) + "_3", conflictCode3);
    }

    @Test
    public void testTruncate() {
        assertEquals(null, AgileAiConfigValidator.truncate(null, 5));
        assertEquals("abc", AgileAiConfigValidator.truncate("abc", 5));
        assertEquals("abcde", AgileAiConfigValidator.truncate("abcde", 5));
        assertEquals("abc", AgileAiConfigValidator.truncate("abcdef", 3));
        assertEquals("", AgileAiConfigValidator.truncate("abc", 0));
        assertEquals("abc", AgileAiConfigValidator.truncate("abc", -1));
    }

    @Test
    public void testSha256Hex() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", AgileAiConfigValidator.sha256Hex("abc"));
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", AgileAiConfigValidator.sha256Hex(""));
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", AgileAiConfigValidator.sha256Hex(null));
    }
}
