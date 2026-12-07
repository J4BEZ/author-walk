package com.aivle.bookapp.auth;

import com.aivle.bookapp.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthInterceptorTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef"; // 32바이트 샘플
    private static final Instant NOW = Instant.parse("2026-12-07T03:00:00Z");
    private static final String USER_ID = "gildong1234";

    // 정해진 시각에 멈춘 시계로 만든 JwtProvider
    private static JwtProvider providerAt(String secret, Instant now) {
        return new JwtProvider(new JwtProperties(secret, Duration.ofHours(1)), Clock.fixed(now, ZoneOffset.UTC));
    }

    private final JwtProvider jwtProvider = providerAt(SECRET, NOW);
    private final UserRepository userRepository = mock(UserRepository.class); // DB 없이 회원 존재 여부만 흉내
    private final AuthInterceptor interceptor = new AuthInterceptor(jwtProvider, userRepository);

    // 주어진 Authorization 헤더로 인터셉터를 통과시킨 뒤 기록된 아이디를 꺼냄
    private Object loginUserIdAfter(String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/books");
        if (authorization != null) {
            request.addHeader(HttpHeaders.AUTHORIZATION, authorization);
        }

        boolean passed = interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        assertThat(passed).isTrue(); // 어떤 경우에도 막지 않음
        return request.getAttribute(LoginUserArgumentResolver.LOGIN_USER_ID);
    }


    // 기록되는 경우

    @Test
    void 유효한_토큰이면_회원_아이디를_기록한다() {
        when(userRepository.existsByUserId(USER_ID)).thenReturn(true);

        assertThat(loginUserIdAfter("Bearer " + jwtProvider.issue(USER_ID))).isEqualTo(USER_ID);
    }


    // 기록되지 않는 경우 (요청은 통과)

    @Test
    void 헤더가_없으면_기록하지_않는다() {
        assertThat(loginUserIdAfter(null)).isNull();
    }

    @Test
    void Bearer_형식이_아니면_기록하지_않는다() {
        when(userRepository.existsByUserId(USER_ID)).thenReturn(true);

        assertThat(loginUserIdAfter("Basic " + jwtProvider.issue(USER_ID))).isNull();
    }

    // 서명, 만료 검증 자체는 JwtProviderTest 에서 확인. 여기선 verify 가 빈 값일 때의 처리만 확인
    @Test
    void 유효하지_않은_토큰이면_기록하지_않는다() {
        when(userRepository.existsByUserId(USER_ID)).thenReturn(true);
        String forged = providerAt("fedcba9876543210fedcba9876543210", NOW).issue(USER_ID); // 다른 키로 서명
        String expired = providerAt(SECRET, NOW.minus(Duration.ofHours(2))).issue(USER_ID); // 1시간 전에 만료

        assertThat(loginUserIdAfter("Bearer " + forged)).isNull();
        assertThat(loginUserIdAfter("Bearer " + expired)).isNull();
    }

    @Test
    void 탈퇴한_회원의_토큰이면_기록하지_않는다() {
        when(userRepository.existsByUserId(USER_ID)).thenReturn(false);

        assertThat(loginUserIdAfter("Bearer " + jwtProvider.issue(USER_ID))).isNull();
    }
}
