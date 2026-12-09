package com.aivle.bookapp.exception;

/**
 * 외부 AI 기능 접근이 거부되었을 때 던지는 예외
 */
public class AiFeatureAccessDeniedException extends RuntimeException {

    public AiFeatureAccessDeniedException(String message) {
        super(message);
    }
}
