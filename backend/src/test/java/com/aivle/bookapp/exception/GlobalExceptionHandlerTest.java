package com.aivle.bookapp.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    // 예외만 던지는 테스트용 컨트롤러
    @RestController
    static class ThrowingController {

        @GetMapping("/unauthorized")
        void unauthorized() {
            throw new UnauthorizedException();
        }

        @GetMapping("/login-failed")
        void loginFailed() {
            throw new UnauthorizedException("아이디 또는 비밀번호가 맞지 않습니다.");
        }

        @GetMapping("/forbidden")
        void forbidden() {
            throw new BookAccessDeniedException();
        }
    }

    // 스프링 전체를 띄우지 않고 컨트롤러 + 핸들러만 연결
    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new ThrowingController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();


    // 401

    @Test
    void 인증_실패는_401과_기본_메시지를_반환한다() throws Exception {
        mockMvc.perform(get("/unauthorized"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.message").value("로그인이 필요합니다."))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void 로그인_실패는_401과_전달한_메시지를_반환한다() throws Exception {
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
}
