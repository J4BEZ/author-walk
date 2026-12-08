package com.aivle.bookapp.auth;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;


/**
 * 로그인 토큰 (JWT) 을 발급하고 검증합니다.
 * <p>
 * 알고리즘은 HS256 하나만 허용하고, 토큰에는 회원 아이디 ({@code sub}), 토큰 아이디 ({@code jti}),
 * 발급 시각 ({@code iat}), 만료 시각 ({@code exp}) 만 담습니다.
 * 권한 (role) 은 토큰에 넣지 않고 요청마다 DB 에서 읽습니다. (권한이 바뀌면 바로 반영)
 */
@Slf4j
@Component
public class JwtProvider {

    // jwt 알고리즘은 hs256으로 고정
    private static final JWSAlgorithm ALGORITHM = JWSAlgorithm.HS256;

    // JWT secret 키 최소 바이트 기준
    private static final int MIN_SECRET_BYTES = 32;

    private final MACSigner signer;             // 서명 Signer
    private final MACVerifier verifier;         // 서명 검증
    private final Duration ttl;                 // jwt 유효 기간
    private final Clock clock;

    @Autowired // 기본으로 Spring이 이거 사용하도록 AutoWired
    public JwtProvider(JwtProperties properties){
        this(properties, Clock.systemUTC());
    }

    /**
     * 시각을 바꿔 끼울 수 있는 생성자입니다. (테스트에서 만료를 확인할 때 사용)
     *
     * @param properties 서명 키와 유효 시간
     * @param clock      발급·검증에 쓸 시계
     */
    JwtProvider(JwtProperties properties, Clock clock) {  // 다른 코드에서 시간 변경을 하지 못하도록 default-접근제어자 사용
        byte[] secret = loadSecret(properties.secret());
        try {
            this.signer = new MACSigner(secret);
            this.verifier = new MACVerifier(secret);
        } catch (JOSEException e) {
            throw new IllegalStateException("JWT 서명 키를 만들 수 없습니다.", e);
        }
        if (properties.ttl() == null ||
            properties.ttl().isNegative() ||
            properties.ttl().isZero()) {
            throw new IllegalStateException("JWT_TTL 은 0보다 커야 합니다. 현재 값 : " + properties.ttl());
        }
        this.ttl = properties.ttl();
        this.clock = clock;
    }

    /**
     * 회원 아이디로 새 토큰을 발급합니다.
     *
     * @param userId 회원 아이디 ({@code sub} 에 담김)
     * @return 서명된 토큰 문자열
     */
    public String issue(String userId) {
        Instant now = clock.instant();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(userId)                            // sub : 누가
                .jwtID(UUID.randomUUID().toString())        // jti : 토큰마다 다른 아이디 (UUID로 생성)
                .issueTime(Date.from(now))                  // iat : 발급 시간
                .expirationTime(Date.from(now.plus(ttl)))   // exp : 만료 기한
                .build();

        SignedJWT jwt = new SignedJWT(new JWSHeader(ALGORITHM), claims);
        try {
            jwt.sign(signer);
        } catch (JOSEException e) {
            throw new IllegalStateException("JWT 서명에 실패했습니다.", e);
        }
        return jwt.serialize(); // 헤더.본문.서명
    }


    /**
     * 토큰을 검증하고 담긴 값을 꺼냅니다.
     * <p>
     * 형식, 알고리즘, 서명, 만료 중 하나라도 맞지 않으면 빈 값을 반환합니다.
     * 이유를 나누지 않는 이유 : 응답은 모두 같은 401 이고, 이유를 알려 주면 위조 시도에 힌트가 됨
     *
     * @param token {@code Authorization: Bearer} 뒤의 문자열
     * @return 검증된 토큰 값, 실패하면 {@link Optional#empty()}
     */
    public Optional<TokenClaims> verify(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }

        try {
            SignedJWT jwt = SignedJWT.parse(token); // alg: none 토큰은 여기서 ParseException

            // 공격자가 헤더에 다른 알고리즘(예:HS512 등)을 넣고 통과 시키지 못하도록
            if (!ALGORITHM.equals(jwt.getHeader().getAlgorithm())) {
                return Optional.empty(); // HS256 외 알고리즘 거절
            }
            if (!jwt.verify(verifier)) {
                return Optional.empty(); // 서명 불일치 (본문 변조, 다른 키)
            }

            // nimbus 는 서명만 확인하고 만료는 보지 않으므로 직접 확인
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date exp = claims.getExpirationTime();
            Date iat = claims.getIssueTime();
            if (exp == null || iat == null ||
                !clock.instant().isBefore(exp.toInstant())) {
                return Optional.empty();
            }
            if (claims.getSubject() == null || claims.getJWTID() == null) {
                return Optional.empty();
            }

            return Optional.of(new TokenClaims(
                    claims.getSubject(),
                    claims.getJWTID(),
                    iat.toInstant(),
                    exp.toInstant()
                    )
            );

            // 멀티 캐치 (올바른 jwt 형식이 아니거나 alg:none일 때) 또는 (jwt.verify() 시 문제가 생겼을 때)
        } catch (ParseException | JOSEException e) {
            return Optional.empty(); // 형식이 깨진 토큰
        }
    }




    /**
     * 설정 값을 서명 키 바이트로 변경 (비어 있으면 임시 키 발급, 짧을 경우 시작 실패)
     *
     * @param configured JWT_SECRET 값
     * @return 서명 키 바이트
     */
    private static byte[] loadSecret(String configured) {
        if (configured == null || configured.isBlank()) {
            log.warn("JWT_SECRET 이 없어 임시 서명 키를 만듭니다. 서버를 재시작하면 다시 로그인해야 합니다.");
            byte[] random = new byte[MIN_SECRET_BYTES];
            new SecureRandom().nextBytes(random);
            return random;
        }
        byte[] secret = configured.getBytes(StandardCharsets.UTF_8);
        if (secret.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET 은 " + MIN_SECRET_BYTES + "바이트 이상이어야 합니다. 현재 " + secret.length + "바이트");
        }
        return secret;
    }




}
