package com.aivle.bookapp;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.dto.BookResponse;
import com.aivle.bookapp.dto.BookUpdateRequest;
import com.aivle.bookapp.exception.*;
import com.aivle.bookapp.repository.UserRepository;
import com.aivle.bookapp.service.BookService;
import com.aivle.bookapp.service.UserService;
import com.aivle.bookapp.service.BookLikeService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@SpringBootTest
@Transactional
class ServiceIntegrationTests {

    @Autowired
    BookService bookService;

    @Autowired
    UserService userService;

    @Autowired
    BookLikeService bookLikeService;

    @Autowired
    UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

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

        System.out.println("\n===== 전체 작품 조회 DTO 테스트 =====");
        System.out.println("요청 회원: " + userId);

        var books = bookService.findAll();
        var responses = bookService.findAllResponse(userId);

        System.out.println("DB 조회 작품 수: " + books.size());
        System.out.println("DTO 응답 작품 수: " + responses.size());

        assertThat(responses).hasSameSizeAs(books);

        for (var response : responses) {
            System.out.println("\n[작품 " + response.getId() + "]");
            printBookResponse(response);
            System.out.println("------------------------------");

            assertThat(response.getId()).isNotNull();
            assertThat(response.getTitle()).isNotBlank();

            assertThat(response.getLikes())
                    .isEqualTo(bookLikeService.countLikes(response.getId()));

            assertThat(response.isLiked())
                    .isEqualTo(bookLikeService.isLiked(response.getId(), userId));
        }

        System.out.println("\n[PASS] 전체 작품 조회 DTO 검증 성공");
        System.out.println("==============================");
    }

    @Test
    void toggleLikeTest() {
        var book = bookService.findById(1L);
        var user = userService.findByUserId("admin");

        Long bookId = book.getId();
        String userId = user.getUserId();

        System.out.println("\n===== 좋아요 토글 테스트 =====");
        System.out.println("작품 ID: " + bookId);
        System.out.println("작품 제목: " + book.getTitle());
        System.out.println("요청 회원: " + userId);

        boolean beforeLiked = bookLikeService.isLiked(bookId, userId);
        long beforeLikes = bookLikeService.countLikes(bookId);

        System.out.println("\n[변경 전]");
        System.out.println("liked: " + beforeLiked);
        System.out.println("likes: " + beforeLikes);

        var result = bookLikeService.toggleLike(bookId, userId);

        System.out.println("\n[첫 번째 토글 후]");
        System.out.println("liked: " + result.isLiked());
        System.out.println("likes: " + result.getLikes());

        assertThat(result.isLiked()).isEqualTo(!beforeLiked);
        assertThat(result.getLikes())
                .isEqualTo(beforeLiked ? beforeLikes - 1 : beforeLikes + 1);

        var restored = bookLikeService.toggleLike(bookId, userId);

        System.out.println("\n[두 번째 토글 후]");
        System.out.println("liked: " + restored.isLiked());
        System.out.println("likes: " + restored.getLikes());

        assertThat(restored.isLiked()).isEqualTo(beforeLiked);
        assertThat(restored.getLikes()).isEqualTo(beforeLikes);

        System.out.println("\n[PASS] 좋아요 토글 테스트 성공");
        System.out.println("==============================");
    }

    @Test
    void anonymousBookResponseTest() {
        Long bookId = 1L;

        System.out.println("\n===== 비로그인 사용자 조회 테스트 =====");

        var member = bookService.findByIdResponse(bookId, "admin");

        System.out.println("\n[로그인 사용자 상세 조회]");
        System.out.println("요청 회원: admin");
        printBookResponse(member);

        var response = bookService.findByIdResponse(bookId, null);

        System.out.println("\n[비로그인 사용자 상세 조회]");
        System.out.println("요청 회원: null");
        printBookResponse(response);

        assertThat(response.getId()).isEqualTo(bookId);
        assertThat(response.isLiked()).isFalse();
        assertThat(response.getLikes())
                .isEqualTo(bookLikeService.countLikes(bookId));

        System.out.println("\n[로그인 및 비로그인 응답 비교]");
        System.out.println("로그인 likes: " + member.getLikes());
        System.out.println("비로그인 likes: " + response.getLikes());
        System.out.println("로그인 liked: " + member.isLiked());
        System.out.println("비로그인 liked: " + response.isLiked());

        var responses = bookService.findAllResponse(null);

        System.out.println("\n[비로그인 사용자 전체 조회]");
        System.out.println("전체 작품 수: " + responses.size());

        assertThat(responses).hasSameSizeAs(bookService.findAll());

        for (var book : responses) {
            System.out.println("\n[작품 " + book.getId() + "]");
            printBookResponse(book);

            assertThat(book.isLiked()).isFalse();
        }

        System.out.println("\n[PASS] 비로그인 사용자 조회 검증 성공");
        System.out.println("==============================");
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