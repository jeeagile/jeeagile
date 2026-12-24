package com.jeeagile.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.Serializable;

/**
 * @author JeeAgile
 * @description AI 平台配置
 */
@Data
@Component
@ConfigurationProperties(AgileAiProperties.PREFIX)
public class AgileAiProperties implements Serializable {
    public static final String PREFIX = "agile.ai";

    /**
     * 加解密密钥（必填，与 Python AI_CRYPTO_SECRET 一致）
     */
    private String cryptoSecret;

    /**
     * 服务间内部鉴权令牌（必填，与 Python AI_INTERNAL_TOKEN 一致）
     */
    private String internalToken;

    /**
     * 密钥轮换期旧密钥（可选，仅用于解密回退）
     */
    private String cryptoSecretPrev;

    /**
     * 是否启用 AI 平台内部受控业务动作接口（默认关闭，需显式开启）
     */
    private boolean internalActionEnabled = false;

    @PostConstruct
    public void init() {
        if (isBlank(cryptoSecret)) {
            throw new IllegalStateException("配置项 agile.ai.crypto-secret 不能为空！");
        }
        if (isBlank(internalToken)) {
            throw new IllegalStateException("配置项 agile.ai.internal-token 不能为空！");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
