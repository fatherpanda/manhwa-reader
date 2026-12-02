# Manhwa Reader 수정 작업 인수인계서

작성일: 2026-08-19  
대상 프로젝트: `/Users/fnthero/work/manhwa2`  
대상 에이전트: Antigravity

## 1. 문서 목적

이 문서는 Manhwa Reader 프로젝트의 1차 안정화 작업 결과와 남은 문제를 전달하기 위한 인수인계서다. 다음 작업자는 기존 H2 데이터와 NAS 원본 파일을 보존하면서 2차 데이터 정비와 운영 안정화를 이어서 진행해야 한다.

현재 작업 디렉터리에는 Git 메타데이터가 없으므로 `git diff`, 변경 이력, 원래 추적 대상은 확인할 수 없다. 수정 전후 비교가 필요하면 이 문서에 기록된 파일과 빌드 결과를 기준으로 확인한다.

## 2. 프로젝트 개요

- 백엔드: Spring Boot 3.4.3, Java 17, Spring Security, JPA, QueryDSL, H2
- 프런트엔드: Vue 3, Quasar 2, Pinia
- 파일 저장: NAS 또는 로컬 라이브러리의 ZIP/RAR/7Z 파일
- 캐시 저장: `temp/`
- 메타데이터: `conf/manhwa.mv.db`
- 배포: Quasar 빌드 결과를 Spring Boot 정적 리소스에 포함한 뒤 Docker/NAS에 배포

주요 실행 흐름은 다음과 같다.

1. 라이브러리 경로를 DB에 등록한다.
2. `BookService.starter()`가 파일과 폴더를 스캔한다.
3. 압축 파일과 페이지·태그·그룹 메타데이터를 H2에 저장한다.
4. 뷰어 요청 시 페이지 이미지를 `temp/{사용자}/{bookcode}/pic`에 추출한다.
5. 프런트엔드는 `/api/**`를 호출하고 Spring Boot가 빌드된 SPA도 함께 제공한다.

## 3. 완료된 1차 수정

### 3.1 인증과 권한 경계

수정 파일:

- `src/main/java/com/fnthero/manhwa/config/WebSecurityConfig.java`
- `src/main/java/com/fnthero/manhwa/controller/MainController.java`
- `src/main/java/com/fnthero/manhwa/service/MemberService.java`
- `src/main/resources/application.properties`

변경 내용:

- `/api/book/**`, `/api/group/**`, `/api/filelist`, H2 콘솔을 인증 필수 영역으로 변경했다.
- 정적 리소스, SPA 라우트, 로그인, 최초 가입 확인만 공개 상태로 유지했다.
- H2 콘솔은 기본 비활성화했다.
- JWT 비밀키는 `MANHWA_JWT_SECRET` 환경변수를 우선 사용한다.
- 환경변수가 없으면 임의 키를 생성하므로 서버 재시작 후 기존 토큰이 만료된다.
- 최초 관리자 등록 후에는 익명 회원가입을 거부한다.
- 추가 회원 등록은 인증된 관리자만 가능하다.
- 가입 요청에 포함된 `idx`, `auth`를 신뢰하지 않고 서버에서 덮어쓴다.
- 신규 회원 저장 후 성공 상태가 항상 `false`였던 `MemberService.insert()` 오류를 수정했다.

주의:

- 기존 H2 DB 호환을 위해 DB 비밀번호의 기존 값이 `MANHWA_DB_PASSWORD`의 기본값으로 남아 있다.
- 완전한 비밀값 제거를 위해서는 H2 사용자 비밀번호를 실제로 변경한 뒤 환경변수 필수 설정으로 바꿔야 한다.
- 현재 프런트는 JWT를 JavaScript 접근 가능 쿠키에도 저장한다. HttpOnly 쿠키 전환은 아직 하지 않았다.

### 3.2 업로드 경로 보호

수정 파일:

- `src/main/java/com/fnthero/manhwa/service/BookService.java`
- `src/main/java/com/fnthero/manhwa/controller/MainController.java`

변경 내용:

- 업로드 대상 라이브러리 경로를 `toRealPath()`로 확인한다.
- 파일명에서 디렉터리 부분을 제거하고 NFC로 정규화한다.
- ZIP, RAR, 7Z만 허용한다.
- 정규화된 목적지가 월별 업로드 디렉터리 내부인지 확인한다.
- `CREATE_NEW`로 저장하여 기존 파일을 덮어쓰지 않는다.
- 실제 저장된 파일 수를 API 응답에 반영한다.

### 3.3 ZIP 재처리 안전화

수정 파일:

- `src/main/java/com/fnthero/manhwa/service/BookService.java`
- `manhwa/src/pages/ViewPage.vue`
- `manhwa/src/pages/ViewPageV2.vue`

변경 내용:

- `ProcessBuilder("sh", "-c", ...)`와 시스템 `zip/unzip` 호출을 제거했다.
- Zip4j로 원본 ZIP을 검사하고 임시 디렉터리에 해제한다.
- Java `ZipOutputStream`으로 새 ZIP을 생성한다.
- 생성된 ZIP을 다시 검증한다.
- 원본과 같은 파일시스템에서 임시 ZIP을 원자적으로 교체한다.
- 교체 실패 시 백업 원본 복구를 시도한다.
- 심볼릭 링크는 재압축 대상에서 제외한다.

### 3.4 스캔과 데이터 삭제 보호

수정 파일:

- `src/main/java/com/fnthero/manhwa/service/BookService.java`

변경 내용:

- `AtomicBoolean scanInProgress`로 전체 스캔 중복 실행을 차단했다.
- 라이브러리가 존재하고 읽을 수 있는 디렉터리인지 먼저 확인한다.
- `listFiles()`가 `null`이면 빈 디렉터리로 간주하지 않고 스캔을 중단한다.
- 스캔에서 발견되지 않은 기존 항목을 자동 삭제하지 않는다.
- 누락 항목은 로그와 WebSocket 메시지로 알리되 DB와 원본 파일을 보존한다.
- 확장자 검사를 대소문자 구분 없이 수행한다.

중요한 동작 변경:

- NAS에서 실제 파일을 삭제해도 재스캔만으로 DB 항목이 자동 정리되지 않는다.
- 누락 항목을 확인하고 명시적으로 정리하는 별도 기능이 필요하다.

### 3.5 요청 간 책 상태 혼선 제거

수정 파일:

- 삭제: `src/main/java/com/fnthero/manhwa/component/SessionData.java`
- `src/main/java/com/fnthero/manhwa/jwt/JwtRequestFilter.java`
- `src/main/java/com/fnthero/manhwa/controller/MainController.java`
- `src/main/java/com/fnthero/manhwa/service/BookService.java`
- `src/main/java/com/fnthero/manhwa/service/ZipService.java`

변경 내용:

- 세션의 단일 `nowBook` 캐시를 제거했다.
- 사용자 정보는 `SecurityContextHolder` 기반 `SecurityUtils`에서 읽는다.
- 이미지 요청은 매번 요청된 `bookcode`를 기준으로 조회한다.
- 여러 탭과 병렬 이미지 요청에서 다른 책 상태가 섞일 수 있던 경쟁 조건을 제거했다.

### 3.6 신규 bookcode 개선

수정 파일:

- `src/main/java/com/fnthero/manhwa/service/BookService.java`

변경 내용:

- UUID 문자열 처음 8바이트를 사용하던 약한 식별자 생성을 제거했다.
- 72비트 SecureRandom 값을 URL-safe Base64 12자로 생성한다.
- DB 중복 여부를 검사한 뒤 반환한다.
- 신규 폴더에도 빈 문자열 대신 정상 bookcode를 발급한다.

주의:

- 기존 DB의 빈 bookcode는 변경하지 않았다.
- DB의 `bookcode` 컬럼에는 아직 유니크 제약이 없다.

### 3.7 프런트와 배포 설정

수정 파일:

- `manhwa/src/pages/LoginPage.vue`
- `manhwa/src/pages/JoinPage.vue`
- `compose.yaml`
- `upload-nas.sh`
- `src/main/resources/static/**`

변경 내용:

- 로그인 성공 후 존재하지 않는 `/list` 대신 `/`로 이동한다.
- `isFisrt` 오타를 `isFirst`로 수정했다.
- 가입 성공 후 프런트의 최초 실행 상태를 갱신한다.
- Docker `privileged` 옵션을 제거했다.
- Compose의 obsolete `version` 속성을 제거했다.
- Compose 볼륨을 프로젝트 기준 상대 경로로 변경했다.
- Quasar 프로덕션 번들을 다시 생성했다.

## 4. 추가된 테스트

수정 및 추가 파일:

- `src/test/java/com/fnthero/manhwa/Manhwa2ApplicationTests.java`
- `src/test/resources/application-test.properties`
- `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker`

테스트는 운영 DB 대신 인메모리 H2를 사용한다.

현재 검사 항목:

- Spring 애플리케이션 컨텍스트 기동
- 비인증 도서 관리 API의 401 응답
- 비인증 그룹 관리 API의 401 응답
- 최초 실행 확인 API의 공개 접근
- 첫 관리자 등록 후 익명 가입 차단

최종 검증 결과:

- `./mvnw clean package`: 성공
- 테스트: 5개 성공, 실패 0
- `npm run build`: 성공
- `npm run lint`: 오류 0
- Quasar 생성 파일의 불필요한 eslint-disable 경고 6개 존재
- `bash -n build.sh upload-nas.sh`: 성공
- `docker compose config`: 성공

## 5. 실제 DB에서 확인된 기존 데이터 문제

2026-08-19에 `ACCESS_MODE_DATA=r`로 읽기 전용 집계한 결과다.

- BOOK 행: 6,470
- 고유 bookcode: 6,455
- 빈 bookcode: 16
- 중복 bookcode 그룹: 1
- BOOK_GROUP 행: 943
- 고아 그룹 참조 도서: 0
- 고아 book tag: 0
- BOOK_TAG 행: 18,623
- 논리적으로 고유한 태그: 18,586
- 완전히 동일한 태그 중복 그룹: 37

빈 bookcode 16건은 모두 `FILE_TYPE=1`인 폴더다.

이 데이터는 아직 수정하지 않았다.

## 6. 2차 작업 우선순위

### P1. 기존 DB 마이그레이션

목표:

- 빈 bookcode 16건에 새 식별자를 부여한다.
- 모든 외래성 참조 테이블의 기존 bookcode를 함께 갱신한다.
- 중복 bookcode가 없는지 검증한다.
- 중복 태그 37개를 의미 기준으로 병합한다.
- 정리 후 `BOOK.BOOKCODE`에 유니크 제약을 추가한다.
- `BOOK_TAG`에도 적절한 복합 유니크 제약 또는 애플리케이션 수준 UPSERT를 도입한다.

주의사항:

- 마이그레이션 전 `conf/` 전체 백업을 생성한다.
- H2 파일을 직접 수정하기 전에 애플리케이션을 중지한다.
- 폴더의 빈 bookcode를 참조하는 데이터가 실제로 없는지 다시 확인한다.
- 실행 전 dry-run 결과와 변경 예정 행 수를 출력한다.
- 마이그레이션은 재실행해도 안전해야 한다.

완료 기준:

- `BOOKCODE IS NULL OR BOOKCODE=''` 결과 0건
- `GROUP BY BOOKCODE HAVING COUNT(*) > 1` 결과 0건
- 고아 페이지·읽기 상태·태그 결과 0건
- 전체 테스트 통과

### P1. 누락 파일 정리 워크플로

현재 스캔은 누락 항목을 보존한다. 다음 기능을 추가한다.

1. 스캔 결과에서 누락된 DB 항목을 `missing` 상태로 기록한다.
2. 첫 발견 즉시 삭제하지 않는다.
3. 서로 다른 시점의 연속 스캔에서 반복 확인된 항목만 정리 후보로 만든다.
4. 관리자 화면에서 원본 경로와 후보 목록을 확인한다.
5. DB 메타데이터 삭제와 원본 파일 삭제를 별도 선택지로 제공한다.
6. 원본 파일 삭제는 즉시 삭제보다 격리/휴지통 이동을 우선한다.

완료 기준:

- 읽을 수 없는 NAS를 빈 라이브러리로 오판하지 않는다.
- 스캔만으로 원본 파일이 삭제되지 않는다.
- 관리자 확인 없이 DB 메타데이터를 자동 삭제하지 않는다.

### P1. JWT 쿠키 구조 개선

현재 JWT가 JavaScript 접근 가능 쿠키에 저장된다.

권장 방향:

- 로그인 응답에서 서버가 `HttpOnly`, `Secure`, `SameSite` 쿠키를 설정한다.
- 프런트에서 `vue-cookie` 기반 토큰 저장을 제거한다.
- 로그아웃 API에서 서버가 쿠키를 만료시킨다.
- 새로고침 시 토큰 문자열 존재 여부가 아니라 `/api/member/check` 결과로 로그인 상태를 복원한다.
- 이미지 요청과 WebSocket 인증도 동일 쿠키 정책으로 정리한다.
- CSRF 방어 전략을 함께 확정한다.

### P2. 캐시 정리 정책

확인 당시 `temp/` 상태:

- 약 743MB
- 파일 2,757개
- 모두 30일 이상 경과

권장 방향:

- 썸네일과 사용자 페이지 캐시의 TTL을 분리한다.
- 총 용량 상한과 LRU 또는 최종 접근시간 기반 정리를 도입한다.
- 추출 도중인 파일은 임시 확장자로 쓰고 완료 후 원자적으로 이름을 바꾼다.
- 동시에 같은 페이지를 추출하는 요청에 bookcode/page 단위 잠금을 적용한다.
- 기존 캐시 삭제는 dry-run 집계와 사용자 확인 후 실행한다.

### P2. 물리 파일 삭제 트랜잭션 개선

현재 명시적 도서 삭제는 DB 트랜잭션 안에서 실제 파일도 삭제한다. DB 커밋 실패 시 파일 삭제는 롤백되지 않는다.

권장 방향:

- 1단계: DB에 삭제 예정 상태 기록
- 2단계: 원본을 격리 디렉터리로 이동
- 3단계: DB 메타데이터 커밋
- 4단계: 일정 유예 후 격리 파일 영구 삭제
- 실패 시 상태와 파일을 복구할 수 있도록 작업 로그 기록

### P2. 프런트 구조 정리

큰 파일:

- `manhwa/src/pages/ViewPage.vue`: 약 1,700줄
- `manhwa/src/layouts/MainLayout.vue`: 약 1,500줄
- `manhwa/src/pages/ViewPageV2.vue`: 약 1,300줄
- `src/main/java/com/fnthero/manhwa/service/BookService.java`: 약 1,000줄

권장 분리:

- 뷰어 페이지 이동 composable
- 이미지 preload/cache composable
- 키보드·터치 입력 composable
- 그룹 탐색 composable
- 업로드 API 모듈
- 스캔 서비스
- 압축 처리 서비스
- 캐시 서비스
- 도서 삭제 서비스

`ViewPageV2.vue`와 `DetailPage.vue`는 현재 라우터에서 사용되지 않는 것으로 확인됐다. 삭제 전에 실제 사용 여부와 과거 기능 차이를 비교해야 한다.

## 7. 운영 및 배포 주의사항

권장 환경변수:

```text
MANHWA_JWT_SECRET=<최소 32바이트 이상의 랜덤 비밀값>
MANHWA_DB_PASSWORD=<H2 DB에 실제 설정된 비밀번호>
MANHWA_H2_CONSOLE_ENABLED=false
```

중요:

- `MANHWA_JWT_SECRET`을 설정하지 않으면 재시작 때 기존 로그인이 모두 풀린다.
- DB 비밀번호 환경변수만 변경하면 기존 H2 DB에 접속할 수 없다. 먼저 DB 사용자 비밀번호를 같은 값으로 변경해야 한다.
- H2 콘솔을 임시 활성화할 때도 외부 공개나 `permitAll`을 사용하지 않는다.
- Docker 컨테이너에는 더 이상 `privileged`가 필요하지 않다.
- NAS 배포 전에 `conf/` 백업 생성 여부를 확인한다.
- `upload-nas.sh`는 실제 NAS 컨테이너를 중지·삭제·재생성하므로 실행 전 사용자 승인이 필요하다.

## 8. 검증 명령

프로젝트 루트에서 실행한다.

```bash
./mvnw clean package
```

프런트엔드:

```bash
cd manhwa
npm run build
npm run lint
```

배포 설정:

```bash
bash -n build.sh upload-nas.sh
docker compose config
```

빌드 결과:

```text
target/manhwa-0.0.1-SNAPSHOT.jar
```

## 9. 변경 시 지켜야 할 안전 원칙

- 기존 `conf/manhwa.mv.db`를 테스트 DB로 사용하지 않는다.
- 테스트는 반드시 `test` 프로필과 인메모리 H2를 사용한다.
- NAS 경로가 없거나 읽기 실패하면 스캔을 중단한다.
- 파일 목록이 비었다는 이유만으로 DB 또는 원본 파일을 삭제하지 않는다.
- 사용자 입력을 셸 명령 문자열에 삽입하지 않는다.
- 업로드 목적지는 정규화 후 허용 루트 내부인지 확인한다.
- 원본 파일 교체는 검증된 임시 파일과 원자적 이동을 사용한다.
- 데이터 마이그레이션 전후의 행 수와 무결성 검사를 기록한다.
- 기존 DB와 원본 파일을 수정하는 작업은 백업과 명시적 승인을 전제로 한다.

## 10. 인수인계 완료 상태

현재 소스와 프런트 번들은 빌드 가능하며, 백엔드 회귀 테스트 5개가 통과한다. 1차 보안·스캔·세션 경쟁 문제는 완화됐지만, 기존 데이터 마이그레이션과 캐시 정리, HttpOnly 인증 쿠키, 안전한 삭제 워크플로는 아직 남아 있다.

다음 작업은 `기존 DB 마이그레이션 dry-run 도구 작성`부터 시작하는 것을 권장한다.
