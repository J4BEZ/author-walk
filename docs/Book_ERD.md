# 작가의 산책 | Spring Boot ERD 설계서

| 항목 | 내용 |
|---|---|
| 버전 | v0.4 |
| 갱신일 | 2026-12-08 |
| 기준 | `dev-backend` 커밋 `67e32f9` |
| 목적 | React의 데이터 계약을 유지하면서 json-server를 Spring Boot + JPA + 관계형 DB로 교체 |
| 범위 | 회원, 작품, 표지 경로, 회원별 좋아요, 로그인 세션 저장 모델 |

## 1. ERD

```mermaid
erDiagram
    USERS ||--o{ BOOKS : owns
    USERS ||--o{ BOOK_LIKES : registers
    USERS ||--o{ LOGIN_SESSIONS : holds
    BOOKS ||--o{ BOOK_LIKES : receives
    USERS {
        VARCHAR(15) user_id PK
        VARCHAR(255) password_hash
        VARCHAR(16) role
        TIMESTAMP created_at
    }
    BOOKS {
        BIGINT id PK
        VARCHAR(400) title
        VARCHAR(60) author
        TEXT description
        TEXT content
        VARCHAR(15) user_id FK
        VARCHAR(512) cover_image_url
        VARCHAR(512) cover_thumbnail_url
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }
    BOOK_LIKES {
        BIGINT id PK
        BIGINT book_id FK
        VARCHAR(15) user_id FK
    }
    LOGIN_SESSIONS {
        VARCHAR(64) token_hash PK
        VARCHAR(15) user_id FK
        TIMESTAMP expires_at
    }
```

- 작품마다 회원 한 명이 소유자로 필요하다. `books.user_id`와 `book_likes.user_id`는 모두 문자열 PK인 `users.user_id`를 참조한다.
- 회원과 작품의 좋아요 관계는 다대다이다. `book_likes`는 자동 생성되는 단일 PK `id`를 사용하며, `UNIQUE (book_id, user_id)`로 동일 회원의 동일 작품 좋아요를 한 건으로 제한한다.
- 작품 삭제 시 `book_likes.book_id`의 `ON DELETE CASCADE`로 해당 좋아요 행을 삭제한다. 회원을 참조하는 FK의 삭제 순서는 탈퇴 서비스에서 관리한다.
- SQL 타입은 JPA 매핑을 읽기 쉽게 표시했다. 장문 및 시간 컬럼의 물리 타입은 DB 방언에 따라 달라질 수 있다.

## 2. Book 엔티티

| Java 필드 | DB 컬럼 | 제약 및 동작 |
|---|---|---|
| `id` | `id` | Long PK, IDENTITY |
| `title` | `title` | NOT NULL, `@SafeTitle`로 한 줄 제목 1~100자 검증 |
| `author` | `author` | NOT NULL, 2~15자. 화면에 표시할 작가명 또는 필명 |
| `description` | `description` | NOT NULL, 기본 빈 문자열, 0~500자 |
| `content` | `content` | NOT NULL, 화면상 공백만으로 구성된 본문 금지, 줄바꿈 허용 |
| `owner` | `user_id` | 필수 지연 로딩 관계, 저장 후 FK 갱신 제한, `idx_books_user_id` 인덱스 |
| `coverImageUrl` | `cover_image_url` | NULL 허용, 원본 이미지 경로 |
| `coverThumbnailUrl` | `cover_thumbnail_url` | NULL 허용, 목록용 썸네일 경로 |
| `createdAt` | `created_at` | NOT NULL, Instant, 최초 저장 시 기본 설정 |
| `updatedAt` | `updated_at` | NOT NULL, Instant, 최초 저장 및 엔티티 갱신 시 설정 |

- 작품 응답에는 `getUserId()`를 통해 소유자의 로그인 ID가 노출된다. `owner` 관계 객체는 JSON에서 제외된다.
- 제목·작가명·소개에 적용하는 입력 길이는 Java 정규식 `\X`로 세는 사용자 인식 문자 단위다. 텍스트 검증에는 보이지 않는 문자와 과도한 결합 문자 검사도 포함된다. 복합 이모지 등을 사용할 때 입력 검증 통과 여부와 DB 컬럼 길이 충족 여부는 별도로 확인해야 한다.
- `coverThumbnailUrl`은 초기 `db.json`에서 누락될 수 있다. 이관 시 경로가 있는 값은 보존하고 누락된 값은 `null`로 저장한다.
- 등록 시 서비스가 인증된 회원을 소유자로 연결한다. 수정·삭제는 소유자 또는 관리자가 할 수 있다. 표지 저장 시 원본과 썸네일 경로를 기록한다.
- BOOK-07·08의 `genre`, `summary`, `warnings`는 생성 요청과 응답에 쓰인다. 사용자가 생성된 소개를 작품 소개로 저장할 때는 기존 `description`을 사용한다.

## 3. User 엔티티

| Java 필드 | DB 컬럼 | 제약 및 동작 |
|---|---|---|
| `userId` | `user_id` | String PK, 갱신 제한, 영문·숫자·밑줄 2~15자. Bean Validation 및 DB CHECK 적용 |
| `passwordHash` | `password_hash` | NOT NULL, 공백 금지, JSON 직렬화 제외 |
| `role` | `role` | NOT NULL, 문자열 enum `user` / `admin`, 기본 `user` |
| `createdAt` | `created_at` | NOT NULL, Instant, 최초 저장 시 기본 설정 |

로그인 ID를 PK로 쓰는 구조는 ID 변경을 지원하지 않는 현재 범위에 맞는다. 로그인 ID 변경이 요구되면, 작품과 좋아요 양쪽 FK가 영향을 받으므로 내부 식별자 분리 여부를 다시 검토한다.

## 4. BookLike 엔티티 및 좋아요 집계

| Java 필드 | DB 컬럼 | 제약 및 동작 |
|---|---|---|
| `id` | `id` | Long PK, IDENTITY |
| `book` | `book_id` | NOT NULL, `books.id` FK, 작품 삭제 시 연쇄 삭제 |
| `user` | `user_id` | NOT NULL, `users.user_id` FK |

- `uk_book_likes_book_user`가 `(book_id, user_id)` 조합의 유일성을 보장한다.
- `BookLikeRepository`는 작품·회원별 존재 여부와 단건 조회, 작품별 행 수 집계를 제공한다.
- `BookResponse.likes`는 작품의 좋아요 행 수이며, `liked`는 요청 회원의 좋아요 행 존재 여부다. 작품 목록은 총합과 회원별 상태를 일괄 조회한다. `POST /books/{id}/likes`에서 등록·취소를 처리하며 동시 토글 정책은 후속 범위다.

## 5. LoginSession 엔티티

| Java 필드 | DB 컬럼 | 제약 및 동작 |
|---|---|---|
| `tokenHash` | `token_hash` | VARCHAR(64) PK, 소문자 SHA-256 hex, 갱신 제한 |
| `user` | `user_id` | NOT NULL, `users.user_id` FK, 지연 로딩, 갱신 제한, `idx_login_sessions_user_id` 인덱스 |
| `expiresAt` | `expires_at` | NOT NULL, Instant, 갱신 제한, `idx_login_sessions_expires_at` 인덱스 |

로그인 시 세션을 저장하고 Bearer 토큰의 해시로 세션과 만료 여부를 확인한다. 회원 탈퇴 시 서비스에서 회원의 세션을 삭제한 뒤 회원을 삭제한다.

## 6. 이관과 구현 검토

| 항목 | 확인 사항 |
|---|---|
| 회원·작품 이관 | 아이디 중복과 해시 호환성을 확인한 뒤 회원을 먼저 적재한다. 작품은 ID·소유자·날짜를 보존하고 누락 또는 고아 소유자를 확인한다. 명시적 작품 ID 적재 후에는 IDENTITY의 다음 값을 조정한다. |
| 표지 이관 | 기존 `/covers/{uuid}/...` 경로를 유지하고 파일은 별도로 복사한다. |
| 기존 좋아요 | 기존 누적치로는 누른 회원을 복원할 수 없다. 집계를 회원별 행 수로 전환할 때 기존 누적치 표시 여부를 확정해야 한다. |
| PostgreSQL 스키마 | 로컬은 H2 인메모리 DB와 `data.sql` 시드를 사용한다. PostgreSQL은 `ddl-auto: validate`로 시작하므로 `login_sessions`를 포함한 테이블·인덱스·제약을 마이그레이션으로 준비한다. |
| AI 구독·생성량 | 구독 권한과 잔여 생성량을 지속적으로 관리할 때 저장 구조를 추가한다. 테이블과 차감 기준은 정책 확정 후 설계한다. |
