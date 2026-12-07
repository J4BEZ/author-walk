package com.aivle.bookapp.exception;

/**
 * 인증 실패 (토큰 없음, 만료, 잘못된 토큰, 로그인 실패) 를 나타냅니다. -> 401
 */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException() {
        super("로그인이 필요합니다.");
    }
    public UnauthorizedException(String message) {
        super(message);
    }
}
