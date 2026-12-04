package com.aivle.bookapp.service;

import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aivle.bookapp.domain.Book;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {
    private final BookRepository bookRepository;

    // BOOK-01. 전체 작품 조회 (GET /books)
    public List<Book> findAll() {
        return bookRepository.findAll();
    }

    // BOOK-02. 작품 상세 조회 (GET /books/{id})
    public Book findById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    // BOOK-03. 작품 등록 (POST /books)
    @Transactional
    public Book create(Book book) {
        Instant now = Instant.now();

        book.setId(null);
        book.setLikes(0L); // TODO: 이 줄 삭제 가능. book_likes 테이블에 행이 없어 집계값 이미 0.
        book.setCreatedAt(now);
        book.setUpdatedAt(now);

        return bookRepository.save(book);
    }

    // BOOK-04. 작품 부분 수정 및 AI 표지 저장 (PATCH /books/{id})
    @Transactional
    public Book update(Long id, Book book) {
        Book existing = findById(id);

        if (book.getTitle() != null) {
            existing.setTitle(book.getTitle());
        }

        if (book.getAuthor() != null) {
            existing.setAuthor(book.getAuthor());
        }

        if (book.getDescription() != null) {
            existing.setDescription(book.getDescription());
        }

        if (book.getContent() != null) {
            existing.setContent(book.getContent());
        }

        existing.setUpdatedAt(Instant.now());

        return bookRepository.save(existing);
    }

    // BOOK-05. 작품 삭제 (DELETE /books/{id})
    @Transactional
    public void delete(Long id) {
        Book existing = findById(id);
        bookRepository.delete(existing);
    }


    // V2 호환 API - 좋아요 증가 (POST /books/{id}/likes)
    @Transactional
    public Long increaseLikes(Long id) {
        int updated = bookRepository.increaseLikes(id);
        // TODO: BookService의 increaseLikes(Long id) 메서드를 제거
        // TODO: BookLikeService에 toggleLike(Long bookId, String userId)를 구현
        // 이 때, userId는 인증된 사용자의 로그인 ID!

        if (updated == 0) {
            throw new BookNotFoundException(id);
        }

        return findById(id).getLikes();
        // TODO: 좋아요 총합이 필요한 부분에
        // `bookLikeRepository.countByBook_Id(bookId)`를 호출해 
        // 응답 DTO의 likes에 담도록 구현
    }

    // V2 호환 API - 좋아요 토글 (POST /books/{id}/likes)
    // TODO: BOOK_LIKES 중간 테이블 및 Repository 연동
    // TODO: 인증된 회원의 좋아요 등록 여부 확인
    // TODO: 회원별 좋아요 등록 및 취소 로직 구현
    // TODO: 좋아요 수 및 상태 반환 처리
    // TODO: 좋아요 중복 방지 및 동시성 처리

    // 공통 비즈니스 로직 - 소유자 및 관리자 권한 검증
    // TODO: User 엔티티 및 인증 방식 확인 후 권한 검증 로직 구현
    // TODO: 작품 수정 및 삭제 시 소유자 또는 admin 여부 검증
    // TODO: 권한 검증 실패 시 예외 발생 처리
}
