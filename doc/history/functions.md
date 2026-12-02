# 새로운 함수 및 기능 설명

## 프론트엔드 그룹 관리 (MainLayout.vue)

### `createGroup`
- **설명**: 사용자가 입력한 이름과 설명을 바탕으로 새로운 도서 그룹을 생성합니다.
- **API**: `POST /api/group/create`
- **매개변수**: `newGroupName`, `newGroupDescription`

### `openGroupingDialog`
- **설명**: 도서 그룹화 팝업을 엽니다. 현재 생성된 그룹 목록을 먼저 요청합니다.
- **동작**: `fetchGroupOptions()` 호출 후 `showGroupingDialog` 활성화

### `fetchGroupOptions`
- **설명**: 기존에 생성된 모든 그룹 목록을 가져와 선택 옵션으로 변환합니다.
- **API**: `GET /api/group/list`

### `handleGrouping`
- **설명**: 선택된 도서들을 새로운 그룹에 추가하거나 기존 그룹에 통합합니다.
- **동작**: 
  - 상세 페이지에서 뒤로가기 시 루트 리스트로 돌아가는 대신, 그룹 도서인 경우 그룹 리스트로 자연스럽게 복구되도록 라우팅 로직 개선

## 도서 스토어 액션 (book.js)

### `removeSelectedBooks`
- **설명**: 현재 선택된 도서들을 목록에서 제거하고, **제거된 항목의 개수를 반환**합니다. (동적 목록 보정을 위해 반환값 추가)

### `fetchMore`
- **설명**: 삭제/그룹화로 인해 줄어든 목록을 채우기 위해 다음 데이터를 비동기로 로드합니다.
- **매개변수**: `count` (불러올 개수), `listParams` (현재 검색/필터 상태)
- **동작**: 현재 목록의 끝 지점을 기준으로 데이터를 가져와 중복을 제외하고 추가합니다.

### `loadBook`
- **설명**: 특정 도서나 그룹 정보를 한 건 로드하여 목록에 추가하거나 업데이트합니다.
- **매개변수**: `bookCode`, `isPrepend` (목록 맨 앞에 추가 여부)

## 내비게이션 최적화 (ViewPage.vue / GroupDetailPage.vue)

### `allTagClick`
- **설명**: 모든 태그 필터를 해제하고 검색어를 초기화합니다.
- **동작**:
  - `selectedTags` 및 `listParams.tags` 초기화
  - 현재 경로가 메인 목록(`/`)이 아닐 경우 메인 페이지로 강제 이동하여 사용자가 어디서든 전체 목록으로 돌아올 수 있게 함

### `reprocessZip`
- **설명**: 인식할 수 없는 ZIP 파일을 시스템 `unzip` 명령어로 해제한 후 다시 표준 `zip` 형식으로 압축하여 호환성을 확보하는 재처리 함수입니다.
- **동작**: 백엔드 `/api/book/{bookcode}/reprocess` API 호출 후 성공 시 페이지 새로고침

## DetailPage 그룹 관리 통합 (DetailPage.vue)

### `fetchBookData`
- **설명**: 도서 코드를 기반으로 책 정보를 가져오며, 그룹 정보가 있을 경우 `fetchGroupData`를 호출합니다.

### `fetchGroupData`
- **설명**: `groupIdx`를 기반으로 그룹 정보(이름, 설명, 태그)와 그룹 내 도서 목록을 가져옵니다.
- **API**: `GET /api/group/{groupIdx}`, `GET /api/group/{groupIdx}/books`
- **호출 시점**: `fetchBookData()` 이후 `book.groupIdx > 0`인 경우 자동 호출

### `onDropTag`
- **설명**: 그룹 태그 드롭존에 태그를 드래그 앤 드롭하여 그룹 태그를 추가합니다.

### `removeGroupTagItem`
- **설명**: 그룹 태그 목록에서 특정 태그를 제거합니다.

### `saveGroup`
- **설명**: 그룹 이름/설명 변경사항을 서버에 저장합니다.
- **API**: `POST /api/group/update`

### `deleteGroup`
- **설명**: 그룹을 삭제합니다 (도서 데이터는 유지). 삭제 후 메인 페이지로 이동합니다.
- **API**: `DELETE /api/group/{groupIdx}`

### `removeBookFromGroup`
- **설명**: 그룹에서 특정 도서를 제거합니다.
- **API**: `POST /api/group/remove-book`

### `onDragEnd`
- **설명**: 도서 목록의 드래그 앤 드롭 정렬 완료 후 순서를 서버에 저장합니다.
- **API**: `POST /api/group/update-order`

### `groupBookClick`
- **설명**: 그룹 내 도서 클릭 시 VIEW 라우트로 이동합니다 (읽기 모드).

### `isGrouped` (computed)
- **설명**: 현재 도서가 그룹에 속하고 그룹 내 도서가 2개 이상인지 판단하는 computed 속성.
- **조건**: `book.groupIdx > 0 && book.groupCount > 1`

## 페이지네이션 드래그 스크롤 (MainLayout.vue)

### `onTrackMouseDown` / `onTrackTouchStart`
- **설명**: 하단 페이지네이션 바에서 마우스/터치 드래그를 시작하여 좌우 스크롤 가능하게 합니다.
- **동작**: 가상 스크롤로 최대 10개 페이지 버튼만 렌더링하며, 1페이지~마지막페이지까지 드래그로 이동

### `visiblePages` (computed)
- **설명**: 현재 `trackOffset` 기준으로 화면에 보이는 페이지 번호만 계산하는 가상 스크롤 computed 속성

### `scrollToCurrentPage`
- **설명**: 현재 페이지 번호가 트랙 중앙에 오도록 자동 스크롤

### `onPageClick`
- **설명**: 페이지 번호 클릭 시 해당 페이지로 이동 (listParams.page 갱신 + isSearch 트리거)

## 그룹 내 다음 책 이동 (ViewPage.vue)

### `goNextOrBack`
- **설명**: 마지막 페이지에서 다음 이동 시, 같은 그룹의 다음 책으로 자동 이동합니다.
- **동작**:
  1. `route.query.groupIdx`가 있으면 그룹 도서 목록 요청
  2. 현재 책 다음의 책을 찾아 VIEW 라우트로 이동 (새 책 로드)
  3. 다음 책이 없으면(마지막 책) 기존대로 `goBack()` 실행
- **API**: `GET /api/group/{groupIdx}/books`

## 페이지네이션 로딩 및 양방향 스크롤 고도화 (MainPage.vue)

### `pageMove` 개선 (병렬 로드 및 깜빡임 없는 스크롤 안착)
- **기능**: 특정 페이지(n)로 바로 이동할 때 이전 페이지(n-1)의 높이/스크롤을 미리 확보하면서도, 화면 깜빡임 없이 즉시 n 페이지부터 사용자에게 노출되도록 개선.
- **동작 방식**: 
  1. `isPageMoving` 플래그 활성화 및 `Promise.all`을 통해 n-1 페이지와 n 페이지 데이터를 동시에 **병렬 비동기 조회** (대기 시간 50% 단축).
  2. 두 데이터가 모두 준비되면 `bookStore.list`에 한 번에 설정.
  3. `nextTick` 후 타겟 n 페이지의 첫 번째 요소(`offsetTop`)로 스크롤 위치를 즉각 설정.
  4. 스크롤 위치 안착 후 `isPageMoving` 해제하여 화면 노출 (n-1 페이지 상단이 0.1초도 노출되지 않음).

### `saveScroll` 개선 (실제 뷰포트 가시 아이템 기반 정밀 계산)
- **기능**: 전체 스크롤 비율 대신 컨테이너 상단 뷰포트에 실제로 보이는 첫 번째 도서 아이템의 DOM 인덱스를 기반으로 현재 페이지 번호를 정확하게 판별.
- **효과**: 스크롤 중 및 상단/하단 데이터 로드 시 하단 페이지네이션 바의 현재 페이지 표시가 튀거나 널뛰는 현상 완벽 방지.

### `fetchPages` 개선 (상단 추가 시 스크롤 위치 안정화)
- **기능**: 위로 스크롤하여 이전 페이지(isPrev)를 `unshift`할 때 DOM 변경 전후의 `scrollHeight` 및 `scrollTop` 차이를 정확하게 보정.
- **개선점**: `isPrev` 로딩 시 `viewingPage`를 임의로 덮어쓰지 않아 하단 바가 튀는 현상 제거 및 CSS `overflow-anchor: none` 적용으로 브라우저 기본 스크롤 앵커링 개입에 의한 화면 튕김 원천 차단.

### `onScroll` 무한 스크롤 급발진 방지 및 하단 버퍼 여백 확보
- **현상**: 40페이지 끝에서 41페이지가 로딩되는 도중 스크롤을 더 내리면 41페이지가 화면에 다 펼쳐지기도 전에 연속으로 42페이지가 로드되어 버리는 현상.
- **개선**:
  1. **하단 600px 여백 플레이스홀더 확보 (`.next-page-placeholder`)**: 다음 페이지 로딩 시작 시 하단에 600px 크기의 임시 여백 컨테이너를 즉시 생성하여 `scrollHeight`를 확장. 사용자가 스크롤을 더 내리더라도 버퍼 영역 내에 머무르게 하여 바닥 트리거 오프셋에 도달하지 못하도록 물리적으로 차단.
  2. **페이지 데이터 대체 및 시선 유지**: 41페이지 데이터가 도착하면 600px 여백이 실제 40개 도서 아이템으로 자연스럽게 대체되며, 사용자는 41페이지 상단을 보게 되고 41페이지 끝에 도달하기 전까지 42페이지가 절대 트리거되지 않음.
  3. `FETCH_COOLDOWN_MS = 600ms` 쿨다운 타이머 및 `loadingNext` 중복 잠금으로 연속 호출 방어.

### 절대 좌표 기반 가상화 그리드 (Virtualized Absolute Grid)
- **제안 배경**: 159페이지(6,000권 이상)의 대용량 도서 목록에서도 브라우저 메모리를 4페이지(최대 160개 아이템)로 안전하게 고정하면서, 상단 데이터 제거 시 발생하는 그리드 엇갈림/덜컥거림을 수학적으로 완벽히 차단하기 위함.
- **구현 함수 및 원리**:
  1. `getItemStyle(index)`:
     - 각 도서의 전역 인덱스 `globalIndex = (paginationStartPage * 40) + index`를 기반으로 가로/세로 좌표를 산출:
       - `col = globalIndex % cols`, `row = Math.floor(globalIndex / cols)`
       - `left = col * (itemWidth + gap)`, `top = row * (itemHeight + gap)`
       - `position: absolute`로 각 카드를 해당 좌표에 자석처럼 고정 렌더링.
  2. `gridTotalHeight`:
     - 외곽 컨테이너(`position: relative`)의 전체 높이를 전역 인덱스 기반 총 행 수(`totalRows * (itemHeight + gap)`)로 유지.
  3. **4페이지 고정 슬라이딩 윈도우 (`MAX_PAGES = 4`)**:
     - 4페이지 초과 시 상단에서 40개를 `splice`하고 `paginationStartPage += 1` 처리.
     - `paginationStartPage`가 1 증가하면 남은 카드들의 `index`는 40 줄어들지만, `globalIndex`는 **완벽히 동일**하므로 화면의 카드 좌표 `(left, top)`가 **1px도 움직이지 않고 고정**.
     - `scrollTop`을 임의로 재계산하거나 점프시킬 필요가 전혀 없어 **덜컥거림 0% 및 완벽한 4페이지 메모리 유지** 달성.
  4. `ResizeObserver`: 브라우저 창 크기 변화를 실시간 감지하여 `cols`와 카드 좌표를 반응형으로 재계산.
  5. **상하/좌우 여백 독립 제어**: `GAP_X = 10px`, `GAP_Y = 16px`, `PADDING = 8px`로 최적화하여 과도하지 않고 단정하면서도 시원한 카드 간격을 확보.






## 페이지네이션 바 슬라이드 오류 수정 (MainLayout.vue)

### `visiblePages` 개선
- **현상**: 페이지 수가 많을 때(150개 이상) 하단 페이지네이션 바를 슬라이드해도 가상 렌더링(virtualization) 로직의 충돌로 인해 일부 페이지만 노출되거나 먹통이 되는 현상.
- **해결**: 가상 렌더링 로직을 제거하고 모든 페이지 번호를 즉시 렌더링하도록 변경했습니다. (현재 페이지 규모에서 성능 문제 없음 확인)
- **효과**: 슬라이드 위치와 관계없이 모든 페이지 번호가 정확한 좌표에 위치하며, 끊김 없는 슬라이드와 조작이 가능해졌습니다.

## 페이지네이션 마우스 휠 스크롤 기능 추가 (MainLayout.vue)

### `onWheel`
- **설명**: 메인 리스트 하단 페이지네이션 영역에서 마우스 휠로 페이지 목록을 좌우로 이동시킵니다.

## 기타 내비게이션 및 기능 개선

### 명시적 내비게이션 (ViewPage.vue)
- 그룹 내 도서 감상 중 뒤로가기(백스페이스 등) 시 홈으로 튕기지 않고 명시적으로 이전 도서 상세 페이지(`DETAIL`)로 복구되도록 라우팅 로직 개선.

### 웹툰 뷰어 연속 스크롤 및 레이아웃 안정화 (ViewPage.vue, MainLayout.vue)
- **현상**:
  1. 1번 이미지에서 2번 이미지로 내려갈 때 살짝 밀리면서 내려가고, 2번에서 1번 이미지로 올라가면 1번 이미지 맨 앞으로 스크롤이 강제 튕김/이동되는 현상.
- **근본 원인**:
  1. `MainLayout.vue`의 `router-view` 키가 `currentRoute.fullPath`로 되어 있어, 스크롤 도중 URL 쿼리(`?page=0`, `?page=1`)가 바뀔 때마다 Vue Router가 `ViewPage` 컴포넌트 인스턴스를 통째로 파괴하고 새로 생성(`unmounted` $\rightarrow$ `mounted`)하여 스크롤이 초기화되던 치명적 버그.
  2. `router.replace`가 라우트 변경 이벤트를 유발하여 컴포넌트 렌더링 사이클에 지속적으로 간섭함.
- **해결**:
  1. `MainLayout.vue`: `VIEW` 라우트의 키를 `fullPath`에서 도서 고유 코드인 `currentRoute.params.bookCode || currentRoute.path`로 변경하여, 뷰어 내에서 페이지 번호가 바뀌어도 컴포넌트가 파괴되지 않고 부드럽게 유지되도록 수정.
  2. `ViewPage.vue`: 스크롤 중 URL 쿼리 동기화를 `router.replace` 대신 `window.history.replaceState`로 처리하여 라우터 리렌더링 간섭을 0%로 제거.
  3. 이미지 로딩 및 페이지 전환 시 상단 오프셋(`targetElement.offsetTop`) 기준으로 정확히 스크롤되도록 일원화.

### 뷰어 페이지 이동 슬라이더 복구 및 웹툰 가로 크기 조절 기능 (ViewPage.vue)
- **페이지 이동 슬라이더 동작 복구**:
  - `onSliderInput`: 슬라이더를 드래그하는 도중에도 실시간으로 1P/2P 화면 전환 및 웹툰 스크롤 위치(`targetTop`)로 매끄럽게 동기화.
  - `onSliderChange`: 슬라이더 조작 완료 시점에만 서버에 읽은 페이지 위치(`updatePage`)를 최종 저장하여 불필요한 네트워크 부하 방지.
- **웹툰 가로 너비(MaxWidth) 조절 옵션 복구 및 추가**:
  - 설정 다이얼로그 및 상단 툴바에 웹툰 전용 가로 크기 조절 옵션(`600px`, `800px`, `1000px`, `1200px`, `1400px`, `100%`) 탑재.
  - `localStorage('webtoon_max_width')`에 사용자 선호 설정을 영구 저장하여 웹툰을 열 때마다 자동 적용.




### 책 로딩 시 간헐적 검은 화면 멈춤 현상 수정 (ViewPage.vue)
- **현상**: 책을 열 때 가끔 아무것도 뜨지 않고 검은 화면만 지속되다가, 다시 나갔다 들어오면 정상 표시되는 현상.
- **원인**:
  1. `v-if="book !== null"`로 인해 데이터 수신 전까지 화면 전체가 렌더링되지 않음.
  2. 이전 책의 페이지 번호(`status.page`)가 남아있을 경우 새 책의 `bookPage` 길이 범위를 초과하여 `bookPage[status.page]`가 `undefined`로 떨어져 화면이 렌더링되지 않음.
  3. `keep-alive` 캐시 시 `onActivated`에서 새 책 코드와 현재 책 코드가 다를 때 재로딩이 누락되는 타이밍 이슈.
- **해결**:
  1. `q-inner-loading`을 추가하여 로딩 중임을 사용자에게 명확히 피드백하고 검은 화면 정체 방지.
  2. `status.page` 유효 범위 자동 클램핑 (`page < 0 || page >= bookPage.length -> page = 0`).
  3. `loadBookData`를 Promise 래퍼 및 8초 타임아웃으로 안전화하고 `onActivated` 시 불일치 상태 자동 재로딩 처리.


### 도서 표지 설정 기능 (ViewPage.vue)
- **설명**: 현재 뷰어에서 보고 있는 특정 페이지를 해당 도서의 대표 표지(`mainPage`)로 설정합니다.
- **백엔드 API**: `POST /api/book/{bookcode}/cover?page={pageIdx}`
- **동작**:
  - 도서의 `mainPage` 필드를 업데이트하여 메인 목록이나 상세 페이지에서 해당 페이지가 썸네일로 나오게 합니다.
  - **1페이지 보기**: 현재 보고 있는 페이지를 즉시 표지로 설정.
  - **2페이지 보기**: 화면에 표시된 두 페이지 중 하나를 선택할 수 있는 팝업 메뉴 노출.

### 신규 캔버스 기반 뷰어 (ViewPageV2.vue)
- **설명**: HTML5 Canvas를 사용하여 책 읽기에 최적화된 고성능 뷰어를 제공합니다.
- **주요 기능**:
  - 좌우 2페이지 스프레드 레이아웃 (서버 설정 및 이미지 비율에 따른 자동 조정)
  - 페이지 전환 시 부드러운 좌우 슬라이딩 애니메이션 효과
  - Canvas 렌더링을 통한 메모리 효율성 및 부드러운 프레임 유지
  - 키보드(좌우 방향키, 백스페이스) 및 클릭/터치 기반 인터랙션 지원
- **라우트**: `/view2/:bookCode`

### 파일 업로드 및 자동 태그 지정 (BookController/Service)
- **전역 드래그 앤 드롭**: 앱 내 어디서든 파일을 끌어다 놓으면 업로드 패널 활성화.
- **슬라이드 아웃 업로드 패널**: 서재 선택, 파일 목록 확인, 실시간 진행률(개별/전체) 표시.
- **업로드 경로 자동 관리**: 선택한 서재의 `upload` 폴더에 자동 저장 및 관리.
- **업로드 후 자동 연동**: 업로드 완료 즉시 백엔드 스캔 및 파일명 기반 태그/제목 자동 생성 (`setFilenameTag` 연동).
- **백엔드 API**: `POST /api/book/upload`

## 그룹 태그 자동 관리 고도화 (BookGroupService.java)

### `addBookToGroup` (개선)
- **설명**: 도서가 그룹에 추가될 때, 해당 도서의 모든 개별 태그(version 0)를 그룹 태그(version 1)로 자동 통합합니다.
- **동작**: 중복 태그는 제외하며, 통합된 개별 태그는 version 1로 마킹되어 목록에서 숨겨집니다.

### `removeBookFromGroup` (개선)
- **설명**: 도서가 그룹에서 제외될 때, 현재 그룹이 보유한 모든 태그를 해당 도서의 개별 태그(version 0)로 복사해줍니다.
- **동작**: 이탈 후에도 도서가 기존의 분류(태그) 정보가 유지되도록 보장하며, 그룹 내에서만 유효했던 태그들을 개별 도서 속성으로 환원합니다.

### `deleteGroup` (개선)
- **설명**: 그룹 전체를 삭제할 때, 소속된 모든 도서에 대해 그룹 태그를 개별 태그로 복사해준 뒤 그룹을 해체합니다.
- **동작**: 그룹 해체 시 도서의 태그 정보가 유실되지 않도록 방지합니다.

### `mergeTagToGroup` / `copyGroupTagsToBook` (내부 함수)
- **설명**: 태그 통합 및 복사 로직을 담당하는 헬퍼 함수들입니다.

## 도서 열람 흐름 및 상세 페이지 통합

### 통합 상세 페이지 (`GroupDetailPage.vue`)
- **설명**: 기존의 개별 도서 상세 페이지와 그룹 관리 페이지를 하나로 통합했습니다.
- **동작**: 단독 도서의 경우 '가상 그룹'을 생성하여 우측에 해당 도서 한 권만 표시하며, 그룹 도서와 동일한 사용자 경험을 제공합니다.
- **개선**: 상단의 불필요한 "그룹 소속" 안내 박스를 제거하고, 단독 도서일 경우 '그룹 관리' 대신 '도서 정보'로 라벨을 자동 전환합니다.

### 열람 흐름 개편 (Routing & MainPage)
- **흐름**: 리스트 클릭 -> 상세 페이지 (`DETAIL`) -> 우측 목록에서 선택 후 읽기 (`VIEW`)
- **기본 뷰어 설정**: 기존 `VIEW` 라우트의 타겟을 `ViewPageV2.vue`로 변경하여 모든 도서가 기본적으로 신규 뷰어에서 열리도록 설정했습니다.
- **백엔드 API 지원**: `GET /api/group/book/{bookCode}` 엔드포인트를 통해 도서 종류와 관계없이 그룹화된 정보를 조회할 수 있도록 보완했습니다.

### 리스트 태그 호버 메뉴 (`ListItem.vue`)

- **설명**: 기존 '상세보기' 버튼을 삭제하고, 태그 아이콘에 마우스를 올리면 해당 도서의 태그 목록이 팝업(`q-menu`)으로 표시됩니다.
- **동작**: 팝업 내의 태그를 클릭하면 해당 태그로 즉시 검색 필터가 적용됩니다.

### 검색 엔진 대소문자 무시 (`BookRepositoriesImpl.java`)

- **설명**: 이제 제목이나 파일명 검색 시 영어 대소문자를 구분하지 않고 검색 결과를 반환합니다.
- **구현**: QueryDSL `containsIgnoreCase` 적용

## 백엔드 성능 최적화 및 보안 구조 정비

### `SecurityUtils` (`SecurityUtils.java`)
- **설명**: `SecurityContextHolder`를 기반으로 현재 인증된 사용자(`Member`) 정보 및 식별자(`nvId`)를 안전하게 조회하는 유틸리티 클래스입니다.
- **주요 함수**:
  - `getCurrentMember()`: 인증된 `Member` 객체를 `Optional`로 반환
  - `getCurrentNvId()`: 인증된 사용자의 `nvId` 반환 (미인증 시 `"anon"` 반환)

### `ZipService` I/O 스트리밍 및 캐시 개선 (`ZipService.java`)
- **설명**: 도서 및 썸네일 이미지 제공 시 발생하는 디스크 I/O 병목 및 지연을 대폭 개선했습니다.
- **주요 함수 및 변경점**:
  - `getFile(BookDTO, int)`:
    1. 디스크 캐시 파일이 이미 존재하면 압축 파일을 열지 않고 즉시 반환
    2. 캐시 미존재 시 압축 해제 후 `Thread.sleep` 폴링 없이 즉시 응답
    3. 매 요청 시마다 10페이지 밖 파일을 삭제하던 동기식 디스크 탐색 로직 제거
  - `getThumb(BookDTO, int)`: 캐시된 썸네일 존재 시 압축 파일 생성 절차 생략 및 즉시 반환
  - `getResponseEntity(File, String)`:
    1. 파일 확장자에 맞는 정확한 `MediaType`(JPEG, PNG, GIF, WEBP 등) 동적 지정 (GIF 애니메이션 등 원본 형식 호환 보장)
    2. `Cache-Control: public, max-age=604800` (7일) 및 `ETag` 헤더를 설정하여 브라우저 캐싱 유도

### 도서 삭제 트랜잭션 무결성 보장 (`BookService.java`)
- **`delete(Book)`**:
  - `@Transactional`을 적용하여 `bookPage`, `bookRead`, `bookStatus`, `bookTag`, `book` 데이터 삭제 중 오류 발생 시 전체 롤백되도록 원자성을 보장합니다.
  - DB 삭제 작업 완료 후 임시 썸네일 및 디스크 파일을 정리하도록 흐름을 개선했습니다.

## 뷰어 2페이지(2P) 와이드/세로 이미지 분기 버그 수정 및 Swiper 완전 제거 (`ViewPage.vue`)

### Swiper 라이브러리 제거 및 웹 표준 DOM 기반 뷰어 전환
- **배경**: Swiper 라이브러리의 가상 슬라이드 인덱스 관리와 이미지 비율 동적 재계산 간의 충돌로 인해 애니메이션 전환 시 깜빡임, 흰 화면, 페이지 튐 버그가 발생함.
- **개선 내용**:
  1. **Swiper 완전 제거**: 외부 Swiper 의존성을 완전히 들어내고 순수 Vue 반응형 상태(`status.page`) 및 웹 표준 DOM(`<img>` 태그)으로 전환.
  2. **부드러운 CSS3 하드웨어 가속 트랜지션**: `@keyframes slideInFromRight / slideInFromLeft` (`transform: translateX()`) 및 `fadeIn` 애니메이션을 적용하여 60fps의 매끄러운 페이지 넘김 구현.
  3. **인터랙션 및 단축키 완벽 보장**: 클릭(좌30%/우30%/중앙40%), 키보드(좌우 방향키, 스페이스, 백스페이스, ESC, 엔터)를 `onMounted` 전역 리스너 및 `event.key` / `event.code` 이중 바인딩으로 완벽 복구, 설정 다이얼로그, 파일 목록 패널, 표지 설정, ZIP 재처리, 다음 권 자동 이동 완벽 유지.
  4. **상하단 툴바 및 컨트롤러 현대화 (`ViewPageV2` 스타일 이식)**:
     - **상단 바**: 반투명 글래스모피즘(`rgba(0,0,0,0.75)`, `backdrop-filter: blur(8px)`) 적용, 책 제목 말줄임 표시, 상단 바에서 즉시 변경 가능한 원터치 빠른 토글 버튼 배치 (첫 페이지 표지 포함, Slide/Fade 애니메이션 전환, RTL/LTR/TB 읽기 모드 전환, 1P/2P 전환).
     - **애니메이션 영구 저장 및 전환 연동**: `aniType` (Slide, Fade, 없음) 설정을 브라우저 `localStorage`에 영구 보존하여 재접속 시에도 유지되며, `movePage` 시 `aniType`에 따른 트랜지션 클래스가 즉시 적용됨.
     - **설정 저장 안정성 보장**: `saveSettings` 시 뷰어가 비정상적으로 꺼지던(`status.show = false`) 문제를 해결하여 모드 변경 시에도 끊김 없이 즉시 반영됨.
  5. **RTL / LTR 2페이지(2P) 뷰 정렬 분기 정비**:
     - **RTL (우 $\rightarrow$ 좌)**: `.current-spread.read-rtl`에 `flex-direction: row-reverse` 적용. 1페이지(앞쪽)가 화면 오른쪽에, 2페이지(뒷쪽)가 화면 왼쪽에 배치되며 중앙 제본선 쪽으로 밀착 정렬.
     - **LTR (좌 $\rightarrow$ 우)**: `.current-spread.read-ltr`에 `flex-direction: row` 적용. 1페이지(앞쪽)가 화면 왼쪽에, 2페이지(뒷쪽)가 화면 오른쪽에 배치되며 중앙 제본선 쪽으로 밀착 정렬.
  6. **전환 시 흰색 깜빡임(FOUC) 및 불필요한 페이드 현상 완전 차단**:
     - `.current-spread`의 `:key="status.page"`를 제거하여 DOM을 파괴/재생성하지 않고 내부 `<img>`의 `src`만 부드럽게 교체.
     - `.book-view`에 걸려있던 `transition: opacity 0.2s`를 제거하고, `position: fixed`, `background: #000 !important`로 고정하여 애니메이션 '없음' 선택 시 0ms 즉각적인 이미지 교체 구현.
  7. **작은 해상도 이미지 비율 유지 자동 확대 (`object-fit: contain`)**:
     - 원본 해상도가 화면보다 작은 이미지도 1P(100vw × 100vh) 또는 2P(50vw × 100vh) 셀 크기에 맞춰 가로/세로 비율을 유지하면서 화면에 꽉 차도록 자동 확대(`width: 100%; height: 100%; object-fit: contain;`) 적용.
  8. **총 10페이지 슬라이딩 윈도우 이미지 백그라운드 사전 로드 및 GPU 디코딩 (`preloadNearbyPages`)**:
     - 현재 보고 있는 페이지를 기준으로 앞 4페이지, 뒤 5페이지(총 10페이지) 슬라이딩 윈도우를 계산하여 `new Image()` 및 `img.decode()`로 브라우저 GPU 캐시에 미리 디코딩 완료.
     - 1페이지일 때는 1~10페이지, 2페이지일 때도 1~10페이지, 6페이지 도달 시 2~11페이지를 로드하는 방식으로 빠르게 넘겨도 **로딩 지연/깜빡임 없이 부드러운 초고속 페이지 넘김**을 보장.
  9. **순수 단일 DOM 뷰어 + 백그라운드 프리로드/디코드 (`current-spread`)**:
     - 불필요한 빈 DOM 노드(`<!---->`) 양산을 방지하고, 화면에 오직 현재 보고 있는 1개의 스프레드만 깔끔하게 유지.
     - `preloadNearbyPages`를 통해 앞뒤 $\pm 2$개 스프레드(4~6페이지)의 이미지와 GPU 디코딩을 백그라운드에서 상시 준비해 두어, 페이지 넘김 시 0ms 즉시 렌더링.
     - **Slide 모드**: CSS3 `transform: translateX` 하드웨어 가속(0.22s)으로 부드러운 슬라이드 전환.
     - **없음(None) 모드**: 0ms 딜레이 없는 즉각적인 컷 전환.
     - **Fade 모드**: `fadeIn` 페이드인 전환.
  10. **와이드 / 세로 분기 최적화**: `isWidePage` 헬퍼 및 `splice` 반응성 트리거를 통해 가로형(1P 와이드)과 세로형(2P 나란히) 배치가 실시간으로 정확하게 구성됨.

## 전체 도서 리스트 페이징 계산 정비 (`BookRepositoriesImpl.java` / `book.js`)

### `getPage` 페이징 쿼리 조건 정비 (`BookRepositoriesImpl.java`)
- **개선 내용**:
  1. **그룹 대표 도서 판별 정합성**: 불완전한 `isGrouped` 플래그 대신 `groupIdx == 0`(단독 도서)과 `groupIdx > 0`(그룹 대표 도서 1권 - 최소 `seq` & 최소 `idx`) 기준으로 count 및 페이징 쿼리를 완전히 일원화하여 중복/누락 방지.
  2. **그룹 태그 검색 지원**: 태그 검색(`tags`) 시 개별 도서 태그뿐만 아니라 그룹 태그(`groupIdx`)에 매칭되는 도서들도 서브쿼리에 포함시켜 정확한 count 및 페이징 분할을 보장.
- **프론트엔드 중복 방지 및 스크롤 복원 (`stores/book.js` / `MainPage.vue` / `ViewPage.vue` / `MainLayout.vue` / `routes.js`)**:
  - `bookListLoad` 호출 시 `existingCodes` Set을 활용하여 페이징 중복 유입 방지.
  - **`<keep-alive include="MainPage">` 기반 뷰어/목록 전환 구조 완성**: 메인 목록(`MainPage`)만 선택적으로 캐시하여 40페이지 스크롤과 데이터를 100% 보존하고, `VIEW` 페이지는 책마다 고유한 `fullPath`(`/view/:bookCode`)를 키로 분리하여 **어떤 책을 연속으로 열어도 100% 즉시 깨끗하게 로딩**되도록 개선.
  - `paginationStartPage` 및 `savedScrollTop`을 Pinia 스토어와 `sessionStorage`에 이중 보존하여 위쪽 이전 페이지(1~39p) 스크롤 및 현재 스크롤 위치가 정확하게 복구되도록 개선.
  - `goBack` 시 `router.back()` 히스토리 스택을 활용하여 메인 리스트 뷰 컨텍스트를 온전히 유지.
  - **리스트 키보드 네비게이션 지원 (`PageDown`, `PageUp`, `Space`, `Home`, `End`)**: `MainPage`에서 `PageDown`/`Space` 키로 한 화면 아래로 스크롤, `PageUp`/`Shift+Space` 키로 한 화면 위로 스크롤, `Home`/`End` 키로 최상단/최하단으로 즉시 이동 가능 (검색 입력창 포커스 시 충돌 방지).

## 배포 및 운영 자동화

### `upload-nas.sh` (NAS 이미지 직접 업로드 및 DB 안전 백업 스크립트)
- **설명**: Docker Hub를 거치지 않고 로컬(Mac)에서 `linux/amd64`로 빌드한 뒤 NAS(`192.168.25.200`)로 직접 이미지를 업로드(Load)하고 DB를 안전하게 백업합니다.
- **주요 단계**:
  1. `docker buildx build --platform linux/amd64`로 로컬 빌드
  2. NAS의 `fatherpanda-manhwa-reader` 컨테이너 중지 (`docker stop`)
  3. `/volume2/docker/manhwa/conf` (H2 DB)의 파일 무결성 백업 생성 (`/volume2/docker/manhwa/backup/conf_backup_*.tar.gz`)
  4. SSH 파이프라인 압축 전송 (`docker save | gzip | ssh ... gunzip | docker load`)
  5. NAS 이미지 로드 결과 검증

## 데이터베이스 마이그레이션 및 정비 도구 (`com.fnthero.manhwa.migration`)

### `DatabaseMigrationService`
- **설명**: 기존 H2 DB의 빈 식별자(bookcode), 중복 태그, 고아 레코드를 안전하게 진단(Dry-Run)하고 멱등성을 보장하며 자동 백업과 함께 정비하는 핵심 마이그레이션 서비스입니다.
- **주요 함수**:
  - `analyze()`:
    - **동작**: DB를 수정하지 않고(Dry-Run) 전체 도서 수, 빈 bookcode 건수, 중복 bookcode 그룹, 중복 태그 그룹(및 redundant id 목록), 고아 참조 레코드(`BOOK_PAGE`, `BOOK_READ`, `BOOK_STATUS`, `BOOK_TAG`) 수를 분석하여 `MigrationReport` 객체로 반환합니다.
  - `migrate(boolean createBackup)`:
    - **동작**:
      1. `createBackup`이 `true`일 경우 `conf/backup/manhwa_backup_YYYYMMDD_HHMMSS.mv.db` 백업을 생성합니다.
      2. 트랜잭션 내에서 빈 bookcode 도서에 72비트 `SecureRandom` Base64 URL-safe 12자리 식별자를 발급합니다.
      3. 중복 bookcode 도서 그룹을 정리합니다 (최소 idx 도서 외 새 식별자 재부여).
      4. `BOOK_TAG`의 중복 레코드를 정리합니다 (중복 그룹 중 최소 id 보존, 나머지 삭제).
      5. 고아 참조 레코드(`BOOK_READ` 등)를 정리합니다.
      6. `BOOK(bookcode)`에 고유 인덱스(`CREATE UNIQUE INDEX IF NOT EXISTS idx_book_bookcode_unique ON BOOK(bookcode)`)를 생성합니다.
      7. 사후 무결성 검증을 거쳐 빈 코드, 중복 코드, 중복 태그 잔존 시 롤백합니다.
  - `generateUniqueBookCode()`: 72비트 SecureRandom 기반 12자리 URL-Safe Base64 유일 식별자를 생성하고 DB 중복 여부를 확인합니다.
  - `backupDatabaseFile()`: `conf/manhwa.mv.db`의 타임스탬프 백업 복사본을 `conf/backup/`에 생성합니다.

### `DatabaseMigrationRunner`
- **설명**: Spring Boot 애플리케이션 기동 시 CLI 인자(`--migration.dry-run`, `--migration.apply`)를 감지하여 진단 보고서 또는 마이그레이션을 자동으로 실행하는 `ApplicationRunner`입니다.

### `MigrationReport`
- **설명**: 마이그레이션 분석 통계 및 실행 결과를 체계적으로 보관하고 요약 보고서 문자열(`toSummaryString()`)을 생성하는 DTO 클래스입니다.

## JWT 보안 및 예외 처리 안정화 (`com.fnthero.manhwa.jwt`)

### `JwtExceptionFilter` JSON 에러 포맷 표준화
- **설명**: JWT 서명 불일치, 만료 등 `JwtException` 발생 시 평문 문자열 대신 `{"status": 401, "error": "Unauthorized", "message": "..."}` 형태의 정형화된 JSON 객체를 반환하도록 개선했습니다.
- **효과**: 프론트엔드에서 응답 수신 시 `Unexpected token 'J', "JWT signat"... is not valid JSON` 파싱 에러를 원천 차단하고 Axios 인터셉터에서 401 상태를 정상 감지하여 안전하게 로그아웃/재인증 흐름을 수행합니다.

### JWT 기본 시크릿 키 안정화 (`application.properties`)
- **설명**: 도커 컨테이너 재배포/재시작 시마다 임의 UUID로 비밀키가 재생성되어 기존 사용자 세션이 만료되던 문제를 해결하기 위해 기본 고정 시크릿 키를 지정했습니다.

## 메인 리스트 5페이지 가상화 & 사전 로딩(Pre-fetching) (`MainPage.vue`)

### `MAX_PAGES = 5` 및 스마트 사전 로딩 (`onScroll`)
- **설명**: 메모리 버퍼를 기존 4페이지에서 5페이지(최대 200개 아이템)로 확장하고, 사용자가 로드된 윈도우의 2~3페이지 지점에 도달하거나 하단 800px에 접근했을 때 다음 페이지를 백그라운드에서 미리 로드(Pre-fetch)합니다.
- **동작 원리**:
  1. `relativeViewing >= 2` (또는 버퍼 미충족 시 `relativeViewing >= 1`) 지점 진입 시 다음 페이지를 비동기 호출.
  2. 사용자가 4~5페이지로 내려갈 때 이미 데이터가 로드되어 있어 **로딩 지연이나 끊김 없는 완벽한 무지연 스크롤**을 제공.
  3. 상단 역방향 스크롤 시에도 `relativeViewing <= 1` 또는 최상단 800px 진입 시 이전 페이지를 미리 프리페치.

## 웹툰 가로 사이즈 슬라이더 및 자석 스냅 효과 (`ViewPage.vue`)

### `onWebtoonSliderInput`
- **설명**: 웹툰 뷰어 모드(`tb`)에서 가로 너비를 400px~1400px 범위의 슬라이더로 조절하며, 주요 프리셋 포인트(450, 600, 750, 1000, 1200, 100%) 접근 시 자석(Magnetic Snap)처럼 달라붙는 효과를 제공합니다.
- **동작 원리**:
  - `SNAP_POINTS = [450, 600, 750, 1000, 1200, 1400]`, `SNAP_THRESHOLD = 25px`
  - 슬라이더 값이 스냅 포인트 $\pm 25$px 이내로 진입하면 해당 스냅 포인트로 즉시 스냅.
  - 스냅 임계값 밖에서는 연속적인 중간값(예: 500px, 850px 등)으로 부드럽게 크기 조절.
  - 최댓값(1400)은 `100%` (전체 화면 꽉 채움)로 매핑.
  - 상단 툴바 및 설정 다이얼로그에서 슬라이더 및 원클릭 프리셋 버튼 동시 지원.
  - 변경값은 브라우저 `localStorage('webtoon_max_width')`에 자동 영구 저장.

## 메인 리스트 스크롤 덜컥거림(Jitter) 및 핑퐁 호출 원천 차단 (`MainPage.vue`)

### 스크롤 방향 감지(`scrollDelta`) 및 인디케이터 플로팅화
- **현상**: 스크롤 시 상단 데이터 제거/추가 과정에서 화면이 미세하게 덜컥거리는 현상.
- **원인 분석**:
  1. **핑퐁(Oscillating) 프리페치 루프**: 5페이지가 로드된 상태에서 아래로 스크롤하여 2~3페이지에 진입하면 다음 페이지를 불러와 0페이지를 splice함. 그 직후 `relativeViewing`이 1로 줄어들어 바로 상단 프리페치가 트리거되어 0페이지를 다시 붙이고 5페이지를 splice하는 상하 왕복 호출 발생.
  2. **DOM 흐름 스피너의 높이 간섭**: 상/하단 스피너가 일반 DOM 문서 흐름 내에 존재하여 나타났다 사라질 때마다 그리드 전체를 위아래로 60px~200px 밀어냄.
  3. **브라우저 스크롤 앵커링 개입**: 상단 요소 제거 시 브라우저의 기본 앵커링이 `scrollTop`을 임의로 보정하려 시도.
## 최근 읽은 위치(이어보기) 복원 및 웹툰 스크롤 실시간 동기화 개선

### 도서 그룹 목록 사용자별 읽은 위치(`BookRead`) 매핑 (`BookGroupService.java`)
- **설명**: 그룹 도서 목록 조회(`findBooksByGroup`, `findBooksByBookCode`) 시 현재 로그인된 사용자의 `BookRead`(최근 읽은 페이지 번호, 설정 등) 정보를 함께 매핑하여 반환합니다.
- **개선점**: 그룹 상세 페이지(`GroupDetailPage`)에서 개별 도서 클릭 시 사용자의 마지막 읽은 위치가 누락되어 0페이지로 초기화되던 문제를 근본적으로 해결.

### 뷰어 초기 로딩 시 읽던 위치 복원 (`ViewPage.vue`)
- **`loadBookData`**:
  - 도서 데이터 로드 완료 후 `book.value.bookRead`에 저장된 최근 읽은 페이지(`page > 0`)를 `status.value.page`로 정확하게 복원.
  - URL query에 명시적인 `page` 파라미터가 있는 경우를 제외하고는 DB에 저장된 읽던 위치를 최우선으로 복원.
  - 웹툰 모드(`tb`)일 경우 복원된 페이지 위치로 `scrollTo`를 실행하여 읽던 스크롤 위치로 즉시 이동.

### 웹툰 뷰어 스크롤 실시간 위치 저장 (`ViewPage.vue`)
- **`handleWebtoonScroll` & `webtoonScrollSaveTimer`**:
  - 웹툰 모드에서 스크롤을 내리며 감상할 때 800ms 디바운스로 `updatePage`를 자동 호출하여 현재 화면에 보이는 페이지를 백엔드 DB에 실시간 저장.
  - 뷰어를 이탈(`onUnmounted`)할 때도 마지막 읽은 위치를 즉시 동기화하여 읽다 빠져나온 후 다시 접속해도 정확한 위치에서 이어보기가 가능하도록 보장.

## 압축 파일 핸들 정리 및 WebSocket URL 정규화 (2026-11-13)

### `CompressDTO.closeQuietly` (`CompressDTO.java`)
- **설명**: 압축 파일 형식 fallback 시도 실패 또는 예외 발생 시 이미 열린 아카이브/스트림(`ZipFile`, `SevenZFile`, `Archive`, `IInArchive`, `RandomAccessFile`)을 안전하게 닫고 참조를 초기화합니다.

### `CompressDTO.normalizeName` / `CompressDTO.findZipFileHeader` (`CompressDTO.java`)
- **설명**: 파일명을 NFC로 정규화(`normalizeName`)하고, ZIP 엔트리 조회 시 원본 이름 일치 실패 시 NFC 정규화 비교 fallback(`findZipFileHeader`)을 수행해 macOS NFD 파일명 불일치를 방지합니다.

### `getWsUrl` (`MainLayout.vue`)
- **설명**: `process.env.API_URL` 또는 현재 `window.location`을 기반으로 `ws://` 또는 `wss://` 스킴의 WebSocket 엔드포인트 URL을 생성합니다.

## 리스트 선택 도서 일괄 태그 추가 (`MainLayout.vue`, `book.js`)

### `openBatchTagDialog` (`MainLayout.vue`)
- **설명**: 리스트에서 1개 이상의 도서를 체크 선택했을 때 하단 선택 바의 `태그 추가` 버튼으로 일괄 태그 추가 모달(`showBatchTagDialog`)을 엽니다.
- **동작**: 기존 선택 태그 목록 및 입력 필드를 초기화하고 `libraryStore.tagCountList` 기반의 선택 옵션을 구성합니다.

### `filterBatchTagOptions` (`MainLayout.vue`)
- **설명**: 일괄 태그 추가 모달의 `q-select`에서 입력한 검색어로 기존 태그(`tagName`, `tagValue`) 목록을 실시간 필터링합니다.

### `addCustomBatchTag` (`MainLayout.vue`)
- **설명**: 기존 목록에 없는 새 태그(분류 `tagName` 선택 입력 + 태그 값 `tagValue`)를 입력해 적용 대상 태그 목록(`batchSelectedTags`)에 추가합니다.

### `handleBatchTagAdd` (`MainLayout.vue`)
- **설명**: 선택된 도서(`bookStore.selectedBooks`)에 선택/입력한 태그를 일괄 적용합니다.
- **동작**:
  1. 대상 도서가 그룹 도서(`groupIdx > 0`)이면 `bookStore.addGroupTag`를 호출해 그룹 태그로 추가(동일 `groupIdx` 중복 호출 방지)하고, 단독 도서(`groupIdx === 0`)이면 `bookStore.addIndividualTag`를 호출해 개별 태그로 추가합니다.
  2. API 반영 후 현재 화면의 `bookStore.list` 내 대상 도서 `tags` 배열에 즉시 반영하고, `libraryStore.getList()`로 사이드바 태그 카운트를 갱신한 뒤 선택 상태를 해제합니다.

## 이미지 추출 경합 방지 및 뷰어 이미지 재시도 (`ZipService.java`, `ViewPage.vue`)

### `ZipService.getExtractionLock` (`ZipService.java`)
- **설명**: `getFile` 및 `getThumb`에서 동일한 책·페이지·썸네일에 대한 동시 압축 해제/생성 요청이 경합하지 않도록 `ConcurrentHashMap` 기반 키별 락 객체를 반환합니다.
- **동작**: 락 내부에서 2차 캐시 확인(Double-Checked Locking)을 수행하고, 임시 파일(`*.tmp.<uuid>`)에 먼저 기록한 뒤 `Files.move(..., REPLACE_EXISTING)`로 원자적 교체하여 불완전한 캐시 파일 생성 및 읽기를 원천 차단합니다.

### `handleImageError` (`ViewPage.vue`)
- **설명**: 뷰어(일반/웹툰 모드)에서 일시적 네트워크 지연이나 서버 추출 경합으로 이미지 로드가 실패(`@error`)해 깨진 이미지 아이콘이 표시될 때 자동으로 최대 2회 재시도합니다.
- **동작**: `img.dataset.retryCount`로 재시도 횟수를 관리하며 `700ms`, `1400ms` 지연 후 `?retry=N` 쿼리를 붙여 이미지를 다시 요청합니다.



