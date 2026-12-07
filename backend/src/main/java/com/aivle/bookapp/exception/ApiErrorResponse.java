package com.aivle.bookapp.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

/*
 * Record란 무엇인가?
 *
 * 값을 담아 옮기기만 하는, 바뀌지 않는 클래스를 짧게 쓰는 문법 (Java 16+)
 * 괄호 안에 적은 필드로 아래를 자동 생성
 *   - private final 필드 (setter 없음 -> 만든 뒤 못 바꿈)
 *   - 모든 필드를 받는 public 생성자 (private 불가)
 *   - 필드이름의 접근자 예) message(), errors() (get 없이 필드 이름 그대로, Jackson 도 인식)
 *   - equals / hashCode / toString (필드 값이 같으면 같은 객체)
 * 클래스는 final 이라 상속 불가 -> JPA Entity (프록시가 상속 필요) 에는 못 씀, DTO 에 적합
 */

/**
 * 모든 에러 응답이 따르는 공통 JSON 모양입니다.
 * <p>
 * {@code GlobalExceptionHandler} 가 예외를 이 모양으로 바꿔 응답합니다.
 * <p>
 * {@code errors} 가 null 이면 {@code @JsonInclude(NON_NULL)} 로 응답에서 빠집니다.
 * <ul>
 *     <li>401 : {@code {"message": "로그인이 필요합니다."}}</li>
 *     <li>404 : {@code {}}</li>
 *     <li>400 입력 검증 : {@code {"message": "입력값을 확인해 주세요.", "errors": {"title": "작품 제목을 입력해주세요"}}}</li>
 * </ul>
 *
 * @param message 화면에 보여 줄 수 있는 에러 설명
 * @param errors  필드 이름 -> 그 필드의 에러 메시지 하나 (예 : {@code userId -> "이미 사용 중인 아이디입니다."}), 없으면 null
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(String message, Map<String, String> errors){

    /**
     * 모든 필드가 빠진 빈 응답 {@code {}}을 반환합니다. (404)
     *
     * @return {@code {}} 빈 응답
     */
    public static ApiErrorResponse empty(){return new ApiErrorResponse(null, null);}

    /**
     * 필드별 에러 없이 메시지만 담습니다. (401, 403, 500 등)
     *
     * @param message 에러 설명
     * @return {@code errors} 가 빠진 응답
     */
    public static ApiErrorResponse of(String message){
        return new ApiErrorResponse(message, null);
    }


    /**
     * 메시지와 필드별 에러를 함께 담습니다. (400 입력 검증 실패)
     *
     * @param message 에러 전체 설명
     * @param errors  필드 이름 -> 에러 메시지 하나 (예 {@code {"userId" : "이미 사용 중인 아이디입니다."}})
     * @return {@code errors} 가 포함된 응답
     */
    public static ApiErrorResponse of(String message, Map<String, String> errors){
        return new ApiErrorResponse(message, errors);
    }
}
