package com.aivle.bookapp.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;


/**
 * Controller 매개변수에 이번 요청의 토큰 해시를 넣어 달라는 표시입니다.
 * <p>
 * 예) {@code public ResponseEntity<Void> logout(@LoginToken String tokenHash)}
 * <ul>
 *     <li>로그아웃처럼 "이번 요청의 세션 하나" 를 골라야 할 때 씁니다
 *         (한 회원이 기기마다 세션을 가지므로 회원 아이디로는 고를 수 없음)</li>
 *     <li>로그인 정보가 없으면 401 ("로그인이 필요합니다.")</li>
 * </ul>
 */
@Target(ElementType.PARAMETER)      // 매개변수에만 붙일 수 있는 @어노테이션
@Retention(RetentionPolicy.RUNTIME) // 런타임에도 붙어있을 수 있도록
public @interface LoginToken {

}
