# 작가의 산책 — Railway · Vercel 서버 구축 및 배포 가이드

> 대상: 팀 개발자 및 배포 담당자 | 배포 환경: `dev` 파일럿
>
> 문서의 저장소명, 프로젝트명, 공개 도메인은 모두 예시이다. 실제 배포 시 발급된 값으로 교체한다. 프로젝트 내부 디렉토리와 API 경로는 기존 소스코드 구조를 유지한다.

## 1. 배포 구성

| 구분 | 기술 / 서비스 | 역할 |
| --- | --- | --- |
| 소스 관리 | GitHub | 소스코드 및 브랜치 관리 |
| 프론트엔드 | React + Vite / Vercel | 사용자 화면 제공 |
| 백엔드 | Java 17 + Spring Boot / Railway | 회원 인증 및 작품 관리 API |
| 데이터베이스 | PostgreSQL / Railway | 회원 및 작품 데이터 저장 |
| 파일 저장 | Railway Volume | 작품 표지 이미지 영구 저장 |

```mermaid
flowchart LR
    G[GitHub dev] --> V[Vercel: React / Vite]
    G --> R[Railway: Spring Boot]
    U[사용자 브라우저] --> V
    U <-->|HTTPS API / CORS| R
    R <-->|JDBC / Private Network| P[(PostgreSQL)]
    R --- B[backend-data Volume]
    P --- D[postgres-volume]
```

Vercel은 프론트엔드 정적 파일을 제공하고, 사용자 브라우저는 Railway 백엔드에 API 요청을 전송한다. 백엔드는 Railway 내부 네트워크를 통해 PostgreSQL에 연결한다. 배포 후에는 개발자 PC에서 서버를 실행할 필요가 없다.

### 프로젝트 구조

```text
example-repository/
├── frontend/     # React + Vite
├── backend/      # Spring Boot + Gradle
└── docs/         # 프로젝트 문서
```

### 배포 설정 예시

| 항목 | 예시 값 |
| --- | --- |
| GitHub 저장소 | `example-owner/example-repository` |
| 배포 브랜치 | `dev` |
| Railway 프로젝트 | `example-railway-project` |
| Railway 환경 | `production` |
| Railway 백엔드 서비스 | `example-backend` |
| Railway DB 서비스 | `Postgres` |
| Railway 백엔드 주소 | `https://example-backend.up.railway.app` |
| Vercel 프로젝트 | `example-frontend` |
| Vercel 프론트엔드 주소 | `https://example-frontend.vercel.app` |

### 배포 순서

1. GitHub 저장소 및 배포 브랜치 준비
2. Railway 신규 프로젝트 및 PostgreSQL 생성
3. Spring Boot 서비스 연결, 환경변수 및 Volume 설정
4. 백엔드 배포 및 공개 도메인 생성
5. Vercel 프로젝트 생성, API 주소 설정 및 프론트엔드 배포
6. Railway CORS 설정 변경 및 재배포
7. API 통신 및 데이터 영속성 검증

## 2. GitHub 저장소 준비

1. 배포 대상 브랜치(`dev`)에 최신 `frontend/`와 `backend/` 코드를 반영한다.
2. Railway와 Vercel에서 해당 GitHub 저장소에 접근할 수 있도록 GitHub App 권한을 부여한다. 비공개 저장소를 공개로 변경할 필요는 없다.
3. 환경변수 파일(`.env`), DB 비밀번호, API Key 등 비밀값이 저장소에 커밋되지 않았는지 확인한다.

## 3. Railway — 백엔드 및 데이터베이스 구축

### 3.1 프로젝트 및 PostgreSQL 생성

1. [Railway](https://railway.com/) → **New Project** → **Empty Project**를 선택한다.
2. 프로젝트 이름을 `example-railway-project`로 지정한다.
3. 프로젝트 내부에서 **New / Add Service → Database → PostgreSQL**을 선택한다.
4. `Postgres` 서비스의 배포 상태가 `SUCCESS`인지 확인한다.
5. 데이터베이스에 영구 저장용 `postgres-volume`이 연결되어 있는지 확인한다.

PostgreSQL은 Spring Boot와 같은 Railway 프로젝트 및 환경에 구성한다. 백엔드에서 DB에 연결할 때는 공개 주소 대신 내부 네트워크와 서비스 참조 변수를 사용한다. 별도로 DB를 외부에 공개할 필요가 없다.

### 3.2 Spring Boot 서비스 생성

Railway 프로젝트에서 **New / Add Service → GitHub Repo**를 선택하고 배포할 저장소를 연결한다. 서비스 이름은 `example-backend`로 지정한다.

서비스의 **Settings**에서 다음 값을 설정한다.

| 항목 | 설정 값 |
| --- | --- |
| Source Repository | `example-owner/example-repository` |
| Branch | `dev` |
| Root Directory | `/backend` |
| Builder | Railpack |
| Java Version | 17 |
| Target Port | `8080` (공개 도메인 설정 시) |
| Build Command | 기본 자동 감지 사용 |

**Start Command**

```bash
sh -c 'java $JAVA_OPTS -Dserver.port=$PORT -jar $(ls -1 build/libs/*.jar | grep -v plain | head -1)'
```

`/backend`를 Root Directory로 설정하면 실행 JAR는 `build/libs/`에 생성된다. 위 명령은 실행할 수 없는 `plain` JAR를 제외하고 Spring Boot JAR를 실행한다. 자동 빌드가 실패하거나 JAR가 생성되지 않으면 빌드 로그를 확인하고 필요에 따라 `./gradlew bootJar`를 Build Command로 지정한다.

> GitHub 연결 직후 자동 배포가 시작될 수 있다. 환경변수와 시작 명령을 모두 설정한 뒤 변경사항을 적용해 새 배포를 생성한다.

### 3.3 표지 이미지 저장용 Volume 연결

1. `example-backend` 서비스에 Volume을 추가한다.
2. 다음과 같이 설정한다.

| 항목 | 설정 값 |
| --- | --- |
| Volume 이름 | `backend-data` |
| Mount Path | `/data` |
| 용량 | 500 MB (예시, 플랜에 따라 조정) |
| 이미지 저장 디렉토리 | `/data/covers` |

Volume을 사용하지 않으면 재배포 과정에서 컨테이너 내부에 저장한 표지 이미지가 유실될 수 있다. PostgreSQL의 Volume과 백엔드 이미지 저장용 Volume은 별개로 관리한다.

### 3.4 백엔드 환경변수 설정

Railway → `example-railway-project` → `example-backend` → **Variables**에서 다음 변수를 추가한다.

| Variable Name | Value | 용도 |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `postgres` | PostgreSQL 프로필 활성화 |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}` | JDBC 접속 주소 |
| `SPRING_DATASOURCE_USERNAME` | `${{Postgres.PGUSER}}` | DB 사용자 |
| `SPRING_DATASOURCE_PASSWORD` | `${{Postgres.PGPASSWORD}}` | DB 비밀번호 참조 |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `update` | 빈 파일럿 DB 최초 스키마 생성용 |
| `RAILPACK_JDK_VERSION` | `17` | Java 버전 지정 |
| `COVERS_DIR` | `/data/covers` | 표지 이미지 저장 경로 |
| `APP_CORS_ALLOWED_ORIGINS` | `https://example-frontend.vercel.app` | 프론트엔드 Origin 허용 |
| `OPENAI_API_KEY` | `(선택) 서버 전용 OpenAI 키` | 없으면 시작 시 경고 로그만 남고 서버는 정상 기동 |

- `${{Postgres.변수명}}`은 Railway 서비스 참조 변수이다. DB 서비스 이름이 다르면 실제 이름으로 변경한다. DB 접속 정보를 직접 복사하거나 문서에 기록하지 않는다.
- Vercel 주소가 아직 발급되지 않았다면 CORS에 예시 주소를 임시로 설정하고 5절에서 실제 도메인으로 변경한다.
- `postgres` 프로필은 기본적으로 `ddl-auto: validate`를 사용한다. 완전히 비어 있는 신규 파일럿 DB에 한해 `update`로 첫 기동하여 테이블을 생성한다. 기존 데이터가 있는 DB는 스키마 변경을 검토한 뒤 별도 마이그레이션을 적용한다.
- 최초 스키마 생성 및 정상 기동을 확인한 뒤 `SPRING_JPA_HIBERNATE_DDL_AUTO` 환경변수를 제거해 기본값 `validate`로 복귀하고 다시 배포한다.

### 3.5 공개 도메인 생성 및 배포 확인

1. `example-backend` → **Settings → Networking → Public Networking → Generate Domain**을 선택한다.
2. Target Port를 `8080`으로 설정한다. 서버가 사용하는 `PORT`와 일치해야 한다.
3. 발급된 HTTPS 주소를 확인하고 Railway의 **Deploy**로 변경사항을 적용한다.
4. 배포 상태가 `SUCCESS`인지 확인하고 Deploy Logs를 점검한다.

확인할 로그:

- `postgres` 프로필 활성화
- PostgreSQL JDBC 연결 및 HikariPool 초기화 성공
- Tomcat 기동 및 `Started BookappApplication` 출력

공개 API 확인 예시:

```text
https://example-backend.up.railway.app/books
```

`GET /books`의 응답이 HTTP 200이면 작품 목록 API가 응답하는 상태이다. 신규 DB는 `[]`를 반환할 수 있다. `/` 또는 `/api/books`가 404를 반환하더라도 현재 구현된 API 경로가 아니라면 서버 장애로 단정하지 않는다.

## 4. Vercel — 프론트엔드 구축

### 4.1 프로젝트 생성 및 빌드 설정

[Vercel](https://vercel.com/) → **Add New → Project** → 배포할 GitHub 저장소를 **Import**한다.

| 항목 | 설정 값 |
| --- | --- |
| Project Name | `example-frontend` |
| Framework Preset | Vite |
| Root Directory | `frontend` |
| Build Command | `npm run build` |
| Output Directory | `dist` |
| Install Command | 기본값 (lockfile에 맞는 패키지 매니저) |
| Node.js Version | `24.x` (프로젝트 요구사항인 24.7 이상 충족 확인) |
| Production Branch | `dev` (파일럿 기준) |

Production Branch는 필요하면 프로젝트 **Settings → Git**에서 설정한다. Railway와 Vercel이 같은 배포 브랜치를 참조하도록 한다.

### 4.2 프론트엔드 환경변수 설정

프로젝트 생성 화면의 **Environment Variables** 또는 생성 후 **Settings → Environment Variables**에서 다음 변수를 등록한다.

| Variable Name | Value |
| --- | --- |
| `VITE_API_URL` | `https://example-backend.up.railway.app` |

```dotenv
VITE_API_URL=https://example-backend.up.railway.app
```

- 실제 Railway 백엔드 HTTPS 도메인으로 교체한다.
- 적용 범위는 Production, 필요 시 Preview로 지정한다.
- 주소 끝에 `/` 또는 `/api`를 추가하지 않는다. 현재 API는 `/books`, `/auth/login` 등의 경로를 사용한다.
- `VITE_` 환경변수는 브라우저 번들에 포함된다. DB 비밀번호 및 OpenAI API Key 같은 비밀값을 등록하지 않는다.

### 4.3 프론트엔드 배포 및 도메인 확인

1. **Deploy**를 실행하고 배포 상태가 `READY`인지 확인한다.
2. **Domains**에서 고정 서비스 주소를 확인한다. 예: `https://example-frontend.vercel.app`.
3. 주소를 복사해 Railway의 CORS 설정에 사용한다.

팀원 외의 사용자도 접속해야 한다면 Vercel의 Deployment Protection 설정 및 공유 범위를 확인한다. 공개 접근 여부는 팀의 정책에 따라 결정한다.

SPA에서 직접 경로 접근 또는 새로고침 시 404가 발생하면 `frontend/vercel.json`의 rewrite 설정을 확인한다. 설정이 없는 경우 다음과 같이 구성할 수 있다. 기존 설정이 있다면 덮어쓰지 말고 필요한 항목만 반영한다.

```json
{
  "rewrites": [
    { "source": "/(.*)", "destination": "/index.html" }
  ]
}
```

## 5. 프론트엔드와 백엔드 연결 — CORS

Vercel과 Railway의 Origin이 다르므로 Spring Boot가 프론트엔드 Origin을 허용해야 한다.

### 5.1 관련 소스코드 경로

| 파일 경로 | 역할 |
| --- | --- |
| `backend/src/main/resources/application.yaml` | `APP_CORS_ALLOWED_ORIGINS`를 `app.cors.allowed-origins`에 연결 |
| `backend/src/main/java/com/aivle/bookapp/config/WebConfig.java` | 허용 Origin 및 HTTP 메서드, 헤더 등록 |
| `frontend/vercel.json` | SPA 경로 rewrite 설정 |

기존 CORS 구현이 환경변수를 읽는 구조이므로 도메인이 변경될 때마다 소스코드를 수정할 필요는 없다.

### 5.2 Railway CORS 환경변수 변경

Railway → `example-backend` → **Variables**에서 Vercel의 실제 고정 서비스 도메인을 등록한다.

```dotenv
APP_CORS_ALLOWED_ORIGINS=https://example-frontend.vercel.app
```

Preview 환경도 백엔드에 연결해야 한다면 필요한 Origin만 쉼표로 구분해 추가한다.

```dotenv
APP_CORS_ALLOWED_ORIGINS=https://example-frontend.vercel.app,https://example-preview.vercel.app
```

Origin은 스킴과 호스트(필요 시 포트)로 구성한다. 경로 또는 마지막 `/`를 넣지 않는다.

### 5.3 변경사항 반영

1. Railway에서 **Deploy**를 눌러 CORS 환경변수 변경사항을 반영한다.
2. 백엔드 배포가 `SUCCESS`인지 확인한다.
3. Vercel 사이트에 접속하여 작품 목록을 조회한다.

Railway 주소가 변경되면 Vercel의 `VITE_API_URL`을 수정한 뒤 **Redeploy**한다. Vite 환경변수는 빌드 시 반영되므로 기존 빌드에는 자동으로 적용되지 않는다.

## 6. 배포 검증

아래 항목은 신규 배포 시 확인할 기준이며, 실제 검증 결과를 의미하지 않는다.

| 기능 | Method / API | 정상 응답 |
| --- | --- | --- |
| 전체 작품 조회 | GET `/books` | 200 |
| 아이디 중복 확인 | GET `/auth/userIdAvailability` | 200 |
| 회원가입 | POST `/auth/signup` | 201 |
| 로그인 | POST `/auth/login` | 200 |
| 회원 정보 조회 | GET `/auth/me` | 200 (인증 필요) |
| 내 작품 조회 | GET `/books/mine` | 200 (인증 필요) |
| CORS 사전 요청 | OPTIONS `/books`, `/auth/signup` 등 | 200 또는 204 및 올바른 CORS 응답 헤더 |

### 배포 후 체크리스트

- [ ] Railway PostgreSQL 및 백엔드 배포 SUCCESS 확인
- [ ] Spring Boot 로그에서 DB 연결 및 서버 기동 확인
- [ ] Vercel 배포 READY 및 서비스 접속 확인
- [ ] 프론트엔드 API 주소와 Railway CORS 허용 Origin 확인
- [ ] 작품 목록 API 상태 코드 및 응답 JSON 확인
- [ ] 회원가입, 로그인, 로그아웃 및 내 작품 조회 확인
- [ ] 테스트 작품 등록·조회·수정·삭제 및 좋아요 확인 (구현된 기능 기준)
- [ ] 표지 이미지 저장 및 조회 확인
- [ ] 백엔드 재시작 또는 재배포 후 DB 데이터와 이미지 유지 확인
- [ ] SPA 직접 경로 접근 및 새로고침 확인

## 7. 주요 배포 오류 및 해결 방법

Chrome DevTools → F12 → **Network → Fetch/XHR**에서 Request URL, Status, Response를 확인한다. 서버 오류는 Railway **Deploy Logs**, 빌드 오류는 Railway 또는 Vercel의 Build Logs를 확인한다. 토큰이나 개인정보는 공유하지 않는다.

| 증상 | 점검 및 해결 |
| --- | --- |
| Java `Usage` 출력 후 종료 | Root Directory `/backend`, Start Command, `build/libs/` 실행 JAR 확인 |
| DB 연결 실패 또는 스키마 검증 오류 | `postgres` 프로필, JDBC 참조 변수, DB 상태 및 스키마 존재 여부 확인 |
| Failed to fetch / CORS error | `VITE_API_URL`의 HTTPS 및 Railway CORS 허용 Origin 확인, 변경 후 재배포 |
| 401 Unauthorized | 로그인 상태와 Authorization 헤더 확인 |
| 403 Forbidden | CORS Origin 또는 API 접근 권한 확인 |
| 404 Not Found | API 요청 경로 확인 (`/books` 등). SPA 새로고침 문제는 `frontend/vercel.json` 확인 |
| 500 Internal Server Error | 백엔드 실행 로그, DB 및 애플리케이션 예외 확인 |
| 502 Bad Gateway | 백엔드 기동 상태, 공개 도메인의 Target Port와 서버 포트 확인 |
| 200이지만 작품 목록이 비어 있음 | 응답이 `[]`인지 확인. 신규 DB에 데이터가 없다면 테스트 작품 등록 또는 별도 마이그레이션 진행 |

## 8. 재배포 및 데이터 관리

- GitHub에 연결된 브랜치로 Push하면 자동 배포가 활성화된 서비스에서 새 배포가 시작된다. 각 플랫폼의 배포 상태를 확인한다.
- 환경변수나 빌드 설정만 변경한 경우 해당 플랫폼에서 새 배포를 적용한다. 일반적인 재배포를 위해 프로젝트를 삭제하거나 DB를 새로 만들 필요는 없다.
- `postgres-volume`과 `backend-data`가 유지되는 한 일반적인 서버 재시작 및 재배포만으로 저장 데이터가 초기화되지 않는다.
- DB 서비스, Volume, 프로젝트 삭제 또는 `ddl-auto: create`, `create-drop` 적용은 데이터 손실을 유발할 수 있다.
- 운영 DB에는 백업 및 Flyway/Liquibase 등의 명시적인 스키마 마이그레이션을 권장한다. `update`가 모든 스키마 변경에서 데이터 보존을 보장하지는 않는다.
- 정식 운영 전에는 `main` 운영 환경과 `dev` 테스트 환경의 DB, API 주소, CORS를 분리하는 것을 권장한다.
- Railway의 서버, DB, Volume 운영에는 플랜 및 사용량에 따른 비용이 발생할 수 있다.

## 9. 참고 문서

- [Railway 배포 가이드](https://docs.railway.com/guides)
- [Vercel 환경변수 문서](https://vercel.com/docs/environment-variables)
