package com.aivle.bookapp.auth.session;

import com.aivle.bookapp.domain.LoginSession;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.repository.LoginSessionRepository;
import com.aivle.bookapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

/**
 * 세션 테이블 ({@code login_sessions}) 로 {@link AuthSessionStore} 를 구현합니다.
 */
@Component
@RequiredArgsConstructor
public class LoginSessionStore implements AuthSessionStore {

    private final LoginSessionRepository loginSessionRepository;
    private final UserRepository userRepository;

    @Override
    public void save(String tokenHash, String userId, Instant expiresAt) {
        User user = userRepository.getReferenceById(userId); // SELECT 없이 FK 참조만
        loginSessionRepository.save(new LoginSession(tokenHash, user, expiresAt));
    }

    @Override
    public Optional<String> findUserId(String tokenHash, Instant now) {
        return loginSessionRepository.findByTokenHashAndExpiresAtAfter(tokenHash, now)
                .map(session -> session.getUser().getUserId());
    }

    @Override
    public void delete(String tokenHash) {
        loginSessionRepository.deleteById(tokenHash);
    }

    @Override
    public void deleteAllByUserId(String userId) {
        loginSessionRepository.deleteByUser_UserId(userId);
    }

    @Override
    public void deleteExpired(Instant now) {
        loginSessionRepository.deleteByExpiresAtBefore(now);
    }
}
