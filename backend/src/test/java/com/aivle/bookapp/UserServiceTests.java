package com.aivle.bookapp;

import com.aivle.bookapp.auth.AuthTokenManager;
import com.aivle.bookapp.auth.VerifiedSession;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.exception.*;
import com.aivle.bookapp.service.UserService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class UserServiceTests {

    @Autowired
    UserService userService;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    AuthTokenManager authTokenManager;

    @Autowired
    EntityManager entityManager;

    // 공통 테스트 비밀번호
    private static final String PASSWORD = "Password123!";
    private static final String NEW_PASSWORD = "Updated123!";

    // 회원가입
    @Test
    void signupTest() {
        String userId = "newWriter01";

        userService.signup(userId, PASSWORD);

        User saved = userService.findByUserId(userId);

        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getRole()).isEqualTo(User.Role.USER);
        assertThat(saved.getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(saved.getCreatedAt()).isNotNull();

        assertThat(passwordEncoder.matches(
                PASSWORD, saved.getPasswordHash()
        )).isTrue();
    }

    // 중복 회원가입 차단
    @Test
    void duplicateSignupTest() {
        String userId = "newWriter02";

        userService.signup(userId, PASSWORD);

        assertThatThrownBy(() ->
                userService.signup(userId, "Password456!"))
                .isInstanceOf(DuplicateUserIdException.class);
    }

    // 아이디 중복확인
    @Test
    void userIdAvailabilityTest() {
        String userId = "newWriter03";

        assertThat(userService.isUserIdAvailable(userId)).isTrue();

        userService.signup(userId, PASSWORD);

        assertThat(userService.isUserIdAvailable(userId)).isFalse();
    }

    // 로그인 성공
    @Test
    void loginSuccessTest() {
        String userId = "loginWriter01";

        userService.signup(userId, PASSWORD);

        User user = userService.authenticate(userId, PASSWORD);

        assertThat(user.getUserId()).isEqualTo(userId);
        assertThat(user.getRole()).isEqualTo(User.Role.USER);
    }

    // 로그인 성공 시 토큰 발급
    @Test
    void loginTokenTest() {
        String userId = "loginWriter03";

        userService.signup(userId, PASSWORD);

        String token = userService.login(userId, PASSWORD);

        // 발급한 토큰으로 세션을 찾으면 회원 아이디가 나와야 함
        assertThat(authTokenManager.verify(token))
                .map(VerifiedSession::userId)
                .hasValue(userId);
    }

    // 존재하지 않는 회원 로그인 차단
    @Test
    void loginUserNotFoundTest() {
        String userId = "unknownWriter";

        assertThat(userService.isUserIdAvailable(userId)).isTrue();

        assertThatThrownBy(() ->
                userService.login(userId, PASSWORD))
                .isInstanceOf(LoginFailedException.class)
                .hasMessage("아이디 또는 비밀번호가 맞지 않습니다.");
    }

    // 잘못된 비밀번호 로그인 차단
    @Test
    void loginWrongPasswordTest() {
        String userId = "loginWriter02";

        userService.signup(userId, PASSWORD);

        assertThatThrownBy(() ->
                userService.login(userId, "Wrong123!"))
                .isInstanceOf(LoginFailedException.class)
                .hasMessage("아이디 또는 비밀번호가 맞지 않습니다.");
    }

    // 비밀번호 변경
    @Test
    void changePasswordTest() {
        String userId = "passwordUser01";

        userService.signup(userId, PASSWORD);

        User target = userService.findByUserId(userId);

        userService.changePassword(
                target, PASSWORD, NEW_PASSWORD);

        entityManager.flush();
        entityManager.clear();

        User user = userService.findByUserId(userId);

        assertThat(passwordEncoder.matches(
                NEW_PASSWORD, user.getPasswordHash()
        )).isTrue();

        assertThat(passwordEncoder.matches(
                PASSWORD, user.getPasswordHash()
        )).isFalse();
    }

    // 현재 비밀번호 불일치
    @Test
    void changePasswordMismatchTest() {
        String userId = "passwordUser02";

        userService.signup(userId, PASSWORD);

        User user = userService.findByUserId(userId);

        assertThatThrownBy(() ->
                userService.changePassword(
                        user, "Wrong123!", NEW_PASSWORD))
                .isInstanceOf(PasswordMismatchException.class)
                .hasMessage("현재 비밀번호가 일치하지 않습니다.");
    }

    // 현재 로그인한 회원 조회 성공
    @Test
    void getCurrentUserTest() {
        String userId = "currentWriter";

        userService.signup(userId, PASSWORD);

        User user = userService.findAuthenticatedUser(userId);

        assertThat(user.getUserId()).isEqualTo(userId);
        assertThat(user.getRole()).isEqualTo(User.Role.USER);
    }

    // 존재하지 않는 회원 조회
    @Test
    void userNotFoundTest() {
        assertThatThrownBy(() ->
                userService.findByUserId("unknown_user"))
                .isInstanceOf(UserNotFoundException.class);
    }

    // 중복 회원 아이디 검증
    @Test
    void duplicateUserIdTest() {
        assertThatThrownBy(() ->
                userService.validateDuplicateUserId("admin"))
                .isInstanceOf(DuplicateUserIdException.class);
    }
}