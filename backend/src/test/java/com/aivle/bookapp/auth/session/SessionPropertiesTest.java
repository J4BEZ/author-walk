package com.aivle.bookapp.auth.session;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class SessionPropertiesTest {

    // 스프링 전체 대신 SessionProperties 만 등록한 작은 컨텍스트
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Config.class);

    @EnableConfigurationProperties(SessionProperties.class)
    static class Config {
    }

    @Test
    void 단위를_붙인_유효시간을_읽는다() {
        runner.withPropertyValues("app.session.ttl=30m")
                .run(context -> assertThat(context.getBean(SessionProperties.class).ttl())
                        .isEqualTo(Duration.ofMinutes(30)));
    }

    @Test
    void 단위가_없으면_초로_읽는다() {
        runner.withPropertyValues("app.session.ttl=3600")
                .run(context -> assertThat(context.getBean(SessionProperties.class).ttl())
                        .isEqualTo(Duration.ofHours(1)));
    }
}
