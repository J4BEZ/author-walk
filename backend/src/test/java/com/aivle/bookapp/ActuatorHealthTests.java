package com.aivle.bookapp;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

@SpringBootTest
@AutoConfigureMockMvc
public class ActuatorHealthTests {

    @Autowired
    MockMvc mockMvc;

    @Test
    void 로그인_없이_헬스체크는_UP_을_반환() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/actuator/health"))

                // 상태코드 200 확인
                .andExpect(MockMvcResultMatchers.status().isOk())

                // JSON 응답에서 status 필드가 UP인지 확인
                .andExpect(MockMvcResultMatchers.jsonPath("$.status").value("UP"));
    }


    @Test
    void 공개되면_안되는_엔드포인트는_404() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/actuator/env"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

}
