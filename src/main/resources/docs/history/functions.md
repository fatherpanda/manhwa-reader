# 함수 및 기능 설명서 (Function History)

## [NEW] findByBookCodeIn

- **위치**: `com.fnthero.manhwa.repositories.BookTagRepositories`
- **기능**: 여러 개의 도서 코드(bookCode)를 한 번에 전달받아 해당 도서들에 연결된 모든 태그 정보를 조회합니다.
- **용도**: 도서 목록 조회 시 각 도서마다 태그를 따로 조회하는 N+1 문제를 해결하기 위해 사용됩니다.

## [REFACTOR] BookService.list

- **위치**: `com.fnthero.manhwa.service.BookService`
- **변경 사항**: 각 도서별로 태그를 조회하던 개별 호출 방식을 `findByBookCodeIn`을 이용한 벌크 조회 방식으로 변경하고, 조인 결과를 메모리에서 매핑하도록 최적화했습니다.
- **효과**: 페이지당 도서 수만큼 발생하던 추가 쿼리를 1개로 단축하여 성능을 대폭 개선했습니다.

## [REFACTOR] MainLayout.vue - deleteSelectedBooks

- **위치**: `manhwa/src/layouts/MainLayout.vue`
- **변경 사항**:
  1. 단일 항목 삭제 제한을 제거하고 여러 항목을 동시에 삭제할 수 있도록 수정했습니다.
  2. `async/await` 및 `Promise.all`을 도입하여 모든 삭제 요청이 완료된 후 목록을 새로고침하도록 개선했습니다.
- **효과**: 삭제 작업이 완료되기 전에 목록이 갱신되어 삭제된 항목이 다시 나타나는 레이스 컨디션 문제를 해결하고 사용자 편의성을 높였습니다.

## [NEW] member/check API & Router Guard

- **위치**: `com.fnthero.manhwa.controller.MainController`, `manhwa/src/router/index.js`
- **변경 사항**:
  1. 백엔드에 현재 세션 유효성을 확인하고 사용자 정보를 반환하는 `/api/member/check` 엔드포인트를 추가했습니다.
  2. 프론트엔드 라우터 가드에서 토큰이 존재할 경우 앱 시작 시 최초 1회 서버에 인증 확인을 수행하도록 수정했습니다.
  3. `loader.js`의 인터셉터를 리팩토링하여 모든 API 호출에서 401(권한 없음) 오류 발생 시 즉시 로그아웃 및 로그인 페이지로 리다이렉트되도록 통일했습니다.
- **효과**: 세션 만료 후 빈 화면이 나오거나 비정상적인 로그아웃이 발생하는 문제를 해결하고 보안 및 사용성을 강화했습니다.

## [FIX] BookService.delete - 실제 파일 삭제 연동

- **위치**: `com.fnthero.manhwa.models.Book`, `com.fnthero.manhwa.dto.BookDTO`, `com.fnthero.manhwa.service.BookService`
- **변경 사항**:
  1. `Book` 모델에 DB에는 저장되지 않는 임시 경로 필드(`filepath`)를 추가했습니다.
  2. `BookDTO`에서 엔티티 변환 시 경로 정보가 유실되지 않도록 수정했습니다.
  3. `BookService.delete` 메서드에서 DB 레코드 삭제 전, 해당 경로의 실제 파일 또는 폴더를 물리적으로 삭제하는 로직을 추가했습니다.
- **효과**: 도서 삭제 시 물리 파일까지 함께 삭제되어 저장 공간 관리가 정확해졌습니다.

## [FIX] ViewPage.vue - goBack 내비게이션 로직 개선

- **위치**: `manhwa/src/pages/ViewPage.vue`
- **변경 사항**:
  1. 히스토리 스택(`window.history.length`)에만 의존하던 기존 방식을 개선하여, `groupIdx` 쿼리 파라미터 존재 여부를 우선 확인하도록 수정했습니다.
  2. 일반 도서 시청 중(그룹 컨텍스트 없음) '이전' 클릭 시, 이전 페이지가 그룹 상세일 가능성을 배제하고 명시적으로 메인 페이지(`/`)로 이동하게 변경했습니다.
- **효과**: 그룹 상세 -> 메인 리스트 -> 일반 도서 시청 순서로 이동 시, 뒤로가기를 눌렀을 때 엉뚱하게 이전 그룹 상세로 돌아가던 버그를 해결했습니다.

## [FIX] Seed 기반 랜덤 정렬 도입 - 페이징 중복 방지

- **위치**:
  - 백엔드: `BookRepositoriesImpl`, `BookService`, `MainController`
  - 프론트엔드: `bookStore.js`, `MainLayout.vue`
- **변경 사항**:
  1. H2 데이터베이스의 `RAND(seed)` 기능을 활용하여, 동일한 Seed 값을 사용할 경우 정렬 순서가 고정되도록 구현했습니다.
  2. 프론트엔드에서 '랜덤' 정렬을 선택할 때마다 새로운 Seed를 생성하고, 페이징 시(무한 스크롤 포함) 해당 Seed를 서버로 전달합니다.
- **효과**: 랜덤 정렬 상태에서 다음 페이지로 넘어갈 때 이전 페이지에 나왔던 책이 다시 나타나는 중복 문제를 해결했습니다.

## [FIX] ViewPage.vue / ViewSlider.vue - 페이지 네비게이션 버그 수정

- **위치**: `manhwa/src/pages/ViewPage.vue`, `manhwa/src/components/ViewSlider.vue`
- **변경 사항**:
  1. `status.page` 초기화 시 `parseInt(route.query.page)` 결과가 NaN이 되는 문제를 `|| 0` 폴백으로 해결했습니다.
  2. `handleGlobalKeyPress`의 `isEnd` 체크가 모든 키 이벤트에서 실행되던 것을 네비게이션 키(방향키, Space)에서만 동작하도록 제한했습니다.
  3. `onSlideChange`에 마지막 슬라이드 도달 감지 로직을 추가하여 스와이프에서도 마지막 페이지 알림이 표시되도록 했습니다.
  4. Swiper `@reach-end` 이벤트 및 `onReachEnd` 핸들러를 추가하여 스와이프로 마지막 페이지에 재도달 시 다음 책 이동 또는 뒤로가기가 동작하도록 했습니다.
  5. `ViewSlider`의 max 값을 `bookPage.length-1`로 수정하여 존재하지 않는 슬라이드 인덱스로 이동하는 문제를 해결했습니다.
  6. 하단 페이지 표시를 1-indexed로 변경(`status.page + 1` / `bookPage.length`)하여 사용자 친화적으로 개선했습니다.
- **효과**: 첫 페이지 로딩 문제와 마지막 페이지 종료 알림 미동작 문제를 해결했습니다.

## [FIX] ViewPage.vue / GroupDetailPage.vue - 내비게이션 보완 (3차)

- **위치**: `manhwa/src/pages/ViewPage.vue`, `manhwa/src/pages/GroupDetailPage.vue`
- **변경 사항**:
  1. `ViewPage.vue`: `isEnd` 판정 로직에 `activeIndex > 0` 조건을 추가하여 첫 페이지 진입 시 튕김 현상을 해결했습니다.
  2. `ViewPage.vue`: 웹툰 모드에서도 스크롤 하단 도달 시 `isEnd` 로직이 동작하도록 추가했습니다.
  3. `GroupDetailPage.vue`: 백스페이스 시 `router.push('/')`를 호출하여 히스토리 루프를 방지했습니다.
- **효과**: 뷰어 진입 및 종료 시의 안정성과 웹툰 모드 내비게이션을 강화했습니다.

## [FIX] DetailPage.vue / GroupDetailPage.vue - 백스페이스 루프 방지 및 타이틀 추가

- **위치**: `manhwa/src/pages/DetailPage.vue`, `manhwa/src/pages/GroupDetailPage.vue`
- **변경 사항**:
  1. **백스페이스 가드**: 리다이렉션 루프 방지를 위해 `isRedirecting` 가드와 `e.stopImmediatePropagation()`을 적용했습니다.
  2. **HTML 타이틀**: 각 페이지 진입 시 `document.title`을 설정하여 현재 위치를 명확히 했습니다.
- **효과**: 내비게이션의 안정성과 시각적 피드백을 개선했습니다.

## [FIX] ViewPage.vue - 도서 전환 시 페이지 정보 초기화

- **위치**: `manhwa/src/pages/ViewPage.vue`
- **변경 사항**:
  1. **상태 즉시 리셋**: 도서 전환 시 `book.value = null`, `status.show = false`를 적용하여 이전 데이터를 참조하지 않게 했습니다.
  2. **렌더링 방어**: `v-if` 조건을 강화하여 데이터 로드 완료 후에만 화면을 그리도록 했습니다.
- **효과**: 도서 간 이동 시 발생하는 404 오류와 레이스 컨디션을 제거했습니다.

## [FIX] ViewPage.vue - 웹툰 모드 이미지 최대 가로 제한

- **위치**: `manhwa/src/pages/ViewPage.vue`
- **변경 사항**:
  1. **가변 너비 계산**: 원본보다 화면이 작을 때만 이미지를 축소하도록 `getImageStyle`을 수정했습니다.
  2. **스타일 개선**: `max-width: 100%`, `width: auto`, `margin: 0 auto`를 적용하여 이미지 품질 저하 방지 및 정렬을 개선했습니다.
- **효과**: 웹툰 모드에서 이미지 왜곡 없이 쾌적한 시청 환경을 제공합니다.

## [NEW] Docker 빌드 캐시 무효화 및 타임스탬프

- **위치**: `Dockerfile`, `build.sh`
- **변경 사항**:
  1. `ARG BUILD_DATE`를 도입하여 빌드 시마다 캐시를 갱신할 수 있게 했습니다.
  2. `build.sh`에서 현재 시간을 주입하도록 수정했습니다.
- **효과**: 소스 변경 시 Docker 빌드 결과가 항상 최신 상태를 유지하도록 보장합니다.

## [FIX] ViewPage.vue - 가로 이미지 감지 시 동적 레이아웃 재정렬

- **위치**: `manhwa/src/pages/ViewPage.vue`
- **변경 사항**:
  1. **동적 레이아웃 갱신**: 2페이지 보기 모드에서 이미지 로드 후 가로가 긴(landscape) 이미지가 감지되면 즉시 레이아웃을 다시 계산하여 1페이지만 표시되도록 수정했습니다.
  2. **페이지 위치 유지**: 레이아웃 재계산(Swiper 강제 재렌더링) 후에도 사용자가 보고 있던 페이지가 유지되도록 위치 보정 로직을 추가했습니다.
  3. **데이터 동기화 수정**: `updateImageSize` 함수에서 원본 `book.bookPage` 데이터를 갱신하도록 개선했습니다.
- **효과**: 이미지 정보가 없더라도 로드 즉시 정확한 레이아웃으로 자동 조정되어 사용자 편의성이 향상되었습니다.

## [NEW] 업로드 MD5 중복 체크 기능

- **위치**: `com.fnthero.manhwa.service.BookService`, `com.fnthero.manhwa.repositories.BookRepositories`
- **변경 사항**:
  1. **MD5 기반 중복 체크**: 파일 등록 시 파일의 앞부분 1MB 해시를 계산하여 DB 내 중복 여부를 확인합니다.
  2. **등록 제외 및 알림**: 중복 파일이 감지되면 등록을 건너뛰고 WebSocket을 통해 실시간 알림을 전송합니다.
- **효과**: 라이브러리 내 동일 파일이 중복 등록되는 것을 방지하여 데이터 관리 효율을 높였습니다.

## [FIX] ViewPage.vue - 마지막 페이지 종료 로직 정밀화

- **위치**: `manhwa/src/pages/ViewPage.vue`
- **변경 사항**:
  1. **지연 종료 적용**: 마지막 페이지 도달 시 바로 종료되지 않고, 마지막 페이지 상태에서 한 번 더 '다음 페이지'로 이동하려는 시도(스와이프, Space, 방향키 등)가 있을 때만 종료 프로세스를 실행하도록 수정했습니다.
  2. **사용자 안내**: 마지막 페이지에 처음 진입했을 때만 안내 메시지를 표시하여 자연스러운 흐름을 유도했습니다.
  3. **명시적 라우팅**: `goBack` 및 종료 시 `history.back()` 대신 `router.push`를 사용하여 메인 리스트로 안전하게 복귀하도록 보장했습니다.
- **효과**: 실수로 마지막 페이지를 지나쳐 종료되는 현상을 방지하고, 뷰어 사용 경험의 연속성을 개선했습니다.

## [FIX] ViewPage.vue - 도서 완료 시 읽기 위치 초기화

- **위치**: `manhwa/src/pages/ViewPage.vue`
- **변경 사항**: 뷰어 마지막 페이지에서 종료하거나 다음 도서로 이동할 때, 서버에 페이지 위치를 0으로 전송하여 읽기 기록을 초기화하도록 수정했습니다.
- **효과**: 완독한 도서를 나중에 다시 열 때 자동으로 첫 페이지부터 시작하게 되어 사용자 편의성을 높였습니다.

## [FIX] ViewPage.vue - 레이아웃 재계산 시 화면 깜빡임 방지

- **위치**: `manhwa/src/pages/ViewPage.vue`
- **변경 사항**:
  1. **전환 상태 추가**: `status.transitioning` 상태를 추가하여 레이아웃 변경 시 뷰어를 부드럽게 숨겼다가 다시 표시합니다.
  2. **CSS 트랜지션**: `.book-view`에 `transition: opacity 0.2s`를 적용하고, 배경색을 검정색으로 설정하여 흰색 깜빡임을 억제했습니다.
  3. **지연 처리**: `recalculateLayout` 시 짧은 지연(50ms)을 주어 브라우저가 레이아웃 변경을 준비할 시간을 확보했습니다.
- **효과**: 와이드 이미지 감지 등으로 인한 레이아웃 재배열 시 발생하는 시각적 튀는 현상을 크게 완화했습니다.

## [FIX] ViewPage.vue - 이미지 크기 동합화 로직 개선

- **위치**: `manhwa/src/pages/ViewPage.vue`
- **변경 사항**:
  1. **직접 객체 전달**: 템플릿의 `@load` 이벤트에서 `page` 객체를 직접 전달하도록 수정하여 URL 매칭 오동작 가능성을 제거했습니다.
  2. **조건 완화**: 가로/세로 중 하나라도 0인 경우 업데이트를 시도하도록 조건을 완화했습니다.
  3. **응답성 개선**: 이미지 크기 감지 후 서버 전송 대기 시간을 10초에서 3초로 단축했습니다.
  4. **디버그 로그**: 브라우저 콘솔에 크기 감지 로그를 추가하여 동작 확인이 용이하도록 했습니다.
- **효과**: 이미지 크기 정보가 서버에 보다 확실하고 빠르게 동기화되도록 개선되었습니다.

## [FIX] MainController.java / ViewPage.vue - 페이지 크기 동기화 및 세션 손상 방지

- **위치**:
  - `src/main/java/com/fnthero/manhwa/controller/MainController.java`
  - `manhwa/src/pages/ViewPage.vue`
- **변경 사항**:
  1. **세션 보호**: 서버의 `updateBookPageSize`에서 부분적인 페이지 정보 업데이트 시 세션의 전체 페이지 목록을 덮어쓰지 않고, 필요한 필드(width, height)만 머지하도록 수정했습니다.
  2. **데이터 정합성**: 프론트엔드에서 이미지 크기 정보를 보낼 때 `bookcode`를 명시적으로 포함하여 서버에서 정확한 도서를 식별할 수 있도록 보완했습니다.
- **효과**: 이미지 크기가 감지된 후 서버에 저장되는 과정에서 발생하던 세션 오류를 해결하여, 이후 페이지 로딩이 중단되는 현상을 방지했습니다.
