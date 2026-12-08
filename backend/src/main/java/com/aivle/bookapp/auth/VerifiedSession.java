package com.aivle.bookapp.auth;

/**
 * 검증을 통과한 세션의 값 ({@link AuthTokenManager#verify} 의 결과)
 * <p>
 * 세션 테이블 엔티티 ({@code domain.LoginSession}) 와 달리 저장하지 않고, 요청 하나 동안만 씁니다.
 *
 * @param userId    회원 아이디
 * @param tokenHash 토큰의 SHA-256 해시 (hex 64자), 로그아웃할 때 이 세션 하나를 고르는 키
 */
public record VerifiedSession(String userId, String tokenHash) {

}
