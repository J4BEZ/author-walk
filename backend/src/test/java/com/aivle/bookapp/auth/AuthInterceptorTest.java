package com.aivle.bookapp.auth;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class AuthInterceptorTest {

    private static final String VALID_TOKEN = "valid-token";
    private static final String USER_ID = "gildong1234";
    private static final String TOKEN_HASH = "a".repeat(64);

    // VALID_TOKEN 만 살아 있는 세션으로 답하는 가짜 (세션 판정 자체는 SessionTokenManagerTest 에서 확인)
    private final AuthTokenManager tokenManager = new AuthTokenManager() {
        @Override
        public Optional<VerifiedSession> verify(String token) {
            return VALID_TOKEN.equals(token)
                    ? Optional.of(new VerifiedSession(USER_ID, TOKEN_HASH))
                    : Optional.empty();
        }

        @Override public String issue(String userId) { throw new UnsupportedOperationException(); }
        @Override public void revoke(String tokenHash) { throw new UnsupportedOperationException(); }
        @Override public void revokeAll(String userId) { throw new UnsupportedOperationException(); }
    };

    private final AuthInterceptor interceptor = new AuthInterceptor(tokenManager);

    // 주어진 Authorization 헤더로 인터셉터를 통과시킨 요청을 반환
    private MockHttpServletRequest requestAfter(String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/books");
        if (authorization != null) {
            request.addHeader(HttpHeaders.AUTHORIZATION, authorization);
        }

        boolean passed = interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        assertThat(passed).isTrue(); // 어떤 경우에도 막지 않음
        return request;
    }

    @Test
    void 살아_있는_세션이면_회원_아이디와_토큰_해시를_기록한다() {
        MockHttpServletRequest request = requestAfter("Bearer " + VALID_TOKEN);

        assertThat(request.getAttribute(LoginUserArgumentResolver.LOGIN_USER_ID)).isEqualTo(USER_ID);
        assertThat(request.getAttribute(LoginTokenArgumentResolver.LOGIN_TOKEN_HASH)).isEqualTo(TOKEN_HASH);
    }

    @Test
    void 헤더가_없거나_Bearer_가_아니거나_세션이_없으면_기록하지_않는다() {
        for (String authorization : new String[]{null, "Basic " + VALID_TOKEN, "Bearer unknown-token"}) {
            MockHttpServletRequest request = requestAfter(authorization);

            assertThat(request.getAttribute(LoginUserArgumentResolver.LOGIN_USER_ID)).isNull();
            assertThat(request.getAttribute(LoginTokenArgumentResolver.LOGIN_TOKEN_HASH)).isNull();
        }
    }
}
