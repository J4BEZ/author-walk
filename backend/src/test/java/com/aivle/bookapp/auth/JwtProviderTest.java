package com.aivle.bookapp.auth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtProviderTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef"; // 32바이트 샘플
    private static final Instant NOW = Instant.parse("2026-12-07T03:00:00Z"); // 밀리초 없이 (iat 는 초 단위)
    private static final String FORGED_PAYLOAD = "{\"sub\":\"admin\",\"jti\":\"x\",\"iat\":1,\"exp\":9999999999}";

    // 정해진 시각에 멈춘 시계로 만든 JwtProvider
    private static JwtProvider providerAt(String secret, Instant now) {
        return new JwtProvider(new JwtProperties(secret, Duration.ofHours(1)), Clock.fixed(now, ZoneOffset.UTC));
    }

    // 토큰 조각 형식 (패딩 없는 base64url)
    private static String base64Url(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }


    // 생성자 : 서명 키와 유효 시간

    @Test
    void 서명_키가_32바이트보다_짧으면_시작하지_않는다() {
        assertThatThrownBy(() -> providerAt("0123456789abcdef0123456789abcde", NOW)) // 31바이트
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32바이트");
    }

    @Test
    void 서명_키가_비어_있으면_임시_키로_동작한다() {
        JwtProvider provider = providerAt("", NOW);
        String token = provider.issue("gildong1234");

        assertThat(provider.verify(token)).isPresent();
        assertThat(providerAt("", NOW).verify(token)).isEmpty(); // 새로 시작하면 다른 임시 키
    }

    @Test
    void 유효_시간이_0_이하이면_시작하지_않는다() {
        assertThatThrownBy(() -> new JwtProvider(new JwtProperties(SECRET, Duration.ZERO), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
    }


    // issue() : 발급

    @Test
    void 발급한_토큰에는_아이디와_시각이_담긴다() throws Exception {
        SignedJWT jwt = SignedJWT.parse(providerAt(SECRET, NOW).issue("gildong1234"));
        JWTClaimsSet claims = jwt.getJWTClaimsSet();

        assertThat(jwt.getHeader().getAlgorithm()).isEqualTo(JWSAlgorithm.HS256);
        assertThat(jwt.verify(new MACVerifier(SECRET.getBytes(StandardCharsets.UTF_8)))).isTrue();
        assertThat(claims.getSubject()).isEqualTo("gildong1234");
        assertThat(claims.getJWTID()).hasSize(36); // UUID
        assertThat(claims.getIssueTime().toInstant()).isEqualTo(NOW);
        assertThat(claims.getExpirationTime().toInstant()).isEqualTo(NOW.plus(Duration.ofHours(1)));
    }

    @Test
    void 토큰마다_jti_가_다르다() throws Exception {
        JwtProvider provider = providerAt(SECRET, NOW);

        String first = SignedJWT.parse(provider.issue("gildong1234")).getJWTClaimsSet().getJWTID();
        String second = SignedJWT.parse(provider.issue("gildong1234")).getJWTClaimsSet().getJWTID();

        assertThat(first).isNotEqualTo(second);
    }


    // verify() : 검증

    @Test
    void 발급한_토큰을_검증하면_아이디와_토큰_정보를_꺼낸다() {
        JwtProvider provider = providerAt(SECRET, NOW);

        TokenClaims claims = provider.verify(provider.issue("gildong1234")).orElseThrow();

        assertThat(claims.userId()).isEqualTo("gildong1234");
        assertThat(claims.jti()).hasSize(36);
        assertThat(claims.issuedAt()).isEqualTo(NOW);
        assertThat(claims.expiresAt()).isEqualTo(NOW.plus(Duration.ofHours(1)));
    }

    @Test
    void 만료_시각이_지난_토큰은_거절한다() {
        String token = providerAt(SECRET, NOW).issue("gildong1234");

        // 만료 1초 전은 통과, 만료 시각부터는 거절
        assertThat(providerAt(SECRET, NOW.plusSeconds(3599)).verify(token)).isPresent();
        // assertThat(providerAt(SECRET, NOW.plusSeconds(3600)).verify(token)).isPresent(); // 오류발생확인
        assertThat(providerAt(SECRET, NOW.plusSeconds(3600)).verify(token)).isEmpty();
    }

    @Test
    void 다른_키로_서명한_토큰은_거절한다() {
        String token = providerAt("ffffffffffffffffffffffffffffffff", NOW).issue("gildong1234");

        assertThat(providerAt(SECRET, NOW).verify(token)).isEmpty();
    }

    @Test
    void 본문을_바꾼_토큰은_거절한다() {
        String[] parts = providerAt(SECRET, NOW).issue("gildong1234").split("\\.");

        // 헤더와 서명은 그대로, 본문만 admin 으로 교체
        String forged = parts[0] + "." + base64Url(FORGED_PAYLOAD) + "." + parts[2];

        assertThat(providerAt(SECRET, NOW).verify(forged)).isEmpty();
    }

    @Test
    void 서명이_없는_alg_none_토큰은_거절한다() {
        String unsigned = base64Url("{\"alg\":\"none\"}") + "." + base64Url(FORGED_PAYLOAD) + ".";

        assertThat(providerAt(SECRET, NOW).verify(unsigned)).isEmpty();
    }

    @Test
    void HS256_이_아닌_알고리즘은_같은_키로_서명해도_거절한다() throws Exception {
        String secret64 = SECRET + SECRET; // HS512 는 64바이트 키 필요
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("gildong1234")
                .jwtID("x")
                .issueTime(Date.from(NOW))
                .expirationTime(Date.from(NOW.plusSeconds(60)))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS512), claims);
        jwt.sign(new MACSigner(secret64.getBytes(StandardCharsets.UTF_8)));

        assertThat(providerAt(secret64, NOW).verify(jwt.serialize())).isEmpty();
    }

    @Test
    void 토큰_형식이_아니면_거절한다() {
        JwtProvider provider = providerAt(SECRET, NOW);

        assertThat(provider.verify(null)).isEmpty();
        assertThat(provider.verify("")).isEmpty();
        assertThat(provider.verify("abc")).isEmpty();
        assertThat(provider.verify("a.b.c")).isEmpty();
    }
}
