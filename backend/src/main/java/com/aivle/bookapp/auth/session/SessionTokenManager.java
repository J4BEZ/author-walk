package com.aivle.bookapp.auth.session;

import com.aivle.bookapp.auth.AuthTokenManager;
import com.aivle.bookapp.auth.VerifiedSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;


/**
 * 무작위 토큰과 세션으로 {@link AuthTokenManager} 를 구현합니다.
 * <p>
 * 토큰은 {@link SecureRandom} 32바이트를 Base64URL 로 바꾼 문자열이고, 안에 담긴 정보는 없습니다.
 * 서버에는 토큰의 SHA-256 해시만 저장하고, 누구의 토큰인지는 세션에서 찾습니다.
 * <ul>
 *     <li>해시는 SHA-256 : 요청마다 계산하므로 bcrypt, Argon2 처럼 일부러 느린 해시는 쓰지 않음</li>
 *     <li>만료는 고정 : 요청마다 만료를 늘리지 않음 (매 요청 저장소 쓰기 방지)</li>
 *     <li>만료 세션은 로그인할 때 함께 정리</li>
 * </ul>
 */
@Component
public class SessionTokenManager implements AuthTokenManager {

    // 토큰 원문 길이 (256비트)
    private static final int TOKEN_BYTES = 32;

    // URL, 헤더에 그대로 쓸 수 있는 Base64 (끝의 = 생략)
    private static final Base64.Encoder TOKEN_ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final SecureRandom random = new SecureRandom();
    private final AuthSessionStore store;
    private final Duration ttl;                 // 세션 유효 기간
    private final Clock clock;

    @Autowired // 기본으로 Spring이 이거 사용하도록 AutoWired
    public SessionTokenManager(AuthSessionStore store, SessionProperties properties) {
        this(store, properties, Clock.systemUTC());
    }

    /**
     * 시각을 바꿔 끼울 수 있는 생성자입니다. (테스트에서 만료를 확인할 때 사용)
     *
     * @param store      세션 저장소
     * @param properties 세션 유효 시간
     * @param clock      발급, 검증에 쓸 시계
     */
    SessionTokenManager(AuthSessionStore store, SessionProperties properties, Clock clock) {
        if (properties.ttl() == null ||
            properties.ttl().isNegative() ||
            properties.ttl().isZero()) {
            throw new IllegalStateException("SESSION_TTL 은 0보다 커야 합니다. 현재 값 : " + properties.ttl());
        }
        this.store = store;
        this.ttl = properties.ttl();
        this.clock = clock;
    }

    @Override
    public String issue(String userId) {
        Instant now = clock.instant();
        store.deleteExpired(now); // 만료 세션 정리 (로그인할 때 함께)

        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = TOKEN_ENCODER.encodeToString(bytes);

        store.save(hash(token), userId, now.plus(ttl)); // 원문 대신 해시를 저장
        return token;
    }

    /**
     * 세션이 없거나 만료됐으면 빈 값을 반환합니다.
     * 이유를 나누지 않는 이유 : 응답은 모두 같은 401 이고, 이유를 알려 주면 위조 시도에 힌트가 됨
     */
    @Override
    public Optional<VerifiedSession> verify(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String tokenHash = hash(token);
        return store.findUserId(tokenHash, clock.instant())
                .map(userId -> new VerifiedSession(userId, tokenHash));
    }

    @Override
    public void revoke(String tokenHash) {
        store.delete(tokenHash);
    }

    @Override
    public void revokeAll(String userId) {
        store.deleteAllByUserId(userId);
    }

    /**
     * 토큰을 SHA-256 해시 (소문자 hex 64자) 로 바꿉니다.
     *
     * @param token 토큰 원문
     * @return 해시 문자열
     */
    static String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 을 사용할 수 없습니다.", e); // 모든 JVM 에 있어야 하는 알고리즘
        }
    }
}
