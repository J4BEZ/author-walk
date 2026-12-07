package com.aivle.bookapp.auth;

import com.aivle.bookapp.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoginUserArgumentResolverTest {

    // @LoginUser 로 받은 아이디를 그대로 응답하는 테스트용 컨트롤러
    @RestController
    static class LoginUserController {

        @GetMapping("/required")
        String required(@LoginUser String userId) {
            return userId;
        }

        @GetMapping("/optional")
        String optional(@LoginUser(required = false) String userId) {
            return userId == null ? "anonymous" : userId;
        }
    }

    // 스프링 전체를 띄우지 않고 컨트롤러 + resolver + 핸들러만 연결
    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new LoginUserController())
            .setCustomArgumentResolvers(new LoginUserArgumentResolver())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    // 필수 (기본값)
    @Test
    void 로그인한_회원_아이디를_매개변수로_받는다() throws Exception {
        // 인터셉터 대신 요청 속성에 아이디를 직접 넣음
        mockMvc.perform(get("/required").requestAttr(LoginUserArgumentResolver.LOGIN_USER_ID, "gildong1234"))
                .andExpect(status().isOk())
                .andExpect(content().string("gildong1234"));
    }

    @Test
    void 로그인_정보가_없으면_401을_반환한다() throws Exception {
        mockMvc.perform(get("/required"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("로그인이 필요합니다."));
    }

    // required = false
    @Test
    void 필수가_아니면_로그인_정보가_없어도_null_로_받는다() throws Exception {
        mockMvc.perform(get("/optional"))
                .andExpect(status().isOk())
                .andExpect(content().string("anonymous"));
    }

    @Test
    void 필수가_아니어도_로그인_정보가_있으면_아이디를_받는다() throws Exception {
        mockMvc.perform(get("/optional").requestAttr(LoginUserArgumentResolver.LOGIN_USER_ID, "gildong1234"))
                .andExpect(status().isOk())
                .andExpect(content().string("gildong1234"));
    }
}
