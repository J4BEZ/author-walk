package com.aivle.bookapp.utils.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * 보이지 않는 문자를 막는다.
 * 제어 문자(NUL 등), 폭 없는 공백(U+200B), 글자 방향 바꾸기(U+202E) 등.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Constraint(validatedBy = NoInvisibleChars.Validator.class)
public @interface NoInvisibleChars {

    String message() default "보이지 않는 문자가 들어 있습니다";

    /** 본문처럼 여러 줄 입력이면 true (\n, \r, \t 허용) */
    boolean allowNewlines() default false;

    /** 가족 이모지 같은 묶음 이모지용 U+200D 허용 */
    boolean allowZwj() default true;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<NoInvisibleChars, String> {
        private boolean allowNewlines;
        private boolean allowZwj;

        @Override
        public void initialize(NoInvisibleChars ann) {
            this.allowNewlines = ann.allowNewlines();
            this.allowZwj = ann.allowZwj();
        }

        @Override
        public boolean isValid(String value, ConstraintValidatorContext ctx) {
            if (value == null) return true;
            return !TextRules.hasInvisible(value, allowNewlines, allowZwj);
        }
    }
}
