package com.aivle.bookapp.auth.session;

import com.aivle.bookapp.auth.VerifiedSession;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SessionTokenManagerTest {

    private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");
    private static final Duration TTL = Duration.ofHours(1);
    private static final String USER_ID = "gildong1234";
    private static final String OTHER_USER_ID = "chulsoo5678";

    // 테스트용 저장소 : Map 으로 AuthSessionStore 를 흉내
    static class FakeSessionStore implements AuthSessionStore {

        record Session(String userId, Instant expiresAt) {
        }

        final Map<String, Session> sessions = new HashMap<>();

        @Override
        public void save(String tokenHash, String userId, Instant expiresAt) {
            sessions.put(tokenHash, new Session(userId, expiresAt));
        }

        @Override
        public Optional<String> findUserId(String tokenHash, Instant now) {
            return Optional.ofNullable(sessions.get(tokenHash))
                    .filter(session -> now.isBefore(session.expiresAt()))
                    .map(Session::userId);
        }

        @Override
        public void delete(String tokenHash) {
            sessions.remove(tokenHash);
        }

        @Override
        public void deleteAllByUserId(String userId) {
            sessions.values().removeIf(session -> session.userId().equals(userId));
        }

        @Override
        public void deleteExpired(Instant now) {
            sessions.values().removeIf(session -> !now.isBefore(session.expiresAt()));
        }
    }

    // 같은 저장소를 쓰고 시계만 다른 manager 를 만들어 시간 흐름을 흉내
    private final FakeSessionStore store = new FakeSessionStore();

    private SessionTokenManager managerAt(Instant now) {
        return new SessionTokenManager(store, new SessionProperties(TTL), Clock.fixed(now, ZoneOffset.UTC));
    }

    private final SessionTokenManager manager = managerAt(NOW);


    // 발급, 검증

    @Test
    void 발급한_토큰으로_회원_아이디와_토큰_해시를_찾는다() {
        String token = manager.issue(USER_ID);

        assertThat(manager.verify(token))
                .hasValue(new VerifiedSession(USER_ID, SessionTokenManager.hash(token)));
    }

    @Test
    void 저장소에는_원문이_아니라_해시가_저장된다() {
        String token = manager.issue(USER_ID);
        String tokenHash = SessionTokenManager.hash(token);

        assertThat(tokenHash).matches("[0-9a-f]{64}");          // SHA-256 hex
        assertThat(store.sessions).containsOnlyKeys(tokenHash);  // 원문은 어디에도 없음
    }

    @Test
    void 비어_있거나_모르는_토큰은_통과하지_않는다() {
        assertThat(manager.verify(null)).isEmpty();
        assertThat(manager.verify(" ")).isEmpty();
        assertThat(manager.verify("unknown-token")).isEmpty();
    }


    // 만료

    @Test
    void 만료_직전에는_통과하고_만료_시각부터는_통과하지_않는다() {
        String token = manager.issue(USER_ID);

        assertThat(managerAt(NOW.plus(TTL).minusSeconds(1)).verify(token)).isPresent();
        assertThat(managerAt(NOW.plus(TTL)).verify(token)).isEmpty();
    }

    @Test
    void 로그인할_때_만료된_세션을_정리한다() {
        String oldHash = SessionTokenManager.hash(manager.issue(USER_ID));

        managerAt(NOW.plus(TTL)).issue(OTHER_USER_ID); // 1시간 뒤 다른 회원 로그인

        assertThat(store.sessions).doesNotContainKey(oldHash); // 만료 판정이 아니라 실제로 지워짐
    }

    @Test
    void 유효시간이_0_이하이면_시작하지_않는다() {
        assertThatThrownBy(() -> new SessionTokenManager(store, new SessionProperties(Duration.ZERO)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new SessionTokenManager(store, new SessionProperties(null)))
                .isInstanceOf(IllegalStateException.class);
    }


    // 무효화

    @Test
    void revoke_는_그_토큰만_끊는다() {
        String laptop = manager.issue(USER_ID);
        String phone = manager.issue(USER_ID);

        manager.revoke(SessionTokenManager.hash(laptop));

        assertThat(manager.verify(laptop)).isEmpty();
        assertThat(manager.verify(phone)).isPresent();
    }

    @Test
    void revokeAll_은_그_회원의_모든_토큰을_끊고_다른_회원은_그대로다() {
        String laptop = manager.issue(USER_ID);
        String phone = manager.issue(USER_ID);
        String other = manager.issue(OTHER_USER_ID);

        manager.revokeAll(USER_ID);

        assertThat(manager.verify(laptop)).isEmpty();
        assertThat(manager.verify(phone)).isEmpty();
        assertThat(manager.verify(other)).isPresent();
    }
}
