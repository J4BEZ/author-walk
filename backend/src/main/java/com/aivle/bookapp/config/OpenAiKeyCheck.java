package com.aivle.bookapp.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 서버 시작 시 {@code OPENAI_API_KEY} 설정 여부를 확인합니다.
 * <p>
 * 키가 없어도 서버는 실행되며 (로그인, 작품 기능은 정상), 경고 로그만 남깁니다.
 * 키 값은 보관하지 않고 설정 여부만 기억합니다.
 */
@Slf4j
@Component
public class OpenAiKeyCheck {

    private final boolean configured;

    public OpenAiKeyCheck(@Value("${app.openai.api-key:}") String apiKey) {
        this.configured = !apiKey.isBlank();
    }

    /**
     * 서버가 요청을 받을 준비를 마친 뒤 경고를 남깁니다. (시작 로그 사이에 묻히지 않도록)
     */
    @EventListener(ApplicationReadyEvent.class)
    public void warnIfMissing() {
        if (!configured) {
            log.warn("OPENAI_API_KEY 가 설정되지 않았습니다. AI 요약, 표지 생성 요청은 실패합니다.");
        }
    }
}
