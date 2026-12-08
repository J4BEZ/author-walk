-- 기존 users 테이블이 있는 PostgreSQL DB에 한 번 적용합니다.
BEGIN;
CREATE TABLE login_sessions (
    token_hash VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(15) NOT NULL,
    expires_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_login_sessions_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);
CREATE INDEX idx_login_sessions_user_id ON login_sessions (user_id);
CREATE INDEX idx_login_sessions_expires_at ON login_sessions (expires_at);
COMMIT;
