package com.aivle.bookapp.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    // RestClient 를 Bean 으로 등록하여 외부 API 호출 시 재사용하도록 처리합니다.
    // Bean에 등록되므로 싱글톤으로 관리되어 재사용됩니다!
    @Bean
    public RestClient externalApiRestClient(RestClient.Builder builder) {

        // Spring Boot 가 만들어 둔 빌더 (application.yaml 의 spring.http.clients 타임아웃 적용됨)
        return builder.build();
    }
}
