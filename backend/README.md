# 작가의 산책 : 서버 (backend)

작품 데이터를 저장하고 화면 (frontend) 의 요청에 답하는 Spring Boot 서버입니다.

## 기술 스택

| 구분 | 내용 |
| --- | --- |
| 언어 | Java 17 |
| 프레임워크 | Spring Boot 4.2 (Spring MVC, Spring Data JPA, Validation) |
| DB | H2 (메모리) |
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

## 패키지 구조

```
src/main/java/com/aivle/bookapp/
├── BookappApplication.java    시작점
├── config/                    WebConfig (CORS)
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
