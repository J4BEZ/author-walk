package com.aivle.bookapp.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "login_sessions", indexes = {
        @Index(name = "idx_login_sessions_user_id", columnList = "user_id"),
        @Index(name = "idx_login_sessions_expires_at", columnList = "expires_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoginSession {
    @Id
    @NotNull
    @Pattern(regexp = "[0-9a-f]{64}", message = "토큰 해시는 소문자 SHA-256 hex 64자여야 합니다.")
    @Column(name = "token_hash", length = 64, nullable = false, updatable = false)
    private String tokenHash;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @NotNull
    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    public LoginSession(String tokenHash, User user, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.user = user;
        this.expiresAt = expiresAt;
    }
}
