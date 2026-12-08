package com.aivle.bookapp.auth;
import java.time.Instant;

/**
 * 검증을 통과한 토큰에서 꺼낸 레코드
 *
 * @param userId    회원 아이디 ({@code sub})
 * @param jti       토큰 아이디, 로그아웃한 토큰을 구분할 때 사용
 * @param issuedAt  발급 시각 ({@code iat}, 초 단위로 잘림)
 * @param expiresAt 만료 시각 ({@code exp}, 초 단위로 잘림)
 */
public record TokenClaims(String userId, String jti, Instant issuedAt, Instant expiresAt) {

}
