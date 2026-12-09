package com.aivle.bookapp.exception;

/**
 * 표지 이미지 (Data URL) 가 비었거나 형식, 용량, 픽셀 수가 허용 범위를 벗어났을 때 발생합니다.
 */
public class InvalidCoverImageException extends IllegalArgumentException{

    public InvalidCoverImageException(String message) {
        super(message);
    }

    public InvalidCoverImageException(String message, Throwable cause) {
        super(message, cause);
    }
}
