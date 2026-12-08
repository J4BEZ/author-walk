package com.aivle.bookapp.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 요청의 Bearer 토큰으로 세션을 찾아 회원 아이디와 토큰 해시를 요청 속성에 기록합니다. <br>
 * 요청을 막지는 않습니다. 로그인이 필요한지는 {@link LoginUser}, {@link LoginToken} 이 정합니다.
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor{

    // 띄어쓰기 까지 포함된 Bearer 접두사
    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthTokenManager authTokenManager;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        // 토큰이 없으면 로그인 안 한 요청으로 통과
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return true;
        }

        // token 추출 및 세션 확인 (없거나 만료면 empty, 탈퇴 회원은 세션이 지워져 여기서 걸림)
        String token = header.substring(BEARER_PREFIX.length()).trim();
        authTokenManager.verify(token).ifPresent(session -> {
            request.setAttribute(LoginUserArgumentResolver.LOGIN_USER_ID, session.userId());
            request.setAttribute(LoginTokenArgumentResolver.LOGIN_TOKEN_HASH, session.tokenHash()); // 로그아웃용
        });
        return true; // 막지 않음 (401 은 resolver 가 판단)
    }

}
