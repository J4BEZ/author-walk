package com.aivle.bookapp.utils.validation;

import com.aivle.bookapp.domain.BookLike;
import com.aivle.bookapp.domain.User;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Annotation;
import java.text.Normalizer;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 검증 어노테이션을 실제 Hibernate Validator 로 실행해 확인합니다.
 * Spring 을 띄우지 않아서 빠르게 끝납니다.
 */
class ValidationRulesTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void 회원_아이디와_필수_권한을_검사한다() {
        User user = new User();
        user.setUserId("reader_1");
        user.setPasswordHash("$argon2id$v=19$m=65536,t=3,p=1$salt$hash");
        assertThat(VALIDATOR.validate(user)).isEmpty();
        user.setUserId("reader\u200B");
        user.setRole(null);
        assertThat(VALIDATOR.validate(user))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("userId", "role");
    }

    @Test
    void 좋아요에는_작품과_회원이_필요하다() {
        assertThat(VALIDATOR.validate(new BookLike(null, null)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("book", "user");
    }

    record TitleRequest(@SafeTitle String title) {}

    record ContentRequest(@NotVisuallyBlank @NoZalgo @NoInvisibleChars(allowNewlines = true) String content) {}

    record PlainRequest(@NotBlank String title) {}

    /** 걸린 규칙 (어노테이션 종류) 만 모아 반환 */
    private static Set<Class<? extends Annotation>> violated(Object request) {
        Set<ConstraintViolation<Object>> violations = VALIDATOR.validate(request);
        return violations.stream()
                .map(v -> v.getConstraintDescriptor().getAnnotation().annotationType())
                .collect(Collectors.toSet());
    }

    // ---- @SafeTitle (한 줄 제목) ----

    @Test
    void 일반_제목은_통과() {
        assertThat(violated(new TitleRequest("클린 코드"))).isEmpty();
    }

    @Test
    void null_은_NotNull() {
        assertThat(violated(new TitleRequest(null))).containsExactly(NotNull.class);
    }

    @Test
    void 빈_문자열과_전각_공백은_NotVisuallyBlank() {
        assertThat(violated(new TitleRequest(""))).containsExactly(NotVisuallyBlank.class);
        assertThat(violated(new TitleRequest("　　"))).containsExactly(NotVisuallyBlank.class);
    }

    @Test
    void 제목은_사용자_인식_문자_백_개까지_허용() {
        assertThat(violated(new TitleRequest("가".repeat(100)))).isEmpty();
        assertThat(violated(new TitleRequest("😀".repeat(100)))).isEmpty();
        assertThat(violated(new TitleRequest("😀".repeat(101)))).containsExactly(Pattern.class);
    }

    @Test
    void 보이지_않는_문자와_줄바꿈은_NoInvisibleChars() {
        assertThat(violated(new TitleRequest("자바​정석"))).containsExactly(NoInvisibleChars.class);
        assertThat(violated(new TitleRequest("report‮fdp.exe"))).containsExactly(NoInvisibleChars.class);
        assertThat(violated(new TitleRequest("첫줄\n둘째줄"))).containsExactly(NoInvisibleChars.class);
    }

    @Test
    void 결합_문자를_겹겹이_쌓으면_NoZalgo() {
        assertThat(violated(new TitleRequest("Z̶͓͒algo"))).containsExactly(NoZalgo.class);
    }

    @Test
    void 여러_규칙에_걸리면_규칙마다_따로_나옴() {
        String longZalgo = "Z̶͓͒".repeat(101);
        assertThat(violated(new TitleRequest(longZalgo))).containsExactlyInAnyOrder(NoZalgo.class, Pattern.class);
    }

    @Test
    void 베트남어와_묶음_이모지는_통과() {
        String vietnameseNfd = Normalizer.normalize("Tiếng Việt", Normalizer.Form.NFD);
        assertThat(violated(new TitleRequest(vietnameseNfd))).isEmpty();
        assertThat(violated(new TitleRequest("👨‍👩‍👧"))).isEmpty();
    }

    // ---- 본문 (여러 줄) ----

    @Test
    void 본문은_줄바꿈_허용_NUL_은_차단() {
        assertThat(violated(new ContentRequest("첫줄\n둘째줄"))).isEmpty();
        assertThat(violated(new ContentRequest("abc\u0000"))).containsExactly(NoInvisibleChars.class);
    }

    @Test
    void SafeTitle_이_아닌_규칙은_null_을_통과시킴() {
        assertThat(violated(new ContentRequest(null))).isEmpty();
    }

    // ---- 기본 @NotBlank 와 비교 ----

    @Test
    void NotBlank_는_전각_공백은_막지만_NBSP_와_폭_없는_공백은_통과() {
        assertThat(violated(new PlainRequest("　"))).containsExactly(NotBlank.class);
        assertThat(violated(new PlainRequest(" "))).isEmpty();
        assertThat(violated(new PlainRequest("​"))).isEmpty();
    }
}
