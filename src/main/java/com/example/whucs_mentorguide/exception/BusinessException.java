package com.example.whucs_mentorguide.exception;

public class BusinessException extends RuntimeException {
    private final String code;

    public BusinessException(String message) {
        this("-1", message);
    }

    public BusinessException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
