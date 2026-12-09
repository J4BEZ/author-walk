package com.aivle.bookapp.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 모든 Controller 에서 던진 예외를 {@link ApiErrorResponse} 모양으로 바꿔 응답합니다.
 * <p>
 * 메서드 순서는 동작과 무관합니다. Spring 은 던져진 예외와 타입이 가장 가까운 핸들러를 고르므로,
 * {@code Exception} 핸들러는 다른 핸들러가 받지 못한 예외만 받습니다.
 * 읽기 쉽도록 상태 코드 순 (400 -> 401 -> 403 -> 404 -> 409 -> 429 -> 502 -> 504 -> 그 외) 으로 두었습니다.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ---- 400 ----

    /**
     * {@code @Valid} 검증에 실패한 요청 본문을 400으로 반환합니다.
     * <p>
     * 칸마다 첫 메시지 하나를 {@code errors} 에, 그중 첫 문장을 {@code message} 에 담습니다.
     *
     * @param e {@code @Valid} 가 잡아낸 검증 오류
     * @return 400 과 칸별 에러 ({@code errors})
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidInput(MethodArgumentNotValidException e){

        Map<String, String> errors = new LinkedHashMap<>();

        //.getFieldErrors() 를 통해 에러가 발생한 필드 모두 가져옵니다.
        for (FieldError fieldError: e.getBindingResult().getFieldErrors()){

            // 우선 필드에서 발생한 에러 중 첫 에러만 보여줍니다.
            // (여러 에러가 중첩되어 있을 경우, text-field 아래 메시지를 통해 한 단계씩 고쳐가게 하는 방향입니다.)
            errors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }

        String msg = errors.isEmpty()
                ? "입력값을 확인해 주세요."          // errors Map이 비었을 경우에는 기본 에러 문장
                : errors.values().iterator().next(); // errors Map에 등록된 가장 첫 번째 에러 문장

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.of(msg, errors));

    }

    /**
     * JSON이 깨졌거나 칸 타입이 틀린 경우 400으로 반환합니다. 예) {@code {"title": , "likes": "abc"}}
     *
     * @param e Json으로 파싱할 수 없는 문자열이 들어왔을 때
     * @return 400 과 고정 메시지
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(HttpMessageNotReadableException e){

        // e.getMessage()에는 Jackson이 만든 Java 클래스 이름(com.aivle.bookapp.domain.Book)과
        // 내부 위치가 그대로 들어 있어서 고정 문장을 보냅니다.
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.of("요청 본문을 읽을 수 없습니다. JSON 형식을 확인해 주세요."));
    }

    /**
     * 경로나 쿼리 값의 타입이 잘못되었을 경우 400으로 반환 합니다. (API 명세의 BOOK 02)
     *
     * @param e 경로나 쿼리 값을 선언된 타입으로 바꾸지 못했을 때 (예 : {@code /books/abc})
     * @return 400 과 잘못된 매개변수 이름
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse>  handleTypeMismatch(MethodArgumentTypeMismatchException e){

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)

                // e.getMessage()를 사용하면 Java 타입 이름(java.lang.Long)과
                // 변환 내부 메시지가 그대로 드러나서 보안상 좋지 않아요
                // e.getName()을 통해 매개변수 이름을 대신 보여주도록 합니다.
                .body(ApiErrorResponse.of("잘못된 요청 값입니다: " + e.getName()));
    }

    /**
     * 경로나 쿼리 값의 검증 ({@code @RequestParam @Pattern} 등) 에 실패한 요청을 400으로 반환합니다. (API 명세의 USER-04)
     * <p>
     * {@code @Valid} 요청 본문 검증과 같은 모양으로, 매개변수마다 첫 메시지 하나를 {@code errors} 에 담습니다.
     *
     * @param e 매개변수 검증 오류 (예 : {@code /auth/userIdAvailability?userId=a!})
     * @return 400 과 매개변수별 에러 ({@code errors})
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodValidation(HandlerMethodValidationException e){

        Map<String, String> errors = new LinkedHashMap<>();

        // 검증에 실패한 매개변수마다 (예 : userId)
        for (ParameterValidationResult result : e.getParameterValidationResults()) {
            String name = result.getMethodParameter().getParameterName();

            // 그 매개변수의 첫 에러 메시지만 담기
            for (MessageSourceResolvable error : result.getResolvableErrors()) {
                errors.putIfAbsent(name, error.getDefaultMessage());
            }
        }

        String msg = errors.isEmpty()
                ? "입력값을 확인해 주세요."          // errors Map이 비었을 경우에는 기본 에러 문장
                : errors.values().iterator().next(); // errors Map에 등록된 가장 첫 번째 에러 문장

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.of(msg, errors));
    }

    /**
     * 비밀번호 변경 시 현재 비밀번호가 틀린 경우를 400으로 반환합니다. (API 명세의 USER-05)
     * <p>
     * 프론트가 현재 비밀번호 입력 필드 아래에 보여 줄 수 있도록 {@code errors.currentPassword} 에도 담습니다.
     *
     * @param e 현재 비밀번호가 저장된 비밀번호와 다를 때 발생한 예외
     * @return 400 과 현재 비밀번호 필드 에러 ({@code errors.currentPassword})
     */
    @ExceptionHandler(PasswordMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handlePasswordMismatch(PasswordMismatchException e){

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.of(
                        e.getMessage(),
                        Map.of("currentPassword", e.getMessage())));
    }


    /**
     * 표지 이미지 검증에 실패한 요청을 400으로 반환합니다. (API 명세의 BOOK-03, BOOK-04)
     *
     * @param e 표지 이미지가 비었거나 형식, 용량, 픽셀 수가 허용 범위를 벗어났을 때 발생한 예외
     * @return 400 과 예외 메시지
     */
    @ExceptionHandler(InvalidCoverImageException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidCoverImage(InvalidCoverImageException e){
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.of(e.getMessage()));
    }

    /**
     * 표지 생성 프롬프트가 OpenAI 제한 (32,000자) 을 넘는 요청을 400으로 반환합니다. (API 명세의 BOOK-08)
     *
     * @param e 본문을 담은 표지 생성 프롬프트가 길이 제한을 넘었을 때 발생한 예외
     * @return 400 과 고정 메시지
     */
    @ExceptionHandler(PromptLengthExceededException.class)
    public ResponseEntity<ApiErrorResponse> handlePromptLengthExceeded(PromptLengthExceededException e){

        // 응답에는 사용자용 고정 문장만, 예외 메시지는 서버 로그에 남깁니다. (입력 문제라 스택은 생략)
        log.warn("표지 생성 프롬프트 길이 초과 : {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.of("본문이 너무 길어 표지를 생성할 수 없습니다."));
    }

    // ---- 401 ----
    /**
     * 인증 실패를 401로 반환합니다.
     * <ul>
     *     <li>{@link AuthenticationRequiredException} : 토큰 없음, 만료, 잘못된 토큰, 탈퇴한 회원 -> "로그인이 필요합니다."</li>
     *     <li>{@link LoginFailedException} : 아이디 없음, 비밀번호 틀림 -> "아이디 또는 비밀번호가 맞지 않습니다."</li>
     * </ul>
     *
     * @param e 인증에 실패했을 때 발생한 예외
     * @return 401 과 예외 메시지
     */
    @ExceptionHandler({
        AuthenticationRequiredException.class,
        LoginFailedException.class
    })
    public ResponseEntity<ApiErrorResponse> handleUnauthorized(RuntimeException e){
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)

                // 401 표준 헤더 : 필요한 인증 방식
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(ApiErrorResponse.of(e.getMessage()));
    }


    /**
     * 로그인은 했지만 권한이 없는 요청을 403으로 반환합니다.
     * <ul>
     *     <li>{@link BookAccessDeniedException} : 작품 소유자 또는 관리자가 아님</li>
     *     <li>{@link AiFeatureAccessDeniedException} : AI 기능 사용 권한이 없음</li>
     * </ul>
     *
     * @param e 권한이 없는 요청에서 발생한 예외
     * @return 403 과 예외 메시지
     */
    @ExceptionHandler({
            BookAccessDeniedException.class,
            AiFeatureAccessDeniedException.class
    })
    public ResponseEntity<ApiErrorResponse> handleForbidden(RuntimeException e){
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ApiErrorResponse.of(e.getMessage()));
    }


    // ---- 404 ----

    /**
     * BookNotFoundException 혹은 UserNotFoundException 을 404로 반환합니다.
     *
     * @param e 작품 또는 회원을 찾지 못했을 때 발생한 예외
     * @return 404 와 예외 메시지 (예 : "작품을 찾을 수 없습니다. id: 1")
     */
    @ExceptionHandler({
            BookNotFoundException.class,
            UserNotFoundException.class
    })
    public ResponseEntity<ApiErrorResponse> handleNotFound(RuntimeException e){

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.of(e.getMessage()));
    }

    // ---- 409 ----

    /**
     * DuplicateUserIdException (아이디 중복) 오류를 409로 반환합니다.
     *
     * @param e 중복된 아이디로 회원가입을 시도할 때 발생한 예외
     * @return 409 와 아이디 칸 에러 ({@code errors.userId})
     */
    @ExceptionHandler({
            DuplicateUserIdException.class
    })
    public ResponseEntity<ApiErrorResponse> handleDuplicateUserId(RuntimeException e){

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiErrorResponse.of(
                        e.getMessage(),
                        Map.of("userId", "이미 사용 중인 아이디입니다.")));
    }

    /**
     * 동시 요청으로 중복 검사를 지나친 경우(동시에 같은 id로 회원가입 시도) 발생한 DB 제약을 409 로 반환합니다.
     *
     * @param e DB 제약 (PK, 유니크 등) 위반 예외. 메시지에 SQL 과 제약 이름이 있어 응답에 쓰지 않습니다.
     * @return 409 와 고정 메시지
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataConflict(DataIntegrityViolationException e){

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiErrorResponse.of("요청이 현재 데이터와 충돌합니다."));
    }


    // ---- 429 ----
    /**
     * 사용한도 초과(구독제 제공 사용량 초과 등)시 429로 반환합니다.
     * (자세한 단위는 구현 예정)
     *
     * @param e 사용한도 초과 예외
     * @return 429 와 예외 메시지
     */
    @ExceptionHandler(UsageLimitExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleUsageLimitExceeded(UsageLimitExceededException e){

        return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)
                .body(ApiErrorResponse.of(e.getMessage()));
    }



    // ---- 502 ----
    /**
     * 외부 API 호출 시 오류가 발생했을 때 502로 반환합니다.
     *
     * @param e 외부 API 호출 시 오류가 발생했을 때 발생한 예외
     * @return 502 와 고정 메시지
     */
    @ExceptionHandler(ExternalApiErrorException.class)
    public ResponseEntity<ApiErrorResponse> handleExternalApiError(ExternalApiErrorException e){

        // 응답에는 고정 문장만, 원인은 서버 로그에 남깁니다.
        log.warn("외부 API 호출 실패", e);

        return ResponseEntity
                .status(HttpStatus.BAD_GATEWAY)
                .body(ApiErrorResponse.of("외부 API 호출 중 오류가 발생했습니다."));
    }

    // ---- 504 ----
    /**
     * 외부 API 호출 시 응답이 지연되어 타임아웃이 발생했을 때 504로 반환합니다.
     *
     * @param e 외부 API 호출 시 응답이 지연되어 타임아웃이 발생했을 때 발생한 예외
     * @return 504 와 고정 메시지
     */
    @ExceptionHandler(ExternalApiTimeoutException.class)
    public ResponseEntity<ApiErrorResponse> handleExternalApiTimeout(ExternalApiTimeoutException e){

        // 응답에는 고정 문장만, 원인은 서버 로그에 남깁니다.
        log.warn("외부 API 응답 시간 초과", e);

        return ResponseEntity
                .status(HttpStatus.GATEWAY_TIMEOUT)
                .body(ApiErrorResponse.of("외부 API 호출이 지연되어 응답이 없습니다."));
    }


    // ---- 그 외 ----
    /**
     * 위 핸들러가 받지 못한 나머지 예외를 처리합니다.
     * <p>
     * Spring 이 상태를 정한 예외 (405, 415, 없는 주소 404 등) 는 그 상태 그대로,
     * 그 밖은 500 으로 반환합니다.
     *
     * @param e 처리하지 못한 예외
     * @return Spring 이 정한 상태 또는 500 과 고정 메시지
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception e){

        // 만약 405(method 안 맞음, GET 만 있는 엔드포인트인데 POST 요청 쏴버렸을 때),
        // 415 (Content-Type 틀림),
        // 404 아예 없는 주소
        // 등 Spring이 미리 상태를 정한 예외는 그대로 처리되도록 합니다.
        if(e instanceof ErrorResponse errorResponse){
            HttpStatusCode status = errorResponse.getStatusCode();

            return ResponseEntity
                    .status(status)
                    .headers(errorResponse.getHeaders())    // 405의 경우 Allow 헤더 등
                    .body(status.value() == 404
                        ? ApiErrorResponse.of("요청 경로를 찾을 수 없습니다.")    // 등록되지 않은 경로 기본 문구
                        : ApiErrorResponse.of("요청을 처리할 수 없습니다.")
                    );
        }

        // Slf4j 를 통해 서버 콘솔에서 확인할 수 있는 로그로 띄웁니다.
        log.error("처리하지 못한 예외", e);

        // Spring에서 자동으로 붙여주는 trace가 응답으로 반환되지 않도록 막습니다.
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR) // 500
                .body(ApiErrorResponse.of("서버 오류가 발생했습니다."));
    }

}
