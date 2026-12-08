package com.aivle.bookapp.utils.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.lang.annotation.*;

/**
 * 한 줄 제목용 묶음 규칙. 위에 붙은 어노테이션이 전부 적용된다.
 * 실패하면 걸린 규칙마다 메시지가 따로 나온다.
 * 하나로 합치려면 @ReportAsSingleViolation 을 추가.
 */
@NotNull
@NotVisuallyBlank
@Pattern(regexp = "\\X{0,100}", message = "제목은 100자 이하여야 합니다.")
@NoZalgo
@NoInvisibleChars
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Constraint(validatedBy = {})                 // 자체 검사기 없음, 위 규칙 묶음
public @interface SafeTitle {

    String message() default "제목 형식이 올바르지 않습니다";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
