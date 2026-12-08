package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.dto.BookResponse;
import com.aivle.bookapp.dto.BookUpdateRequest;
import com.aivle.bookapp.exception.BookAccessDeniedException;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aivle.bookapp.domain.Book;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {
    private final BookRepository bookRepository;
    private final UserService userService;
    private final BookLikeService bookLikeService;

    // BOOK-01. 전체 작품 조회 (GET /books)
    public List<Book> findAll() {
        return bookRepository.findAll();
    }

    // BOOK-01. 전체 작품 조회 응답 DTO 반환
    public List<BookResponse> findAllResponse(String userId) {
        List<Book> books = findAll();

        // 전체 작품 ID 추출
        List<Long> bookIds = books.stream()
                .map(Book::getId)
                .toList();

        // 좋아요 개수 일괄 조회
        Map<Long, Long> likeCounts =
                bookLikeService.countLikesByBookIds(bookIds);

        // 회원이 좋아요를 누른 작품 ID 일괄 조회
        Set<Long> likedBookIds =
                bookLikeService.findLikedBookIds(userId, bookIds);

        // 작품 응답 DTO 변환
        return books.stream()
                .map(book -> new BookResponse(
                        book,
                        likeCounts.getOrDefault(book.getId(), 0L),
                        likedBookIds.contains(book.getId())
                ))
                .toList();
    }

    // BOOK-02. 작품 상세 조회 (GET /books/{id})
    public Book findById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    // BOOK-02. 작품 상세 조회 응답 DTO 반환
    public BookResponse findByIdResponse(Long id, String userId) {
        Book book = findById(id);

        return toResponse(book, userId);
    }

    // BOOK-03. 작품 등록 (POST /books)
    @Transactional
    public Book create(Book book, String userId) {
        User user = userService.findByUserId(userId);

        book.setId(null);
        book.setOwner(user);

        // TODO: 표지 이미지 저장 및 썸네일 생성

        return bookRepository.save(book);
    }

    // BOOK-03. 작품 등록 응답 DTO 반환
    @Transactional
    public BookResponse createResponse(Book book, String userId) {
        Book saved = create(book, userId);

        return toResponse(saved, userId);
    }

    // BOOK-04. 작품 부분 수정 및 AI 표지 저장 (PATCH /books/{id})
    @Transactional
    public Book update(Long id, BookUpdateRequest request, String userId) {

        Book existing = findById(id);
        User user = userService.findByUserId(userId);

        // 소유자 및 관리자 권한 검증
        validateOwnerOrAdmin(existing, user);

        // 전달된 필드만 수정
        if (request.isTitleProvided()) {
            existing.setTitle(request.getTitle());
        }

        if (request.isAuthorProvided()) {
            existing.setAuthor(request.getAuthor());
        }

        if (request.isDescriptionProvided()) {
            existing.setDescription(request.getDescription());
        }

        if (request.isContentProvided()) {
            existing.setContent(request.getContent());
        }

        // TODO: 표지 이미지 수정 및 삭제 처리

        return bookRepository.save(existing);
    }

    // BOOK-04. 작품 수정 응답 DTO 반환
    @Transactional
    public BookResponse updateResponse(
            Long id, BookUpdateRequest request, String userId) {

        Book updated = update(id, request, userId);

        bookRepository.flush();

        return toResponse(updated, userId);
    }

    // BOOK-05. 작품 삭제 (DELETE /books/{id})
    @Transactional
    public void delete(Long id, String userId) {
        Book existing = findById(id);
        User user = userService.findByUserId(userId);

        validateOwnerOrAdmin(existing, user);

        bookRepository.delete(existing);

        // TODO: DB 커밋 성공 후 관련 표지 파일 제거
    }

    // 공통 비즈니스 로직 - 소유자 및 관리자 권한 검증
    private void validateOwnerOrAdmin(Book book, User user) {
        boolean isOwner = book.getUserId().equals(user.getUserId());
        boolean isAdmin = user.getRole() == User.Role.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new BookAccessDeniedException();
        }
    }

    // 공통 비즈니스 로직 - 작품 응답 DTO 변환
    private BookResponse toResponse(Book book, String userId) {

        long likes = bookLikeService.countLikes(book.getId());

        // 비로그인 사용자는 liked를 false로 반환
        boolean liked = userId != null
                && bookLikeService.isLiked(book.getId(), userId);

        return new BookResponse(book, likes, liked);
    }
}
