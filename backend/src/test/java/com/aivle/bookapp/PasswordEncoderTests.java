package com.aivle.bookapp;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class PasswordEncoderTests {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void passwordHashTest() {
        String password = "Password123!";

        String hash = passwordEncoder.encode(password);

        assertThat(hash).isNotEqualTo(password);
        assertThat(passwordEncoder.matches(password, hash)).isTrue();
        assertThat(passwordEncoder.matches("Wrong123!", hash)).isFalse();

        System.out.println("원본 비밀번호: " + password);
        System.out.println("해시 결과: " + hash);
        System.out.println("올바른 비밀번호 검증: "
                + passwordEncoder.matches(password, hash));
        System.out.println("잘못된 비밀번호 검증: "
                + passwordEncoder.matches("Wrong123!", hash));
    }

    @Test
    void randomSaltTest() {
        String password = "Password123!";

        String hash1 = passwordEncoder.encode(password);
        String hash2 = passwordEncoder.encode(password);

        assertThat(hash1).isNotEqualTo(hash2);
        assertThat(passwordEncoder.matches(password, hash1)).isTrue();
        assertThat(passwordEncoder.matches(password, hash2)).isTrue();

        System.out.println("첫 번째 해시: " + hash1);
        System.out.println("두 번째 해시: " + hash2);
        System.out.println("해시 동일 여부: " + hash1.equals(hash2));
    }
}