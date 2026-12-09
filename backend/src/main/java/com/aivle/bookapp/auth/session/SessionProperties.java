package com.aivle.bookapp.auth.session;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;

import java.time.Duration;
import java.time.temporal.ChronoUnit;


/**
 * {@code application.yaml} 의 {@code app.session} 설정을 담은 레코드
 *
 * @param ttl 세션 유효 시간 ({@code 30m}, {@code 1h} 처럼 단위를 붙이고, 단위가 없으면 초)
 */
@ConfigurationProperties(prefix = "app.session")
public record SessionProperties(
        @DurationUnit(ChronoUnit.SECONDS) Duration ttl) {

}
