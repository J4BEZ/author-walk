package com.aivle.bookapp.Book;

import com.aivle.bookapp.service.BookLikeService;
import com.aivle.bookapp.service.BookService;
import com.aivle.bookapp.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
public class BookLikeServiceTest {

    @Autowired
    private BookService bookService;

    @Autowired
    private BookLikeService bookLikeService;

    @Autowired
    private UserService userService;

    // 좋아요 토글
    @Test
    void toggleLikeTest() {
        var book = bookService.findById(1L);
        var user = userService.findByUserId("admin");

        Long bookId = book.getId();
        String userId = user.getUserId();

        boolean beforeLiked = bookLikeService.isLiked(bookId, userId);
        long beforeLikes = bookLikeService.countLikes(bookId);

        var result = bookLikeService.toggleLike(bookId, userId);

        assertThat(result.isLiked()).isEqualTo(!beforeLiked);
        assertThat(result.getLikes())
                .isEqualTo(beforeLiked ? beforeLikes - 1 : beforeLikes + 1);

        var restored = bookLikeService.toggleLike(bookId, userId);

        assertThat(restored.isLiked()).isEqualTo(beforeLiked);
        assertThat(restored.getLikes()).isEqualTo(beforeLikes);
    }

    // 좋아요 개수 일괄 조회
    @Test
    void countLikesByBookIdsTest() {
        List<Long> bookIds = bookService.findAll().stream()
                .map(book -> book.getId())
                .toList();

        assertThat(bookIds).isNotEmpty();

        var result = bookLikeService.countLikesByBookIds(bookIds);

        for (Long bookId : bookIds) {
            assertThat(result.getOrDefault(bookId, 0L))
                    .isEqualTo(bookLikeService.countLikes(bookId));
        }
    }

    // 회원별 좋아 여부 일괄 조회
    @Test
    void findLikedBookIdsTest() {
        String userId = "admin";

        List<Long> bookIds = bookService.findAll().stream()
                .map(book -> book.getId())
                .toList();

        assertThat(bookIds).isNotEmpty();

        // 테스트할 좋아요 기록 생성
        Long bookId = bookIds.get(0);

        if (!bookLikeService.isLiked(bookId, userId)) {
            bookLikeService.toggleLike(bookId, userId);
        }

        var result = bookLikeService.findLikedBookIds(userId, bookIds);

        assertThat(result).contains(bookId);

        for (Long id : bookIds) {
            assertThat(result.contains(id))
                    .isEqualTo(bookLikeService.isLiked(id, userId));
        }
    }

    // 빈 작품 목록 조회
    @Test
    void emptyBookIdsTest() {
        assertThat(bookLikeService.countLikesByBookIds(List.of()))
                .isEmpty();

        assertThat(bookLikeService.findLikedBookIds("admin", List.of()))
                .isEmpty();
    }

    // 비로그인 회원 조회
    @Test
    void anonymousLikedBookIdsTest() {
        var result = bookLikeService.findLikedBookIds(
                null, List.of(1L)
        );

        assertThat(result).isEmpty();
    }
}
