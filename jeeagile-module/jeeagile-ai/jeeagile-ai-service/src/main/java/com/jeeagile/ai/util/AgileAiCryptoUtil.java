package com.jeeagile.ai.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.jeeagile.ai.config.AgileAiProperties;
import com.jeeagile.core.exception.AgileFrameException;
import com.jeeagile.core.result.AgileResultCode;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.regex.Pattern;

/**
 * @author JeeAgile
 * @description AI 平台加解密工具（AES/GCM/NoPadding，密文格式 v1: + Base64(12B nonce || ciphertext || 16B tag)），
 * 与 Python 端 app/core/crypto.py 字节级一致
 */
@Component
public class AgileAiCryptoUtil {
    /**
     * 密文版本前缀
     */
    public static final String CIPHER_PREFIX = "v1:";
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int NONCE_LENGTH = 12;
    private static final int TAG_BITS = 128;
    private static final int TAG_LENGTH = TAG_BITS / 8;
    private static final int MAX_SUMMARY_LENGTH = 120;
    private static final Pattern VERSION_PATTERN = Pattern.compile("^v\\d+:");
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AgileAiProperties agileAiProperties;

    public AgileAiCryptoUtil(AgileAiProperties agileAiProperties) {
        this.agileAiProperties = agileAiProperties;
    }

    /**
     * 使用当前密钥加密（随机 12 字节 IV）
     */
    public String encrypt(String plaintext) {
        if (plaintext == null || plaintext.isEmpty()) {
            return plaintext;
        }
        byte[] nonce = new byte[NONCE_LENGTH];
        SECURE_RANDOM.nextBytes(nonce);
        return encrypt(plaintext, nonce);
    }

    /**
     * 使用当前密钥与指定 IV 加密（固定向量测试/内部复用）
     */
    public String encrypt(String plaintext, byte[] nonce) {
        if (plaintext == null || plaintext.isEmpty()) {
            return plaintext;
        }
        if (nonce == null || nonce.length != NONCE_LENGTH) {
            throw new AgileFrameException(AgileResultCode.FAIL_CRYPTO_EXCEPTION, "加密向量长度必须为12字节！");
        }
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, buildKey(agileAiProperties.getCryptoSecret()), new GCMParameterSpec(TAG_BITS, nonce));
            byte[] cipherText = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] merged = new byte[nonce.length + cipherText.length];
            System.arraycopy(nonce, 0, merged, 0, nonce.length);
            System.arraycopy(cipherText, 0, merged, nonce.length, cipherText.length);
            return CIPHER_PREFIX + Base64.getEncoder().encodeToString(merged);
        } catch (Exception ex) {
            throw new AgileFrameException(AgileResultCode.FAIL_CRYPTO_EXCEPTION, "数据加密失败！", ex);
        }
    }

    /**
     * 解密：先当前密钥，认证标签校验失败时回退 cryptoSecretPrev（密钥轮换期旧密钥）
     */
    public String decrypt(String ciphertext) {
        if (ciphertext == null || ciphertext.isEmpty()) {
            return ciphertext;
        }
        String payload = ciphertext;
        if (ciphertext.startsWith(CIPHER_PREFIX)) {
            payload = ciphertext.substring(CIPHER_PREFIX.length());
        } else if (VERSION_PATTERN.matcher(ciphertext).find()) {
            throw new AgileFrameException(AgileResultCode.FAIL_CRYPTO_EXCEPTION, "不支持的密文版本前缀！");
        }
        String currentSecret = agileAiProperties.getCryptoSecret();
        try {
            return decryptWithSecret(payload, currentSecret);
        } catch (Exception ex) {
            String prevSecret = agileAiProperties.getCryptoSecretPrev();
            if (prevSecret != null && !prevSecret.trim().isEmpty()) {
                try {
                    return decryptWithSecret(payload, prevSecret);
                } catch (Exception ignored) {
                    // 回退旧密钥仍失败，统一抛出加解密异常
                }
            }
            throw new AgileFrameException(AgileResultCode.FAIL_CRYPTO_EXCEPTION, "数据解密失败！", ex);
        }
    }

    /**
     * 掩码：**** + 后 4 位
     */
    public String mask(String plain) {
        if (plain == null || plain.isEmpty()) {
            return "";
        }
        String tail = plain.length() > 4 ? plain.substring(plain.length() - 4) : plain;
        return "****" + tail;
    }

    /**
     * 敏感配置摘要（不含 headers/env/query 明文，密文与明文永不出服务端）
     * remote（streamable_http/sse）：仅 scheme://host[:port]/path，query 掩为 ***；
     * stdio：仅 command + 参数个数；builtin：固定文案
     */
    public String configSummary(String type, String plainJson) {
        if (type == null) {
            return "";
        }
        String normalizedType = type.trim().toLowerCase();
        if ("builtin".equals(normalizedType)) {
            return "内置服务";
        }
        if (plainJson == null || plainJson.trim().isEmpty()) {
            return "";
        }
        JSONObject config;
        try {
            config = JSON.parseObject(plainJson);
        } catch (Exception ex) {
            return "";
        }
        if (config == null) {
            return "";
        }
        if ("stdio".equals(normalizedType)) {
            String command = config.getString("command");
            if (command == null || command.trim().isEmpty()) {
                return "";
            }
            int argCount = 0;
            JSONArray args = config.getJSONArray("args");
            if (args != null) {
                argCount = args.size();
            }
            return truncateSummary(command.trim() + " (" + argCount + " args)");
        }
        String url = config.getString("url");
        if (url == null || url.trim().isEmpty()) {
            return "";
        }
        try {
            URI uri = URI.create(url.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null) {
                return "";
            }
            StringBuilder summary = new StringBuilder();
            summary.append(scheme.toLowerCase()).append("://").append(host);
            if (uri.getPort() > 0) {
                summary.append(":").append(uri.getPort());
            }
            String path = uri.getRawPath();
            if (path != null && !path.isEmpty()) {
                summary.append(path);
            }
            if (uri.getRawQuery() != null && !uri.getRawQuery().isEmpty()) {
                summary.append("?***");
            }
            return truncateSummary(summary.toString());
        } catch (Exception ex) {
            return "";
        }
    }

    private String decryptWithSecret(String payload, String secret) throws Exception {
        byte[] merged = Base64.getDecoder().decode(payload);
        if (merged.length < NONCE_LENGTH + TAG_LENGTH) {
            throw new IllegalArgumentException("密文长度非法！");
        }
        byte[] nonce = Arrays.copyOfRange(merged, 0, NONCE_LENGTH);
        byte[] cipherText = Arrays.copyOfRange(merged, NONCE_LENGTH, merged.length);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, buildKey(secret), new GCMParameterSpec(TAG_BITS, nonce));
        byte[] plain = cipher.doFinal(cipherText);
        return new String(plain, StandardCharsets.UTF_8);
    }

    private SecretKeySpec buildKey(String secret) throws Exception {
        if (secret == null || secret.isEmpty()) {
            throw new IllegalArgumentException("加解密密钥未配置！");
        }
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] keyBytes = digest.digest(secret.getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(keyBytes, "AES");
    }

    private String truncateSummary(String summary) {
        if (summary.length() <= MAX_SUMMARY_LENGTH) {
            return summary;
        }
        return summary.substring(0, MAX_SUMMARY_LENGTH - 3) + "...";
    }
}
