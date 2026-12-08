package com.aivle.bookapp.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;

import java.time.Duration;
import java.time.temporal.ChronoUnit;


/**
 * {@code application.yaml} 의 {@code app.jwt} 설정을 담은 레코드
 *
 * @param secret 토큰 서명 키 (비어 있으면 빈 문자열)
 * @param ttl    토큰 유효 시간 ({@code 30m}, {@code 1h} 처럼 단위를 붙이고, 단위가 없으면 초)
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret,
        @DurationUnit(ChronoUnit.SECONDS) Duration ttl) {

}