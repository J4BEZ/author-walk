package com.aivle.bookapp.Book;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.dto.BookUpdateRequest;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.exception.InvalidCoverImageException;
import com.aivle.bookapp.service.BookService;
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
class BookCoverServiceTest {

    @Autowired
    BookService bookService;

    @Autowired
    PlatformTransactionManager transactionManager;

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("app.covers.dir", () -> tempDir.toString());
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:book-cover-test");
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

    // 테스트용 작품 생성
    private Book createTestBook() {
        Book book = new Book();

        book.setTitle("표지 테스트 작품");
        book.setAuthor("테스트 작가");
        book.setDescription("표지 테스트입니다.");
        book.setContent("테스트 본문입니다.");

        return book;
    }

    // URL을 실제 테스트 파일 경로로 변환
    private Path resolveCoverPath(String coverUrl) {
        return tempDir.resolve(
                coverUrl.substring("/covers/".length()));
    }

    // 1. 표지가 있는 작품 등록
    @Test
    void createBookWithCoverTest() throws Exception {
        Book book = createTestBook();
        book.setCoverImageUrl(createDataUrl());

        var saved = bookService.createResponse(book, "admin");

        try {
            assertThat(saved.getCoverImageUrl())
                    .startsWith("/covers/")
                    .endsWith("/original.png");

            assertThat(saved.getCoverThumbnailUrl())
                    .startsWith("/covers/")
                    .endsWith("/thumbnail.webp");

            assertThat(resolveCoverPath(saved.getCoverImageUrl()))
                    .exists();

            assertThat(resolveCoverPath(saved.getCoverThumbnailUrl()))
                    .exists();

            var found = bookService.findByIdResponse(
                    saved.getId(), "admin");

            assertThat(found.getCoverImageUrl())
                    .isEqualTo(saved.getCoverImageUrl());

            assertThat(found.getCoverThumbnailUrl())
                    .isEqualTo(saved.getCoverThumbnailUrl());

            System.out.println("[PASS] 작품 등록 및 표지 저장 성공");

        } finally {
            bookService.delete(saved.getId(), "admin");
        }
    }

    // 2. 표지 없이 작품 등록
    @Test
    void createBookWithoutCoverTest() {
        Book book = createTestBook();

        var saved = bookService.createResponse(book, "admin");

        try {
            assertThat(saved.getId()).isNotNull();
            assertThat(saved.getCoverImageUrl()).isNull();
            assertThat(saved.getCoverThumbnailUrl()).isNull();

            var found = bookService.findByIdResponse(
                    saved.getId(), "admin");

            assertThat(found.getCoverImageUrl()).isNull();
            assertThat(found.getCoverThumbnailUrl()).isNull();

            System.out.println("[PASS] 표지 없는 작품 등록 성공");

        } finally {
            bookService.delete(saved.getId(), "admin");
        }
    }

    // 3. 표지 필드를 생략하면 기존 표지 유지
    @Test
    void keepCoverWhenOmittedTest() throws Exception {
        Book book = createTestBook();
        book.setCoverImageUrl(createDataUrl());

        var saved = bookService.createResponse(book, "admin");

        try {
            BookUpdateRequest request = new BookUpdateRequest();
            request.setTitle("수정된 작품 제목");

            var updated = bookService.updateResponse(
                    saved.getId(), request, "admin");

            assertThat(updated.getTitle())
                    .isEqualTo("수정된 작품 제목");

            assertThat(updated.getCoverImageUrl())
                    .isEqualTo(saved.getCoverImageUrl());

            assertThat(updated.getCoverThumbnailUrl())
                    .isEqualTo(saved.getCoverThumbnailUrl());

            assertThat(resolveCoverPath(saved.getCoverImageUrl()))
                    .exists();

            assertThat(resolveCoverPath(saved.getCoverThumbnailUrl()))
                    .exists();

            System.out.println("[PASS] 표지 필드 생략 시 기존 표지 유지 성공");

        } finally {
            bookService.delete(saved.getId(), "admin");
        }
    }

    // 4. 기존 표지 경로를 그대로 전달하면 유지
    @Test
    void keepSameCoverUrlTest() throws Exception {
        Book book = createTestBook();
        book.setCoverImageUrl(createDataUrl());

        var saved = bookService.createResponse(book, "admin");

        try {
            BookUpdateRequest request = new BookUpdateRequest();
            request.setCoverImageUrl(saved.getCoverImageUrl());

            var updated = bookService.updateResponse(
                    saved.getId(), request, "admin");

            assertThat(updated.getCoverImageUrl())
                    .isEqualTo(saved.getCoverImageUrl());

            assertThat(updated.getCoverThumbnailUrl())
                    .isEqualTo(saved.getCoverThumbnailUrl());

            assertThat(resolveCoverPath(saved.getCoverImageUrl()))
                    .exists();

            assertThat(resolveCoverPath(saved.getCoverThumbnailUrl()))
                    .exists();

            System.out.println("[PASS] 동일 표지 경로 전달 시 기존 표지 유지 성공");

        } finally {
            bookService.delete(saved.getId(), "admin");
        }
    }

    // 5. 새로운 표지로 교체
    @Test
    void replaceCoverTest() throws Exception {
        Book book = createTestBook();
        book.setCoverImageUrl(createDataUrl());

        var saved = bookService.createResponse(book, "admin");

        try {
            Path oldOriginal = resolveCoverPath(
                    saved.getCoverImageUrl());

            Path oldThumbnail = resolveCoverPath(
                    saved.getCoverThumbnailUrl());

            BookUpdateRequest request = new BookUpdateRequest();
            request.setCoverImageUrl(createDataUrl());

            var updated = bookService.updateResponse(
                    saved.getId(), request, "admin");

            // 새로운 표지 경로 검증
            assertThat(updated.getCoverImageUrl())
                    .isNotEqualTo(saved.getCoverImageUrl());

            assertThat(updated.getCoverThumbnailUrl())
                    .isNotEqualTo(saved.getCoverThumbnailUrl());

            // 신규 파일 생성 검증
            assertThat(resolveCoverPath(updated.getCoverImageUrl()))
                    .exists();

            assertThat(resolveCoverPath(updated.getCoverThumbnailUrl()))
                    .exists();

            // 기존 파일 및 폴더 삭제 검증
            assertThat(oldOriginal).doesNotExist();
            assertThat(oldThumbnail).doesNotExist();
            assertThat(oldOriginal.getParent()).doesNotExist();

            var found = bookService.findByIdResponse(
                    saved.getId(), "admin");

            assertThat(found.getCoverImageUrl())
                    .isEqualTo(updated.getCoverImageUrl());

            assertThat(found.getCoverThumbnailUrl())
                    .isEqualTo(updated.getCoverThumbnailUrl());

            System.out.println("[PASS] 신규 표지 저장 및 기존 표지 삭제 성공");

        } finally {
            bookService.delete(saved.getId(), "admin");
        }
    }

    // 6. null 전달 시 기존 표지 제거
    @Test
    void removeCoverWithNullTest() throws Exception {
        Book book = createTestBook();
        book.setCoverImageUrl(createDataUrl());

        var saved = bookService.createResponse(book, "admin");

        try {
            Path oldOriginal = resolveCoverPath(
                    saved.getCoverImageUrl());

            Path oldThumbnail = resolveCoverPath(
                    saved.getCoverThumbnailUrl());

            BookUpdateRequest request = new BookUpdateRequest();
            request.setCoverImageUrl(null);

            var updated = bookService.updateResponse(
                    saved.getId(), request, "admin");

            assertThat(updated.getCoverImageUrl()).isNull();
            assertThat(updated.getCoverThumbnailUrl()).isNull();

            assertThat(oldOriginal).doesNotExist();
            assertThat(oldThumbnail).doesNotExist();
            assertThat(oldOriginal.getParent()).doesNotExist();

            var found = bookService.findByIdResponse(
                    saved.getId(), "admin");

            assertThat(found.getCoverImageUrl()).isNull();
            assertThat(found.getCoverThumbnailUrl()).isNull();

            System.out.println("[PASS] null 전달 시 기존 표지 제거 성공");

        } finally {
            bookService.delete(saved.getId(), "admin");
        }
    }

    // 7. 빈 문자열 전달 시 기존 표지 제거
    @Test
    void removeCoverWithEmptyStringTest() throws Exception {
        Book book = createTestBook();
        book.setCoverImageUrl(createDataUrl());

        var saved = bookService.createResponse(book, "admin");

        try {
            Path oldOriginal = resolveCoverPath(
                    saved.getCoverImageUrl());

            Path oldThumbnail = resolveCoverPath(
                    saved.getCoverThumbnailUrl());

            BookUpdateRequest request = new BookUpdateRequest();
            request.setCoverImageUrl("");

            var updated = bookService.updateResponse(
                    saved.getId(), request, "admin");

            assertThat(updated.getCoverImageUrl()).isNull();
            assertThat(updated.getCoverThumbnailUrl()).isNull();

            assertThat(oldOriginal).doesNotExist();
            assertThat(oldThumbnail).doesNotExist();
            assertThat(oldOriginal.getParent()).doesNotExist();

            var found = bookService.findByIdResponse(
                    saved.getId(), "admin");

            assertThat(found.getCoverImageUrl()).isNull();
            assertThat(found.getCoverThumbnailUrl()).isNull();

            System.out.println("[PASS] 빈 문자열 전달 시 기존 표지 제거 성공");

        } finally {
            bookService.delete(saved.getId(), "admin");
        }
    }

    // 8. 작품 삭제 시 표지 파일 삭제
    @Test
    void deleteBookWithCoverTest() throws Exception {
        Book book = createTestBook();
        book.setCoverImageUrl(createDataUrl());

        var saved = bookService.createResponse(book, "admin");

        try {
            Path original = resolveCoverPath(
                    saved.getCoverImageUrl());

            Path thumbnail = resolveCoverPath(
                    saved.getCoverThumbnailUrl());

            assertThat(original).exists();
            assertThat(thumbnail).exists();

            bookService.delete(saved.getId(), "admin");

            assertThatThrownBy(() ->
                    bookService.findById(saved.getId()))
                    .isInstanceOf(BookNotFoundException.class);

            assertThat(original).doesNotExist();
            assertThat(thumbnail).doesNotExist();
            assertThat(original.getParent()).doesNotExist();

            System.out.println("[PASS] 작품 및 표지 파일 삭제 성공");

        } finally {
            try {
                bookService.delete(saved.getId(), "admin");
            } catch (BookNotFoundException ignored) {
                // 이미 삭제된 작품
            }
        }
    }

    // 9. 외부 URL 및 비정상 Data URL 등록 차단
    @Test
    void invalidCoverCreateTest() {
        Book book = createTestBook();

        book.setCoverImageUrl("https://example.com/cover.png");

        assertThatThrownBy(() ->
                bookService.create(book, "admin"))
                .isInstanceOf(InvalidCoverImageException.class);

        book.setCoverImageUrl("data:image/png;base64,abcde");

        assertThatThrownBy(() ->
                bookService.create(book, "admin"))
                .isInstanceOf(InvalidCoverImageException.class);

        System.out.println("[PASS] 잘못된 표지 등록 차단 성공");
    }

    // 10. 잘못된 표지로 수정하면 기존 표지 유지
    @Test
    void invalidCoverUpdateTest() throws Exception {
        Book book = createTestBook();
        book.setCoverImageUrl(createDataUrl());

        var saved = bookService.createResponse(book, "admin");

        try {
            BookUpdateRequest request = new BookUpdateRequest();
            request.setCoverImageUrl("https://example.com/cover.png");

            assertThatThrownBy(() ->
                    bookService.updateResponse(
                            saved.getId(), request, "admin"))
                    .isInstanceOf(InvalidCoverImageException.class);

            var found = bookService.findByIdResponse(
                    saved.getId(), "admin");

            assertThat(found.getCoverImageUrl())
                    .isEqualTo(saved.getCoverImageUrl());

            assertThat(found.getCoverThumbnailUrl())
                    .isEqualTo(saved.getCoverThumbnailUrl());

            assertThat(resolveCoverPath(saved.getCoverImageUrl()))
                    .exists();

            assertThat(resolveCoverPath(saved.getCoverThumbnailUrl()))
                    .exists();

            System.out.println("[PASS] 잘못된 표지 수정 차단 및 기존 표지 유지 성공");

        } finally {
            bookService.delete(saved.getId(), "admin");
        }
    }

    // 11. 작품 등록 롤백 시 신규 표지 삭제
    @Test
    void createCoverRollbackTest() throws Exception {
        Book book = createTestBook();
        book.setCoverImageUrl(createDataUrl());

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        var saved = transactionTemplate.execute(status -> {
            var response = bookService.createResponse(book, "admin");

            assertThat(resolveCoverPath(response.getCoverImageUrl()))
                    .exists();

            assertThat(resolveCoverPath(response.getCoverThumbnailUrl()))
                    .exists();

            // 강제 롤백
            status.setRollbackOnly();

            return response;
        });

        assertThat(saved).isNotNull();

        assertThatThrownBy(() ->
                bookService.findById(saved.getId()))
                .isInstanceOf(BookNotFoundException.class);

        assertThat(resolveCoverPath(saved.getCoverImageUrl()))
                .doesNotExist();

        assertThat(resolveCoverPath(saved.getCoverThumbnailUrl()))
                .doesNotExist();

        assertThat(resolveCoverPath(saved.getCoverImageUrl()).getParent())
                .doesNotExist();

        System.out.println("[PASS] 작품 등록 롤백 시 신규 표지 정리 성공");
    }

    // 12. 작품 수정 롤백 시 기존 표지 유지 및 신규 표지 삭제
    @Test
    void updateCoverRollbackTest() throws Exception {
        Book book = createTestBook();
        book.setCoverImageUrl(createDataUrl());

        var saved = bookService.createResponse(book, "admin");

        try {
            BookUpdateRequest request = new BookUpdateRequest();
            request.setCoverImageUrl(createDataUrl());

            TransactionTemplate transactionTemplate =
                    new TransactionTemplate(transactionManager);

            var updated = transactionTemplate.execute(status -> {
                var response = bookService.updateResponse(
                        saved.getId(), request, "admin");

                // 커밋 전에는 기존 표지와 신규 표지 모두 존재
                assertThat(resolveCoverPath(saved.getCoverImageUrl()))
                        .exists();

                assertThat(resolveCoverPath(saved.getCoverThumbnailUrl()))
                        .exists();

                assertThat(resolveCoverPath(response.getCoverImageUrl()))
                        .exists();

                assertThat(resolveCoverPath(response.getCoverThumbnailUrl()))
                        .exists();

                // 강제 롤백
                status.setRollbackOnly();

                return response;
            });

            assertThat(updated).isNotNull();

            var found = bookService.findByIdResponse(
                    saved.getId(), "admin");

            // DB의 기존 표지 경로 유지
            assertThat(found.getCoverImageUrl())
                    .isEqualTo(saved.getCoverImageUrl());

            assertThat(found.getCoverThumbnailUrl())
                    .isEqualTo(saved.getCoverThumbnailUrl());

            // 기존 표지 유지
            assertThat(resolveCoverPath(saved.getCoverImageUrl()))
                    .exists();

            assertThat(resolveCoverPath(saved.getCoverThumbnailUrl()))
                    .exists();

            // 신규 표지 삭제
            assertThat(resolveCoverPath(updated.getCoverImageUrl()))
                    .doesNotExist();

            assertThat(resolveCoverPath(updated.getCoverThumbnailUrl()))
                    .doesNotExist();

            assertThat(resolveCoverPath(updated.getCoverImageUrl()).getParent())
                    .doesNotExist();

            System.out.println("[PASS] 작품 수정 롤백 시 기존 표지 유지 및 신규 표지 정리 성공");

        } finally {
            bookService.delete(saved.getId(), "admin");
        }
    }
}