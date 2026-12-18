# Author Walk: 1일차 CodePipeline 연결 가이드

이 저장소의 `backend/`와 `frontend/`를 함께 빌드합니다.   
오늘은 **GitHub → CodePipeline Source → CodeBuild → 빌드 아티팩트**까지 확인합니다.

## 1. 저장소 기준 경로

```text
author-walk/                 ← GitHub 저장소 최상위
├── buildspec.yml
├── scripts/ci/package-artifact.sh
├── backend/
│   ├── build.gradle
│   ├── gradlew
│   └── gradle/wrapper/
└── frontend/
    ├── package.json
    └── package-lock.json
```

GitHub에는 `author-walk`의 내용을 저장소 최상위로 올리는 구성을 기준으로 합니다.   
상위 강의 저장소 전체를 연결하면 기본 `buildspec.yml` 탐색 위치와 소스 경로가 달라집니다.

## 2. CodeBuild 설정

| 항목 | 설정 |
| --- | --- |
| 소스 공급자 | CodePipeline |
| 환경 | 관리형 이미지, Linux, EC2 컴퓨팅 |
| 이미지 | Java 17과 Node.js 24를 함께 지원하는 Standard 이미지 |
| 런타임 | `buildspec.yml`에서 `java: corretto17`, `nodejs: 24` 지정 |
| 빌드 사양 | 소스의 `buildspec.yml` 사용 |
| 아티팩트 | CodePipeline |
| 로그 | CloudWatch Logs 활성화 |
| 권한 있음(Privileged) | Docker를 사용하지 않는 이번 CI에는 필요하지 않습니다. |

이 프로젝트의 프론트엔드는 `package.json`에서 Node `>=24.7`을 요구합니다.   
**CodeBuild 환경 이미지도 Node.js 24를 지원하는 Standard 이미지로 선택하고, 런타임은 `nodejs: 24`로 지정합니다.**   
Node 22로는 프로젝트의 요구사항을 충족하지 못합니다. 설치 로그에서 실제 Node 버전이 24.7 이상인지 확인합니다.

이미지별 지원 런타임은 [AWS 제공 런타임 표](https://docs.aws.amazon.com/codebuild/latest/userguide/available-runtimes.html)에서 확인합니다.   
빌드 사양과 보고서 항목은 [AWS buildspec 문서](https://docs.aws.amazon.com/codebuild/latest/userguide/build-spec-ref.html)를 기준으로 합니다.

## 3. 실행할 작업

| 단계 | 작업 |
| --- | --- |
| install | Java·Node 런타임을 준비하고 버전을 로그에 남깁니다. |
| pre_build | `frontend/`에서 `npm ci`로 lockfile 기준 의존성을 설치합니다. |
| build | `backend/`에서 `clean test bootJar`, `frontend/`에서 `npm run build`를 실행합니다. |
| post_build | 빌드 성공을 확인하고 실행 JAR와 정적 파일을 저장소 최상위 `dist/`에 모읍니다. |
| reports | 백엔드 JUnit XML 결과를 CodeBuild 테스트 보고서로 수집합니다. |
| artifacts | `dist/` 내부 파일을 다음 단계로 전달합니다. |

프론트엔드에는 현재 `test` 스크립트가 없습니다.   
백엔드 테스트 실행과 프론트엔드 빌드 성공을 구분하며, 프론트 기능 테스트까지 통과했다고 기록하지 않습니다.

JUnit 보고서를 생성할 수 있도록 CodeBuild 역할의 보고서 그룹 생성·결과 업로드 권한을 확인합니다.   
소스 연결·아티팩트 버킷·로그 권한도 각각 필요합니다.

## 4. API 주소와 환경변수

현재 프론트의 `src/api/client.js`는 `VITE_API_URL`이 없으면 `http://localhost:3000`을 사용합니다.   
CI에서는 `VITE_API_URL=/api`를 지정해, 접속한 서비스의 같은 도메인으로 요청하도록 빌드합니다.

```text
브라우저 요청 /api/books
    → nginx에서 /api/ 접두사를 제거해 프록시
    → Spring Boot의 /books
```

nginx 배포 설정에서는 `/api/`를 백엔드로 전달할 때 접두사를 제거하도록 맞춰야 합니다.   
표지 이미지도 프론트의 URL 변환 함수에 따라 `/api/covers/...`로 요청되므로 동일한 프록시 규칙을 사용합니다.

- `VITE_API_URL`은 빌드할 때 정적 파일에 반영됩니다. EC2에서 환경변수만 바꿔도 이미 생성한 프론트 파일이 바뀌지는 않습니다.
- 테스트에는 `SPRING_PROFILES_ACTIVE=local`로 H2 환경을 사용합니다.
- CI에는 실제 OpenAI 키가 필요하지 않으며 `OPENAI_API_KEY`를 비워 둡니다.
- 실제 서버의 OpenAI 키와 PostgreSQL 비밀번호는 배포 실행 환경에서 별도로 주입합니다. `VITE_` 변수나 아티팩트에 넣지 않습니다.

## 5. CodePipeline 연결 순서

1. Source 단계에서 GitHub 저장소·브랜치를 선택하고 CodeConnections 연결을 완료합니다.
2. Build 단계에 위 CodeBuild 프로젝트를 연결합니다.
3. 첫 실행에서 의존성 다운로드·테스트·프론트 빌드 로그를 확인합니다.
4. 소스를 변경해 push하고 파이프라인이 자동으로 다시 실행되는지 확인합니다.
5. 실행 결과의 테스트 보고서와 빌드 아티팩트를 확인합니다.

조원별로 구성할 때는 리소스 이름에 개인 식별 접미사를 붙여 충돌을 피합니다.   
각자 Source·Build 흐름을 경험한 뒤 조별 운영 파이프라인 1개를 정합니다.

## 6. 생성되는 아티팩트와 2일차 연결

```text
dist/
├── backend/app.jar
└── frontend/
    ├── index.html
    └── assets/...
```

이 아티팩트는 **CI 빌드 결과**입니다. 아직 CodeDeploy 배포 묶음은 아닙니다.   
`frontend/dist/`는 Vite의 빌드 출력이고, 최상위 `dist/`는 백엔드·프론트 결과물을 모은 전달용 폴더입니다.   
2일차에는 최상위 `appspec.yml`, 배포 스크립트, EC2의 Java·nginx·CodeDeploy Agent·서비스 실행 설정을 추가합니다.

현재 실행 JAR와 프론트 정적 파일만 명시적으로 모으므로 `.env`, 소스 전체, `node_modules`는 포함하지 않습니다.   
`buildspec.yml`과 `appspec.yml`은 각각 빌드 절차와 배포 절차를 담당하는 별도 파일입니다.

ASG로 확장하기 전에는 **DB와 표지 파일 저장 위치도 합의**해야 합니다.   
현재 local 프로필의 메모리 H2와 인스턴스 로컬 표지 폴더만 사용하면, 인스턴스별 데이터가 달라지고 재시작·교체 시 데이터를 유지하기 어렵습니다.

## 7. 실패 로그를 확인할 위치

| 실패 위치 | 확인할 내용 |
| --- | --- |
| 런타임 설치 | 선택한 이미지가 Java 17·Node 24를 함께 지원하는지 확인합니다. |
| `npm ci` | lockfile 존재·일치 여부, npm 레지스트리 접근을 확인합니다. |
| Gradle Wrapper 다운로드 | `gradle-wrapper.properties`의 버전·다운로드 주소와 네트워크 접근을 확인합니다. |
| Gradle 플러그인·의존성 | `build.gradle`의 버전이 저장소에서 해석되는지 확인합니다. |
| 테스트 | `backend/build/reports/tests/test/` 및 CodeBuild 보고서에서 실패 항목을 확인합니다. |
| 프론트 빌드 | 의존성·import 오류와 `frontend/dist/index.html` 생성을 확인합니다. |
| 아티팩트 생성 | 실행 가능한 JAR가 정확히 1개인지, 프론트 빌드가 완료됐는지 확인합니다. |

테스트 실패를 해결하지 않은 채 `-x test`로 건너뛰면 검증 범위가 달라집니다.   
실패 원인과 수정 결과를 남긴 뒤 같은 파이프라인을 다시 실행합니다.
