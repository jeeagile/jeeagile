package com.jeeagile.rabbit.exception;

import com.jeeagile.core.exception.AgileBaseException;
import com.jeeagile.core.result.AgileResultCode;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description
 */
public class AgileRabbitException extends AgileBaseException {


    public AgileRabbitException(Throwable throwable) {
        super(AgileResultCode.FAIL_RABBIT_EXCEPTION, throwable);
    }

    public AgileRabbitException(String message) {
        super(AgileResultCode.FAIL_RABBIT_EXCEPTION, message);
    }

    public AgileRabbitException(String message, Throwable throwable) {
        super(AgileResultCode.FAIL_RABBIT_EXCEPTION, message, throwable);
    }

}
