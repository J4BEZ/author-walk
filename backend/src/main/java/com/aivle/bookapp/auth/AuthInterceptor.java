package com.aivle.bookapp.auth;

import com.aivle.bookapp.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 요청의 Bearer 토큰을 검증해 로그인한 회원 아이디를 요청 속성에 기록합니다. <br>
 * 요청을 막지는 않습니다. 로그인이 필요한지는 {@link LoginUser} 의 {@code required} 가 정합니다.
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor{

    // 띄어쓰기 까지 포함된 Bearer 접두사
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtProvider jwtProvider;
    private final UserRepository userRepository;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        // 토큰이 없으면 로그인 안 한 요청으로 통과
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return true;
        }

        // token 추출 및 검증
        String token = header.substring(BEARER_PREFIX.length()).trim();
        jwtProvider.verify(token)                                   // 서명, 만료 확인 (실패면 empty)
                .map(TokenClaims::userId)
                .filter(userRepository::existsByUserId)             // 탈퇴한 회원 필터링
                .ifPresent(userId -> request.setAttribute(LoginUserArgumentResolver.LOGIN_USER_ID, userId));
        return true; // 막지 않음 (401 은 resolver 가 판단)
    }

}
