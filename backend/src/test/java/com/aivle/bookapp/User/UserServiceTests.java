package com.aivle.bookapp.User;

import com.aivle.bookapp.auth.AuthTokenManager;
import com.aivle.bookapp.auth.VerifiedSession;
import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.exception.*;
import com.aivle.bookapp.service.BookLikeService;
import com.aivle.bookapp.service.BookService;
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

    @Autowired
    BookService bookService;

    @Autowired
    BookLikeService bookLikeService;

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

    // 회원 탈퇴 및 관련 데이터 삭제
    @Test
    void withdrawTest() {
        String userId = "withdrawUser";

        userService.signup(userId, PASSWORD);

        // 탈퇴할 회원의 작품 생성
        Book book = new Book();
        book.setTitle("회원 탈퇴 테스트 작품");
        book.setAuthor("테스트 작가");
        book.setContent("테스트 본문");

        var saved = bookService.create(book, userId);
        Long bookId = saved.getId();

        // 관리자가 탈퇴할 회원의 작품에 좋아요 등록
        bookLikeService.toggleLike(bookId, "admin");

        // 탈퇴할 회원이 다른 회원의 작품에 좋아요 등록
        bookLikeService.toggleLike(1L, userId);

        // 회원 탈퇴
        User user = userService.findByUserId(userId);
        userService.withdraw(user);

        entityManager.flush();
        entityManager.clear();

        // 회원 삭제 확인
        assertThat(userService.isUserIdAvailable(userId))
                .isTrue();

        // 소유 작품 삭제 확인
        assertThatThrownBy(() -> bookService.findById(bookId))
                .isInstanceOf(BookNotFoundException.class);

        // 탈퇴 회원이 남긴 좋아요 삭제 확인
        assertThat(bookLikeService.isLiked(1L, userId))
                .isFalse();

        // 삭제된 작품의 좋아요 기록 삭제 확인
        assertThat(bookLikeService.countLikes(bookId))
                .isZero();

        // 다른 회원의 작품 유지 확인
        assertThat(bookService.findById(1L))
                .isNotNull();
    }

    // 작성한 작품이 없는 회원 탈퇴
    @Test
    void withdrawWithoutBooksTest() {
        String userId = "withdrawUser02";

        userService.signup(userId, PASSWORD);

        User user = userService.findByUserId(userId);

        userService.withdraw(user);

        entityManager.flush();
        entityManager.clear();

        assertThat(userService.isUserIdAvailable(userId))
                .isTrue();
    }
}