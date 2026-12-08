package com.aivle.bookapp.auth;
import com.aivle.bookapp.exception.AuthenticationRequiredException;

import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * {@link LoginToken} 이 붙은 {@code String} 매개변수에 이번 요청의 토큰 해시를 넣습니다. <br>
 * 해시는 인증 인터셉터가 세션을 확인한 뒤 요청 속성 {@link #LOGIN_TOKEN_HASH} 에 담아 둔 값입니다.
 */
public class LoginTokenArgumentResolver implements HandlerMethodArgumentResolver {

    /** 인터셉터가 토큰 해시를 담아 두는 요청 속성 고유 이름 */
    public static final String LOGIN_TOKEN_HASH = "com.aivle.bookapp.auth.loginTokenHash";

    /**
     * 이 resolver 가 맡을 매개변수인지 확인합니다.
     *
     * @param parameter Controller 메서드의 매개변수 하나
     * @return {@code @LoginToken} 이 붙은 {@code String} 이면 true
     */
    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(LoginToken.class)
                && parameter.getParameterType() == String.class;
    }

    /**
     * 요청 속성에서 토큰 해시를 꺼내 매개변수 값으로 넘깁니다.
     *
     * @return 이번 요청의 토큰 해시
     * @throws AuthenticationRequiredException 로그인 정보가 없을 때 (-> 401)
     */
    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        Object tokenHash = webRequest.getAttribute(LOGIN_TOKEN_HASH, RequestAttributes.SCOPE_REQUEST);
        if (tokenHash == null) {
            throw new AuthenticationRequiredException();
        }
        return tokenHash;
    }
}
