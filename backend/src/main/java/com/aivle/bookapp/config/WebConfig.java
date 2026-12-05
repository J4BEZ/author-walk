package com.aivle.bookapp.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

import java.nio.file.Path;

@Slf4j
@Configuration
public class WebConfig implements WebMvcConfigurer { // Spring MVC 설정 변경 인터페이스

    // 허가된 Origin 목록
    private final String[] allowedOrigins;

    // 표지 이미지를 저장할 폴더 (절대 경로)
    private final Path coversDir;


    /**
     * {@code backend/src/main/resources/application.yaml} 에서 적어놨던 {@code app.cors.allowed-origins} 를 읽어옵니다.
     * <p>
     * {@code "주소1,주소2"} 와 같이 쉼표로 입력된 문자열을 Spring이 알아서 배열로 넣어줍니다.
     * <p>
     * 왜 여기는 Lombok의 {@code @RequiredArgsConstructor} 를 안쓰는가? ->
     * lombok이 만드는 생성자 매개변수는 {@code @Value}가 복사되지 않아서 Spring이 String[] 타입 Bean을 찾지 못하여 서버 시작이 실패
     *
     * @param allowedOrigins 허가된 Origin 목록 (주소 또는 {@code https://author-walk-*-팀이름.vercel.app} 같은 패턴)
     */
    public WebConfig(@Value("${app.cors.allowed-origins}") String[] allowedOrigins,
                     @Value("${app.covers.dir}") Path coversDir) {
        this.allowedOrigins = allowedOrigins;
        this.coversDir = coversDir.toAbsolutePath().normalize(); // 실행 위치 기준으로 절대 경로 보관

        log.info("표지 폴더: {}", this.coversDir);
    }


    @Override
    public void addCorsMappings(CorsRegistry registry) {

        // 어떤 경로에 CORS를 적용할 것인가? -> /** : 모든 엔드포인트 경로에 적용
        registry.addMapping("/**")

                // 어떤 주소패턴을 허용할 것인가? -> 생성자에서 초기화 해주었던 allowedOrigins 주소들
                .allowedOriginPatterns(allowedOrigins)

                // 어떤 method 를 허용할 것인가? -> GET ~ DELETE,
                // 그리고 PATCH, DELETE, JSON 요청 전에 문 두드리는 용도인 OPTIONS,
                // HEAD를 추가합니다.
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS", "HEAD")

                // 프론트가 보내는 요청헤더 모두 허용 (Content-Type, Authorization 등)
                .allowedHeaders("*")

                // 브라우저가 해당 정보를 1시간 동안 기억해서 같은 요청에는
                // 다시 검토요청(OPTIONS)을 보내지 않게 합니다.
                .maxAge(3600);
    }



}
