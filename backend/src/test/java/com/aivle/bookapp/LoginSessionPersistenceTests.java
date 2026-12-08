package com.aivle.bookapp;

import com.aivle.bookapp.domain.LoginSession;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.repository.LoginSessionRepository;
import com.aivle.bookapp.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolationException;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class LoginSessionPersistenceTests {
    @Autowired LoginSessionRepository sessions;
    @Autowired UserRepository users;
    @Autowired EntityManager entityManager;
    @Autowired Validator validator;

    private final Instant now = Instant.parse("2026-12-08T00:00:00Z");

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "abc", "Ａ", "\u200B", "\u202E", "\u0000", "a\u0301\u0302\u0303"})
    void rejectsInvalidHashInput(String hash) {
        var session = new LoginSession(hash, new User(), now);
        assertThat(validator.validate(session)).anyMatch(
                violation -> violation.getPropertyPath().toString().equals("tokenHash"));
    }

    @Test
    void validatesExactHashFormatAndRequiredFields() {
        for (String hash : new String[]{"a".repeat(63), "a".repeat(65), "A".repeat(64),
                "a".repeat(63) + "\u200B", "a".repeat(63) + "\n"}) {
            assertThat(validator.validate(new LoginSession(hash, new User(), now))).isNotEmpty();
        }
        assertThat(validator.validate(new LoginSession("a".repeat(64), null, null)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("user", "expiresAt");
        assertThat(validator.validate(new LoginSession("0123456789abcdef".repeat(4), new User(), now)))
                .isEmpty();
    }

    @Test
    void persistenceAutomaticallyValidatesHash() {
        User user = createUser("session_user");
        assertThatThrownBy(() -> sessions.saveAndFlush(new LoginSession("invalid", user, now)))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void deletingLoadedSessionClearsCachedEntityAndPreservesPendingChanges() {
        User user = createUser("session_user");
        sessions.saveAndFlush(new LoginSession("a".repeat(64), user, now.plusSeconds(60)));
        assertThat(sessions.findById("a".repeat(64))).isPresent();
        user.setPasswordHash("changed-hash");
        sessions.deleteById("a".repeat(64));
        assertThat(sessions.findById("a".repeat(64))).isEmpty();
        assertThat(users.findById("session_user").orElseThrow().getPasswordHash()).isEqualTo("changed-hash");
    }

    @Test
    void userCanBeDeletedAfterRevokingSessions() {
        User user = createUser("session_user");
        sessions.saveAndFlush(new LoginSession("a".repeat(64), user, now.plusSeconds(60)));
        sessions.deleteByUser_UserId("session_user");
        users.deleteById("session_user");
        users.flush();
        assertThat(users.existsById("session_user")).isFalse();
    }

    @Test
    void validLookupLoadsUserAndRejectsExpirationBoundary() {
        User user = createUser("session_user");
        sessions.save(new LoginSession("a".repeat(64), user, now.plusSeconds(60)));
        sessions.save(new LoginSession("b".repeat(64), user, now));
        sessions.flush();
        entityManager.clear();

        var session = sessions.findByTokenHashAndExpiresAtAfter("a".repeat(64), now).orElseThrow();
        assertThat(Hibernate.isInitialized(session.getUser())).isTrue();
        assertThat(session.getUser().getUserId()).isEqualTo("session_user");
        assertThat(sessions.findByTokenHashAndExpiresAtAfter("b".repeat(64), now)).isEmpty();
        assertThat(sessions.findByTokenHashAndExpiresAtAfter("c".repeat(64), now)).isEmpty();
    }

    @Test
    void logoutDeletesOnlyRequestedSessionAndCanBeRepeated() {
        User user = createUser("session_user");
        sessions.save(new LoginSession("a".repeat(64), user, now.plusSeconds(60)));
        sessions.save(new LoginSession("b".repeat(64), user, now.plusSeconds(60)));

        sessions.deleteById("a".repeat(64));
        sessions.deleteById("a".repeat(64));
        entityManager.clear();
        assertThat(sessions.existsById("a".repeat(64))).isFalse();
        assertThat(sessions.existsById("b".repeat(64))).isTrue();
    }

    @Test
    void revokingAllSessionsPreservesPasswordChangeAndOtherMembers() {
        User user = createUser("session_user");
        User other = createUser("session_other");
        sessions.save(new LoginSession("a".repeat(64), user, now.plusSeconds(60)));
        sessions.save(new LoginSession("b".repeat(64), user, now.plusSeconds(60)));
        sessions.save(new LoginSession("c".repeat(64), other, now.plusSeconds(60)));
        user.setPasswordHash("changed-hash");

        assertThat(sessions.deleteByUser_UserId(user.getUserId())).isEqualTo(2);
        entityManager.clear();
        assertThat(users.findById("session_user").orElseThrow().getPasswordHash()).isEqualTo("changed-hash");
        assertThat(sessions.existsById("a".repeat(64))).isFalse();
        assertThat(sessions.existsById("b".repeat(64))).isFalse();
        assertThat(sessions.existsById("c".repeat(64))).isTrue();
    }

    @Test
    void cleanupDeletesOnlySessionsBeforeCutoff() {
        User user = createUser("session_user");
        sessions.save(new LoginSession("a".repeat(64), user, now.minusSeconds(1)));
        sessions.save(new LoginSession("b".repeat(64), user, now));
        sessions.save(new LoginSession("c".repeat(64), user, now.plusSeconds(1)));

        assertThat(sessions.deleteByExpiresAtBefore(now)).isOne();
        entityManager.clear();
        assertThat(sessions.existsById("a".repeat(64))).isFalse();
        assertThat(sessions.existsById("b".repeat(64))).isTrue();
        assertThat(sessions.existsById("c".repeat(64))).isTrue();
    }

    private User createUser(String userId) {
        User user = new User();
        user.setUserId(userId);
        user.setPasswordHash("test-hash");
        entityManager.persist(user);
        return user;
    }
}
