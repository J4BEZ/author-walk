# 작가의 산책 — Railway · Vercel 배포 가이드

> 작성 기준: 2026-12-08 (KST) | 대상: 팀 개발자 및 배포 담당자 | 환경: `dev` 파일럿
>
> 실제 Railway/Vercel 배포 설정과 HTTP 로그를 기준으로 정리했다. GitHub 소스코드는 접근 권한 제한으로 직접 검증하지 못했으므로 CORS 코드 예시는 구현 참고용이며, 실제 변경 사항은 해당 커밋을 참고한다.

## 1. 배포 구성

| 구분 | 기술 / 서비스 | 역할 |
| --- | --- | --- |
| 소스 관리 | GitHub `J4BEZ/author-walk` | 코드 및 협업 브랜치 관리 |
| 프론트엔드 | React + Vite / Vercel | 사용자 화면 및 API 요청 |
| 백엔드 | Java 17 + Spring Boot / Railway | 회원 인증, 작품 조회·관리 API |
| 데이터베이스 | PostgreSQL 18 / Railway | 회원 및 작품 데이터 저장 |
| 파일 저장 | Railway Volume | 작품 표지 이미지 등 영구 저장 |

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

프론트엔드의 정적 파일은 Vercel에서 제공하고, 실제 API 요청은 사용자의 브라우저에서 Railway로 전송한다. PostgreSQL은 백엔드에서 접속한다. Cloudflare Quick Tunnel과 달리 개발자의 PC에서 로컬 서버를 계속 실행할 필요가 없다.

### 배포 주소 예시

GitHub는 팀 협업 저장소를 사용한다. Vercel과 Railway의 예시 주소 및 프로젝트 이름은 실제 배포 값으로 바꿔 사용한다.

| 항목 | 주소 / 예시 값 |
| --- | --- |
| GitHub | https://github.com/J4BEZ/author-walk |
| Vercel | https://example-frontend.vercel.app |
| Railway 백엔드 | https://example-backend.up.railway.app |
| Railway 프로젝트 | `example-railway-project` (`production` 환경) |
| 배포 브랜치 | `dev` (현재 파일럿용) |

> 같은 프로젝트에서 재배포하면 기본 서비스 도메인은 보통 유지된다. 프로젝트 삭제 후 재생성하거나 도메인을 직접 변경하면 주소가 달라질 수 있다. 새 주소가 생기면 양쪽 설정을 확인한다.

## 2. 최초 배포 순서

1. GitHub `dev`에 프론트엔드 및 백엔드 코드 반영
2. Railway 프로젝트 생성 → PostgreSQL 추가
3. Railway에 Spring Boot 배포 및 공개 도메인 생성
4. Vercel에 React 배포 (Railway 주소를 환경변수로 설정)
5. Vercel 고정 서비스 도메인 확인
6. Railway의 CORS 허용 도메인 설정 및 백엔드 재배포
7. 조회, 회원가입, 로그인 및 데이터 영속성 테스트

## 3. Railway 설정

### 3.1 PostgreSQL 생성

Railway에서 New Project → Add Service → PostgreSQL을 선택한다. 기존 `example-railway-project` 프로젝트를 재사용할 경우 데이터베이스를 다시 만들지 않는다.

현재 PostgreSQL은 전용 `postgres-volume`(500 MB)에 연결되어 있으며 백엔드는 `postgres.railway.internal:5432`를 통해 접속한다. 내부 네트워크를 사용하고 DB 비밀번호는 코드나 문서에 기록하지 않는다.

### 3.2 Spring Boot 서비스 생성

GitHub 저장소를 연결하고 `example-backend` 서비스를 구성한다.

| 항목 | 현재 확인된 설정 |
| --- | --- |
| Source Repository | `J4BEZ/author-walk` |
| Branch | `dev` |
| Root Directory | `/backend` |
| Builder | Railpack |
| Java | 17 |
| Target Port | `8080` |
| Volume | `backend-data`, `/data` (500 MB) |
| Region | IAD (미국 동부, 현재 설정) |

현재 확인된 Start Command:

```bash
sh -c 'java $JAVA_OPTS -Dserver.port=$PORT -jar $(ls -1 build/libs/*.jar | grep -v plain | head -1)'
```

이 명령은 기존 프로젝트에서 정상 동작한 설정이다. 신규 배포 시 빌드 산출물 경로가 달라지면 조정한다.

파일럿 첫 배포에서 빌드는 성공했지만, Railpack이 생성한 시작 명령은 멀티모듈 경로(`*/build/libs/*jar`)를 찾았다. 서비스의 Root Directory가 `/backend`여서 실행 JAR는 `build/libs/`에 있었고, Java는 실행 인자를 받지 못해 `Usage`를 출력하고 종료했다. 이 시점에는 Spring Boot 기동과 DB 연결이 시작되지 않았다.

위 Start Command는 `build/libs/`에서 `plain` JAR를 제외하고 실행 JAR를 선택한다. 기존 배포의 **Redeploy**를 눌렀을 때는 이전 시작 명령으로 두 차례 실패했다. 서비스 설정 변경을 적용해 새 배포를 생성한 뒤, 파일럿 배포 `c17ead47`에서 Java 17과 `postgres` 프로필로 Spring Boot가 약 4.5초 만에 시작했고 Tomcat이 `8080`에서 기동했다.

Railway 대시보드에서 Start Command를 변경해도 로컬 서버 실행에는 영향이 없다. 로컬에서는 IntelliJ에서 `BookappApplication`을 실행하거나, Windows PowerShell에서 저장소 루트 기준으로 다음 명령을 실행한다.

```powershell
cd backend
.\gradlew.bat bootRun
```

### 3.3 환경변수

Railway → `example-railway-project` → `example-backend` → Variables.

| Variable Name | 값 / 설정 방법 |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `postgres` |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}` (참조 변수 사용 예시) |
| `SPRING_DATASOURCE_USERNAME` | `${{Postgres.PGUSER}}` |
| `SPRING_DATASOURCE_PASSWORD` | `${{Postgres.PGPASSWORD}}` |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `update` (빈 파일럿 DB의 첫 스키마 생성에만 임시 사용) |
| `RAILPACK_JDK_VERSION` | `17` |
| `COVERS_DIR` | `/data/covers` (로그에서 확인한 경로) |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:5173,https://example-frontend.vercel.app` |

DB 참조 변수는 PostgreSQL 서비스 이름 및 실제 제공 변수에 맞게 선택한다. 위 DB 연결 변수의 실제 값과 DDL 설정값은 비밀값 접근 제한으로 조회하지 않았으며, JDBC 연결 성공은 로그에서 확인했다. `APP_CORS_ALLOWED_ORIGINS` 값은 배포 담당자가 입력한 값 기준이다. 새 도메인이 아직 없다면 로컬 주소만 넣고 5단계에서 추가한다.

빈 파일럿 DB에서 `update`로 첫 기동에 성공하면 Railway 백엔드의 **Variables**에서 `SPRING_JPA_HIBERNATE_DDL_AUTO`를 제거하고 변경사항을 적용해 새 배포를 생성한다. 그러면 `postgres` 프로필의 기본값인 `validate`가 적용된다. 백엔드가 정상 기동하고 `GET /books`가 `200`을 반환하는지 확인한다.

### 3.4 공개 도메인 생성 및 확인

Railway → `example-backend` → Settings → Networking → Public Networking → Generate Domain. 이미 생성된 도메인이 있으면 재사용한다. Target Port는 `8080`으로 설정한다.

- API 확인: https://example-backend.up.railway.app/books
- `GET /books`가 200이면 API 경로가 정상적으로 응답하는 상태이다.
- `/` 또는 `/api/books`는 현재 구현에 없는 경로로 404가 발생할 수 있다.

## 4. Vercel 설정

Vercel → Add New Project → GitHub `J4BEZ/author-walk` Import.

| 항목 | 설정 |
| --- | --- |
| Project Name | `example-frontend` |
| Framework Preset | Vite |
| Root Directory | `frontend` |
| Build Command | `npm run build` |
| Output Directory | `dist` |
| Install Command | 기본값 (lockfile에 맞는 패키지 매니저) |
| Node.js Version | 프로젝트 호환 버전 또는 기본값 |
| Production Branch | `dev` (현재 파일럿용) |

Root Directory와 빌드 명령은 프로젝트 구조에 따른 설정 가이드이며, 최신 Vercel 빌드 설정 전체를 직접 확인한 것은 아니다. 이미 정상 배포된 프로젝트라면 삭제하지 말고 유지한다.

### 4.1 프론트엔드 환경변수 설정 (필수)

Vercel → Project → Settings → Environment Variables.

```dotenv
VITE_API_URL=https://example-backend.up.railway.app
```

적용 범위: Production, Preview. Development는 로컬 설정에 맞춰 선택한다.

- 반드시 `https://`를 포함한다.
- 현재 API 경로가 `/books`, `/auth/login`이므로 기본 주소에 `/api`나 마지막 `/`를 추가하지 않는다.
- Vite의 `VITE_` 변수는 브라우저에 노출되므로 공개 API 주소만 넣는다. DB 비밀번호, OpenAI API Key 등은 넣지 않는다.
- 환경변수 변경 후에는 Vercel에서 최신 배포를 **Redeploy**해야 새 빌드에 반영된다.

### 4.2 도메인 확인

Deploy 완료 후 Domains에서 고정 서비스 주소를 확인한다. `https://example-frontend.vercel.app`은 예시이며, 실제 발급된 주소를 Railway의 CORS 허용 목록에 넣는다.

SPA의 직접 URL 접근/새로고침에서만 404가 발생하는 경우 `frontend/vercel.json`의 SPA rewrite 설정을 확인한다. 이번 API 통신 장애의 직접 원인으로 확인된 사항은 아니므로 기존 설정을 먼저 검토한다.

## 5. CORS 수정 및 환경변수 적용

프론트엔드와 백엔드의 Origin이 다르므로 Spring Boot에서 프론트엔드 Origin을 허용해야 한다.

### 5.1 백엔드 코드 변경 방향

예상 위치: `backend/src/main/java/com/aivle/bookapp/config/WebConfig.java` 또는 기존 CORS 설정 클래스.

```java
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

// 기존 WebMvcConfigurer 구현 클래스 내부에 적용하는 예시
@Value("${app.cors.allowed-origins:http://localhost:5173}")
private String allowedOrigins;

@Override
public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/**")
            .allowedOrigins(allowedOrigins.split(","))
            .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
            .allowedHeaders("*");
}
```

- 기존 리소스 핸들러(표지 이미지 경로 등)는 유지한다.
- Spring Security를 사용하는 경우 Security의 CORS 통합 및 기존 인증 정책도 확인한다. 인증을 우회하거나 모든 Origin을 무조건 허용하는 방식은 피한다.
- `APP_CORS_ALLOWED_ORIGINS`는 Spring Boot의 `app.cors.allowed-origins` 프로퍼티에 대응한다. 코드가 해당 프로퍼티를 읽지 않으면 환경변수 등록만으로 해결되지 않는다.
- 위 코드는 수정 원리를 설명하기 위한 예시이다. 실제 반영 코드 전문은 GitHub에서 확인한다.

### 5.2 Railway 환경변수 변경

```dotenv
APP_CORS_ALLOWED_ORIGINS=http://localhost:5173,https://example-frontend.vercel.app
```

Origin은 스킴 + 호스트(+ 포트)이며 경로 또는 마지막 `/`를 붙이지 않는다. 여러 Origin은 쉼표로 구분한다. Vercel Preview 주소가 달라지면 필요한 주소만 별도로 허용한다.

### 5.3 변경사항 반영

팀 작업 브랜치에서 수정 후 PR을 통해 `dev`로 병합한다. 현재 Git 연동에서는 `dev` 반영 시 Railway가 자동 재배포한다. Railway 환경변수만 변경한 경우에도 변경사항을 적용해 백엔드를 재배포한다. 프론트엔드 API 주소가 그대로라면 CORS 수정만을 위해 Vercel을 다시 배포할 필요는 없다.

실제 CORS 수정 배포 확인:

- 협업 저장소에서 확인할 위치: [dev 커밋 목록](https://github.com/J4BEZ/author-walk/commits/dev/)
- 메시지: `Configure CORS origins for Vercel deployment`
- Railway 배포 성공: 2026-12-08 17:37 KST

## 6. 실제 발생한 오류 및 해결 과정 (AS-IS → TO-BE)

| 문제 | 원인 / 확인 근거 | 해결 |
| --- | --- | --- |
| 전체 작품 조회, 로그인 실패 | 기존 Vercel JS 번들에서 API 기본 주소의 `https://` 누락 확인. 브라우저가 상대 경로로 해석 | `VITE_API_URL`을 HTTPS 포함 주소로 변경 후 Vercel 재배포 |
| 작품 조회, 아이디 중복 확인 실패 지속 | Railway 로그에 실제 `GET /books`, `GET /auth/userIdAvailability` 403 확인. 새 Vercel Origin과 CORS 설정 불일치 의심 | Railway `APP_CORS_ALLOWED_ORIGINS` 추가 및 Spring Boot CORS 코드 반영 후 재배포. 이후 200/201 확인 |
| `/api/books` 또는 `/` 404 | 해당 경로는 현재 API 경로와 다름 | `/books` 사용 |
| 전체 작품 목록이 비어 있음 | 조회는 200. 신규 PostgreSQL에 기존 로컬 작품 데이터가 없을 가능성 | 응답이 `[]`인지 확인하고 새 작품을 등록해 조회 테스트. 기존 데이터 필요 시 별도 마이그레이션 |

프로젝트 재생성 과정에서 Vercel 도메인이 변경되었다. 같은 프로젝트를 유지하면서 재배포하는 것이 권장된다.

## 7. 배포 검증 결과

Railway HTTP 로그 기준, CORS 수정 후 실제 사용자 요청 결과(2026-12-08 KST):

| 기능 | Method / API | 응답 | 확인 시각 |
| --- | --- | --- | --- |
| 전체 작품 조회 | GET `/books` | 200 | 17:37:52, 17:38:32 |
| 아이디 중복 확인 | GET `/auth/userIdAvailability` | 200 | 17:38:03 |
| 회원가입 | POST `/auth/signup` | 201 | 17:38:20 |
| 로그인 | POST `/auth/login` | 200 | 17:38:31 |
| 회원 정보 조회 | GET `/auth/me` | 200 | 17:38:32 |
| 내 작품 조회 | GET `/books/mine` | 200 | 17:38:45 |
| CORS preflight | OPTIONS `/auth/signup`, `/auth/login`, `/books` 등 | 200 | 17:38 이후 |

Spring Boot 실행 로그에서 PostgreSQL JDBC 연결과 HikariPool 초기화 성공을 확인했다. HTTP 상태 코드로 요청 성공은 확인했으나 응답 본문, 기존 작품 수, 작품 등록/수정/삭제 및 이미지 영속성은 별도 기능 테스트가 필요하다.

### 배포 후 체크리스트

- [ ] Vercel 최신 배포 READY 확인
- [ ] Railway 백엔드 및 PostgreSQL SUCCESS 확인
- [ ] Vercel API 주소에 `https://` 포함 확인
- [ ] Railway CORS 허용 목록에 현재 Vercel 도메인 포함 확인
- [ ] `GET /books` 및 응답 JSON 확인
- [ ] 회원가입, 로그인, 로그아웃, 내 작품 조회 테스트
- [ ] 작품 등록, 조회, 수정, 삭제 및 좋아요 테스트 (테스트 데이터 사용)
- [ ] 이미지 업로드/조회 및 서버 재시작 후 데이터 유지 확인
- [ ] 새로고침 및 SPA 직접 경로 접근 확인

### 문제 발생 시 확인 위치

Chrome DevTools → F12 → Network → Fetch/XHR → 실패한 요청 → Request URL / Status / Response. 토큰이나 개인정보는 공유하지 않는다.

| 상태 | 점검 항목 |
| --- | --- |
| 200인데 데이터 없음 | 응답 본문, DB 데이터, 화면 필터/렌더링 로직 |
| 401 | 로그인 여부, Authorization Bearer 토큰 |
| 403 | CORS 허용 Origin 또는 접근 권한 |
| 404 | API 기본 주소 및 요청 경로 |
| 500 | Railway Deploy Logs, DB/백엔드 예외 |
| 502 | Railway 서버 상태 및 대상 포트 |
| Failed to fetch / CORS error | HTTPS, Origin, preflight 및 네트워크 |

## 8. 데이터 유지 및 운영 주의사항

현재 `postgres-volume`과 `backend-data` Volume이 각각 연결되어 있다. 일반적인 재배포, Spring Boot 재시작, Vercel 재배포, 개발자 PC 종료는 DB 데이터를 초기화하지 않는다.

다만 다음 작업은 데이터 손실 위험이 있다.

- PostgreSQL 서비스/Volume 또는 Railway 프로젝트 삭제
- `SPRING_JPA_HIBERNATE_DDL_AUTO=create` 또는 `create-drop` 적용
- 잘못된 데이터 마이그레이션, 수동 SQL 삭제, 다른 DB로 연결 변경

빈 파일럿 DB에서 스키마를 처음 생성한 뒤에는 3.3절의 절차에 따라 `validate`로 복귀한다. 운영 전에는 백업 및 Flyway/Liquibase 등 명시적 마이그레이션 도입을 검토한다. `update` 역시 모든 스키마 변경에서 데이터 보존을 보장하지 않는다.

### 브랜치 운영

현재는 `dev`가 Vercel Production 및 Railway production에 연결된 파일럿 구성이다. 정식 운영 전에는 `main` 운영 환경과 `dev` 테스트 환경을 분리하고 각 환경의 DB, API 주소 및 CORS를 별도로 관리하는 것을 권장한다. 현재 프로젝트의 브랜치나 배포 설정은 이 문서 작성 과정에서 변경하지 않았다.

## 9. 참고 링크

프로젝트 및 설정 링크의 예시 값은 팀 계정의 실제 경로로 바꿔 사용한다.

- [Vercel 프로젝트](https://vercel.com/example-team/example-frontend)
- [Vercel 환경변수](https://vercel.com/example-team/example-frontend/settings/environment-variables)
- [Railway 프로젝트](https://railway.com/project/00000000-0000-0000-0000-000000000000)
- [GitHub 저장소](https://github.com/J4BEZ/author-walk)
- [Railway 배포 가이드](https://docs.railway.com/guides)
- [Vercel 환경변수 문서](https://vercel.com/docs/environment-variables)
