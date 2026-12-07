package com.aivle.bookapp.auth;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordHasherTest {

    // 미프4 서버 (frontend/server/utils/password.js) 가 더미 비밀번호로 만든 해시
    private static final String MP4_HASH = // Test1234!
            "argon2id$m=19456,t=2,p=1$b68eb6f45125d231783221166929d4d4$2eac67c91fbfaaa1bc5ca3e6640c66e1a3f1966bfa4dbcc966bfac1c613b0294";
    private static final String MP4_HASH_KOREAN = // 한글비번1!
            "argon2id$m=19456,t=2,p=1$2fcab6bb89d0f37c24fbddb9d5b45471$960a92d0ff3864b873d8688b0d01aeadf21a7e990bac8a4bf95418b75d9722c1";

    private final PasswordHasher hasher = new PasswordHasher();


    // hash()

    @Test
    void 해시한_비밀번호는_같은_비밀번호로만_확인된다() {
        String stored = hasher.encode("Test1234!");

        assertThat(hasher.matches("Test1234!", stored)).isTrue();
        assertThat(hasher.matches("Test1234?", stored)).isFalse();
    }

    @Test
    void 같은_비밀번호라도_salt_가_달라_해시가_다르다() {
        assertThat(hasher.encode("Test1234!")).isNotEqualTo(hasher.encode("Test1234!"));
    }

    @Test
    void 저장_형식은_미프4와_같다() {
        assertThat(hasher.encode("Test1234!"))
                .matches("argon2id\\$m=19456,t=2,p=1\\$[0-9a-f]{32}\\$[0-9a-f]{64}");
    }

    @Test
    void 비밀번호가_null_이면_해시하지_않는다() {
        assertThatThrownBy(() -> hasher.encode(null)).isInstanceOf(IllegalArgumentException.class);
    }


    // matches() : 미프4 호환

    @Test
    void 미프4_서버가_만든_해시를_확인한다() {
        assertThat(hasher.matches("Test1234!", MP4_HASH)).isTrue();
        assertThat(hasher.matches("Test1234?", MP4_HASH)).isFalse();
        assertThat(hasher.matches("한글비번1!", MP4_HASH_KOREAN)).isTrue();
    }


    // matches() : 깨진 입력

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "abc",
            "argon2i$m=19456,t=2,p=1$aa$bb",        // 다른 방식
            "argon2id$m=19456,t=2$aa$bb",           // p 없음
            "argon2id$m=x,t=2,p=1$aa$bb",           // 숫자 아님
            "argon2id$m=99999999,t=2,p=1$aa$bb",    // 메모리 과다
            "argon2id$m=19456,t=2,p=1$aa$zz",       // 16진수 아님
            "$argon2id$v=19$m=16384,t=2,p=1$HT4csKrNdotSkRUoDPMnIg$ShQUk2YSvwHTlr71VsxD5980Rf3MQkjqiSQ4U52Zx28" // Spring 형식
    })
    void 형식이_깨진_저장값은_예외_없이_거절한다(String stored) {
        assertThat(hasher.matches("Test1234!", stored)).isFalse();
    }

    @Test
    void 올바른_해시_끝에_달러가_더_붙으면_거절한다() {
        assertThat(hasher.matches("Test1234!", MP4_HASH + "$")).isFalse();
    }

    @Test
    void null_입력은_예외_없이_거절한다() {
        assertThat(hasher.matches(null, MP4_HASH)).isFalse();
        assertThat(hasher.matches("Test1234!", null)).isFalse();
    }
}
