# 작가의 산책 : 서버 (backend)

작품 데이터를 저장하고 화면 (frontend) 의 요청에 답하는 Spring Boot 서버입니다.

## 기술 스택

| 구분 | 내용 |
| --- | --- |
| 언어 | Java 17 |
| 프레임워크 | Spring Boot 4.2 (Spring MVC, Spring Data JPA, Validation) |
| DB | H2 (로컬, 메모리) / PostgreSQL (배포, `postgres` 프로필) |
| 기타 | Lombok, DevTools, Gradle |

## 실행하기

**IntelliJ** : `backend` 폴더를 열고 `src/main/java/com/aivle/bookapp/BookappApplication.java` 의 `main` 옆 실행 버튼 (▶) 을 누릅니다. <br>
저장소 루트 (`author-walk`) 를 열었다면 `backend/build.gradle` 을 우클릭해 **Link Gradle Project** 를 먼저 합니다.

**터미널**

```bash
cd backend
./gradlew bootRun       # Windows : gradlew.bat bootRun
```

| 주소 | 내용 |
| --- | --- |
| `http://localhost:8080` | API 서버 |
| `http://localhost:8080/h2-console` | H2 콘솔 (JDBC URL 은 `application.yaml` 의 `spring.datasource.url`) |

화면과 함께 확인하려면 `frontend/.env` 의 `VITE_API_URL` 을 `http://localhost:8080` 으로 바꿉니다.

## 환경 변수

설정하지 않아도 로컬에서는 기본값으로 실행됩니다. <br>
값을 바꾸고 싶을 때만 `backend/.env.example` 을 복사해 `backend/.env` 를 만듭니다.


- Linux 혹은 MacOS
    ```bash
    cd backend
    cp .env.example .env
    ```

- 윈도우
    ```powershell
    cd backend
    Copy-Item .env.example .env
    ```

| 이름 | 기본값 | 설명 |
| --- | --- | --- |
| `PORT` | `8080` | 서버 포트 |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | CORS 허용 주소, 여러 개면 쉼표로 구분 |
| `COVERS_DIR` | `./covers` | 표지 저장 폴더 (서버를 실행한 폴더 기준) |
| `SPRING_DATASOURCE_URL` | 없음 | PostgreSQL 주소 (`postgres` 프로필에서만 사용) |
| `SPRING_DATASOURCE_USERNAME` | 없음 | PostgreSQL 사용자 |
| `SPRING_DATASOURCE_PASSWORD` | 없음 | PostgreSQL 비밀번호 |
| `JWT_SECRET` | 없음 | 로그인 토큰 서명 키, 32바이트 이상의 랜덤 문자열. 비어 있으면 실행할 때마다 임시 키를 만들어 재시작 후 다시 로그인해야 합니다 (배포 환경에는 꼭 설정) |
| `JWT_TTL` | `1h` | 토큰 유효 시간 (예 : `30m`, `1h`), 단위 없이 숫자만 쓰면 초 |


- `.env` 는 **서버를 실행한 폴더**에서 읽습니다.   
터미널이면 `backend/`, IntelliJ 는 실행 설정의 Working directory 입니다
- `JWT_SECRET` 은 아래 명령으로 만든 값을 사용할 수 있습니다.
    ```bash
    node -e "console.log(require('node:crypto').randomBytes(32).toString('base64url'))"
    ```

- Spring 은 `.env` 를 Java properties 규칙으로 읽습니다.
값에 `"따옴표"`를 붙이지 않고, 경로는 `\` 대신 `/` 로 씁니다
- 사용하지 않는 값은 `# 주석 처리`를 진행합니다.
- Railway 에서는 `.env` 대신 Variables 에 등록합니다.


## 패키지 구조

```
src/main/java/com/aivle/bookapp/
├── BookappApplication.java    시작점
├── config/                    WebConfig (CORS, 인터셉터 등록), PasswordConfig
├── auth/                      JWT 발급·검증, 비밀번호 해시, 인증 인터셉터, @LoginUser
├── domain/                    Entity
├── repository/                Repository
├── service/                   Service
├── controller/                Controller
└── exception/                 사용자 정의 예외, GlobalExceptionHandler
```

## 엔드포인트

| 메서드 | 주소 | 설명 | 응답 |
| --- | --- | --- | --- |
| GET | `/books` | 목록 조회 | 200 |
| GET | `/books/{id}` | 상세 조회 | 200 / 404 |
| POST | `/books` | 등록 | 201 / 400 |
| PATCH | `/books/{id}` | 부분 수정 | 200 / 400 / 404 |
| DELETE | `/books/{id}` | 삭제 | 204 / 404 |


## 오류 응답

작성 예정입니다.
