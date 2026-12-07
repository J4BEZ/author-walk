# 작가의 산책 (author-walk)

누구나 글을 쓰고, AI 가 글에 어울리는 표지를 만들어 주는 도서 관리 시스템입니다. <br>
4차 미니프로젝트에서 React + json-server 로 만든 화면을 그대로 쓰고, 5차에서 서버를 Spring Boot + JPA 로 옮기고 있습니다.

## 폴더 구조

```
author-walk/
├── frontend/     React 19 + Vite 화면, 기존 json-server (server/, db.json)
├── backend/      Spring Boot 4 서버 (Java 17, Gradle, H2)
└── docs/         프론트엔드와 백엔드가 함께 보는 문서 (ERD, API 정의서)
```

## 실행하기

### 화면 (frontend)

Node.js **24.7 이상**이 필요합니다.

```bash
cd frontend
npm ci
cp .env.example .env    # PowerShell : Copy-Item .env.example .env
npm run dev             # http://localhost:5173
```

API 서버 주소는 `frontend/.env` 의 `VITE_API_URL` 로 정합니다. <br>
기존 json-server 로 실행하려면 다른 터미널에서 `npm run server` (`http://localhost:3000`) 를 함께 켭니다. <br>
자세한 실행 방법과 개발 명령은 [frontend/README.md](frontend/README.md) 에 있습니다.

### 서버 (backend)

JDK **17** 이 필요합니다. <br>
IntelliJ 에서는 `backend/src/main/java/com/aivle/bookapp/BookappApplication.java` 의 실행 버튼 (▶) 으로 실행할 수 있습니다.

```bash
cd backend
./gradlew bootRun       # Windows : gradlew.bat bootRun
```

서버는 `http://localhost:8080` 에서 실행되고, H2 콘솔은 `http://localhost:8080/h2-console` 입니다. <br>
자세한 내용은 [backend/README.md](backend/README.md) 에 있습니다.

## 문서

| 문서 | 내용 |
| --- | --- |
| [frontend/README.md](frontend/README.md) | 화면 사용법, 개발 명령, 코드 구조, json-server 데이터와 엔드포인트 |
| [backend/README.md](backend/README.md) | 서버 실행, 패키지 구조, 엔드포인트 |
| [frontend/docs/STRUCTURE.md](frontend/docs/STRUCTURE.md) | 프론트엔드 폴더 구조와 import 규칙 |
| [frontend/docs/API.md](frontend/docs/API.md) | 화면별 요청과 응답 (json-server 기준) |
| [backend/README.md](backend/README.md) | 서버 실행, 환경 변수, 패키지 구조, 엔드포인트 |
| `docs/` | ERD, API 정의서        |
