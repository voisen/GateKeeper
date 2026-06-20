package com.voisen.gatekeeper.exception;

import lombok.Getter;

/**
 * 管理员登录因错误次数过多被临时锁定。
 */
@Getter
public class LoginRateLimitedException extends RuntimeException {

    private final long retryAfterSeconds;

    public LoginRateLimitedException(String message, long retryAfterSeconds) {
        super(message);
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
