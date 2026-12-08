package com.aivle.bookapp.auth;

import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;


/**
 * 비밀번호를 Argon2id 로 해시하고 확인합니다.
 * <p>
 * 저장 형식은 미프4 서버와 같은 {@code argon2id$m=19456,t=2,p=1$<salt>$<hash>} 입니다.   <br>
 * (salt 는 16진수 문자열을 그대로 UTF-8 바이트로 사용, 해시는 16진수)
 * <p>
 * Spring {@link PasswordEncoder} 로 동작하며, 빈 등록은 {@code PasswordConfig} 에서 합니다.
 * ({@code @Component} 를 함께 붙이면 {@code PasswordEncoder} 빈이 둘이 되어 주입할 때 오류)
 */
public class PasswordHasher implements PasswordEncoder {

    // OWASP 권장 Argon2id 방식
    private static final String METHOD = "argon2id";

    // OWASP 최소 권장 설정 : 메모리 19MiB, 반복 2회, 병렬 1
    private static final int MEMORY_KIB = 19456;
    private static final int ITERATIONS = 2;
    private static final int PARALLELISM = 1;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BYTES = 32;

    // 저장 문자열의 설정 허용 범위 (깨진 값으로 메모리를 과하게 쓰지 않도록)
    private static final int MAX_MEMORY_KIB = 262144; // 256MiB (비밀번호 해시가 상식적인 크기인가?)
    private static final int MAX_ITERATIONS = 10;
    private static final int MAX_PARALLELISM = 4;

    private static final HexFormat HEX = HexFormat.of();
    private final SecureRandom random = new SecureRandom();


    /**
     * 평문 비밀번호를 저장용 문자열로 바꿉니다.
     *
     * @param rawPassword 평문 비밀번호
     * @return {@code argon2id$m=19456,t=2,p=1$<salt>$<hash>}
     */
    @Override
    public String encode(CharSequence rawPassword) {
        if (rawPassword == null) {
            throw new IllegalArgumentException("비밀번호가 없습니다.");
        }
        // 회원마다 다른 salt (16바이트 -> 16진수 32글자)
        byte[] saltBytes = new byte[SALT_BYTES];
        random.nextBytes(saltBytes);
        String salt = HEX.formatHex(saltBytes);
        byte[] hash = derive(rawPassword.toString(), salt, MEMORY_KIB, ITERATIONS, PARALLELISM);


        return METHOD + "$m=" + MEMORY_KIB + ",t=" + ITERATIONS + ",p=" + PARALLELISM
                + "$" + salt + "$" + HEX.formatHex(hash);
    }

    /**
     * 평문 비밀번호가 저장된 해시와 맞는지 확인합니다.
     * <p>
     * 어떤 입력이든 예외 없이 true / false 만 반환합니다. (형식이 깨진 값도 false)
     *
     * @param rawPassword 입력한 평문 비밀번호
     * @param stored      {@link #encode(CharSequence)} 가 만든 저장 문자열
     * @return 맞으면 true
     */
    @Override
    public boolean matches(CharSequence rawPassword, String stored) {
        if (rawPassword == null || stored == null) {
            return false;
        }

        // 방식, 설정, salt, 해시 (끝의 빈 칸도 세도록 -1)
        String[] parts = stored.split("\\$", -1);
        if (parts.length != 4 || !METHOD.equals(parts[0]) || parts[2].isEmpty() || parts[3].isEmpty()) {
            return false;
        }

        try {
            // "m=19456,t=2,p=1" -> 숫자 세 개
            int memory = 0;
            int iterations = 0;
            int parallelism = 0;
            for (String pair : parts[1].split(",")) {
                String[] keyValue = pair.split("=", 2);
                if (keyValue.length != 2) {
                    return false;
                }
                int value = Integer.parseInt(keyValue[1]);
                switch (keyValue[0]) {
                    case "m" -> memory = value;
                    case "t" -> iterations = value;
                    case "p" -> parallelism = value;
                    default -> {
                        return false;
                    }
                }
            }

            // 깨지거나 지나치게 큰 설정은 계산 전에 거절 (메모리 폭주 방지)
            if (memory < 8 * parallelism || memory > MAX_MEMORY_KIB
                    || iterations < 1 || iterations > MAX_ITERATIONS
                    || parallelism < 1 || parallelism > MAX_PARALLELISM) {
                return false;
            }

            byte[] expected = HEX.parseHex(parts[3]);
            byte[] actual = derive(rawPassword.toString(), parts[2], memory, iterations, parallelism);
            return MessageDigest.isEqual(expected, actual); // 걸린 시간으로 힌트를 주지 않는 비교
            // Arrays.equals 는 앞에서부터 쭉 비교하다 다른 바이트를 만나는 순간 멈춤 (타이밍 공격 가능성)

        } catch (IllegalArgumentException e) {
            return false; // 숫자가 아님, 16진수가 아님 등 모두 catch
        }
    }


    /**
     * salt 와 설정으로 비밀번호의 해시 바이트를 계산합니다. ({@code hash}, {@code matches} 공통)
     *
     * @param password    평문 비밀번호 (UTF-8 바이트로 변환)
     * @param salt        16진수 salt 문자열 (풀지 않고 글자 그대로 UTF-8 바이트로 사용)
     * @param memory      사용할 메모리 (KiB, 저장 문자열의 {@code m})
     * @param iterations  반복 횟수 (저장 문자열의 {@code t})
     * @param parallelism 병렬 수 (저장 문자열의 {@code p})
     * @return 32바이트 해시
     */
    private static byte[] derive(String password, String salt, int memory, int iterations, int parallelism) {
        Argon2Parameters params = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)  // Argon v=19 (표준 1.3)
                .withMemoryAsKB(memory)
                .withIterations(iterations)
                .withParallelism(parallelism)
                .withSalt(salt.getBytes(StandardCharsets.UTF_8)) // 미프4 호환 : 16진수 풀지 않고 글자 그대로
                .build();
        Argon2BytesGenerator generator = new Argon2BytesGenerator();
        generator.init(params);
        byte[] out = new byte[HASH_BYTES];
        generator.generateBytes(password.getBytes(StandardCharsets.UTF_8), out);
        return out;
    }

}
