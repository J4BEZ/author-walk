package com.aivle.bookapp.utils.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/** 결합 문자를 겹겹이 쌓은 글자(zalgo)를 막는다. 베트남어처럼 2개까지 쓰는 언어는 통과. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Constraint(validatedBy = NoZalgo.Validator.class)
public @interface NoZalgo {

    String message() default "결합 문자가 너무 많이 겹쳐 있습니다";

    /** 한 글자 뒤에 연달아 붙을 수 있는 결합 문자 수 */
    int max() default 2;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<NoZalgo, String> {
        private int max;

        @Override
        public void initialize(NoZalgo ann) {
            this.max = ann.max();
        }

        @Override
        public boolean isValid(String value, ConstraintValidatorContext ctx) {
            if (value == null) return true;                  // null 은 @NotNull 몫
            return !TextRules.hasTooManyMarks(value, max);
        }
    }
}
