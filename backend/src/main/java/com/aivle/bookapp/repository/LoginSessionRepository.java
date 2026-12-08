package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.LoginSession;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

public interface LoginSessionRepository extends JpaRepository<LoginSession, String> {
    @EntityGraph(attributePaths = "user")
    Optional<LoginSession> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);

    // 벌크 삭제 전에 비밀번호 등 영속 상태의 변경을 반영
    // 삭제된 세션이 1차 캐시에 남지 않도록 flush 후 영속성 컨텍스트를 비움
    // 호출자는 쓰기 트랜잭션에서 비밀번호 변경 후 세션 삭제를 수행해야 함
    @Override
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from LoginSession session where session.tokenHash = :tokenHash")
    void deleteById(@Param("tokenHash") String tokenHash);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from LoginSession session where session.user.userId = :userId")
    int deleteByUser_UserId(@Param("userId") String userId);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from LoginSession session where session.expiresAt < :now")
    int deleteByExpiresAtBefore(@Param("now") Instant now);
}
