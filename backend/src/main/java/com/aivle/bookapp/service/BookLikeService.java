package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.BookLike;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.dto.BookLikeResponse;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.repository.BookLikeRepository;
import com.aivle.bookapp.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookLikeService {

    private final BookLikeRepository bookLikeRepository;
    private final BookRepository bookRepository;
    private final UserService userService;

    // 회원별 좋아요 여부 조회 (liked)
    public boolean isLiked(Long bookId, String userId) {
        return bookLikeRepository
                .existsByBook_IdAndUser_UserId(bookId, userId);
    }

    // 작품별 좋아요 총합 조회 (likes)
    public long countLikes(Long bookId) {
        return bookLikeRepository.countByBook_Id(bookId);
    }

    // 좋아요 토글 (POST /books/{id}/likes)
    @Transactional
    public BookLikeResponse toggleLike(Long bookId, String userId) {

        // 작품 및 회원 조회
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new BookNotFoundException(bookId));
        User user = userService.findByUserId(userId);

        // 기존 좋아요 기록 조회
        Optional<BookLike> existingLike = bookLikeRepository
                .findByBook_IdAndUser_UserId(bookId, userId);

        boolean liked;

        if (existingLike.isPresent()) {
            // 이미 좋아요를 누른 경우 취소
            bookLikeRepository.delete(existingLike.get());
            liked = false;
        } else {
            // 좋아요를 누르지 않은 경우 등록
            BookLike bookLike = new BookLike(book, user);
            bookLikeRepository.save(bookLike);
            liked = true;
        }

        // 변경된 좋아요 총합 조회
        long likes = countLikes(bookId);

        // 중복 방지: BookLike의 복합 유니크 제약 조건으로 처리

        // TODO: 동일 작품에 대한 동시 좋아요 요청 처리
        // TODO: 비관적 락 적용 여부 및 Repository 담당자와 협의
        // TODO: 동시 요청 시 유니크 제약 위반 예외 처리 방식 확인

        // TODO: 토글 API 응답 형식 협의 후 확정
        return new BookLikeResponse(liked, likes);
    }
}
