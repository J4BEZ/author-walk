package com.aivle.bookapp.auth;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class JwtPropertiesTest {

    // 스프링 전체 대신 JwtProperties 만 등록한 작은 컨텍스트
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Config.class);

    @EnableConfigurationProperties(JwtProperties.class)
    static class Config {
    }

    @Test
    void 단위를_붙인_유효시간을_읽는다() {
        runner.withPropertyValues("app.jwt.secret=abc", "app.jwt.ttl=30m")
                .run(context -> {
                    JwtProperties properties = context.getBean(JwtProperties.class);
                    assertThat(properties.secret()).isEqualTo("abc");
                    assertThat(properties.ttl()).isEqualTo(Duration.ofMinutes(30));
                });
    }

    @Test
    void 단위가_없으면_초로_읽는다() {
        runner.withPropertyValues("app.jwt.ttl=3600")
                .run(context -> assertThat(context.getBean(JwtProperties.class).ttl())
                        .isEqualTo(Duration.ofHours(1)));
    }

    @Test
    void 빈_서명키는_빈_문자열로_읽는다() {
        runner.withPropertyValues("app.jwt.secret=", "app.jwt.ttl=1h")
                .run(context -> assertThat(context.getBean(JwtProperties.class).secret())
                        .isEmpty());
    }
}
