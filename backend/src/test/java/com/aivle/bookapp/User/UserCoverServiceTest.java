package com.aivle.bookapp.User;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.service.BookService;
import com.aivle.bookapp.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class UserCoverServiceTest {

    @Autowired
    UserService userService;

    @Autowired
    BookService bookService;

    @Autowired
    PlatformTransactionManager transactionManager;

    @TempDir
    static Path tempDir;

    private static final String PASSWORD = "Password123!";

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("app.covers.dir", () -> tempDir.toString());
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:user-cover-test");
    }

    // 테스트용 이미지 Data URL 생성
    private String createDataUrl() throws Exception {
        BufferedImage image = new BufferedImage(
                1024, 1536, BufferedImage.TYPE_INT_RGB);

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        ImageIO.write(image, "png", output);

        return "data:image/png;base64,"
                + Base64.getEncoder().encodeToString(output.toByteArray());
    }

    // 표지가 포함된 테스트 작품 생성
    private Book createTestBook(String title) throws Exception {
        Book book = new Book();

        book.setTitle(title);
        book.setAuthor("테스트 작가");
        book.setDescription("회원 탈퇴 표지 테스트");
        book.setContent("테스트 본문입니다.");
        book.setCoverImageUrl(createDataUrl());

        return book;
    }

    // URL을 실제 테스트 파일 경로로 변환
    private Path resolveCoverPath(String coverUrl) {
        return tempDir.resolve(
                coverUrl.substring("/covers/".length()));
    }

    // 테스트 회원 정리
    private void cleanupUser(String userId) {
        if (!userService.isUserIdAvailable(userId)) {
            userService.withdraw(userId);
        }
    }

    // 1. 회원 탈퇴 시 모든 소유 작품의 표지 삭제
    @Test
    void withdrawWithCoversTest() throws Exception {
        String userId = "coverWriter01";

        userService.signup(userId, PASSWORD);

        try {
            // 첫 번째 작품 등록
            var first = bookService.createResponse(
                    createTestBook("첫 번째 작품"), userId);

            // 두 번째 작품 등록
            var second = bookService.createResponse(
                    createTestBook("두 번째 작품"), userId);

            Path firstOriginal = resolveCoverPath(
                    first.getCoverImageUrl());

            Path firstThumbnail = resolveCoverPath(
                    first.getCoverThumbnailUrl());

            Path secondOriginal = resolveCoverPath(
                    second.getCoverImageUrl());

            Path secondThumbnail = resolveCoverPath(
                    second.getCoverThumbnailUrl());

            // 탈퇴 전 표지 파일 존재 확인
            assertThat(firstOriginal).exists();
            assertThat(firstThumbnail).exists();
            assertThat(secondOriginal).exists();
            assertThat(secondThumbnail).exists();

            // 회원 탈퇴 및 실제 DB 커밋
            userService.withdraw(userId);

            // 회원 삭제 확인
            assertThat(userService.isUserIdAvailable(userId))
                    .isTrue();

            // 소유 작품 삭제 확인
            assertThatThrownBy(() ->
                    bookService.findById(first.getId()))
                    .isInstanceOf(BookNotFoundException.class);

            assertThatThrownBy(() ->
                    bookService.findById(second.getId()))
                    .isInstanceOf(BookNotFoundException.class);

            // 모든 표지 파일 삭제 확인
            assertThat(firstOriginal).doesNotExist();
            assertThat(firstThumbnail).doesNotExist();
            assertThat(secondOriginal).doesNotExist();
            assertThat(secondThumbnail).doesNotExist();

            // 표지 폴더 삭제 확인
            assertThat(firstOriginal.getParent()).doesNotExist();
            assertThat(secondOriginal.getParent()).doesNotExist();

            System.out.println(
                    "[PASS] 회원 탈퇴 시 모든 소유 작품 및 표지 삭제 성공");

        } finally {
            cleanupUser(userId);
        }
    }

    // 2. 회원 탈퇴 시 다른 회원의 작품 및 표지 유지
    @Test
    void keepOtherUserCoversTest() throws Exception {
        String withdrawUserId = "coverWriter02";
        String otherUserId = "coverWriter03";

        userService.signup(withdrawUserId, PASSWORD);

        try {
            userService.signup(otherUserId, PASSWORD);

            // 탈퇴할 회원의 작품
            var withdrawnBook = bookService.createResponse(
                    createTestBook("탈퇴 회원 작품"),
                    withdrawUserId);

            // 다른 회원의 작품
            var otherBook = bookService.createResponse(
                    createTestBook("다른 회원 작품"),
                    otherUserId);

            Path withdrawnOriginal = resolveCoverPath(
                    withdrawnBook.getCoverImageUrl());

            Path withdrawnThumbnail = resolveCoverPath(
                    withdrawnBook.getCoverThumbnailUrl());

            Path otherOriginal = resolveCoverPath(
                    otherBook.getCoverImageUrl());

            Path otherThumbnail = resolveCoverPath(
                    otherBook.getCoverThumbnailUrl());

            // 탈퇴 전 파일 존재 확인
            assertThat(withdrawnOriginal).exists();
            assertThat(withdrawnThumbnail).exists();
            assertThat(otherOriginal).exists();
            assertThat(otherThumbnail).exists();

            // 첫 번째 회원만 탈퇴
            userService.withdraw(withdrawUserId);

            // 탈퇴 회원 삭제 확인
            assertThat(userService.isUserIdAvailable(withdrawUserId))
                    .isTrue();

            // 탈퇴 회원의 작품 및 표지 삭제 확인
            assertThatThrownBy(() ->
                    bookService.findById(withdrawnBook.getId()))
                    .isInstanceOf(BookNotFoundException.class);

            assertThat(withdrawnOriginal).doesNotExist();
            assertThat(withdrawnThumbnail).doesNotExist();
            assertThat(withdrawnOriginal.getParent()).doesNotExist();

            // 다른 회원 유지 확인
            assertThat(userService.isUserIdAvailable(otherUserId))
                    .isFalse();

            // 다른 회원의 작품 및 표지 경로 유지 확인
            var found = bookService.findByIdResponse(
                    otherBook.getId(), otherUserId);

            assertThat(found.getCoverImageUrl())
                    .isEqualTo(otherBook.getCoverImageUrl());

            assertThat(found.getCoverThumbnailUrl())
                    .isEqualTo(otherBook.getCoverThumbnailUrl());

            // 다른 회원의 실제 표지 파일 유지 확인
            assertThat(otherOriginal).exists();
            assertThat(otherThumbnail).exists();

            System.out.println(
                    "[PASS] 회원 탈퇴 시 다른 회원의 작품 및 표지 유지 성공");

        } finally {
            cleanupUser(withdrawUserId);
            cleanupUser(otherUserId);
        }
    }

    // 3. 회원 탈퇴 롤백 시 회원, 작품, 표지 유지
    @Test
    void withdrawCoverRollbackTest() throws Exception {
        String userId = "coverWriter04";

        userService.signup(userId, PASSWORD);

        try {
            var saved = bookService.createResponse(
                    createTestBook("탈퇴 롤백 테스트 작품"),
                    userId);

            Path original = resolveCoverPath(
                    saved.getCoverImageUrl());

            Path thumbnail = resolveCoverPath(
                    saved.getCoverThumbnailUrl());

            assertThat(original).exists();
            assertThat(thumbnail).exists();

            TransactionTemplate transactionTemplate =
                    new TransactionTemplate(transactionManager);

            transactionTemplate.executeWithoutResult(status -> {

                // 회원 탈퇴
                userService.withdraw(userId);

                // 트랜잭션 내부에서 회원 삭제 확인
                assertThat(userService.isUserIdAvailable(userId))
                        .isTrue();

                // 아직 커밋되지 않았으므로 표지 파일은 유지
                assertThat(original).exists();
                assertThat(thumbnail).exists();

                // 강제 롤백
                status.setRollbackOnly();
            });

            // 롤백 후 회원 유지 확인
            assertThat(userService.isUserIdAvailable(userId))
                    .isFalse();

            // 롤백 후 작품 유지 확인
            var found = bookService.findByIdResponse(
                    saved.getId(), userId);

            assertThat(found.getUserId())
                    .isEqualTo(userId);

            assertThat(found.getCoverImageUrl())
                    .isEqualTo(saved.getCoverImageUrl());

            assertThat(found.getCoverThumbnailUrl())
                    .isEqualTo(saved.getCoverThumbnailUrl());

            // 롤백 후 실제 표지 파일 유지 확인
            assertThat(original).exists();
            assertThat(thumbnail).exists();

            System.out.println(
                    "[PASS] 회원 탈퇴 롤백 시 회원, 작품, 표지 유지 성공");

        } finally {
            cleanupUser(userId);
        }
    }
}