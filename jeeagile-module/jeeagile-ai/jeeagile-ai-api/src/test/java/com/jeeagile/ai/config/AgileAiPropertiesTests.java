package com.jeeagile.ai.config;

import org.junit.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * AgileAiProperties 绑定与必填校验（fail-fast）测试
 */
public class AgileAiPropertiesTests {

    @Test
    public void testBindProperties() {
        Map<String, String> source = new HashMap<>();
        source.put("agile.ai.crypto-secret", "crypto-secret-1");
        source.put("agile.ai.internal-token", "internal-token-1");
        source.put("agile.ai.crypto-secret-prev", "crypto-secret-0");
        Binder binder = new Binder(new MapConfigurationPropertySource(source));
        AgileAiProperties properties = binder.bind(AgileAiProperties.PREFIX, AgileAiProperties.class).get();
        assertNotNull(properties);
        assertEquals("crypto-secret-1", properties.getCryptoSecret());
        assertEquals("internal-token-1", properties.getInternalToken());
        assertEquals("crypto-secret-0", properties.getCryptoSecretPrev());
        properties.init();
    }

    @Test
    public void testPrefixConstant() {
        assertEquals("agile.ai", AgileAiProperties.PREFIX);
    }

    @Test
    public void testOptionalPrevSecretCanBeEmpty() {
        AgileAiProperties properties = new AgileAiProperties();
        properties.setCryptoSecret("secret");
        properties.setInternalToken("token");
        properties.setCryptoSecretPrev("");
        properties.init();
        assertEquals("secret", properties.getCryptoSecret());
    }

    @Test
    public void testMissingCryptoSecretFailFast() {
        AgileAiProperties properties = new AgileAiProperties();
        properties.setInternalToken("token");
        try {
            properties.init();
            org.junit.Assert.fail("缺少 crypto-secret 应 fail-fast");
        } catch (IllegalStateException ex) {
            assertEquals("配置项 agile.ai.crypto-secret 不能为空！", ex.getMessage());
        }
    }

    @Test
    public void testBlankCryptoSecretFailFast() {
        AgileAiProperties properties = new AgileAiProperties();
        properties.setCryptoSecret("   ");
        properties.setInternalToken("token");
        try {
            properties.init();
            org.junit.Assert.fail("空白 crypto-secret 应 fail-fast");
        } catch (IllegalStateException ex) {
            assertEquals("配置项 agile.ai.crypto-secret 不能为空！", ex.getMessage());
        }
    }

    @Test
    public void testMissingInternalTokenFailFast() {
        AgileAiProperties properties = new AgileAiProperties();
        properties.setCryptoSecret("secret");
        try {
            properties.init();
            org.junit.Assert.fail("缺少 internal-token 应 fail-fast");
        } catch (IllegalStateException ex) {
            assertEquals("配置项 agile.ai.internal-token 不能为空！", ex.getMessage());
        }
    }

    @Test
    public void testBlankInternalTokenFailFast() {
        AgileAiProperties properties = new AgileAiProperties();
        properties.setCryptoSecret("secret");
        properties.setInternalToken("  ");
        try {
            properties.init();
            org.junit.Assert.fail("空白 internal-token 应 fail-fast");
        } catch (IllegalStateException ex) {
            assertEquals("配置项 agile.ai.internal-token 不能为空！", ex.getMessage());
        }
    }
}
