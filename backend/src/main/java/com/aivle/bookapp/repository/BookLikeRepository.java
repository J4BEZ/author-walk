package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.BookLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookLikeRepository extends JpaRepository<BookLike, Long> {
    boolean existsByBook_IdAndUser_UserId(Long bookId, String userId);

    Optional<BookLike> findByBook_IdAndUser_UserId(Long bookId, String userId);

    long countByBook_Id(Long bookId);

    // countLikesByBookIds: 전체 작품 조회 시 사용할 좋아요 집계 쿼리 함수
    // 기존 countLikes()를 n번 호출해 전체 n개 작품을 조회하는 경우를
    // 1번의 호출로 대체하도록 추가함
    @Query("""
            select bookLike.book.id as bookId, count(bookLike.id) as likeCount
            from BookLike bookLike
            where bookLike.book.id in :bookIds
            group by bookLike.book.id
            """)
    List<BookLikeCount> countLikesByBookIds(@Param("bookIds") Collection<Long> bookIds);

    interface BookLikeCount {
        Long getBookId();

        Long getLikeCount();
    }
    // findLikedBookIds: 로그인 회원이 목록 중 좋아요를 누른 작품 ID 를 한 번에 조회
    @Query("""
            select bookLike.book.id
            from BookLike bookLike
            where bookLike.user.userId = :userId and bookLike.book.id in :bookIds
            """)
    List<Long> findLikedBookIds(@Param("userId") String userId, @Param("bookIds") Collection<Long> bookIds);

    // 회원탈퇴용 : 조회 없이 한 번에 삭제 (지운 개수 반환)
    @Modifying(clearAutomatically = true)
    @Query("delete from BookLike bookLike where bookLike.user.userId = :userId")
    int deleteByUser_UserId(@Param("userId") String userId);
}
