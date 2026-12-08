package com.aivle.bookapp.config;

import com.aivle.bookapp.auth.PasswordHasher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class PasswordConfig {

    // 미프4 와 data.sql 시드의 해시 형식 (argon2id$m=19456,t=2,p=1$<hex>$<hex>) 을 그대로 읽고 쓰는 인코더
    // (Argon2PasswordEncoder 에서 미프4 db 마이그레이션을 위한 커스텀 PasswordHasher()로 바꿉니다)
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new PasswordHasher();
    }
}