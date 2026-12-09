package com.aivle.bookapp.exception;

/**
 * 외부 API 호출 시 응답이 지연되어 타임아웃이 발생했을 때 던지는 예외
 */
public class ExternalApiTimeoutException extends RuntimeException {

    public ExternalApiTimeoutException(String message) {
        super(message);
    }

    public ExternalApiTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
