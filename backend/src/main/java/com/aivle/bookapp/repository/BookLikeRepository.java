package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.BookLike;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BookLikeRepository extends JpaRepository<BookLike, Long> {
    boolean existsByBook_IdAndUser_UserId(Long bookId, String userId);

    Optional<BookLike> findByBook_IdAndUser_UserId(Long bookId, String userId);

    long countByBook_Id(Long bookId);
}
