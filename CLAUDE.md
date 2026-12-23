# CLAUDE.md — 학습 진행 규칙과 현재 위치

이 저장소는 **JPA / QueryDSL 학습용**이다. 목적은 결과물이 아니라 사용자가 직접 손으로 쳐 보며 개념을 되살리는 것.
사용자는 JPA 를 예전에 공부했지만 오래 안 써서 잊은 상태(리마인드 단계). "이거 맞지?" 식의 확인 질문이 많다.

## 진행 방식 (반드시 지킨다)

- **모든 응답은 한국어.** 코드 식별자 · SQL · 로그 원문만 그대로. 코드 주석도 한국어.
- **가이드 전용.** Claude 는 `src/main` 코드를 대신 작성하지 않는다. 코드를 응답에 보여 주고 사용자가 직접 친다.
  - 예외: 사용자가 명시적으로 "니가 대신 작성해줘"라고 할 때만.
  - **문서(`docs/*.md`)는 Claude 가 직접 고친다.** 체크포인트 `[ ]` → `[x]` 와 결과 기록도 Claude 몫.
- **코드를 주기 전에 먼저 검증한다.** 임시 테스트 파일로 실제 SQL · DDL · 숫자를 확인하고, 끝나면 지운다(DB 에 남기지 않음 — 롤백 / try-finally). 설명에는 그 확인된 숫자를 쓴다.
- **한 번에 1~2개 클래스.** 길면 나눈다(예: 1-3a / 1-3b).
- 코드에는 **설계 의도가 있는 줄에 "왜" 주석.** 기본값과 같은 설정은 넣지 않는다.
- 새 어노테이션은 "DB 에 무엇이 생기나 / 안 붙이면 어떻게 되나" 위주로 짧게.
- 설명은 **천천히, 시간 순서대로, 이름으로** 부른다. 번호가 겹치는 표현(“2번”이 두 가지 뜻)이나 압축된 문장은 혼란을 줬다. 물어보면 깊게.
- 사용자가 "다했어"라고 하면 Claude 가 코드를 읽고 컴파일 · 실행으로 확인한 뒤, 틀린 곳(특히 컴파일은 되지만 실행 시 터지는 것)을 짚는다.
- 1단계 Step 5 이후: **테스트 고정은 하지 않는다.** API 로 겪기 → 고치기 → SQL 로그 확인 → 같이 풀이 → 문서 기록. 요청은 `http/*.http`(IntelliJ HTTP Client).
- 커밋은 사용자가 "커밋해"라고 할 때만.

## 보안

- `src/main/resources/application-local.yml` 에 MySQL 비밀번호가 있다(gitignore). **절대 출력하지 않는다.** 읽게 되면 마스킹.
- 비밀번호가 필요한 mysql CLI 대신, 임시 테스트에서 JPA 네이티브 쿼리로 DB 를 본다. EXPLAIN 등은 사용자가 IntelliJ Database 콘솔에서 실행.

## 환경

- Spring Boot 4.1.1, Hibernate 7, QueryDSL 7.3.0, MySQL 8, Java 21 (README 참고)
- 앱: `jpa` 스키마(시드 있음). 테스트: `jpa_test` 스키마(`ddl-auto: create`). 시드 위 쿼리 연습 테스트는 `./gradlew seedTest`(`@Tag("seed")`)
- 새 PC 준비:
  1. `application-local.yml.example` 를 복사해 `application-local.yml` 을 만들고 비밀번호 입력
  2. MySQL 에 `jpa` 스키마 생성 → 1단계 테이블은 앱을 한 번 띄우면 생긴다(현재 `ddl-auto: update`)
  3. 시드: `./gradlew bootRun --args='--spring.profiles.active=local,seed'` (약 17초, `Random(42)` 고정이라 id 가 같게 나온다 — 예: 가게 14 = "돼지국밥 공방 홍대점", 고객 15)

## 문서

- `docs/00-roadmap.md` — 4단계 로드맵, 공통 규칙
- `docs/01-store-menu.md` — 1단계(완료). 각 항목 아래에 실측 결과 기록
- `docs/02-order-payment.md` — 2단계 명세와 체크포인트(진행 중)

## 현재 위치 (마지막 갱신 2026-12-23)

**2단계 Step 1 — 주문 생성**, 그중 **1-3a(리포지토리 + DTO) 작성 중.** 지금 커밋은 WIP 이고 **컴파일이 안 된다.**

| 순서 | 내용 | 상태 |
| --- | --- | --- |
| 1-1 | `OrderStatus`, `Order` | 완료 |
| 1-2 | `OrderItem`, `OrderItemOption`, `ddl-auto: update` 로 테이블 생성 · DDL 확인 | 완료 |
| 1-3a | 리포지토리(`CustomerRepository`, `CustomerAddressRepository`, `OptionItemRepository`, `OrderRepository`, `MenuRepository.findAllWithMenuGroupByIdIn`) + DTO | 리포지토리 완료, DTO 남음 |
| 1-3b | `OrderService`(주문 생성 · 상세), `OrderController`(`POST /api/orders`, `GET /api/orders/{id}`), 예외 처리기(`IllegalArgumentException` → 400, `IllegalStateException` → 409), `http/order.http` | 미시작 |
| 1-4 | 스냅샷 확인(주문 후 메뉴 가격 변경 · 삭제), `OrderItem.menu` 를 잠깐 `@ManyToOne Menu` 로 바꿔 SQL 관찰 후 원복 | 미시작 |

1-3a 남은 것:
- `order/dto/OrderCreateRequest.java` 컴파일 에러 — `Long customerId;` 의 `;` → `,`, `import java.util.List` 누락, 중첩 record `Item(Long menuId, int quantity, List<Long> optionItemIds)` 누락, 잘못 들어간 `org.hibernate...AbstractReadWriteAccess` import 삭제. 금액은 요청으로 받지 않는다(서버가 DB 가격으로 계산)
- `order/dto/OrderDetailResponse.java` 미작성 — 주문 + 항목 + 옵션 스냅샷을 담는 record(`from(Order)`), `storeName` 만 스냅샷이 아니라 현재 가게 이름

1-3b 에서 쓸 서비스 흐름(미리 검증함, 시드 가게 14 · 고객 15 · 메뉴 1 + 옵션 1 · 10 으로 SQL 9번 = 조회 5 + INSERT 4):
`storeRepository.findById` → `customerRepository.getReferenceById`(SQL 없음, FK 만) → `customerAddressRepository.findByIdAndCustomerId` → `menuRepository.findAllWithMenuGroupByIdIn` → `optionItemRepository.findAllWithOptionGroupByIdIn` → 메뉴의 `menuOptionGroups` 지연 로딩(batch) → `OrderItem.create` × n → `Order.create` → `orderRepository.save`

1-2 에서 다룬 개념(다시 물으면 이어서 설명): `menuId` · `optionItemId` 를 FK 없이 값으로 두는 이유(Menu 는 `@SoftDelete` 라 to-one LAZY 불가, OptionItem 은 하드 삭제라 FK 가 삭제를 막음), `menu.getMenuGroup().getStore()` 에서 menu_group SELECT 가 나가는 이유(중간 행에 `store_id` 가 있어서), `@Enumerated` 기본값 ORDINAL 의 위험, `unmodifiableList` 에 add 하면 실행 시 예외.
