package com.aivle.bookapp.Book;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.dto.BookResponse;
import com.aivle.bookapp.dto.BookUpdateRequest;
import com.aivle.bookapp.exception.*;
import com.aivle.bookapp.repository.UserRepository;
import com.aivle.bookapp.service.BookService;
import com.aivle.bookapp.service.UserService;
import com.aivle.bookapp.service.BookLikeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@SpringBootTest
@Transactional
class BookServiceTests {

    @Autowired
    BookService bookService;

    @Autowired
    UserService userService;

    @Autowired
    BookLikeService bookLikeService;

    @Autowired
    UserRepository userRepository;

    // 작품 응답 DTO 출력용 공통 메서드
    private void printBookResponse(BookResponse response) {
        System.out.println("작품 ID: " + response.getId());
        System.out.println("제목: " + response.getTitle());
        System.out.println("작가: " + response.getAuthor());
        System.out.println("소개: " + response.getDescription());
        System.out.println("본문: " + response.getContent());
        System.out.println("소유자: " + response.getUserId());
        System.out.println("표지 이미지: " + response.getCoverImageUrl());
        System.out.println("썸네일: " + response.getCoverThumbnailUrl());
        System.out.println("생성일: " + response.getCreatedAt());
        System.out.println("수정일: " + response.getUpdatedAt());
        System.out.println("likes: " + response.getLikes());
        System.out.println("liked: " + response.isLiked());
    }

    @Test
    void createBookTest() {
        Book book = new Book();
        book.setTitle("테스트 작품");
        book.setAuthor("테스트 작가");
        book.setDescription("작품 등록 테스트입니다.");
        book.setContent("테스트 본문입니다.");

        System.out.println("\n===== 작품 등록 테스트 =====");

        System.out.println("\n[등록 요청]");
        System.out.println("요청 회원: admin");
        System.out.println("제목: " + book.getTitle());
        System.out.println("작가: " + book.getAuthor());
        System.out.println("소개: " + book.getDescription());
        System.out.println("본문: " + book.getContent());

        var saved = bookService.create(book, "admin");

        System.out.println("\n[등록 결과]");
        System.out.println("작품 ID: " + saved.getId());
        System.out.println("제목: " + saved.getTitle());
        System.out.println("작가: " + saved.getAuthor());
        System.out.println("소유자: " + saved.getUserId());
        System.out.println("생성일: " + saved.getCreatedAt());
        System.out.println("수정일: " + saved.getUpdatedAt());

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getTitle()).isEqualTo("테스트 작품");
        assertThat(saved.getUserId()).isEqualTo("admin");
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();

        System.out.println("\n[PASS] 작품 등록 및 소유자 연결 성공");
        System.out.println("==============================");
    }

    @Test
    void updateBookTest() {
        var book = bookService.findById(1L);

        String beforeTitle = book.getTitle();
        String beforeAuthor = book.getAuthor();
        String beforeDescription = book.getDescription();
        String beforeContent = book.getContent();

        System.out.println("\n===== 작품 부분 수정 테스트 =====");
        System.out.println("요청 회원: admin");

        System.out.println("\n[수정 전]");
        System.out.println("제목: " + beforeTitle);
        System.out.println("작가: " + beforeAuthor);
        System.out.println("소개: " + beforeDescription);
        System.out.println("본문: " + beforeContent);

        BookUpdateRequest request = new BookUpdateRequest();
        request.setTitle("수정된 제목");

        System.out.println("\n[수정 요청]");
        System.out.println("제목: " + request.getTitle());
        System.out.println("나머지 필드: 전달하지 않음");

        var updated = bookService.update(1L, request, "admin");

        System.out.println("\n[수정 후]");
        System.out.println("제목: " + updated.getTitle());
        System.out.println("작가: " + updated.getAuthor());
        System.out.println("소개: " + updated.getDescription());
        System.out.println("본문: " + updated.getContent());

        assertThat(updated.getTitle()).isEqualTo("수정된 제목");
        assertThat(updated.getAuthor()).isEqualTo(beforeAuthor);
        assertThat(updated.getDescription()).isEqualTo(beforeDescription);
        assertThat(updated.getContent()).isEqualTo(beforeContent);

        System.out.println("\n[PASS] 제목 수정 및 기존 데이터 유지 성공");
        System.out.println("==============================");
    }

    @Test
    void createAndUpdateResponseTest() {
        Book book = new Book();
        book.setTitle("DTO 테스트 작품");
        book.setAuthor("테스트 작가");
        book.setContent("테스트 본문");

        System.out.println("\n===== 작품 등록 및 수정 DTO 테스트 =====");
        System.out.println("요청 회원: admin");

        var created = bookService.createResponse(book, "admin");

        System.out.println("\n[작품 등록 응답]");
        printBookResponse(created);

        assertThat(created.getId()).isNotNull();
        assertThat(created.getUserId()).isEqualTo("admin");
        assertThat(created.getLikes()).isZero();
        assertThat(created.isLiked()).isFalse();

        BookUpdateRequest request = new BookUpdateRequest();
        request.setTitle("DTO 수정 작품");

        System.out.println("\n[작품 수정 요청]");
        System.out.println("작품 ID: " + created.getId());
        System.out.println("변경할 제목: " + request.getTitle());

        var updated = bookService.updateResponse(
                created.getId(), request, "admin");

        System.out.println("\n[작품 수정 응답]");
        printBookResponse(updated);

        assertThat(updated.getTitle()).isEqualTo("DTO 수정 작품");
        assertThat(updated.getAuthor()).isEqualTo(created.getAuthor());
        assertThat(updated.getContent()).isEqualTo(created.getContent());
        assertThat(updated.getLikes()).isZero();
        assertThat(updated.isLiked()).isFalse();

        System.out.println("\n[PASS] 작품 등록 및 수정 DTO 검증 성공");
        System.out.println("==============================");
    }

    @Test
    void accessDeniedTest() {
        User user = new User();
        user.setUserId("test_reader");
        user.setPasswordHash("test-hash");
        user.setRole(User.Role.USER);
        userRepository.save(user);

        Book book = new Book();
        book.setTitle("권한 테스트 작품");
        book.setAuthor("테스트 작가");
        book.setContent("테스트 본문");

        var saved = bookService.create(book, "admin");

        System.out.println("\n===== 수정 및 삭제 권한 테스트 =====");
        System.out.println("작품 ID: " + saved.getId());
        System.out.println("작품 소유자: " + saved.getUserId());
        System.out.println("요청 회원: " + user.getUserId());
        System.out.println("요청 회원 권한: " + user.getRole());

        BookUpdateRequest request = new BookUpdateRequest();
        request.setTitle("무단 수정");

        System.out.println("\n[권한 없는 회원의 수정 요청]");

        assertThatThrownBy(() ->
                bookService.update(saved.getId(), request, "test_reader"))
                .isInstanceOf(BookAccessDeniedException.class)
                .satisfies(e -> {
                    System.out.println("예외 종류: " + e.getClass().getSimpleName());
                    System.out.println("예외 메시지: " + e.getMessage());
                });

        System.out.println("\n[권한 없는 회원의 삭제 요청]");

        assertThatThrownBy(() ->
                bookService.delete(saved.getId(), "test_reader"))
                .isInstanceOf(BookAccessDeniedException.class)
                .satisfies(e -> {
                    System.out.println("예외 종류: " + e.getClass().getSimpleName());
                    System.out.println("예외 메시지: " + e.getMessage());
                });

        System.out.println("\n[PASS] 권한 없는 회원의 수정 및 삭제 차단 성공");
        System.out.println("==============================");
    }

    @Test
    void bookResponseTest() {
        Long bookId = 1L;
        String userId = "admin";

        System.out.println("\n===== 작품 상세 조회 DTO 테스트 =====");
        System.out.println("요청 작품 ID: " + bookId);
        System.out.println("요청 회원: " + userId);

        var book = bookService.findById(bookId);
        var response = bookService.findByIdResponse(bookId, userId);

        System.out.println("\n[상세 조회 응답]");
        printBookResponse(response);

        assertThat(response.getId()).isEqualTo(book.getId());
        assertThat(response.getTitle()).isEqualTo(book.getTitle());
        assertThat(response.getUserId()).isEqualTo(book.getUserId());

        assertThat(response.getLikes())
                .isEqualTo(bookLikeService.countLikes(bookId));

        assertThat(response.isLiked())
                .isEqualTo(bookLikeService.isLiked(bookId, userId));

        System.out.println("\n[PASS] 작품 상세 조회 DTO 검증 성공");
        System.out.println("==============================");
    }

    @Test
    void bookListResponseTest() {
        String userId = "admin";

        var books = bookService.findAll();
        var responses = bookService.findAllResponse(userId);

        assertThat(responses).isNotEmpty();
        assertThat(responses).hasSameSizeAs(books);

        for (var response : responses) {
            assertThat(response.getId()).isNotNull();
            assertThat(response.getTitle()).isNotBlank();

            assertThat(response.getLikes())
                    .isEqualTo(bookLikeService.countLikes(response.getId()));

            assertThat(response.isLiked())
                    .isEqualTo(bookLikeService.isLiked(response.getId(), userId));
        }
    }

    @Test
    void anonymousBookResponseTest() {
        Long bookId = 1L;

        var response = bookService.findByIdResponse(bookId, null);

        assertThat(response.getId()).isEqualTo(bookId);
        assertThat(response.isLiked()).isFalse();
        assertThat(response.getLikes())
                .isEqualTo(bookLikeService.countLikes(bookId));

        var responses = bookService.findAllResponse(null);

        assertThat(responses).isNotEmpty();
        assertThat(responses).hasSameSizeAs(bookService.findAll());

        for (var book : responses) {
            assertThat(book.isLiked()).isFalse();
            assertThat(book.getLikes())
                    .isEqualTo(bookLikeService.countLikes(book.getId()));
        }
    }

    @Test
    void batchBookListResponseTest() {
        String userId = "admin";

        // 좋아요가 있는 작품 생성
        Book firstBook = new Book();
        firstBook.setTitle("좋아요 있는 작품");
        firstBook.setAuthor("테스트 작가");
        firstBook.setContent("테스트 본문");

        var first = bookService.create(firstBook, userId);

        bookLikeService.toggleLike(first.getId(), userId);

        // 좋아요가 없는 작품 생성
        Book secondBook = new Book();
        secondBook.setTitle("좋아요 없는 작품");
        secondBook.setAuthor("테스트 작가");
        secondBook.setContent("테스트 본문");

        var second = bookService.create(secondBook, userId);

        // 전체 작품 일괄 조회
        var responses = bookService.findAllResponse(userId);

        // 좋아요가 있는 작품 검증
        assertThat(responses)
                .filteredOn(book -> book.getId().equals(first.getId()))
                .singleElement()
                .satisfies(book -> {
                    assertThat(book.getLikes()).isEqualTo(1L);
                    assertThat(book.isLiked()).isTrue();
                });

        // 좋아요가 없는 작품 검증
        assertThat(responses)
                .filteredOn(book -> book.getId().equals(second.getId()))
                .singleElement()
                .satisfies(book -> {
                    assertThat(book.getLikes()).isZero();
                    assertThat(book.isLiked()).isFalse();
                });
    }

    @Test
    void exceptionTest() {
        System.out.println("\n===== 커스텀 예외 테스트 =====");

        // 1. 존재하지 않는 작품 조회
        System.out.println("\n[존재하지 않는 작품 조회]");
        System.out.println("요청 작품 ID: " + Long.MAX_VALUE);

        assertThatThrownBy(() ->
                bookService.findById(Long.MAX_VALUE))
                .isInstanceOf(BookNotFoundException.class)
                .satisfies(e -> {
                    System.out.println("예외 종류: " + e.getClass().getSimpleName());
                    System.out.println("예외 메시지: " + e.getMessage());
                });

        // 2. 존재하지 않는 회원 조회
        System.out.println("\n[존재하지 않는 회원 조회]");
        System.out.println("요청 회원 ID: unknown_user");

        assertThatThrownBy(() ->
                userService.findByUserId("unknown_user"))
                .isInstanceOf(UserNotFoundException.class)
                .satisfies(e -> {
                    System.out.println("예외 종류: " + e.getClass().getSimpleName());
                    System.out.println("예외 메시지: " + e.getMessage());
                });

        // 3. 이미 존재하는 회원 아이디 검증
        System.out.println("\n[중복 회원 아이디 검증]");
        System.out.println("요청 회원 ID: admin");

        assertThatThrownBy(() ->
                userService.validateDuplicateUserId("admin"))
                .isInstanceOf(DuplicateUserIdException.class)
                .satisfies(e -> {
                    System.out.println("예외 종류: " + e.getClass().getSimpleName());
                    System.out.println("예외 메시지: " + e.getMessage());
                });

        System.out.println("\n[PASS] 커스텀 예외 테스트 성공");
        System.out.println("==============================");
    }
}