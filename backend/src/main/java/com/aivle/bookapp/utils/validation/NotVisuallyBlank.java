package com.aivle.bookapp.utils.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * 눈에 보이는 글자가 하나라도 있어야 한다.
 * 전각 공백(U+3000), NBSP(U+00A0), 폭 없는 공백(U+200B) 만으로 된 값도 빈 값으로 본다.
 * String.trim() 은 U+0020 이하만 지우므로 이런 값을 비었다고 보지 않는다.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Constraint(validatedBy = NotVisuallyBlank.Validator.class)
public @interface NotVisuallyBlank {

    String message() default "보이는 글자가 없습니다";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<NotVisuallyBlank, String> {
        @Override
        public boolean isValid(String value, ConstraintValidatorContext ctx) {
            if (value == null) return true;
            return !TextRules.isVisuallyBlank(value);
        }
    }
}
