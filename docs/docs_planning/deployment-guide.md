# 작가의 산책 (author-walk) 배포 가이드

> **목표:** 로컬 PC를 계속 켜두지 않아도 팀원과 사용자가 웹 서비스에 접속할 수 있도록 배포한다.
>
> **배포 순서:** GitHub → Railway PostgreSQL → Railway Spring Boot → Vercel React → 파일럿 테스트(dev) → 운영 배포(main)

---

## 1. 배포 구조 이해하기

| 구성 | 사용 기술 | 역할 |
|---|---|---|
| 소스코드 | GitHub | 코드 관리 및 팀원 간 협업 |
| 프론트엔드 | React + Vercel | 사용자가 접속하는 웹 화면 |
| 백엔드 | Spring Boot + Railway | 로그인, 작품 관리, 이미지 생성 API 처리 |
| 데이터베이스 | PostgreSQL + Railway | 회원 및 작품 데이터 저장 |
| 외부 AI 서비스 | OpenAI API | 작품 표지 이미지 생성 |

```mermaid
flowchart TD
    G[GitHub: author-walk] -->|프론트엔드 배포| V[Vercel: React]
    G -->|백엔드 배포| R[Railway: Spring Boot]
    U[사용자] --> V
    V <-->|HTTPS API| R
    R <-->|내부 네트워크| D[Railway: PostgreSQL]
    R <-->|이미지 생성 요청| O[OpenAI API]
```

사용자는 Vercel 주소로 접속한다. React는 Railway의 Spring Boot 서버에 API 요청을 보내고, Spring Boot는 PostgreSQL에 데이터를 저장하거나 OpenAI API를 호출한다.

기존 Cloudflare Quick Tunnel 방식과 달리 Railway에서 백엔드를 운영하면 로컬 PC를 켜둘 필요가 없으며, 발급받은 API 도메인을 계속 사용할 수 있다. 단, 실제 서비스 이용 가능 여부는 호스팅 요금제와 서비스 상태에 따라 달라진다.

### 파일럿과 운영 환경 구분

| 항목 | 파일럿(테스트) | 운영(실서비스) |
|---|---|---|
| GitHub 브랜치 | `dev` | `main` |
| Vercel 환경 | Preview | Production |
| Railway 프로젝트 | `author-walk-pilot` | `author-walk-production` |
| PostgreSQL | 테스트 전용 DB | 운영 전용 DB |
| OpenAI API Key | 테스트용 | 운영용 |
| 대상 | 팀원 및 테스터 | 실제 사용자 |

> 처음에는 파일럿 환경만 구축한다. 테스트가 끝난 뒤 운영 환경을 별도로 만든다. 두 환경의 DB를 공유하지 않는다.

---

## 2. STEP 1 — GitHub 코드 준비

**접속:** [author-walk 저장소](https://github.com/J4BEZ/author-walk)

1. GitHub에서 `dev` 브랜치를 선택한다.
2. 프론트엔드와 백엔드 코드가 모두 있는지 확인한다.
3. 아래 사전 준비 사항을 확인한다.

```text
author-walk/
├── frontend/    # React 코드
├── backend/     # Spring Boot 코드
└── README.md
```

### 사전 체크리스트

- [ ] `dev`에 팀원들의 최신 코드가 통합되어 있다.
- [ ] React에서 API 주소를 `VITE_API_URL`로 읽는다.
- [ ] Spring Boot에 PostgreSQL 드라이버와 연결 설정이 있다.
- [ ] DB 스키마 생성 또는 마이그레이션 방법이 준비되어 있다.
- [ ] 로그인, 작품 저장, 이미지 생성 API가 Spring Boot와 연동되어 있다.
- [ ] API 상태 확인 엔드포인트(`/health` 등)가 준비되어 있다.
- [ ] API 키, DB 비밀번호, `.env` 등 실제 비밀값이 GitHub에 올라가지 않는다.

> Railway나 Vercel에서 저장소가 보이지 않으면 해당 서비스의 GitHub 앱에 저장소 접근 권한을 부여한다. 비밀값이 이미 커밋되었다면 단순 삭제로 끝내지 말고 해당 키나 비밀번호를 폐기·재발급한다.

---

## 3. STEP 2 — Railway에 PostgreSQL 생성

**접속:** [Railway Dashboard](https://railway.com/dashboard)

1. GitHub 계정으로 로그인한다.
2. `New Project` → `Empty Project`를 선택한다.
3. 프로젝트 이름을 `author-walk-pilot`으로 지정한다.
4. 프로젝트 안에서 `+ New` → `Database` → `PostgreSQL`을 선택한다.
5. PostgreSQL 서비스가 정상적으로 실행되는지 확인한다.

**완료 기준:** Railway 프로젝트에 PostgreSQL 서비스가 생성되고 실행 중이다.

참고: [Railway PostgreSQL 문서](https://docs.railway.com/databases/postgresql)

---

## 4. STEP 3 — Railway에 Spring Boot 배포

### 4-1. GitHub 저장소 연결

STEP 2에서 만든 **동일한 Railway 프로젝트**에서 다음 작업을 진행한다.

1. `+ New` → `GitHub Repo`를 선택한다.
2. `J4BEZ/author-walk` 저장소를 선택한다.
3. Spring Boot 서비스의 `Settings` → `Source`에서 아래 항목을 설정한다.

| 항목 | 설정값 |
|---|---|
| Repository | `J4BEZ/author-walk` |
| Branch | `dev` |
| Root Directory | `/backend` |

`backend/`에 Dockerfile이 있다면 해당 파일을 사용하도록 확인한다. Dockerfile이 없다면 Railway의 빌드 로그에서 Java 및 Gradle/Maven 빌드가 정상적으로 진행되는지 확인한다.

### 4-2. 환경변수 등록

Spring Boot 서비스 → `Variables` → `New Variable`

| 변수명 | 입력값 |
|---|---|
| `SPRING_DATASOURCE_URL` | 아래 JDBC 주소 참고 |
| `SPRING_DATASOURCE_USERNAME` | `${{Postgres.PGUSER}}` |
| `SPRING_DATASOURCE_PASSWORD` | `${{Postgres.PGPASSWORD}}` |
| `OPENAI_API_KEY` | 테스트용 OpenAI API 키 |
| `JWT_SECRET` | JWT 인증을 사용하는 경우 백엔드 설정에 맞는 서명 키 |
| `COVERS_DIR` | 표지 파일 저장과 `/covers` 정적 제공에 사용하는 디렉터리. 예시 `/data/covers` |

`SPRING_DATASOURCE_URL`의 입력값:

```text
jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}
```

- `Postgres`는 Railway 화면의 실제 PostgreSQL 서비스 이름으로 변경한다.
- `${{...}}`는 Railway가 다른 서비스의 환경변수를 참조하는 문법이다. 직접 DB 비밀번호를 복사할 필요가 없다.
- Spring Boot 코드가 표준 데이터소스 설정을 사용한다는 전제이다. 인증 키와 OpenAI 키 이름은 실제 코드에 맞춰 등록한다.
- API 키와 DB 비밀번호는 Vercel이 아닌 Railway 백엔드에만 저장한다.
- 표지 저장을 연결할 때는 Spring Boot 서비스에 Railway Volume을 `/data`로 마운트하고 `COVERS_DIR=/data/covers`를 설정한다. 백엔드의 표지 저장과 `/covers` 정적 제공이 같은 디렉터리를 읽도록 연결해야 한다. 현재 `COVERS_DIR`은 배포 설정 제안이다.

### 4-3. Spring Boot 포트 설정

`backend`의 `application.yml`에 다음 설정이 있는지 확인한다.

```yaml
server:
  port: ${PORT:8080}
```

Railway에서 지정한 `PORT`가 있으면 그 포트를 사용하고, 로컬에서는 기본값 `8080`을 사용한다. 기존 `server` 설정이 있다면 중복 작성하지 말고 합친다.

### 4-4. 배포 및 API 주소 발급

1. 환경변수와 설정 변경사항을 배포한다.
2. 배포 로그에서 Spring Boot 실행과 DB 연결이 성공했는지 확인한다.
3. `Settings` → `Networking` → `Public Networking` → `Generate Domain`을 선택한다.
4. 발급된 HTTPS 주소를 복사한다.

예시(실제 주소 아님):

```text
https://author-walk-pilot.up.railway.app
```

브라우저 또는 API 테스트 도구에서 상태 확인 API를 호출한다.

```text
https://author-walk-pilot.up.railway.app/health
```

`/health`는 예시다. Spring Boot Actuator를 사용하는 경우 `/actuator/health`일 수 있으며, 실제 구현된 경로를 사용한다. 루트 주소(`/`)에 API가 없다면 404가 반환될 수 있다.

**완료 기준:** 백엔드가 정상 실행되고, 공개 API 주소에서 실제 엔드포인트가 응답한다.

참고: [Railway 모노레포](https://docs.railway.com/deployments/monorepo) · [환경변수](https://docs.railway.com/variables) · [도메인](https://docs.railway.com/networking/domains/working-with-domains)

---

## 5. STEP 4 — Vercel에 React 배포

**접속:** [Vercel Dashboard](https://vercel.com/dashboard)

### 5-1. 프로젝트 생성 및 빌드 설정

1. `Add New` → `Project`를 선택한다.
2. `J4BEZ/author-walk` 저장소를 Import한다.
3. 아래와 같이 설정한다.

| 항목 | 설정값 |
|---|---|
| Framework Preset | `Vite` |
| Root Directory | `frontend` |
| Build Command | `npm run build` |
| Output Directory | `dist` |
| Node.js Version | `24.x` (제공된 package.json 요구사항 기준) |

`Settings` → `Environments` → `Production`에서 운영 브랜치를 `main`으로 설정한다. 최초 Import 시 운영 배포가 생성될 수 있으므로, 검증 전에는 해당 주소를 실제 사용자에게 공유하지 않는다.

### 5-2. API 주소 등록

`Settings` → `Environment Variables` → `Add`

| 항목 | 설정값 |
|---|---|
| Key | `VITE_API_URL` |
| Value | STEP 3에서 발급받은 파일럿 Railway HTTPS 주소 |
| Environment | Preview |
| Branch | `dev` (브랜치 범위 지정이 지원되는 경우) |

React에서는 다음과 같은 방식으로 API 주소를 사용할 수 있다.

```javascript
const BASE_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080';
```

위 코드는 예시다. 기존 코드가 사용하는 변수명과 API 경로를 확인한다. `VITE_`로 시작하는 환경변수는 브라우저에 공개될 수 있으므로 **API Key나 DB 비밀번호를 넣지 않는다.**

### 5-3. dev 브랜치 Preview 배포

1. `Deployments` → `Create Deployment`에서 `dev` 브랜치를 선택해 배포하거나 `dev`에 변경사항을 Push한다.
2. 배포 완료 후 `dev`의 Preview 주소를 확인한다.
3. 환경변수를 수정했다면 반드시 새로운 배포를 생성한다. 이미 만들어진 빌드에는 변경된 값이 자동으로 반영되지 않는다.

### 5-4. Spring Boot CORS 설정

Vercel의 React 화면과 Railway 백엔드는 서로 다른 도메인을 사용한다. 브라우저에서 직접 API 요청을 보내려면 Spring Boot가 프론트엔드 주소를 허용하도록 설정해야 한다.

예시:

```text
APP_CORS_ALLOWED_ORIGINS=https://실제-dev-preview-주소.vercel.app
```

이 변수는 백엔드 코드가 직접 읽도록 구현된 경우에만 동작한다. Spring Security를 사용한다면 해당 보안 설정과 CORS 설정도 함께 확인한다. 인증 쿠키를 사용한다면 credentials, 쿠키 속성 등도 별도로 검토한다.

커밋마다 변경되는 개별 배포 주소보다 고정된 `dev` 브랜치 별칭 주소를 사용할 수 있는지 확인한다. 설정 후 Railway 백엔드를 재배포한다.

**완료 기준:** Vercel Preview에 접속하여 Railway API를 정상 호출할 수 있다.

참고: [Vercel 빌드 설정](https://vercel.com/docs/builds/configure-a-build) · [환경변수](https://vercel.com/docs/environment-variables) · [Git 연동](https://vercel.com/docs/git)

---

## 6. STEP 5 — 파일럿 테스트(dev)

팀원들에게 공유할 주소는 **Vercel의 dev Preview 주소**이다. 시크릿 창에서도 접속 가능한지 먼저 확인한다. Vercel 로그인 화면이 나타난다면 Deployment Protection 및 공유 설정을 확인한다.

### 기능 테스트 체크리스트

| 완료 | 테스트 항목 | 통과 기준 |
|---|---|---|
| [ ] | 외부 접속 | 팀원의 다른 PC에서도 웹 접속 가능 |
| [ ] | 회원가입 및 로그인 | 계정 생성 및 로그인 정상 작동 |
| [ ] | 작품 작성 및 저장 | 저장 후 새로고침해도 작품 확인 가능 |
| [ ] | 작품 조회·수정·삭제 | 구현된 기능이 정상 작동 |
| [ ] | AI 표지 이미지 생성 | 본문·요약 기반 생성이 정상 작동 |
| [ ] | 생성 실패 및 재시도 | 오류 안내, 기존 작성 내용 유지 및 재시도 가능 |
| [ ] | 인증 검증 | 비로그인 상태의 보호된 API 요청 차단 |
| [ ] | 생성 한도 | 사용량 초과 요청을 백엔드에서 차단 |
| [ ] | 데이터 유지 | 서버 재시작 및 재배포 후에도 회원·작품·표지 유지 |
| [ ] | API 오류 확인 | 주요 기능에 예상치 못한 4xx/5xx 오류 없음 |

> 표지 이미지가 임시 URL이나 컨테이너 내부 파일에만 저장되어 있으면 재배포 후 유실될 수 있다. 영구 볼륨, 외부 객체 저장소 또는 적절한 DB 저장 방식 등 실제 영구 저장 구조를 확인한다.

참고: [Vercel Preview 공유](https://vercel.com/docs/deployments/sharing-deployments)

---

## 7. STEP 6 — 운영 환경 배포(main)

파일럿 테스트를 통과한 뒤 진행한다.

1. Railway에 `author-walk-production` 프로젝트를 새로 만든다.
2. 운영 전용 PostgreSQL을 생성한다.
3. Spring Boot 서비스를 추가하고 배포 브랜치를 `main`, Root Directory를 `/backend`로 설정한다.
4. 운영 DB 연결 정보, OpenAI API 키, 인증 서명 키를 등록한다.
5. 운영 Railway API 도메인을 발급한다.
6. Vercel의 `VITE_API_URL`을 **Production** 환경에도 추가하고 운영 Railway 주소를 입력한다.
7. 운영 백엔드의 CORS에 Vercel 운영 도메인을 등록한다.
8. GitHub에서 Pull Request를 생성하고 검토 후 Merge한다.

```text
base: main     ← 변경사항을 받을 브랜치
compare: dev   ← 검증된 변경사항이 있는 브랜치
```

9. Railway의 운영 백엔드가 정상 상태인지 확인한다. Vercel과 Railway의 자동 배포는 동시에 진행될 수 있으므로 API 호환성과 DB 마이그레이션에 주의한다.
10. Vercel 운영 주소에서 로그인, 작품 저장, 이미지 생성 등 주요 기능을 최종 확인한다.

### 운영 배포 전 체크리스트

- [ ] 파일럿 테스트 통과
- [ ] 운영 DB와 테스트 DB 분리
- [ ] 운영용 비밀값 등록
- [ ] 운영 API URL 및 CORS 확인
- [ ] DB 백업 및 마이그레이션 계획 확인
- [ ] OpenAI 사용량 제한 및 호스팅 비용 확인
- [ ] 장애 발생 시 이전 버전으로 복구할 방법 확인
- [ ] 운영 주소에서 주요 기능 정상 작동

커스텀 도메인이 필요하면 Vercel의 `Settings` → `Domains`에서 추가하고 안내된 DNS 레코드를 등록한다. 새 도메인도 운영 백엔드의 CORS 허용 목록에 반영한다.

---

## 8. 이후 팀 협업 및 업데이트 방식

```mermaid
flowchart TD
    A[feature 브랜치에서 기능 개발] --> B[GitHub Push]
    B --> C[dev로 PR 및 Merge]
    C --> D[파일럿 자동 배포]
    D --> E{테스트 통과?}
    E -->|아니오| A
    E -->|예| F[main으로 PR 및 Merge]
    F --> G[운영 자동 배포]
    G --> H[운영 상태 확인]
```

1. 팀원은 각자의 feature 브랜치에서 개발한다.
2. 작업 완료 후 GitHub에 Push하고 `dev`로 PR을 생성한다.
3. 코드 검토 후 `dev`에 Merge한다.
4. Railway와 Vercel에서 자동 배포된 파일럿 환경을 테스트한다.
5. 테스트를 통과한 경우에만 `main`으로 PR 및 Merge한다.

자동 배포가 활성화되어 있다는 전제이며, 배포 실패 여부는 각 플랫폼의 배포 로그에서 확인한다.

---

## 9. 오류 발생 시 확인 방법

먼저 브라우저에서 `F12` → `Network`를 열고 실패한 요청의 URL, 상태 코드, 응답을 확인한다. 이후 Railway의 백엔드 로그를 확인하면 문제 범위를 좁힐 수 있다.

| 증상 | 확인 및 해결 방법 |
|---|---|
| 빌드 실패 | Root Directory, Node/Java 버전, 의존성, 파일명 대소문자 확인 |
| `localhost`로 API 요청 | Vercel의 `VITE_API_URL` 확인 후 재배포 |
| CORS 오류 | 실제 Vercel 주소와 Spring Boot 허용 목록 비교 |
| 404 Not Found | 요청 URL, API 경로, HTTP 메서드 확인 |
| 401 / 403 | 로그인 토큰, 인증·권한 설정 확인 |
| 500 Internal Server Error | Railway 백엔드 로그 및 예외 확인 |
| DB 연결 실패 | PostgreSQL 서비스 이름, JDBC 주소 및 환경변수 확인 |
| AI 이미지 생성 실패 | OpenAI 키, 사용량, API 오류 응답, 백엔드 로그 확인 |
| 페이지 새로고침 시 404 | React SPA 라우팅을 사용하는 경우 Vercel Rewrite 설정 확인 |
| 재배포 후 이미지 유실 | 이미지 영구 저장 구조 확인 |
| Preview 외부 접속 불가 | Vercel Deployment Protection 및 공유 설정 확인 |

---

## 10. 기존 배포 방식과 개선 방식 비교

| 구분 | AS-IS (기존) | TO-BE (개선) |
|---|---|---|
| 프론트엔드 | React + Vercel | React + Vercel |
| 백엔드 | 로컬 JSON Server | Railway + Spring Boot |
| 외부 연결 | Cloudflare Quick Tunnel | Railway HTTPS 도메인 |
| 데이터 저장 | JSON 파일 | PostgreSQL |
| 서버 실행 | 로컬 PC 실행 필요 | 클라우드에서 실행 |
| API 주소 | Quick Tunnel 재실행 시 변경 가능 | 고정 도메인 |
| 배포 환경 | 단일 테스트 환경 | 파일럿·운영 환경 분리 |
| 배포 관리 | 수동 서버 실행 | GitHub 기반 자동 배포 |

**핵심:** 로컬 의존성을 줄이고, 데이터와 인증 정보를 백엔드에서 관리하며, 검증된 변경사항만 운영 환경에 배포한다.

---

## 11. 팀 공유용 배포 현황

실제 배포를 진행한 뒤 주소와 담당자를 기입한다. API 키나 비밀번호는 이 문서에 기입하지 않는다.

| 항목 | 파일럿(dev) | 운영(main) |
|---|---|---|
| 프론트엔드 URL | 미등록 | 미등록 |
| 백엔드 URL | 미등록 | 미등록 |
| Railway 프로젝트 | author-walk-pilot | author-walk-production |
| 담당자 | 미정 | 미정 |
| 배포 상태 | 미확인 | 미확인 |

---

**문서 기준 및 주의사항:** 제공된 배포 계획을 팀 공유용으로 정리한 문서이며, 실제 저장소의 코드 및 배포 상태는 검증되지 않았다. 폴더 구조, Node 버전, 환경변수 이름, 인증 방식, CORS 구현, 상태 확인 경로는 실제 코드와 대조해야 한다. 플랫폼 메뉴와 요금제는 변경될 수 있으므로 필요하면 위 공식 문서를 참고한다. 실제 배포나 GitHub 설정 변경은 수행하지 않았다.
