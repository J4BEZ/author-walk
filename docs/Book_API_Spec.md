# 작가의 산책 | Spring Boot API 정의서

| 항목 | 내용 |
|---|---|
| 버전 | v0.5 |
| 갱신일 | 2026-12-08 |
| 기준 | `dev` (PR #73 병합 후) · BOOK-07·08 구현 완료 |
| 목적 | 기존 React의 API 계약을 최대한 유지하면서 Spring Boot로 전환 |
| 기본 URL | 현재 json-server `http://localhost:3000` · Spring Boot 연동 대상 `http://localhost:8080` |
| 데이터 형식 | JSON, camelCase, UTF-8 |

## 1. 필수 API 목록 (8개)

아래 표는 Spring Boot 전환 목표 계약이다.

| ID | Method | Endpoint | 기능 | 권한 | 성공 응답 | 프론트 함수 |
|---|---|---|---|---|---|---|
| BOOK-01 | GET | `/books` | 전체 작품 조회 | 누구나 | 200, BookResponse[] | `getBooks()` |
| BOOK-02 | GET | `/books/{id}` | 상세 조회 | 누구나 | 200, BookResponse | `getBook(id)` |
| BOOK-03 | POST | `/books` | 작품 등록 | 로그인 | 201, BookResponse | `createBook(input, token)` |
| BOOK-04 | PATCH | `/books/{id}` | 작품 부분 수정 및 AI 표지 저장 | 소유자 또는 admin | 200, BookResponse | `updateBook()`, `saveCover()` |
| BOOK-05 | DELETE | `/books/{id}` | 작품 삭제 | 소유자 또는 admin | 204 No Content | `deleteBook(id, token)` |
| BOOK-06 | GET | `/books/mine` | 내 작품 전체 조회 | 로그인 | 200, BookResponse[] | `getMyBooks(token)` |
| BOOK-07 | POST | `/books/summary` | 작품 내용 요약 및 분석 | 로그인 | 200, BookAnalysisResponse | `summarizeBook({ title, content }, token)` |
| BOOK-08 | POST | `/books/cover/generate` | 요약 기반 AI 표지 이미지 생성 | 로그인 + 관리자 (정책 확정 전) | 200, CoverGenerationResponse | `generateBookCover(input, token)` |

- `{id}`는 작품의 숫자 PK이며 Java에서는 `Long`으로 처리한다.
- POST/PATCH는 `Content-Type: application/json`, 보호된 API는 `Authorization: Bearer <token>`를 사용한다.
- 프론트 공통 `request()`는 `204 No Content`를 받으면 `res.json()`을 호출하지 않고 성공 처리하도록 수정한다.
- 기존 프론트는 `/books`의 응답을 배열로 직접 사용한다. Spring Data `Page` 객체로 변경하지 않는다. 검색/정렬/기간/개수 조건은 현재 프론트에서 처리한다.

## 2. 공통 응답: BookResponse

등록·수정·상세 응답은 `BookResponse` 객체를 반환하고, 목록은 `BookResponse[]`를 반환한다.

```json
{
  "id": 1,
  "title": "새벽의 등대",
  "author": "홍길동",
  "description": "외딴섬 등대지기의 이야기",
  "content": "안개가 짙은 새벽, 등대의 불빛이 켜졌다.",
  "userId": "writer01",
  "coverImageUrl": null,
  "coverThumbnailUrl": null,
  "createdAt": "2026-12-04T02:00:00.000Z",
  "updatedAt": "2026-12-04T02:00:00.000Z",
  "likes": 0,
  "liked": false
}
```

| 필드 | JSON 타입 | 정책 |
|---|---|---|
| id | number | 서버 생성, 양의 정수 |
| title | string | 작품 제목 1~100자 |
| author | string | 작가명 2~15자 |
| description | string | 작품 소개 0~500자, 기본 빈 문자열 |
| content | string | 공백 불가, 최대 길이 추후 결정 |
| userId | string | 로그인 계정 ID, 서버 지정 |
| coverImageUrl | string 또는 null | 서버 저장 원본 이미지 경로 |
| coverThumbnailUrl | string 또는 null | 서버 저장 썸네일 경로 |
| createdAt / updatedAt | string | UTC ISO 8601 |
| likes | number | 작품의 `book_likes` 행 수 |
| liked | boolean | 요청 회원의 좋아요 여부. 비로그인 조회는 `false` |

## 3. 상세 명세

### BOOK-01 — GET /books

- 요청 본문은 없으며 인증은 선택이다. 유효한 세션을 보내면 회원별 `liked`를 반환한다.
- 처리: 전체 작품 조회. 현재 화면의 검색·정렬은 `queryBooks()`로 유지한다.
- 성공 `200 OK`: `BookResponse[]`. 작품이 없으면 `[]`를 반환한다.
- 실패 `500`: 내부 오류 JSON.

### BOOK-02 — GET /books/{id}

- 요청 예시 `GET /books/1`. 본문은 없으며 인증은 선택이다.
- 성공 `200 OK`: `BookResponse` 객체.
- 작품을 찾을 수 없으면 `404`와 `{"message":"작품을 찾을 수 없습니다. id: 1"}`을 반환한다. ID 형식이 잘못되면 `400`을 반환한다.

### BOOK-03 — POST /books

- 헤더: Bearer 세션 토큰 필수.
- 요청 예시:

```json
{
  "title": "새벽의 등대",
  "author": "홍길동",
  "description": "외딴섬 등대지기의 이야기",
  "content": "안개가 짙은 새벽, 등대의 불빛이 켜졌다.",
  "coverImageUrl": null
}
```

| 요청 필드 | 필수 여부 | 처리 |
|---|---|---|
| title, author, content | 필수 | 제목은 한 줄 1~100자, 작가명은 2~15자, 본문은 화면상 공백만 입력할 수 없고 줄바꿈 허용 |
| description | 선택 | 생략 시 빈 문자열, 0~500자, 줄바꿈 허용. 저장 값은 NOT NULL |
| coverImageUrl | 선택 | 미전송/null/빈 문자열은 표지 없음, Data URL은 이미지 저장 |
| id, userId, createdAt, updatedAt, coverThumbnailUrl | 읽기 전용 | 서버가 결정하며 소유자 ID는 인증된 회원에서 가져오는 것이 목표다. |

문자 수는 사용자 인식 문자 단위로 세며, 보이지 않는 문자와 과도한 결합 문자도 검증한다. 현재 POST는 `@Valid`를 적용한다. 등록 서비스가 인증된 회원을 `owner`로 연결한다.

- 처리: 인증 → 검증 → 표지 저장(있을 때) → DB 등록 → 응답 DTO 반환.
- 성공 `201 Created`: 저장된 `BookResponse` (id, userId 및 경로 포함). `Location: /books/{id}` 헤더 추가 가능.
- 실패 `400` 잘못된 입력/표지, `401` 인증 실패, `500` 저장 실패.

### BOOK-04 — PATCH /books/{id}

서비스에서 소유자·관리자 권한을 확인하고 표지 저장·교체·삭제를 처리한다.

- 헤더: Bearer 세션 토큰 필수. 본인 작품 또는 관리자만 수정.
- 요청 예시 (일반 수정):

```json
{
  "title": "새벽의 등대 (개정)"
}
```

- 수정 가능: `title`, `author`, `description`, `content`, `coverImageUrl`.
- 생략 필드는 그대로 유지한다. 일반 텍스트 필드에 명시적 null이 오면 `400`을 반환하도록 제안한다. `coverImageUrl: null`은 표지 삭제를 의미한다.
- `updatedAt`은 서버가 갱신한다. `id`, `userId`, `createdAt`, `updatedAt`, `coverThumbnailUrl`은 읽기 전용이다. 현재 서비스는 null이 아닌 텍스트 필드를 반영하고 저장 시 검증한다. 소개를 생략하면 요청 객체의 기본값인 빈 문자열이 반영될 수 있어, 필드 생략을 보존하는 동작은 후속 구현이 필요하다.
- Spring에서는 PATCH 필드의 미전송과 명시적 null을 구분해야 한다 (예: Jackson `JsonNode` 또는 필드 존재 여부를 추적하는 DTO).
- 성공 `200 OK`: 수정된 `BookResponse`. 실패 `400`, `401`, `403`, `404`, `500`.

#### AI 표지 저장 — 동일한 PATCH 사용

과제 기준: 표지 저장 시 별도 엔드포인트를 만들지 않고 **coverImageUrl 한 필드만** 전송한다.

```http
PATCH /books/1
Content-Type: application/json
Authorization: Bearer <token>
```

```json
{
  "coverImageUrl": "data:image/png;base64,..."
}
```

위 `...`는 실제 Base64 이미지 데이터의 자리 표시자다. 생성 API 호출과 DB 저장은 별도 작업이다.

| coverImageUrl 값 | 서버 동작 |
|---|---|
| 필드 생략 | 기존 원본/썸네일 유지 |
| 정상 이미지 Data URL | 신규 파일 저장, 원본/썸네일 주소 교체 |
| null 또는 빈 문자열 | 두 주소를 null로 변경, 기존 파일 제거 |
| 현재 저장된 경로와 동일 | 기존 표지 유지 |
| 임의 외부 URL 또는 비정상 Data URL | 400 |

성공 `200 OK`: `BookResponse`를 반환하되 표지 주소는 다음과 같이 변경된다.

```json
{
  "coverImageUrl": "/covers/123e4567-e89b-42d3-a456-426614174000/original.png",
  "coverThumbnailUrl": "/covers/123e4567-e89b-42d3-a456-426614174000/thumbnail.webp"
}
```

위는 전체 응답 중 변경되는 두 필드만 발췌한 예시다. 기존 `saveCover()`는 내부적으로 `updateBook()`을 호출하므로 실제 전송에는 `updatedAt`이 추가된다. Spring Boot의 목표 계약에서 `updatedAt`은 읽기 전용이다. 과제 요구대로 엄격히 한 필드만 보내려면 `saveCover()`에서 PATCH를 직접 호출하도록 소폭 수정한다. 작품 등록 시 미리 생성한 표지는 POST에서도 수용한다.

기존 표지 저장 정책은 다음과 같다. PNG/JPEG/WebP Data URL, 디코딩 후 최대 7 MiB, 이미지 픽셀 수 최대 4096×4096, 원본 PNG 및 폭 최대 320px WebP 썸네일(품질 80). Spring Boot에서 WebP 인코딩/디코딩 지원 여부와 JSON 요청 크기 제한을 별도 확인한다. DB 커밋 후 이전 파일 삭제, 실패 시 신규 파일 정리, 동시에 같은 작품을 수정하는 요청의 경쟁 상태 방지가 필요하다.

### BOOK-05 — DELETE /books/{id}

- 요청 예시: `DELETE /books/1` (본문 없음, Bearer 세션 토큰 필수).
- 처리: 인증 → 소유자/admin 확인 → 작품 삭제(`BOOK_LIKES` 연쇄 삭제) → DB 커밋 성공 후 관련 표지 파일 제거.
- 성공 `204 No Content` (응답 본문 없음). 프론트는 성공 응답을 받으면 목록 상태에서 해당 작품을 제거한다.
- 실패 `401`, `403`, `404`, `500`.

### BOOK-06 — GET /books/mine

- 구현 상태: 백엔드와 프론트 연동 완료.
- 요청: `Authorization: Bearer <token>` 필수. 요청 본문과 쿼리 파라미터는 없다.
- 처리: 인증 토큰으로 회원을 식별하고, 해당 회원이 소유한 모든 작품을 조회한다. 관리자도 이 경로에서는 본인 작품을 조회한다.
- 성공 `200 OK`: `BookResponse[]` JSON 배열. 등록한 작품이 없으면 `[]`를 반환한다. 페이지네이션과 서버 정렬 조건은 정의하지 않는다.
- 실패: 토큰이 누락되었거나 유효하지 않으면 `401`, 내부 오류는 `500`. 응답 형식은 4절을 따른다.

### BOOK-07 — POST /books/summary

- 작품 등록·수정 화면에서 편집 중인 원고를 백엔드에 보내 요약한다. 작품 ID 없이 호출할 수 있다.
- 헤더는 `Authorization: Bearer <token>`과 `Content-Type: application/json`을 사용한다. Bearer 토큰은 서버 세션으로 검증한다.
- 요청 본문은 `title`(작품 제목)과 `content`(작품 본문)를 문자열로 받는다. 두 필드 모두 필수이며 공백만 입력하면 `400`을 반환한다. 본문은 100,000자 이하이며 초과하면 `400`을 반환한다.
- 서버는 `OPENAI_API_KEY`로 외부 AI를 호출한다. 성공 시 `200 OK`와 아래 필드를 반환한다. 응답은 기존 작품 분석 화면에서 사용하는 형식에 맞춘다.

| 응답 필드 | 타입 | 의미 |
|---|---|---|
| `genre` | string | 작품 장르, 최대 100자 |
| `introduction` | string | 독자용 작품 소개, 최대 500자 |
| `summary` | string | 표지 제작용 요약, 최대 2,000자 |
| `warnings` | string[] | 분석 결과의 주의 사항, 최대 5개 및 항목당 300자. 없으면 `[]` |

### BOOK-08 — POST /books/cover/generate

- 작품 등록·수정 화면에서 BOOK-07의 요약 또는 사용자가 편집한 요약으로 표지 이미지 한 장을 생성한다. 작품 ID 없이 호출할 수 있다. 본문 기반 표지는 프론트가 BOOK-07로 장르·요약을 받은 뒤 이 API를 호출한다.
- BOOK-07과 동일한 헤더를 사용한다. 서버는 로그인 회원을 식별하고 생성 권한을 확인한 뒤 `OPENAI_API_KEY`로 외부 AI를 호출한다. 구독 정책 확정 전까지는 관리자만 생성할 수 있으며, 그 외 회원은 `403`을 받는다. 생성 한도(`429`)는 미구현이며, 구독과 생성량 차감 기준은 [구독 기반 AI 표지 생성 기획안](docs_planning/businessTOBE.md)에서 확정한다.
- 요청 본문의 `title`, `author`, `genre`, `summary`는 필수 문자열이다. `title`과 `author`는 BOOK-03의 규칙을 따르며, `genre`와 `summary`는 BOOK-07의 길이 상한을 적용한다. 선택 필드 `quality`는 `low`, `medium`, `high`, `auto` 중 하나이며 기본값은 `medium`이다.
- 성공 `200 OK`는 `{"coverImageDataUrl":"data:image/png;base64,<base64>"}` 형식으로 미리보기 이미지를 반환한다. 서버는 BOOK-04의 업로드 제한을 충족하는 이미지를 반환한다.
- 생성 결과는 작품에 자동 저장되지 않는다. 사용자가 표지를 선택하면 프론트는 `coverImageDataUrl` 값을 `coverImageUrl`로 보내 신규 작품은 BOOK-03, 기존 작품은 BOOK-04로 저장한다.

BOOK-07·08의 공통 오류는 잘못된 입력 `400`, 유효한 세션 없음 `401`, 적용 중인 요청 한도 초과 `429`, 외부 AI 호출 실패 `502`, 호출 타임아웃 `504`, 서버 내부 오류 `500`이다. BOOK-08의 생성 권한이 없으면 `403`을 반환한다. 오류 본문은 4절의 `message` 형식을 따르며, 서버 API 키와 외부 AI의 원본 오류는 응답에 포함하지 않는다.

## 4. 오류 응답 및 인증 정책

| HTTP 상태 | 의미 | 예시 |
|---|---|---|
| 400 | 입력 검증 오류 | `{"message":"작품 제목을 입력해주세요"}` |
| 401 | 세션 토큰 누락·만료·검증 실패 | `{"message":"로그인이 필요합니다."}` |
| 403 | 소유자 또는 관리자가 아님 | `{"message":"권한이 없습니다."}` |
| 404 | 작품이 없음 | `{"message":"작품을 찾을 수 없습니다. id: 1"}` |
| 404 | 회원이 없음 | `{"message":"회원을 찾을 수 없습니다. ID: writer01"}` |
| 404 | 등록되지 않은 요청 경로 | `{"message":"요청 경로를 찾을 수 없습니다."}` |
| 500 | 내부 오류 | `{"message":"서버 오류가 발생했습니다."}` |

`/auth/me`에서 토큰에 해당하는 회원이 없는 경우는 인증 실패로 `401`을 반환한다.

PR #33의 `GlobalExceptionHandler`와 `ApiErrorResponse`가 공통 오류 응답을 처리한다. `@Valid` 요청 검증 실패는 `message`와 필드별 `errors`를 반환하며, DB 제약 위반은 `409`와 일반 충돌 메시지를 반환한다. `401`·`403`으로 인증·인가 실패를 구분한다. 회원가입 필드별 오류가 필요한 경우 `{"errors":{"userId":"이미 사용 중인 아이디입니다."}}` 형식을 유지한다. 내부 스택, 해시, 토큰 등은 응답에 포함하지 않는다. 프론트 `booksApi.js`는 401/403을 `NOT_OWNER`, 404를 숫자 `404`로 변환하므로 HTTP 상태가 중요하다.

## 5. UserController 인증 API와 호환 API

작품 CRUD 5개와 별도로, Spring Boot에서 로그인과 작품 쓰기 권한을 연동하려면 아래 인증 API를 구현한다. 기존 프론트의 `authApi.js`가 호출하는 `/auth` 경로와 응답 구조를 유지한다.

### UserController 엔드포인트

| ID | Method | Endpoint | 권한 | 성공 응답 | 프론트 함수 |
|---|---|---|---|---|---|
| USER-01 | POST | `/auth/signup` | 공개 | 201, `{message}` | `signup(userId, password)` |
| USER-02 | POST | `/auth/login` | 공개 | 200, `{token}` | `login(userId, password)` |
| USER-03 | GET | `/auth/me` | Bearer 세션 토큰 필수 | 200, `{user:{userId,role}}` | `getMe(token)` |
| USER-04 | GET | `/auth/userIdAvailability?userId={userId}` | 공개 | 200, `{available}` | `checkUserIdAvailability(userId)` (구현 완료) |
| USER-05 | PATCH | `/auth/me/password` | Bearer 토큰 필수 | 204 No Content | `changePassword(token, currentPassword, newPassword)` (구현 완료) |
| USER-06 | DELETE | `/auth/me` | Bearer 토큰 필수 | 204 No Content | `withdrawAccount(token)` (구현 완료) |
| USER-07 | POST | `/auth/logout` | Bearer 토큰 필수 | 204 No Content | `logout(token)` (구현 완료) |

`UserController`에는 `@RequestMapping("/auth")`를 두고, 각각 `@PostMapping("/signup")`, `@PostMapping("/login")`, `@GetMapping("/me")`으로 매핑한다. POST 요청은 `Content-Type: application/json`을 사용한다.

#### USER-01 — POST /auth/signup

- 요청 필드 `userId`와 `password`는 모두 필수 문자열이다. `userId`는 영문·숫자·밑줄 2~15자, `password`는 공백 없이 8~15자이며 영문·숫자·특수문자를 각각 하나 이상 포함한다.
- 서버는 비밀번호를 해시로 저장하고 신규 회원의 `role`을 `user`로 지정한다. 중복 가입은 DB의 `users.user_id` 유니크 제약으로도 방지하며, 동시 가입으로 제약을 위반한 경우도 `409`로 처리한다.
- 성공 `201 Created` 예시 — `{"message":"writer01 성공적으로 생성되었습니다."}`
- 입력 오류 `400 Bad Request` 예시 — `{"errors":{"password":"비밀번호를 입력해 주세요."}}`
- 중복 아이디 `409 Conflict` — `{"errors":{"userId":"이미 사용 중인 아이디입니다."}}`

#### USER-02 — POST /auth/login

- 본문으로 `userId`와 `password`를 받는다. 검증 후 세션 토큰을 발급하고 SHA-256 해시와 만료 시각을 `login_sessions`에 저장한다.
- 성공 `200 OK` 예시 — `{"token":"<token>"}`
- 아이디가 없거나 비밀번호가 일치하지 않으면 동일하게 `401 Unauthorized`와 `{"message":"아이디 또는 비밀번호가 맞지 않습니다."}`를 반환한다.

#### USER-03 — GET /auth/me

- 요청 본문 없이 `Authorization: Bearer <token>`를 보낸다.
- 전달받은 토큰의 해시로 세션을 찾고 만료 여부를 확인한 뒤 해당 회원을 조회한다. `role`은 회원의 현재 권한이다.
- 성공 `200 OK` 예시 — `{"user":{"userId":"writer01","role":"user"}}`
- 토큰 누락·만료·검증 실패 또는 회원이 존재하지 않으면 `401 Unauthorized`와 `{"message":"로그인이 필요합니다."}`를 반환한다.

세션 유효 기간은 `SESSION_TTL`로 설정하며 기본값은 1시간이다. 세션 방식으로 전환한 뒤에는 다시 로그인한다.

USER-04~07은 백엔드와 프론트에 구현되어 있다. `204 No Content`는 본문 없이 반환한다.

#### USER-04 — GET /auth/userIdAvailability

- 요청 예시 `GET /auth/userIdAvailability?userId=writer01`. 본문과 인증은 필요하지 않다.
- `userId`는 필수이며 영문·숫자·밑줄 2~15자를 허용한다. 생략하거나 형식이 잘못되면 `400 Bad Request`를 반환한다.
- 성공 `200 OK`의 `{"available":true}`는 조회 시점에 사용 가능한 아이디이며, `{"available":false}`는 이미 사용 중인 아이디다.
- 확인 이후 다른 요청이 같은 아이디로 가입할 수 있다. 회원가입 API는 DB 제약을 기준으로 중복 시 `409 Conflict`를 반환한다.

#### USER-05 — PATCH /auth/me/password

- `Authorization: Bearer <token>`와 JSON 본문이 필요하다. 회원은 토큰으로 식별한다.
- 요청 예시 `{"currentPassword":"Current1!","newPassword":"Updated2!"}`. 두 필드는 필수이며 신규 비밀번호에는 회원가입의 비밀번호 규칙을 적용한다.
- 현재 비밀번호를 검증하고 신규 비밀번호 해시를 저장한다. 해당 회원의 기존 로그인 세션을 모두 무효화하고 `204 No Content`를 반환한다.
- 본문 검증 실패 또는 현재 비밀번호 불일치는 `400 Bad Request`와 해당 필드의 `errors`를 반환한다. 토큰이 없거나 유효하지 않으면 `401 Unauthorized`를 반환한다.

#### USER-06 — DELETE /auth/me

- `Authorization: Bearer <token>`가 필요하다. 요청 본문이나 별도 동의 값 없이 토큰으로 식별한 본인 계정을 탈퇴 처리한다.
- 회원이 다른 작품에 남긴 좋아요, 회원 소유 작품, 로그인 세션, 회원 계정을 같은 DB 트랜잭션에서 삭제한다. 소유 작품이 삭제될 때 해당 작품에 달린 모든 좋아요도 FK의 연쇄 삭제로 정리된다.
- DB 커밋이 성공하면 삭제된 작품의 관련 표지 파일을 정리한다. 탈퇴 성공 응답은 `204 No Content`이며, 기존 토큰은 무효화되고 프론트는 저장한 토큰을 지운다.
- 토큰이 없거나 유효하지 않으면 `401 Unauthorized`를 반환한다.

#### USER-07 — POST /auth/logout

- `Authorization: Bearer <token>`가 필요하며 요청 본문은 없다.
- 서버는 요청에 사용된 토큰을 만료 시각까지 재사용할 수 없도록 처리하고 `204 No Content`를 반환한다. 프론트는 저장한 토큰과 로그인 상태를 지운다.
- 토큰이 없거나 만료됐거나 이미 무효화됐으면 `401 Unauthorized`를 반환한다. 프론트는 이 경우에도 남아 있는 토큰을 지운다.

### 기타 호환 API

기존 표지 조회 호환을 위해 다음 요청을 구현한다.

| Method | Endpoint | 요청 | 성공 응답 | 권한 |
|---|---|---|---|---|
| GET | `/covers/{uuid}/original.png` | 없음 | 200, image/png | 공개 |
| GET | `/covers/{uuid}/thumbnail.webp` | 없음 | 200, image/webp | 공개 |

- 전환 참고로 기존 json-server의 좋아요는 공개 누적 증가 방식이다. Spring Boot의 회원별 토글로 전환할 때 프론트에 세션 토큰과 변경된 응답 처리를 연결한다.
- 표지 파일 경로 검증 및 공개 읽기 제한, CORS, 캐시 헤더 고려. `/users`, `/db` 공개 API는 만들지 않는다.
- 기존 서버가 지원하는 PUT은 현재 프론트가 사용하지 않아 필수 범위에서 제외한다. 서버 기반 작품 요약과 AI 표지 생성은 3절의 BOOK-07·08을 따른다.

### 회원별 좋아요 토글

`BookController`와 `BookLikeService`에서 로그인 회원의 좋아요 토글을 처리한다.

| 항목 | 토글 설계안 |
|---|---|
| 요청 | `POST /books/{id}/likes`, 본문 없음, Bearer 세션 토큰 필수 |
| 동작 | 해당 회원의 좋아요 행이 없으면 등록하고 있으면 삭제 |
| 성공 | `200 OK`, 예시 `{"liked":true,"likes":12}`. `liked`는 요청한 회원의 변경 후 상태다. |
| 오류 | 누락되거나 유효하지 않은 인증은 `401`, 없는 작품은 `404` |

- 회원별 상태는 `BOOK_LIKES`의 행 존재 여부로 확인한다. 목록과 상세 조회도 `BookResponse`로 회원별 `liked`를 전달한다.
- DB의 `(book_id, user_id)` 유니크 제약으로 중복을 막는다. 등록·취소와 변경 후 행 수 조회는 같은 트랜잭션에서 처리하며, 동시 토글 처리는 후속 구현 범위다. 좋아요 변경 시 작품의 `updatedAt`은 유지한다.

## 6. Spring Boot 연결 및 구현 순서

### 현재 구현 상태

| 영역 | 코드에 반영된 내용 | 연동에 필요한 작업 |
|---|---|---|
| 작품 CRUD | 등록 소유자 연결, 수정·삭제 권한 확인, `BookResponse`, 표지 저장·정리, BOOK-06 내 작품 조회 및 프론트 연동이 구현되어 있다. | 내 작품 조회 권한 및 응답 검증 |
| 회원 | 회원가입, 세션 발급 및 검증, 아이디 중복 확인, 비밀번호 변경 시 기존 세션 무효화, 탈퇴, 로그아웃이 구현되어 있다. | 보호된 API에서 무효화된 토큰 거부 확인 |
| CORS | `APP_CORS_ALLOWED_ORIGINS`로 허용 Origin을 설정한다. 기본값은 `http://localhost:5173`이다. | 배포 환경에서 실제 프론트 Origin을 등록하고 검증 |

작품·회원·좋아요·로그인 세션 저장 모델은 [Book_ERD.md](Book_ERD.md)를 참고한다.

```mermaid
flowchart LR
    A[React] --> B[booksApi / client.js]
    B --> C[Spring Boot Controller]
    C --> D[Service / 인증 및 권한]
    D --> E[JPA Repository]
    E --> F[(관계형 DB)]
    D --> G[표지 파일 저장소]
```

| 단계 | 구현 사항 |
|---|---|
| 1 | 기존 데이터 이관 정책과 PostgreSQL 스키마 마이그레이션 확정 |
| 2 | 작품 조회 API의 응답 DTO 및 오류 상태 매핑 검증 |
| 3 | 로그인 세션 기반 인증·인가와 로그아웃 및 비밀번호 변경 시 세션 무효화를 검증 |
| 4 | React `.env`에 `VITE_API_URL=http://localhost:8080` 설정, Vite 재시작, 허용할 Origin에 `http://localhost:5173` 추가; 배포 주소 별도 설정 |
| 5 | 표지 파일 저장 및 `/covers` 제공, 좋아요 API 호환 및 E2E 테스트 |
| 6 | 프론트 `/my-books` 화면이 `GET /books/mine`을 호출하고 로그인 회원의 소유 작품만 표시하는지 검증 |
| 7 | 서버 기반 요약과 표지 생성 API를 추가하고, 작품 등록·수정 화면의 분석·생성·미리보기·저장 흐름을 연결 |

권장 Controller 형태: 클래스에 `@RequestMapping("/books")`, 각각 `@GetMapping`, `@GetMapping("/{id}")`, `@PostMapping`, `@PatchMapping("/{id}")`, `@DeleteMapping("/{id}")`, `@GetMapping("/mine")`. 응답에는 Entity 직접 직렬화보다 DTO를 사용한다.

### 연동 검증 체크리스트

- [ ] GET 목록 응답이 배열이며 검색/정렬, 빈 목록이 정상 동작한다.
- [ ] 내 작품 조회는 로그인 회원의 작품만 반환한다. 다른 회원의 작품 제외, 빈 목록의 `200 []`, 토큰 누락·만료 시 `401`을 확인한다.
- [ ] GET 상세 응답이 `BookResponse` 계약을 따르는지 확인한다. 작품·회원 미존재 및 잘못된 경로의 `404` 응답에서 각각 `message`를 확인한다. 좋아요 집계값도 확인한다.
- [ ] POST 등록 후 `id`는 숫자, `userId`는 토큰 주인이다. 좋아요 DTO 연동 후 새 작품의 집계값이 0인지 확인한다.
- [ ] PATCH 제목만 변경하면 다른 필드는 유지된다.
- [ ] PATCH 표지 단독 요청과 표지+updatedAt 요청 모두 정상 저장 및 조회된다.
- [ ] PATCH 표지 null은 원본/썸네일을 모두 비우고 임의 URL은 400이다.
- [ ] 인증 없는 쓰기 401, 타인 작품 수정/삭제 403, 관리자 수정/삭제 성공을 확인한다.
- [ ] DELETE는 본문 없이 `204 No Content`를 반환하며, 프론트는 JSON 파싱 없이 목록에서 해당 작품을 제거한다.
- [ ] 회원가입 성공은 201이며, 입력 오류와 중복 아이디는 각각 400·409와 필드별 `errors`를 반환한다.
- [ ] 로그인 토큰으로 내 정보를 조회할 수 있고, 잘못된 로그인 및 누락·만료된 토큰은 401이다.
- [ ] 아이디 중복확인에서 사용 가능·이미 사용 중·형식 오류를 검증한다.
- [ ] 비밀번호 변경 후 새 비밀번호로 로그인할 수 있고, 이전 비밀번호로는 로그인할 수 없다. 기존 토큰으로 보호된 API를 호출하면 401인지 확인한다.
- [ ] 소유 작품이 있는 회원도 별도 동의 값 없이 탈퇴할 수 있다. 성공 시 계정, 소유 작품, 삭제된 작품의 좋아요, 회원이 남긴 좋아요가 정리되고 기존 토큰은 사용할 수 없다.
- [ ] 로그아웃은 204를 반환하고, 로그아웃에 사용한 토큰으로 보호된 API를 호출하면 401이다.
- [ ] 표지 원본/썸네일 접근이 정상이다.
- [ ] 작품 ID 없이 요약과 표지 미리보기를 생성할 수 있고, 사용자가 저장할 때 작품에 표지가 반영된다.
- [ ] 인증 실패·생성 권한 부족·요청 한도 초과는 외부 AI 호출 전에 처리하고, 호출 실패·타임아웃 시 기존 작품과 표지가 유지된다.
- [ ] 회원별 토글 연동 후 인증, 반복 등록·취소, 동시 요청, `liked`와 `likes` 일치 여부를 확인한다. 작품 삭제 시 관련 좋아요도 삭제된다.
- [ ] CORS 및 배포 환경 변수, 오류 응답을 검증한다.
