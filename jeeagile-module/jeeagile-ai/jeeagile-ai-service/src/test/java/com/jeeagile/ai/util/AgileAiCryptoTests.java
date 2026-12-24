package com.jeeagile.ai.util;

import com.jeeagile.ai.config.AgileAiProperties;
import com.jeeagile.core.exception.AgileFrameException;
import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * AgileAiCryptoUtil 单元测试（与 Python tests/test_crypto.py 共享固定测试向量）
 */
public class AgileAiCryptoTests {
    private static final String SECRET = "jeeagile-test-secret";
    private static final String NONCE_HEX = "000102030405060708090a0b";
    private static final String PLAIN = "jeeagile-ai-crypto-vector-2026";
    private static final String EXPECTED_V1 = "v1:AAECAwQFBgcICQoL4kJn0Ng4/uwTVNYVLzhj5FwxxZGNJN+yIl6LfTdMInoPamHlC3n2IXR1ttS69A==";
    private static final String PLAIN_CN = "AI平台密钥轮换向量-中文";
    private static final String EXPECTED_V1_CN = "v1:AAECAwQFBgcICQoLyW7nCAy0HTnbmjnR3u/yKYa4ZUUN1zo01/yUqb3XuLQ3jQkyUZQ/FudkcHTHjtyV/A==";

    private AgileAiProperties properties;
    private AgileAiCryptoUtil cryptoUtil;

    @Before
    public void setUp() {
        properties = new AgileAiProperties();
        properties.setCryptoSecret(SECRET);
        properties.setInternalToken("test-internal-token");
        cryptoUtil = new AgileAiCryptoUtil(properties);
    }

    private byte[] fixedNonce() {
        byte[] nonce = new byte[12];
        for (int i = 0; i < nonce.length; i++) {
            nonce[i] = (byte) i;
        }
        return nonce;
    }

    @Test
    public void testEncryptDecryptRoundTrip() {
        String ciphertext = cryptoUtil.encrypt("my-secret-api-key");
        assertTrue(ciphertext.startsWith("v1:"));
        assertNotEquals("my-secret-api-key", ciphertext);
        assertEquals("my-secret-api-key", cryptoUtil.decrypt(ciphertext));
        String another = cryptoUtil.encrypt("my-secret-api-key");
        assertNotEquals(ciphertext, another);
        assertEquals("my-secret-api-key", cryptoUtil.decrypt(another));
    }

    @Test
    public void testEncryptFormatWithFixedNonce() {
        String ciphertext = cryptoUtil.encrypt(PLAIN, fixedNonce());
        assertEquals(EXPECTED_V1, ciphertext);
        byte[] merged = Base64.getDecoder().decode(ciphertext.substring(AgileAiCryptoUtil.CIPHER_PREFIX.length()));
        assertEquals(12 + PLAIN.getBytes(StandardCharsets.UTF_8).length + 16, merged.length);
        for (int i = 0; i < 12; i++) {
            assertEquals((byte) i, merged[i]);
        }
    }

    @Test
    public void testFixedVectorInteropWithPython() {
        assertEquals(EXPECTED_V1, cryptoUtil.encrypt(PLAIN, fixedNonce()));
        assertEquals(PLAIN, cryptoUtil.decrypt(EXPECTED_V1));
        assertEquals(EXPECTED_V1_CN, cryptoUtil.encrypt(PLAIN_CN, fixedNonce()));
        assertEquals(PLAIN_CN, cryptoUtil.decrypt(EXPECTED_V1_CN));
    }

    @Test
    public void testDecryptFallbackPrevSecret() {
        AgileAiProperties oldProperties = new AgileAiProperties();
        oldProperties.setCryptoSecret("old-secret-before-rotation");
        oldProperties.setInternalToken("test-internal-token");
        String ciphertext = new AgileAiCryptoUtil(oldProperties).encrypt("rotate-me", fixedNonce());

        properties.setCryptoSecret("new-secret-after-rotation");
        properties.setCryptoSecretPrev("old-secret-before-rotation");
        assertEquals("rotate-me", cryptoUtil.decrypt(ciphertext));

        // 新加密恒用当前密钥
        String newCiphertext = cryptoUtil.encrypt("rotate-me", fixedNonce());
        assertNotEquals(ciphertext, newCiphertext);
        assertEquals("rotate-me", cryptoUtil.decrypt(newCiphertext));

        // 未配置旧密钥时解密失败
        properties.setCryptoSecretPrev(null);
        try {
            cryptoUtil.decrypt(ciphertext);
            fail("未配置旧密钥时应解密失败");
        } catch (AgileFrameException ex) {
            assertEquals("9009", ex.getAgileResultCode().getCode());
        }
    }

    @Test
    public void testDecryptUnsupportedVersionPrefixRejected() {
        try {
            cryptoUtil.decrypt("v2:AAAAAAAAAAAAAAAAAAAAAA==");
            fail("不支持的版本前缀应被拒绝");
        } catch (AgileFrameException ex) {
            assertEquals("9009", ex.getAgileResultCode().getCode());
        }
    }

    @Test
    public void testDecryptTamperedRejected() {
        String ciphertext = cryptoUtil.encrypt(PLAIN, fixedNonce());
        char lastChar = ciphertext.charAt(ciphertext.length() - 1);
        char replaced = (lastChar == 'A') ? 'B' : 'A';
        String tampered = ciphertext.substring(0, ciphertext.length() - 1) + replaced;
        try {
            cryptoUtil.decrypt(tampered);
            fail("篡改密文应被拒绝");
        } catch (AgileFrameException ex) {
            assertEquals("9009", ex.getAgileResultCode().getCode());
        }
        try {
            cryptoUtil.decrypt("v1:not-base64!!");
            fail("非法 Base64 应被拒绝");
        } catch (AgileFrameException ex) {
            assertEquals("9009", ex.getAgileResultCode().getCode());
        }
        try {
            cryptoUtil.decrypt("v1:" + Base64.getEncoder().encodeToString(new byte[10]));
            fail("长度不足的密文应被拒绝");
        } catch (AgileFrameException ex) {
            assertEquals("9009", ex.getAgileResultCode().getCode());
        }
    }

    @Test
    public void testDecryptWrongSecretRejected() {
        String ciphertext = cryptoUtil.encrypt(PLAIN, fixedNonce());
        properties.setCryptoSecret("another-secret");
        try {
            cryptoUtil.decrypt(ciphertext);
            fail("错误密钥应解密失败");
        } catch (AgileFrameException ex) {
            assertEquals("9009", ex.getAgileResultCode().getCode());
        }
    }

    @Test
    public void testEmptyValuesPassThrough() {
        assertNull(cryptoUtil.encrypt((String) null));
        assertEquals("", cryptoUtil.encrypt(""));
        assertNull(cryptoUtil.decrypt(null));
        assertEquals("", cryptoUtil.decrypt(""));
    }

    @Test
    public void testInvalidNonceLengthRejected() {
        try {
            cryptoUtil.encrypt(PLAIN, new byte[8]);
            fail("非法 IV 长度应被拒绝");
        } catch (AgileFrameException ex) {
            assertEquals("9009", ex.getAgileResultCode().getCode());
        }
    }

    @Test
    public void testMask() {
        assertEquals("****1234", cryptoUtil.mask("sk-abcdefgh1234"));
        assertEquals("****abc", cryptoUtil.mask("abc"));
        assertEquals("", cryptoUtil.mask(""));
        assertEquals("", cryptoUtil.mask(null));
    }

    @Test
    public void testConfigSummaryRemote() {
        String json = "{\"url\":\"https://mcp.example.com:8443/api/v1/mcp?token=super-secret&x=1\","
                + "\"headers\":{\"Authorization\":\"Bearer secret-token\"},\"env\":{\"API_KEY\":\"k\"}}";
        String summary = cryptoUtil.configSummary("streamable_http", json);
        assertEquals("https://mcp.example.com:8443/api/v1/mcp?***", summary);
        assertFalse(summary.contains("super-secret"));
        assertFalse(summary.contains("Authorization"));
        assertFalse(summary.contains("secret-token"));

        String sseSummary = cryptoUtil.configSummary("sse", "{\"url\":\"http://127.0.0.1:3000/sse\"}");
        assertEquals("http://127.0.0.1:3000/sse", sseSummary);
    }

    @Test
    public void testConfigSummaryStdioAndBuiltin() {
        String json = "{\"command\":\"npx\",\"args\":[\"-y\",\"@modelcontextprotocol/server-filesystem\",\"/data\"],"
                + "\"env\":{\"API_KEY\":\"secret-value\"},\"cwd\":\"/data\"}";
        String summary = cryptoUtil.configSummary("stdio", json);
        assertEquals("npx (3 args)", summary);
        assertFalse(summary.contains("secret-value"));
        assertFalse(summary.contains("API_KEY"));
        assertFalse(summary.contains("/data"));

        assertEquals("内置服务", cryptoUtil.configSummary("builtin", "{}"));
    }

    @Test
    public void testConfigSummaryInvalidInputs() {
        assertEquals("", cryptoUtil.configSummary(null, "{}"));
        assertEquals("", cryptoUtil.configSummary("streamable_http", null));
        assertEquals("", cryptoUtil.configSummary("streamable_http", "not-json"));
        assertEquals("", cryptoUtil.configSummary("streamable_http", "{\"headers\":{\"X\":\"1\"}}"));
        assertEquals("", cryptoUtil.configSummary("streamable_http", "{\"url\":\"not a uri\"}"));
        assertEquals("", cryptoUtil.configSummary("stdio", "{\"args\":[\"a\"]}"));
    }

    @Test
    public void testConfigSummaryTruncatesLongUrl() {
        StringBuilder path = new StringBuilder();
        for (int i = 0; i < 160; i++) {
            path.append("a");
        }
        String summary = cryptoUtil.configSummary("streamable_http", "{\"url\":\"https://example.com/" + path + "\"}");
        assertEquals(120, summary.length());
        assertTrue(summary.endsWith("..."));
        assertTrue(summary.startsWith("https://example.com/"));
    }
}
