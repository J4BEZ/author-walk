package com.aivle.bookapp.exception;

/**
 * 외부 API 호출 시 오류가 발생했을 때 던지는 예외
 */
public class ExternalApiErrorException extends RuntimeException{

    public ExternalApiErrorException(String message) {
        super(message);
    }

    public ExternalApiErrorException(String message, Throwable cause) {
        super(message, cause);
    }
}
