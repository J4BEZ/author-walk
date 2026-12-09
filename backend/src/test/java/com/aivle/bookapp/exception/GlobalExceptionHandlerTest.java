package com.aivle.bookapp.exception;

import jakarta.validation.constraints.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    // 예외만 던지는 테스트용 컨트롤러
    @RestController
    static class ThrowingController {

        @GetMapping("/unauthorized")
        void unauthorized() {
            throw new AuthenticationRequiredException();
        }

        @GetMapping("/login-failed")
        void loginFailed() {
            throw new LoginFailedException();
        }

        @GetMapping("/forbidden")
        void forbidden() {
            throw new BookAccessDeniedException();
        }

        @GetMapping("/password-mismatch")
        void passwordMismatch() {
            throw new PasswordMismatchException();
        }

        @GetMapping("/book-not-found")
        void bookNotFound() {
            throw new BookNotFoundException(1L);
        }

        @GetMapping("/invalid-cover")
        void invalidCover() {
            throw new InvalidCoverImageException("지원하지 않는 표지 이미지 형식입니다.");
        }

        @GetMapping("/prompt-too-long")
        void promptTooLong() {
            throw new PromptLengthExceededException("이미지 생성 프롬프트는 32,000자를 초과할 수 없습니다.");
        }

        // 원본 메시지에 비밀 값이 섞여 있어도 응답에 나가지 않는지 확인용
        @GetMapping("/external-error")
        void externalError() {
            throw new ExternalApiErrorException("OpenAI 응답 오류 : 401 sk-...secret");
        }

        @GetMapping("/external-timeout")
        void externalTimeout() {
            throw new ExternalApiTimeoutException("OpenAI 시간 초과");
        }

        // USER-04 와 같은 모양의 쿼리 값 검증
        @GetMapping("/user-id")
        Map<String, Boolean> userId(
                @RequestParam
                @Pattern(regexp = "[A-Za-z0-9_]{2,15}", message = "아이디는 영문, 숫자, 밑줄로 2~15자여야 합니다.")
                String userId) {
            return Map.of("available", true);
        }
    }

    // 스프링 전체를 띄우지 않고 컨트롤러 + 핸들러만 연결
    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new ThrowingController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    // 400
    @Test
    void 현재_비밀번호가_틀리면_400과_필드_에러를_반환한다() throws Exception {
        mockMvc.perform(get("/password-mismatch"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("현재 비밀번호가 일치하지 않습니다."))
                .andExpect(jsonPath("$.errors.currentPassword").value("현재 비밀번호가 일치하지 않습니다."));
    }

    @Test
    void 쿼리_값_형식이_틀리면_400과_매개변수_에러를_반환한다() throws Exception {
        mockMvc.perform(get("/user-id").param("userId", "a!"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("아이디는 영문, 숫자, 밑줄로 2~15자여야 합니다."))
                .andExpect(jsonPath("$.errors.userId").value("아이디는 영문, 숫자, 밑줄로 2~15자여야 합니다."));
    }

    @Test
    void 표지_이미지가_잘못되면_400과_메시지만_반환한다() throws Exception {
        mockMvc.perform(get("/invalid-cover"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("지원하지 않는 표지 이미지 형식입니다."))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void 표지_프롬프트가_너무_길면_400과_고정_문장만_반환한다() throws Exception {
        mockMvc.perform(get("/prompt-too-long"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("본문이 너무 길어 표지를 생성할 수 없습니다."))
                .andExpect(content().string(not(containsString("프롬프트"))));   // 내부 용어 숨김
    }

    // 401
    @Test
    void 인증이_필요하면_401과_로그인_필요_메시지를_반환한다() throws Exception {
        mockMvc.perform(get("/unauthorized"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.message").value("로그인이 필요합니다."))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void 로그인_실패는_401과_로그인_실패_메시지를_반환한다() throws Exception {
        mockMvc.perform(get("/login-failed"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("아이디 또는 비밀번호가 맞지 않습니다."));
    }


    // 403

    @Test
    void 작품_권한이_없으면_403을_반환한다() throws Exception {
        mockMvc.perform(get("/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("권한이 없습니다."));
    }

    // 404
    @Test
    void 작품이_없으면_404와_메시지를_반환한다() throws Exception {
        mockMvc.perform(get("/book-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("작품을 찾을 수 없습니다. id: 1"));
    }

    @Test
    void 없는_경로면_404와_경로_메시지를_반환한다() throws Exception {
        mockMvc.perform(get("/no-such-path"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("요청 경로를 찾을 수 없습니다."));
    }

    // 502, 504
    @Test
    void 외부_API_오류는_502와_고정_문장만_반환한다() throws Exception {
        mockMvc.perform(get("/external-error"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("외부 API 호출 중 오류가 발생했습니다."))
                .andExpect(content().string(not(containsString("secret"))));    // 원본 메시지 숨김
    }

    @Test
    void 외부_API_시간_초과는_504와_고정_문장을_반환한다() throws Exception {
        mockMvc.perform(get("/external-timeout"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.message").value("외부 API 호출이 지연되어 응답이 없습니다."));
    }
}
