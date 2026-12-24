package com.jeeagile.ai.result;

import com.jeeagile.core.result.IAgileResultCode;

/**
 * @author JeeAgile
 * @description AI 平台响应编码枚举
 */
public enum AgileAiResultCode implements IAgileResultCode {
    INTERNAL_TOKEN_INVALID("1102", "AI服务内部鉴权失败"),
    INTERNAL_ACTION_DISABLED("1103", "AI服务内部写接口未启用");

    private final String code;
    private final String message;

    AgileAiResultCode(String code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public String getCode() {
        return this.code;
    }

    @Override
    public String getMessage() {
        return this.message;
    }
}
