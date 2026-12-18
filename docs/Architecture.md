# 작가의 산책 6차 AWS 아키텍처

[작가의 산책 팀 저장소 · dev](https://github.com/aivle-apple/author-walk/tree/dev)와 6차 교안 19~22쪽 및 41쪽을 기준으로 작성한 구축 계획이다. 5차의 회원·작품·좋아요·AI 표지 기능을 유지하면서 빌드, 배포, 확장, 장애 복구를 단계별로 자동화한다.

> 각 절의 PNG는 저장소의 `assets/architecture/`에 있다. VS Code에서 `Ctrl+K`를 누른 뒤 `V`를 누르면 문서 옆에서 Markdown 미리 보기를 열 수 있다.

**Mermaid 범례** · 파랑은 애플리케이션, 주황은 인프라·배포, 초록은 저장소·복구 완료, 보라는 승인·모니터링, 빨강은 실패·중단을 나타낸다. 점선의 의미는 각 화살표에 표시했다.

## 한눈에 보는 최종 구조

![AWS 배포 경로와 서비스 운영 전체 구조](../assets/architecture/aws-overview.png)

**그림 읽는 순서**  위쪽은 새 코드를 서버로 보내는 과정이다. 아래쪽은 사용자가 사이트를 열 때마다 거치는 경로다. 사용자 요청은 배포 파이프라인을 거치지 않는다.

| 오늘의 질문 | 새로 사용하는 서비스 | 성공하면 보이는 결과 |
|---|---|---|
| 1일차 · 내 코드가 빌드되나? | CodePipeline이 순서를 관리하고 CodeBuild가 명령을 실행한다. | S3에 실행 파일 묶음이 생긴다. |
| 2일차 · 웹에서 열리나? | CodeDeploy가 EC2 가상 서버에 파일을 설치한다. | EC2 주소에서 새 버전이 열린다. |
| 3일차 · 서버가 여러 대여도 되나? | ALB가 요청을 나누고 ASG가 서버 수를 조절한다. | ALB 주소 하나에서 두 서버의 응답을 확인한다. |
| 4일차 · 누가 배포를 결정하고 어떻게 복구하나? | SNS가 알리고 운영자가 승인한다. | 거부하면 기존 버전이 유지되고 실패하면 복구 기록이 남는다. |

**범위**  교안 41쪽의 기본 VPC·EC2 경로를 기준으로 한다. RDS와 EFS는 작품과 표지를 여러 서버에서 공유하기 위한 제안이다. 계정에서 사용 가능한지 먼저 확인한다. 이 문서는 구축 전 설계와 테스트 계획이다.

## 목차

- [시작 전 팀 설정](#팀-준비)
- [기존 아키텍처](#0-5차-기존-아키텍처)
- [1일차 · CI 자동 빌드](#1-1일차-ci-자동-빌드)
- [2일차 · EC2 자동 배포](#2-2일차-ec2-자동-배포)
- [3일차 · 고가용성과 자동 확장](#3-3일차-고가용성과-자동-확장)
- [4일차 · 운영 자동화와 장애 대응](#4-4일차-운영-자동화와-장애-대응)
- [최종 AWS 아키텍처](#5-최종-aws-아키텍처)
- [일차별 구축 범위](#6-일차별-구축-범위)

## 팀 준비

1. **같은 환경 확인** — 콘솔의 계정 ID와 리전을 대조한다. 서로 같은 팀 리소스를 조회·수정할 권한이 있는지 확인한다. 계정이 다르면 교육 담당자가 허용한 팀 계정이나 역할을 사용한다. 계정 비밀번호와 개인키는 공유하지 않는다.
2. **이름 통일** — 팀 접두사를 정한다. 예를 들어 `aw04-pipe`, `aw04-build`, `aw04-dg`, `aw04-tg`, `aw04-asg`로 이름을 붙이고 `Project=aw04` 태그를 쓴다. 실제 조 번호와 교육용 네이밍 규칙에 맞춰 바꾼다.
3. **공유 기록** — 리전, 저장소와 대상 브랜치, VPC ID, 서로 다른 AZ의 서브넷 두 개, 파이프라인 이름, ALB DNS 이름을 팀 문서에 적는다. 비밀번호·토큰·AI 키는 기록하지 않는다.
4. **비용과 권한 확인** — RDS, EFS, ALB, EC2, 퍼블릭 IPv4 등은 비용이 발생할 수 있다. 실습 계정에서 금지된 서비스를 우회하지 않는다. 사용이 어려우면 접근이 허용된 공유 DB·파일 저장소를 먼저 확정한다.

### 6명 역할 분담 예시

| 담당 | 먼저 할 일 | 다음 담당자에게 전달할 정보 |
|---|---|---|
| 1 · PM 겸 통합 검증 | 배포 대상 기능, 일정, 변경 승인 담당 확정 | 당일 합격 기준과 시연 순서 |
| 2 · 배포 환경 | EC2, IAM, 보안 그룹, 시작 템플릿, ALB, ASG | VPC·대상 그룹·ASG 이름 |
| 3 · CI/CD | GitHub 연결, buildspec, CodeDeploy 연동, SNS | 빌드 결과물 경로와 실행 ID |
| 4 · 프론트엔드 | API 주소와 화면 버전, 새로고침 확인 | 테스트 화면과 재현 순서 |
| 5 · 백엔드·데이터 | 앱 기동, DB, EFS, 표지 생성, 상태 검사 | 포트, 설정 키 이름, 확인 URL |
| 6 · QA·운영 | 부하·롤백·인스턴스 교체 검증 | 시각, 기대 결과, 실제 결과, 캡처 |

**공통 실습**  첫날에는 6명 모두 Source와 Build를 직접 구성한다. 조별 파이프라인을 고른 뒤 공동 설정은 담당자 한 명씩 변경하고 다른 한 명이 결과를 확인한다.

## 0. 5차 기존 아키텍처

Vercel에서 React 화면을 제공하고 Railway에서 Spring Boot와 PostgreSQL을 운영한다. React가 표지 생성을 요청하면 Spring Boot가 OpenAI API를 호출한다. 사용자가 표지를 저장하면 Spring Boot가 이미지 파일을 Railway Volume에 저장한다.

![5차 React·Spring Boot·PostgreSQL과 표지 생성 흐름](../assets/architecture/previous-architecture.png)

**먼저 해 볼 일**  5차에서 테스트 계정으로 로그인하고 샘플 작품 한 건과 표지를 저장한다. 작품 ID와 화면을 기록한다. AWS에서도 같은 동작을 반복해 이전과 비교한다. 새 DB에는 기존 Railway 데이터가 자동으로 복사되지 않는다.

<details>
<summary>Mermaid로 같은 구조 보기 · 1</summary>

```mermaid
flowchart TD
    accTitle: 5차 서비스 구성과 AI 요청 경로
    accDescr: Vercel의 React가 Railway의 Spring Boot API를 호출한다. Spring Boot는 PostgreSQL, 표지 볼륨, OpenAI API에 연결된다.
    U["사용자 브라우저"] -->|화면| FE
    subgraph V["Vercel"]
        FE["React + Vite"]
    end
    subgraph R["Railway"]
        BE["Spring Boot"]
        DB[("PostgreSQL")]
        VOL[("Volume · 표지 이미지")]
        BE -->|회원·작품·세션| DB
        BE -->|표지 저장| VOL
    end
    FE -->|REST API| BE
    BE -->|AI 분석·표지 생성| AI["OpenAI API"]
    class FE,BE,AI app
    class DB,VOL data
    classDef app fill:#DBEAFE,stroke:#2563EB,color:#172554
    classDef data fill:#DCFCE7,stroke:#16A34A,color:#14532D
```

</details>

## 1. 1일차 CI 자동 빌드

**목표**는 팀 저장소에 코드를 올리면 테스트와 빌드가 자동으로 실행되고 배포용 파일이 생성되는 것이다.

![1일차 GitHub 커밋부터 S3 아티팩트까지](../assets/architecture/day-1-ci-build.png)

### 콘솔에서 따라 하기

1. **GitHub** → 팀 저장소와 배포 브랜치를 정한다. `main`이 실제로 있는지 확인한다. 기존 저장소의 `dev`를 그대로 연결하면 그 브랜치의 변경이 빌드를 시작한다.
2. **CodePipeline → 파이프라인 생성 → Source** → GitHub 연결을 승인하고 상태가 `Available`인지 확인한다. 저장소와 브랜치를 선택한다.
3. **Build → CodeBuild 프로젝트 생성** → 관리형 Linux 환경을 고르고 Java 17과 프로젝트의 Vite 버전에 맞는 Node.js를 준비한다. `frontend/package-lock.json`이 있어야 `npm ci`를 쓸 수 있다.
4. **빌드 설정** → 루트 `buildspec.yml`에서 `backend`의 `./gradlew test bootJar`, `frontend`의 `npm ci`와 `npm run build`를 실행한다. `VITE_API_URL=/api`는 React를 빌드하기 전에 지정한다.
5. **결과 확인** → 첫날은 Deploy 단계를 건너뛴다. 선택한 브랜치에 테스트 커밋을 올리고 실행 상세에서 커밋 ID와 빌드 로그를 확인한다. 아티팩트는 다음 단계로 넘기는 파일 묶음이다. 실행 JAR 하나만 포함하고 `-plain.jar`는 제외한다.

**막히면**  Source에서 멈추면 GitHub 연결과 선택 브랜치를, Build에서 멈추면 최초 실패 명령과 실행 디렉터리를 본다. 앱의 비밀값은 프론트엔드 빌드 변수에 넣지 않는다.

<details>
<summary>Mermaid로 같은 구조 보기 · 2</summary>

```mermaid
flowchart TD
    accTitle: 1일차 CI 빌드와 아티팩트 생성
    accDescr: GitHub 커밋을 받은 CodePipeline이 CodeBuild를 실행한다. React 정적 파일과 Spring Boot 실행 JAR를 S3에 저장한다.
    GH["GitHub 팀 저장소"] -->|커밋 감지| SRC
    subgraph PIPE["AWS CodePipeline"]
        SRC["Source · CodeConnections"] --> CB["CodeBuild · buildspec.yml"]
        CB --> FE["React · npm ci, npm run build"]
        CB --> BE["Spring Boot · Gradle test, bootJar"]
    end
    FE -->|dist/| S3[("S3 · 빌드 아티팩트")]
    BE -->|실행 JAR| S3
    class SRC,CB aws
    class FE,BE app
    class S3 data
    classDef app fill:#DBEAFE,stroke:#2563EB,color:#172554
    classDef aws fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef data fill:#DCFCE7,stroke:#16A34A,color:#14532D
```

</details>

### 5차 코드에서 확인하거나 변경할 파일

| 파일 또는 설정 | 작업 |
|---|---|
| `buildspec.yml` | 저장소 루트에 만들고 테스트, 빌드, 아티팩트 경로 정의 |
| `frontend/.env` 또는 CodeBuild 환경변수 | 빌드 시 `VITE_API_URL=/api` 적용 |
| `frontend/src/api/client.js` | 기본 주소와 `/books` 등 기존 요청 경로가 정상적으로 결합되는지 확인 |
| `.gitignore` | 로컬 환경변수 파일과 비밀키 제외 |
| `backend/build.gradle` | Java 17 환경에서 테스트와 실행 JAR 생성 확인 |

팀원별로 Source와 Build 단계를 한 번씩 구성한 뒤 팀 파이프라인 하나를 선택한다. 팀 저장소에서는 `dev`에서 개발하고 `main` 병합 시 빌드하는 방식을 권장한다.

### 완료 기준

- 새 커밋에서 CodeBuild가 성공한다.
- S3 아티팩트 ZIP에 `backend/app.jar`와 `frontend/index.html`이 포함된다.

## 2. 2일차 EC2 자동 배포

**목표**는 빌드 결과물을 EC2 한 대에 자동으로 배포하고 실제 웹 화면에서 변경 사항을 확인하는 것이다.

![2일차 단일 EC2에 배포하고 Nginx로 요청 분기](../assets/architecture/day-2-ec2-deployment.png)

### 콘솔에서 따라 하기

1. **IAM** → 아래 역할을 확인한다. 실습 계정에 제공된 역할이 있다면 그 범위 내에서 사용한다.
2. **EC2 → 인스턴스 시작** → 기본 VPC, 실습용 서브넷, 인스턴스 프로파일, 보안 그룹을 지정한다. `Project=aw04`와 별도로 `Deploy=aw04-day2` 태그를 한 대에만 지정한다.
3. **고급 세부 정보 → 사용자 데이터** → 선택한 운영체제에 맞춰 Java 17, Nginx, CodeDeploy Agent를 설치하고 재부팅 시에도 실행되게 한다. Agent가 AWS 서비스와 통신하고 S3 파일을 읽을 수 있는지 확인한다.
4. **CodeDeploy → 애플리케이션 생성** → 컴퓨팅 플랫폼 EC2/온프레미스, 배포 유형 In-place를 선택한다. 배포 그룹의 EC2 태그는 `Deploy=aw04-day2`로 제한한다. 이날은 한 대라서 재시작 중 짧은 중단이 가능하다.
5. **CodePipeline → 편집 → Deploy 단계 추가** → 입력을 CodeBuild의 출력으로 지정하고 CodeDeploy 애플리케이션과 배포 그룹을 선택한다. 화면 문구를 바꿔 커밋한 뒤 배포 이벤트와 화면을 대조한다.

### 권한은 누가 사용하는가?

| 역할 | 확인할 권한 |
|---|---|
| CodePipeline 서비스 역할 | 연결 사용, 빌드 시작·조회, 배포 시작·조회, 아티팩트 접근, 4일차 SNS 발행 |
| CodeBuild 서비스 역할 | 빌드 입력 읽기, 결과물 쓰기, CloudWatch Logs 기록 |
| CodeDeploy 서비스 역할 | 대상 EC2 조회와 ASG·로드 밸런서 연동 |
| EC2 인스턴스 프로파일 | 지정된 S3 배포 파일 읽기, 필요한 경우 비밀값 조회와 로그 전송 |

### 네트워크와 보안 그룹

교안의 기본 VPC를 사용하더라도 라우팅은 직접 확인한다. 퍼블릭 구성 예시는 인터넷 게이트웨이로 가는 기본 경로와 EC2 퍼블릭 IPv4를 사용한다. 프라이빗 EC2라면 OpenAI 등 외부 HTTPS 통신을 위한 NAT 또는 승인된 외부 통신 경로가 필요하다. ALB는 EC2의 외부 요청을 대신 보내지 않는다.

| 대상 | 인바운드 규칙 예시 | 적용 시점 |
|---|---|---|
| EC2의 Nginx | TCP 80 · 실습자 IP만 | 2일차 직접 접속 |
| 인터넷용 ALB | 실습 대상 IP에서 HTTP 80, 인증서 설정 시 HTTPS 443 | 3일차 이후 |
| EC2의 Nginx | TCP 80 · 소스를 ALB 보안 그룹으로 교체 | 3일차 이후 |
| Spring Boot | 같은 EC2의 Nginx가 `127.0.0.1:8080`으로 접근 | 외부 8080 개방 불필요 |
| RDS PostgreSQL | TCP 5432 · EC2 보안 그룹만 | RDS 선택 시 |
| EFS 마운트 대상 | TCP 2049 · EC2 보안 그룹만 | EFS 선택 시 |

서버 관리는 가능하면 Session Manager를 쓰고, SSH가 필요하면 22번은 관리자의 IP로 제한한다. HTTP 실습에는 모의 데이터만 쓴다. 실제 비밀번호나 사용자 데이터를 전송하기 전 HTTPS를 적용한다.

<details>
<summary>Mermaid로 같은 구조 보기 · 3</summary>

```mermaid
flowchart TD
    accTitle: 2일차 EC2 배포와 웹 요청 경로
    accDescr: CodeDeploy가 EC2의 에이전트를 통해 React와 Spring Boot를 배포한다. 브라우저의 요청은 Nginx로 들어간다.
    GH["GitHub"] --> SRC
    subgraph PIPE["AWS CodePipeline"]
        SRC["Source"] --> BUILD["CodeBuild"]
        BUILD --> DEP["CodeDeploy"]
    end
    BUILD --> S3[("S3 아티팩트")]
    S3 -->|배포 파일 다운로드| AG
    subgraph VPC["AWS VPC"]
        subgraph EC["EC2 인스턴스"]
            AG["CodeDeploy Agent"]
            NG["Nginx · 80"]
            FE["React 정적 파일"]
            BE["Spring Boot · 8080"]
            AG --> FE
            AG --> BE
            NG -->|화면| FE
            NG -->|/api/| BE
        end
        BE --> DB[("RDS PostgreSQL · 권장")]
        BE --> EFS[("EFS 표지 이미지 · 권장")]
    end
    DEP -.->|배포 · appspec.yml| AG
    U["사용자 브라우저"] -->|HTTP| NG
    BE -->|AI 요청| AI["OpenAI API"]
    class SRC,BUILD,DEP,AG,NG aws
    class FE,BE,AI app
    class DB,EFS,S3 data
    classDef app fill:#DBEAFE,stroke:#2563EB,color:#172554
    classDef aws fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef data fill:#DCFCE7,stroke:#16A34A,color:#14532D
```

</details>

### 추가할 파일 예시

| 파일 | 역할 |
|---|---|
| `appspec.yml` | 배포 파일 위치와 단계별 스크립트를 정의하고 아티팩트 최상위에 포함 |
| `scripts/stop.sh` | 기존 서버 중지 |
| `scripts/start.sh` | 새 버전 실행 |
| `scripts/validate.sh` | API 응답과 배포 결과 확인 |
| `nginx.conf` | 정적 파일과 API 요청 분기 |
| `user-data.sh` | Java 17, Nginx, CodeDeploy Agent 등 초기 환경 설치 |

### 요청 경로

| 브라우저 요청 | 처리 대상 |
|---|---|
| `/` | React 메인 화면 |
| `/api/books` | Spring Boot `/books` |
| `/api/auth/login` | Spring Boot `/auth/login` |
| `/api/covers/...` | Spring Boot `/covers/...` |

기존 API 경로를 유지하려면 Nginx에서 `/api/`를 제거해 전달한다. 아래 예시의 `proxy_pass` 주소 끝에 있는 슬래시가 중요하다.

```nginx
location /api/ {
    proxy_pass http://127.0.0.1:8080/;
}
```

공유 저장소를 적용한다면 `SPRING_PROFILES_ACTIVE=postgres`를 사용하고 DB 접속 정보는 서버 환경변수로 주입한다. EFS를 `/data`에 마운트하고 `COVERS_DIR=/data/covers`로 지정한다.

### 5차 앱을 연결할 때 확인할 사항

- **새 PostgreSQL** — `postgres` 프로필의 `ddl-auto: validate`는 기존 테이블을 검사한다. 기존 스키마를 이관하거나 검토한 마이그레이션으로 먼저 생성한다. `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`는 서버에서 주입한다.
- **EFS** — 리전 파일 시스템을 사용한다면 EC2가 배치되는 각 AZ에 마운트 대상을 준비한다. 앱 시작 전에 `/data` 마운트와 쓰기 권한을 확인한다. 마운트가 실패했을 때 로컬 디스크에 저장하지 않도록 앱 시작을 중단한다. 배포 스크립트의 정리 대상에서 `/data`를 제외한다.
- **AI 표지** — `OPENAI_API_KEY`는 백엔드에서만 사용한다. 현재 프론트의 표지 생성 대기는 150초다. ALB 유휴 시간과 Nginx의 기본 읽기 제한은 각각 60초라서 응답 없이 오래 걸리면 중간에 끊길 수 있다. 서버의 AI 클라이언트가 실제로 쓰는 시간 제한부터 확인하고 조정한다.
- **Nginx 보완 예시** — 아래 설정은 위의 간단한 `location /api/` 예시를 대체한다. `server` 블록 안에 두며 정적 파일 루트는 실제 dist 설치 위치에 맞춘다. 이미지 포함 요청의 크기와 응답 시간을 측정해 조정한다. 예를 들어 AI 클라이언트 120초, 프록시 135초, ALB 유휴 145초, 프론트 150초로 시험한다. 각 계층의 시간 측정 방식은 서로 다르다.

```nginx
location / {
    try_files $uri $uri/ /index.html;
}
location /api/ {
    proxy_pass http://127.0.0.1:8080/;
    proxy_set_header Host $host;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_read_timeout 135s;
    client_max_body_size 10m;
}
```

### 완료 기준

- 커밋 후 EC2 웹 화면에 새 버전이 표시된다.
- 작품 목록이 JSON으로 반환되고 로그인과 표지 저장이 정상 작동한다.

## 3. 3일차 고가용성과 자동 확장

**목표**는 두 가용 영역에 요청을 분산하고 부하에 맞춰 서버 수를 조정하는 것이다. CodeDeploy 배포 대상을 개별 EC2 태그에서 Auto Scaling 그룹으로 전환한다.

![3일차 ALB 대상 분산과 ASG 확장](../assets/architecture/day-3-auto-scaling.png)

### 콘솔에서 따라 하기

1. **EC2 → 시작 템플릿** → 2일차의 AMI, IAM 인스턴스 프로파일, EC2 보안 그룹, User Data를 반영한다. 수동으로 설치했던 항목도 새 서버에서 자동으로 재현돼야 한다.
2. **EC2 → 대상 그룹 생성** → 대상 유형 `인스턴스`, HTTP 80, 같은 VPC를 선택한다. 처음에는 공개 API `/api/books`로 200 응답을 확인한다. 전용 `/api/health`는 백엔드에 `/health`를 구현한 후 사용한다. SPA HTML이 200으로 반환되는 가짜 성공을 피한다.
3. **로드 밸런서 생성 → Application Load Balancer** → 인터넷 경계형, 서로 다른 두 가용 영역의 퍼블릭 서브넷, ALB 보안 그룹을 선택한다. 리스너의 전달 대상을 방금 만든 대상 그룹으로 지정한다.
4. **Auto Scaling 그룹 생성** → 시작 템플릿과 두 AZ의 서브넷을 고르고 기존 대상 그룹을 연결한다. 최소 2, 희망 2, 최대 4로 시작한다. 앱 장애도 교체 기준에 넣으려면 ELB 상태 검사를 켠다. 유예 시간은 서버 설치·배포 시간을 측정해 정한다.
5. **CodeDeploy → 배포 그룹 편집** → 기존 단일 EC2 태그 조건을 제거하고 ASG를 선택한다. 로드 밸런싱을 켜고 같은 대상 그룹을 연결한다. `CodeDeployDefault.OneAtATime`을 지정하고 재배포한다. 앱이 없는 새 서버가 반복 교체되지 않도록 최초 배포와 상태 검사 활성화 시점을 조율한다.
6. **ASG → 자동 크기 조정** → 대상 추적 정책에서 평균 CPU 사용률 50%를 설정한다. 인스턴스 초기화 시간도 반영한다. 2일차 단독 EC2가 대상 그룹에 남지 않았는지 확인한다.

**관찰 순서**  ALB DNS로 요청 → 대상 2개 Healthy 확인 → 승인된 실습 서버에 한정해 부하 적용 → 그룹 평균 CPU와 활동 기록 확인 → 부하 제거 → 축소 확인. 50%는 목표 평균이며 순간적으로 넘는다고 바로 4대가 되지는 않는다.

<details>
<summary>Mermaid로 같은 구조 보기 · 4</summary>

```mermaid
flowchart TD
    accTitle: 3일차 두 가용 영역과 자동 확장
    accDescr: 로드 밸런서가 두 가용 영역의 인스턴스에 요청을 분산한다. 기본 EC2 두 대와 확장 인스턴스는 RDS와 EFS를 공유한다.
    U["사용자"] --> ALB
    subgraph VPC["AWS VPC"]
        ALB["Application Load Balancer"] --> TG["대상 그룹 · 상태 검사"]
        subgraph ASG["Auto Scaling 그룹 · 최소 2대 / 최대 4대"]
            subgraph AZ1["가용 영역 A"]
                EC1["EC2 1 · Nginx + React + Spring Boot"]
            end
            subgraph AZ2["가용 영역 B"]
                EC2["EC2 2 · Nginx + React + Spring Boot"]
            end
            EXTRA["추가 EC2 · 부하 증가 시"]
        end
        TG --> EC1
        TG --> EC2
        TG -.->|확장 시 요청 분산| EXTRA
        EC1 --> DB[("RDS PostgreSQL")]
        EC2 --> DB
        EC1 --> FILE[("EFS 공유 이미지")]
        EC2 --> FILE
        EXTRA -.->|확장 시 DB 연결| DB
        EXTRA -.->|확장 시 표지 연결| FILE
    end
    LT["시작 템플릿"] --> ASG
    CD["CodeDeploy 배포 그룹"] -->|배포 대상| ASG
    CD -.->|순차 배포 시 요청 제어| TG
    CW["CloudWatch · 평균 CPU"] -->|목표 추적 정책| ASG
    class ALB,TG,LT,CD aws
    class EC1,EC2,EXTRA app
    class DB,FILE data
    class CW monitor
    classDef app fill:#DBEAFE,stroke:#2563EB,color:#172554
    classDef aws fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef data fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef monitor fill:#F3E8FF,stroke:#9333EA,color:#581C87
```

</details>

| 항목 | 설정 |
|---|---|
| 최소 / 희망 / 최대 인스턴스 | 2대 / 2대 / 4대 |
| 그룹 평균 CPU 목표 | 50% |
| 가용 영역 | 2개 이상 |
| 배포 방식 | `OneAtATime` 순차 배포 권장 |
| 장애 복구 | Auto Healing |

### 공유 DB와 이미지 저장소가 필요한 이유

첫 요청은 EC2 1번에서 작품을 등록하고 다음 요청은 EC2 2번에서 작품을 조회할 수 있다. 두 서버가 같은 PostgreSQL을 사용하면 회원 정보, 로그인 세션, 작품, 좋아요가 유지된다. 같은 EFS 경로를 사용하면 어느 서버에서든 등록한 표지를 읽을 수 있다.

### 완료 기준

- 대상 2대가 `Healthy` 상태다.
- 실습 환경에서 부하를 주고 제거하면 서버 수가 늘었다가 줄어든다.
- 순차 배포 중 ALB로 요청을 보내 오류 수와 로그인·표지 유지 여부를 기록한다.

### 차별화 미션 제안

테스트 화면에 응답 서버 별칭과 배포 버전을 표시해 요청 분산과 순차 교체 과정을 전후 비교한다.

## 4. 4일차 운영 자동화와 장애 대응

**목표**는 운영자가 승인한 버전만 배포하고 빌드 실패, 배포 실패, 인스턴스 장애를 각각 복구하는 것이다.

![4일차 승인과 세 가지 실패 대응](../assets/architecture/day-4-operations-and-recovery.png)

### 콘솔에서 따라 하기

1. **SNS → 주제 생성** → 파이프라인과 같은 리전에 표준 주제를 만든다. 이메일 구독을 만들고 메일의 확인 링크를 눌러 구독 상태를 확인한다.
2. **CodePipeline → 편집** → Build와 Deploy 사이에 수동 승인 작업을 넣는다. SNS 주제를 선택하고 파이프라인 역할의 발행 권한과 운영자의 승인 권한을 확인한다.
3. **CodeDeploy → 배포 그룹** → 배포 실패 시 자동 롤백을 켠다. 먼저 정상 버전 A를 성공적으로 배포해 복귀할 기준을 확보한다.
4. **승인 시연** → 버전 B를 거부하고 A가 유지되는지 확인한다. 새 실행을 승인해 B를 배포한다. 메일은 알림이며 승인이나 거부는 콘솔에서 처리한다.
5. **장애 실습** → 팀 실습 환경에서 한 번에 한 가지 장애만 재현한다. 테스트 실패, 배포 검증 실패, 인스턴스 한 대 종료 순으로 진행한다. 매번 정상 상태로 복구한 뒤 다음 실습을 시작한다.

**롤백 주의**  `OneAtATime`에서 마지막 한 대만 실패하면 전체 배포가 성공으로 끝날 수 있다. 롤백 시연은 첫 대상의 검증 실패로 전체 배포 실패를 확인한다. 코드 롤백은 DB 변경이나 삭제된 파일을 되돌리지 않는다.

<details>
<summary>Mermaid로 같은 구조 보기 · 5</summary>

```mermaid
flowchart TD
    accTitle: 4일차 승인과 장애 복구 흐름
    accDescr: 빌드 실패는 파이프라인을 중단하고, 승인 거부는 현재 버전을 유지한다. 배포 실패는 롤백하고, 인스턴스 장애는 대체 EC2를 생성한다.
    GH["GitHub Push"] --> SRC["Source"] --> BUILD["CodeBuild"]
    BUILD --> TEST{"빌드 성공?"}
    TEST -->|실패| FAIL["배포 중단 및 로그 분석"]
    TEST -->|성공| AP["Manual Approval"]
    AP -->|승인 알림| SNS["Amazon SNS · 이메일"]
    SNS --> CHECK{"운영자가 콘솔에서 승인?"}
    CHECK -->|거부| STOP["기존 버전 유지"]
    CHECK -->|승인| CD["CodeDeploy"]
    CD --> RESULT{"배포 성공?"}
    RESULT -->|실패| ROLL["자동 롤백"]
    RESULT -->|성공| ASG["Auto Scaling 그룹"]
    ROLL -->|이전 정상 버전| ASG
    ASG --> HEALTH{"인스턴스 정상?"}
    HEALTH -->|정상| SERVICE["서비스 운영"]
    HEALTH -->|장애| HEAL["Auto Healing"]
    HEAL -->|대체 EC2 생성| ASG
    class SRC,BUILD,CD,ASG aws
    class SERVICE,HEAL data
    class FAIL,ROLL,STOP bad
    class AP,SNS monitor
    classDef aws fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef data fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef monitor fill:#F3E8FF,stroke:#9333EA,color:#581C87
    classDef bad fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
```

</details>

### 완료 기준

| 검증 시나리오 | 기대 결과 |
|---|---|
| SNS 이메일 구독 후 승인 거부 | Deploy 단계가 실행되지 않고 기존 버전 유지 |
| 다음 실행에서 승인 | 새 버전 배포 |
| 테스트 실패 | CodeBuild에서 중단되고 기존 서비스 유지 |
| 자동 롤백을 켠 뒤 배포 검증 실패 | 직전 성공 버전으로 복귀 |
| 희망 용량을 유지한 채 EC2 한 대 종료 | ASG가 대체 서버를 생성하고 대상 그룹이 Healthy 상태로 복귀 |

## 5. 최종 AWS 아키텍처

사용자는 ALB 주소 하나로 접속한다. CodeDeploy는 승인된 버전을 Auto Scaling 그룹(ASG)의 EC2에 순차 배포한다.

### 사용자 요청과 공유 저장소

브라우저 → ALB → 대상 그룹 → EC2의 Nginx 순서로 요청이 전달된다. Nginx는 React 화면을 제공하고 `/api/` 요청은 Spring Boot로 전달한다.

![두 EC2의 공유 DB·표지·외부 AI 접근](../assets/architecture/final-user-requests-and-storage.png)

**따라 읽기**  작품 목록은 ALB → Nginx → Spring Boot → PostgreSQL을 거친다. AI 표지는 서버가 OpenAI에 요청하고, 사용자가 저장할 때 파일은 EFS에, 작품과 파일 경로는 DB에 기록한다. DB와 파일 저장소의 장애 대응은 EC2 이중화와 별도로 검토한다.

<details>
<summary>Mermaid로 같은 구조 보기 · 6</summary>

```mermaid
flowchart TD
    accTitle: 최종 서비스 구성과 사용자 요청 경로
    accDescr: 브라우저가 ALB로 들어오면 Nginx가 React 화면과 Spring Boot API 요청을 분기한다. 각 백엔드는 공유 저장소와 OpenAI API에 연결된다.
    USER["사용자 브라우저"] --> ALB
    subgraph VPC["AWS VPC"]
        ALB["Application Load Balancer"] --> TG["대상 그룹 · 상태 검사"]
        subgraph ASG["Auto Scaling 그룹 · 2~4대"]
            subgraph AZ1["가용 영역 A · EC2 1"]
                NG1["Nginx · 80"] -->|화면| FE1["React"]
                NG1 -->|/api/| BE1["Spring Boot · 8080"]
            end
            subgraph AZ2["가용 영역 B · EC2 2"]
                NG2["Nginx · 80"] -->|화면| FE2["React"]
                NG2 -->|/api/| BE2["Spring Boot · 8080"]
            end
        end
        TG --> NG1
        TG --> NG2
        subgraph DATA["공유 저장소 · 권장"]
            DB[("RDS PostgreSQL · 회원, 작품, 좋아요, 세션")]
            EFS[("EFS · AI 표지 이미지")]
        end
        BE1 --> DB
        BE2 --> DB
        BE1 --> EFS
        BE2 --> EFS
    end
    BE1 -->|AI 요청| AI["OpenAI API"]
    BE2 -->|AI 요청| AI
    class ALB,TG,NG1,NG2 aws
    class FE1,FE2,BE1,BE2,AI app
    class DB,EFS data
    classDef app fill:#DBEAFE,stroke:#2563EB,color:#172554
    classDef aws fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef data fill:#DCFCE7,stroke:#16A34A,color:#14532D
```

</details>

### 빌드, 승인, 배포

CodeBuild가 React와 Spring Boot의 배포 파일을 S3에 저장한다. 운영자가 승인하면 CodeDeploy의 지시에 따라 EC2의 Agent가 아티팩트를 받아 배포하고, 배포 실패 시 자동 롤백한다.

![CodeDeploy 배포 그룹과 순차 배포 과정](../assets/architecture/final-build-approval-and-deployment.png)

**따라 읽기**  GitHub가 바뀌면 CodeBuild가 파일을 만들고, 승인이 끝나면 CodeDeploy가 배포를 지시한다. EC2의 Agent가 S3에서 파일을 내려받는다. 한 서버를 대상 그룹에서 빼고 검증 후 복귀시키는 동안 다른 서버가 요청을 받는다.

<details>
<summary>Mermaid로 같은 구조 보기 · 7</summary>

```mermaid
flowchart TD
    accTitle: 최종 빌드, 승인, 순차 배포
    accDescr: CodeBuild가 아티팩트를 S3에 저장한다. 운영자가 승인하면 CodeDeploy가 기존 EC2를 순차 배포한다.
    DEV["개발자"] -->|Push| GH["GitHub"]
    GH --> SRC
    subgraph CICD["AWS CodePipeline"]
        SRC["Source · CodeConnections"] --> CB["CodeBuild · React 빌드, Gradle 테스트·bootJar"]
        CB --> AP["Manual Approval"]
        AP -->|승인| CD["CodeDeploy · 순차 배포 및 자동 롤백"]
    end
    CB --> S3[("S3 아티팩트 버킷")]
    S3 -->|배포 파일 다운로드| AG["EC2의 CodeDeploy Agent"]
    CD -.->|배포 지시| AG
    AP -->|승인 요청| SNS["Amazon SNS"]
    SNS -->|이메일| ADMIN["운영자"]
    ADMIN -->|승인 또는 거부| AP
    CD -->|자동 배포| ASG["Auto Scaling 그룹"]
    class SRC,CB,CD,ASG aws
    class S3 data
    class AP,SNS monitor
    classDef aws fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef data fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef monitor fill:#F3E8FF,stroke:#9333EA,color:#581C87
```

</details>

### 자동 확장과 모니터링

ASG는 시작 템플릿으로 EC2를 생성하고, CloudWatch의 평균 CPU 지표를 기준으로 2~4대를 운영한다. 목표 CPU 사용률은 50%다.

![CPU 확장 정책과 CloudWatch 로그·SNS 경보](../assets/architecture/final-scaling-and-monitoring.png)

**따라 읽기**  CPU 기본 지표는 목표 추적에 쓴다. 선택 과제에서는 각 EC2에 CloudWatch Agent를 설치해 앱·Nginx·배포 로그를 수집한다. 로그를 경보에 사용하려면 지표 필터 등으로 지표를 만든다. 대시보드에서 CPU와 정상 대상 수를 함께 본다.

<details>
<summary>Mermaid로 같은 구조 보기 · 8</summary>

```mermaid
flowchart TD
    accTitle: 최종 자동 확장과 운영 모니터링
    accDescr: CloudWatch의 평균 CPU 사용률에 따라 EC2를 2대에서 4대까지 확장한다. 로그 수집, 대시보드, 장애 알림은 도전 과제다.
    LT["시작 템플릿 · User Data"] --> ASG["Auto Scaling 그룹 · 2~4대"]
    ASG -->|CPU 지표| CW["CloudWatch"]
    CW -->|평균 CPU 목표 50%| ASG
    AG["EC2의 CloudWatch Agent"] -.->|로그 수집 · 도전| CW
    CW -.->|지표 시각화 · 도전| DASH["대시보드"]
    CW -.->|장애 알림 · 도전| SNS["Amazon SNS"]
    SNS -->|이메일| ADMIN["운영자"]
    class LT,ASG aws
    class CW,DASH,SNS monitor
    classDef aws fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef monitor fill:#F3E8FF,stroke:#9333EA,color:#581C87
```

</details>

## 6. 일차별 구축 범위

각 열은 해당 일차까지 누적된 구성이다. **필수**는 교안 기본 미션, **권장**은 작가의 산책에 맞춘 추가 설계, **도전**은 선택 과제를 뜻한다.

| 구성 요소 | 1일차 | 2일차 | 3일차 | 4일차 |
|---|:---:|:---:|:---:|:---:|
| GitHub | 필수 | 필수 | 필수 | 필수 |
| CodePipeline | 필수 | 필수 | 필수 | 필수 |
| CodeBuild | 필수 | 필수 | 필수 | 필수 |
| S3 아티팩트 | 필수 | 필수 | 필수 | 필수 |
| CodeDeploy | — | 필수 | 필수 | 필수 |
| EC2 | — | 필수 | 필수 | 필수 |
| Nginx | — | 필수 | 필수 | 필수 |
| RDS PostgreSQL | — | 권장 | 권장 | 권장 |
| EFS | — | 권장 | 권장 | 권장 |
| ALB 및 대상 그룹 | — | — | 필수 | 필수 |
| Auto Scaling | — | — | 필수 | 필수 |
| 시작 템플릿 | — | — | 필수 | 필수 |
| CloudWatch 로그·대시보드·경보 | — | — | 도전 | 도전 |
| SNS 승인 알림 | — | — | — | 필수 |
| Manual Approval | — | — | — | 필수 |
| 자동 롤백 검증 | — | — | — | 필수 |
| Auto Healing 검증 | — | — | — | 필수 |

RDS와 EFS는 실습 계정 권한과 예산에 맞춰 선택한다. CloudWatch의 기본 CPU 지표는 확장 정책에 사용하고, 에이전트를 통한 로그 수집과 대시보드·경보 구성은 도전 과제로 구분한다. ECR과 EKS를 활용한 컨테이너 배포는 EC2 기본 미션을 완료한 뒤 별도로 진행할 수 있다.


## 7. 팀 검증 기록

각 담당자는 실제 결과와 캡처 위치를 기록한다. 캡처 전에는 계정 정보, 토큰과 키를 가린다.

| 일차 | 시연할 내용 | 남길 증거 | 결과 / 담당 |
|---|---|---|---|
| 1 | 커밋 한 번으로 테스트와 빌드 | 커밋 ID, 성공 로그, 산출물 목록 | 미검증 |
| 2 | 화면 문구 변경, 로그인, 표지 저장 | 배포 이벤트와 변경 전후 화면 | 미검증 |
| 3 | 부하 증가·제거, 순차 배포 중 요청 | CPU 그래프, 서버 수 변화, 오류 수 | 미검증 |
| 3 · 차별화 | 서버 별칭과 버전 표시 전후 비교 | 같은 회원이 다른 서버에서 같은 표지를 보는 화면 | 미검증 |
| 4 | 거부·승인, 빌드 실패, 롤백, 서버 교체 | 실행 ID, 복귀 버전, Healthy 복구 시간 | 미검증 |

### 문제가 생기면 어디부터 볼까?

| 증상 | 처음 확인할 곳 | 확인할 내용 |
|---|---|---|
| GitHub 변경이 반영되지 않음 | CodePipeline의 Source | 실제 커밋 브랜치, 연결 상태, 변경 감지 |
| 배포 파일을 찾지 못함 | S3 아티팩트와 CodeDeploy 이벤트 | 최상위 appspec.yml, 스크립트 경로, EC2 읽기 권한 |
| ALB에서 503 | EC2 → 대상 그룹 → 대상 | 등록 수, 상태 사유, 포트, 보안 그룹 |
| Nginx에서 502 | EC2 내부 Spring Boot | 앱 기동 로그, DB 스키마, 8080 응답 |
| 작품 API가 HTML 반환 | Nginx 설정과 브라우저 네트워크 탭 | /api/ 프록시, 접두사 제거, 실제 요청 URL |
| 표지 생성 504 또는 저장 413 | ALB와 Nginx 로그 | 504는 대기 시간, 413은 요청 크기부터 확인 |
| 서버가 바뀔 때만 표지가 사라짐 | 두 EC2의 마운트 상태 | 같은 EFS와 COVERS_DIR, 파일 권한 |

**실습 종료**  발표와 증빙이 끝나면 팀 담당자가 교육 환경의 정리 지침과 보관할 데이터를 확인한다. ASG가 남아 있으면 EC2만 종료해도 다시 생성될 수 있다. ALB, RDS, EFS, NAT, IP, 스냅샷 등 남은 유료 리소스와 소유자를 함께 확인한다.

## 참고 자료

- 6차 교안 19~22쪽, 39~41쪽과 일차별 과제 수행 가이드
- [5차 프론트 요청 코드](../frontend/src/features/books/api/booksApi.js) · [Spring Boot 설정](../backend/src/main/resources/application.yaml)
- [AWS 아키텍처 아이콘 안내](https://aws.amazon.com/architecture/icons/) · [Diagrams 아이콘 리소스](https://github.com/mingrammer/diagrams/tree/master/resources) · AI와 VOL은 각각 외부 API와 파일 볼륨을 표시한 텍스트다.
- [Nginx 프록시 설정](https://nginx.org/en/docs/http/ngx_http_proxy_module.html) · [요청 본문 제한](https://nginx.org/en/docs/http/ngx_http_core_module.html#client_max_body_size)
- [CodeDeploy와 로드 밸런서](https://docs.aws.amazon.com/codedeploy/latest/userguide/integrations-aws-elastic-load-balancing.html)
- [ASG 상태 검사](https://docs.aws.amazon.com/autoscaling/ec2/userguide/health-checks-overview.html)
- [EC2 배포 준비](https://docs.aws.amazon.com/codedeploy/latest/userguide/instances-ec2-configure.html)
- [수동 승인](https://docs.aws.amazon.com/codepipeline/latest/userguide/approvals.html)
- [ALB 유휴 시간](https://docs.aws.amazon.com/elasticloadbalancing/latest/application/edit-load-balancer-attributes.html)
- [EFS 보안 그룹](https://docs.aws.amazon.com/efs/latest/ug/network-access.html)
- [순차 배포와 실패 판정](https://docs.aws.amazon.com/codedeploy/latest/userguide/deployment-configurations.html)
- [GitHub 연결](https://docs.aws.amazon.com/codepipeline/latest/userguide/action-reference-CodestarConnectionSource.html)
