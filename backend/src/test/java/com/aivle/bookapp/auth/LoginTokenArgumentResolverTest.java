package com.aivle.bookapp.auth;

import com.aivle.bookapp.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoginTokenArgumentResolverTest {

    // @LoginToken 으로 받은 해시를 그대로 응답하는 테스트용 컨트롤러
    @RestController
    static class LoginTokenController {

        @PostMapping("/logout")
        String logout(@LoginToken String tokenHash) {
            return tokenHash;
        }
    }

    // 스프링 전체를 띄우지 않고 컨트롤러 + resolver + 핸들러만 연결
    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new LoginTokenController())
            .setCustomArgumentResolvers(new LoginTokenArgumentResolver())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void 이번_요청의_토큰_해시를_매개변수로_받는다() throws Exception {
        // 인터셉터 대신 요청 속성에 해시를 직접 넣음
        mockMvc.perform(post("/logout").requestAttr(LoginTokenArgumentResolver.LOGIN_TOKEN_HASH, "abc123"))
                .andExpect(status().isOk())
                .andExpect(content().string("abc123"));
    }

    @Test
    void 로그인_정보가_없으면_401을_반환한다() throws Exception {
        mockMvc.perform(post("/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("로그인이 필요합니다."));
    }
}
