package com.aivle.bookapp.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;


/**
 * Controller 매개변수에 로그인한 회원 아이디를 넣어 달라는 표시입니다.
 * <p>
 * 예) {@code public MeResponse me(@LoginUser String userId)}
 * <ul>
 *     <li>기본 : 로그인 정보가 없으면 401 ("로그인이 필요합니다.")</li>
 *     <li>{@code @LoginUser(required = false)} : 없으면 {@code null} (목록 조회의 {@code liked} 처럼 로그인이 선택인 곳)</li>
 * </ul>
 */
@Target(ElementType.PARAMETER)      // 매개변수에만 붙일 수 있는 @어노테이션
@Retention(RetentionPolicy.RUNTIME) // 런타임에도 붙어있을 수 있도록
public @interface LoginUser {
    /** 로그인이 꼭 필요한지 여부 속성 (기본 true) */
    boolean required() default true;
}
