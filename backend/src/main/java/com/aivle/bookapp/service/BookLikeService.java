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

import java.util.*;
import java.util.stream.Collectors;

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

    // 전체 작품 좋아요 개수 일괄 조회
    public Map<Long, Long> countLikesByBookIds(List<Long> bookIds) {
        if (bookIds.isEmpty()) {
            return Map.of();
        }

        return bookLikeRepository.countLikesByBookIds(bookIds)
                .stream()
                .collect(Collectors.toMap(
                        BookLikeRepository.BookLikeCount::getBookId,
                        BookLikeRepository.BookLikeCount::getLikeCount
                ));
    }

    // 로그인 회원의 좋아요 작품 ID 일괄 조회
    public Set<Long> findLikedBookIds(String userId, List<Long> bookIds) {
        if (userId == null || bookIds.isEmpty()) {
            return Set.of();
        }

        return new HashSet<>(
                bookLikeRepository.findLikedBookIds(userId, bookIds)
        );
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

        // TODO(고도화): 서버 측 좋아요 동시성 제어
        // 현재는 프론트엔드에서 중복 요청을 방지하며 서버 측 동시성 처리는 추후 구현 예정

        return new BookLikeResponse(liked, likes);
    }
}
