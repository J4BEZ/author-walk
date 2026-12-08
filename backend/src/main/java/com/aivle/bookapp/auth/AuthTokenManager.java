package com.aivle.bookapp.auth;

import java.util.Optional;

/**
 * 로그인 토큰을 발급, 검증, 무효화합니다.
 * <p>
 * Service 는 이 인터페이스만 호출합니다.
 * 토큰 형식이나 세션 저장 방식이 바뀌어도 호출하는 쪽은 그대로입니다.
 */
public interface AuthTokenManager {

    /** 새 세션을 만들고 토큰 원문을 반환합니다. (로그인) */
    String issue(String userId);

    /** 토큰으로 살아 있는 세션을 찾습니다. 없거나 만료면 empty (인터셉터) */
    Optional<VerifiedSession> verify(String token);

    /** 세션 하나를 끊습니다. (로그아웃) */
    void revoke(String tokenHash);

    /** 그 회원의 세션을 모두 끊습니다. (비밀번호 변경, 탈퇴) */
    void revokeAll(String userId);
}
