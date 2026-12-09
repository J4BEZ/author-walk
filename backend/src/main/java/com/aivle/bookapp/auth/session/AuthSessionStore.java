package com.aivle.bookapp.auth.session;

import java.time.Instant;
import java.util.Optional;

/**
 * 세션을 저장하는 곳
 * <p>
 * 세션 테이블 (Entity, Repository) 을 쓰는 구현으로 연결합니다.
 * {@link SessionTokenManager} 는 이 인터페이스만 알아서, 저장 방식이 바뀌어도 그대로입니다.
 */
public interface AuthSessionStore {

    /** 세션 하나를 저장합니다. */
    void save(String tokenHash, String userId, Instant expiresAt);

    /** 만료 전인 세션의 회원 아이디를 찾습니다. 없거나 만료면 empty */
    Optional<String> findUserId(String tokenHash, Instant now);

    /** 세션 하나를 지웁니다. 없는 세션이면 아무 일도 하지 않습니다. (로그아웃) */
    void delete(String tokenHash);

    /** 그 회원의 세션을 모두 지웁니다. (비밀번호 변경, 탈퇴) */
    void deleteAllByUserId(String userId);

    /** now 이전에 만료된 세션을 지웁니다. (로그인할 때 정리) */
    void deleteExpired(Instant now);
}
