package com.aivle.bookapp.auth;
import com.aivle.bookapp.exception.AuthenticationRequiredException;

import org.springframework.core.MethodParameter;                              // Controller 메서드의 매개변수 하나에 대한 정보(타입, 어노테이션 등)
import org.springframework.web.bind.support.WebDataBinderFactory;             // 요청 값을 객체로 바꾸는 바인더 공장 (시그니처 때문에 받기만 함)
import org.springframework.web.context.request.NativeWebRequest;              // 지금 들어온 HTTP 요청 (요청 속성을 꺼낼 때 사용)
import org.springframework.web.context.request.RequestAttributes;             // 요청 속성의 범위 상수 (SCOPE_REQUEST : 이번 요청 하나)
import org.springframework.web.method.support.HandlerMethodArgumentResolver;  // Controller가 매개변수 값을 채우는 interface
import org.springframework.web.method.support.ModelAndViewContainer;          // 화면용 모델, 뷰 이름을 담는 통 (시그니처 때문에 받기만 함)

/**
 * {@link LoginUser} 가 붙은 {@code String} 매개변수에 로그인한 회원 아이디를 넣습니다. <br>
 * 아이디는 인증 인터셉터가 토큰을 검증한 뒤 요청 속성 {@link #LOGIN_USER_ID} 에 담아 둔 값입니다.
 */
public class LoginUserArgumentResolver implements HandlerMethodArgumentResolver{

    /** 인터셉터가 회원 아이디를 담아 두는 요청 속성 고유 이름 */
    public static final String LOGIN_USER_ID = "com.aivle.bookapp.auth.loginUserId";
    
    /**
     * 이 resolver 가 맡을 매개변수인지 확인합니다.
     *
     * @param parameter Controller 메서드의 매개변수 하나
     * @return {@code @LoginUser} 가 붙은 {@code String} 이면 true
     */
    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(LoginUser.class)    // @LoginUser 가 붙어 있고
                && parameter.getParameterType() == String.class;    // 타입이 String 일 때만 맡음 (다른 타입이면 Spring 이 다른 방법을 찾음)
    }

    /**
     * 요청 속성에서 회원 아이디를 꺼내 매개변수 값으로 넘깁니다.
     *
     * @return 로그인한 회원 아이디, {@code required = false} 이고 로그인 정보가 없으면 null
     * @throws AuthenticationRequiredException 로그인이 필요한데 로그인 정보가 없을 때 (-> 401)
     */
    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        // 인터셉터가 토큰 검증 후 이번 요청에 적어 둔 회원 아이디 (토큰이 없거나 공개 경로면 null)
        Object userId = webRequest.getAttribute(LOGIN_USER_ID, RequestAttributes.SCOPE_REQUEST);

        // supportsParameter 에서 확인했으므로 항상 있음 (IDE 경고 방지용 null 확인)
        LoginUser loginUser = parameter.getParameterAnnotation(LoginUser.class);
        boolean required = loginUser == null || loginUser.required();

        // 로그인이 꼭 필요한 매개변수인데 아이디가 없으면 401 에러 throw
        if (userId == null && required) {
            throw new AuthenticationRequiredException();
        }

        // 아이디, 또는 required = false 일 때의 null 을 매개변수 값으로 넘김
        return userId;
    }
}
