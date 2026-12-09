package com.aivle.bookapp.exception;


/**
 * 사용한도 초과(구독제 제공 사용량 초과 등)시 던지는 예외
 * (자세한 단위는 구현 예정)
 */
public class UsageLimitExceededException extends RuntimeException {
    public UsageLimitExceededException(String message) {
        super(message);
    }
}
