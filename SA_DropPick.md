# 🛒 DropPick — System Architecture (SA)

---

## 1️⃣ 📌 프로젝트 개요

### 💥 프로젝트명
**DropPick**

### 🧾 서비스 설명
한정 수량 상품을 정해진 시간에 선착순으로 구매하고, 쿠폰을 발급받는 **드랍형 커머스 플랫폼**

> 사용자는 드랍 예정 상품을 사전에 확인하고, 오픈 시간에 맞춰 빠르게 구매 및 쿠폰 수령이 가능합니다.

### 🎯 개발 목적
| 목표 | 설명 |
|---|---|
| 대규모 트래픽 대응 | 동시 다발적인 구매/쿠폰 요청에서의 데이터 정합성 유지 |
| 동시성 제어 경험 | Redis Distributed Lock (SETNX + TTL + Lua Script) 직접 구현 |
| 캐싱 성능 개선 | Caffeine Local Cache를 통한 반복 검색 DB 부하 감소 |

---

## 2️⃣ 👥 팀 역할

| 역할 | 담당 기능 |
|---|---|
| **인증 / 회원** | 회원가입, 로그인, JWT 발급, Spring Security 설정 |
| 상품 / 검색 | 상품 CRUD, 검색 API (v1/v2), Caffeine 캐싱 |
| 쿠폰 / 이벤트 | 선착순 쿠폰 발급, Redis Lock, 이벤트 연동 |
| 주문 | 주문 생성, 쿠폰 적용, 주문 내역 조회 |
| 인프라 / 공통 | Docker Compose, Redis 설정, 인기 검색어 ZSet, 공통 예외 처리 |

---

## 3️⃣ 🧠 핵심 기능 요약

### 🔥 필수 기능

#### 1. 인증 (Auth)
- 회원가입 API (`POST /api/v1/auth/signup`)
- 로그인 API (`POST /api/v1/auth/login`) → JWT 발급
- Spring Security + JWT Filter 기반 인증
- BCrypt 패스워드 암호화

#### 2. 검색 + 캐싱
- 상품 검색 API (`LIKE` 기반 키워드 검색)
- 인기 검색어 기능 (Redis ZSet)
- **Caffeine Cache** 적용 (v2 API에 한정)
  - `@Cacheable` 어노테이션으로 선언형 캐싱

#### 3. 동시성 제어
- 선착순 쿠폰 발급 (한정 수량 초과 방지)
- **Redis Distributed Lock** (`SETNX` + `TTL`)
- 동시성 테스트 코드 작성 (`ExecutorService` + `CountDownLatch`)

---

## 4️⃣ 🖥️ 와이어프레임 기반 기능 정의 (백엔드 관점)

### 🏠 메인 페이지
- 드랍 예정 상품 조회 (`status = UPCOMING`)
- 현재 판매 중 상품 조회 (`status = ON_SALE`)
- 인기 검색어 TOP 10 조회

### 🔍 검색 페이지
- 키워드 검색 (`name LIKE %keyword%`)
- 페이징 처리 (page, size)
- 검색어 저장 → Redis ZSet (`ZINCRBY`)

### 🎟️ 쿠폰 이벤트 페이지
- 선착순 쿠폰 발급 요청
- 발급 완료 / 마감 / 중복 발급 응답 처리

### 📦 상품 상세 페이지
- 상품 정보 조회
- 현재 재고 확인
- 이벤트 연결 정보 (쿠폰, 시작 시간)

### 🧾 주문 페이지
- 주문 생성 (단건 상품)
- 쿠폰 적용 (할인 금액 차감)
- 주문 내역 응답

---

## 5️⃣ 🗂️ ERD 설계

### 📌 USER
| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | BIGINT (PK) | 사용자 ID |
| email | VARCHAR (UK) | 이메일 (유니크) |
| password | VARCHAR | 비밀번호 (암호화) |
| nickname | VARCHAR | 닉네임 |
| created_at | DATETIME | 가입일 |

### 📌 PRODUCT
| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | BIGINT (PK) | 상품 ID |
| name | VARCHAR | 상품명 |
| description | TEXT | 상품 설명 |
| price | INT | 판매가 |
| stock | INT | 재고 수량 |
| status | ENUM | `UPCOMING` / `ON_SALE` / `SOLD_OUT` |
| start_time | DATETIME | 판매 시작 시간 |

### 📌 COUPON
| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | BIGINT (PK) | 쿠폰 ID |
| name | VARCHAR | 쿠폰명 |
| discount_amount | INT | 할인 금액 |
| total_quantity | INT | 총 발급 가능 수량 |
| issued_quantity | INT | 현재 발급된 수량 |

### 📌 COUPON_ISSUE
| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | BIGINT (PK) | 발급 기록 ID |
| user_id | BIGINT (FK) | 사용자 ID |
| coupon_id | BIGINT (FK) | 쿠폰 ID |
| created_at | DATETIME | 발급일 |

> ⚠️ `(user_id, coupon_id)` 복합 유니크 제약으로 중복 발급 방지

### 📌 EVENT
| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | BIGINT (PK) | 이벤트 ID |
| product_id | BIGINT (FK) | 연결 상품 ID |
| coupon_id | BIGINT (FK) | 연결 쿠폰 ID |
| start_time | DATETIME | 이벤트 시작 시간 |
| max_quantity | INT | 최대 참여 수량 |

### 📌 ORDER
| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | BIGINT (PK) | 주문 ID |
| user_id | BIGINT (FK) | 주문자 ID |
| total_price | INT | 최종 결제 금액 |
| created_at | DATETIME | 주문일 |

### 📌 ORDER_ITEM
| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | BIGINT (PK) | 주문 항목 ID |
| order_id | BIGINT (FK) | 주문 ID |
| product_id | BIGINT (FK) | 상품 ID |
| quantity | INT | 주문 수량 |
| price | INT | 주문 시점 가격 |

### ERD 관계 다이어그램

```mermaid
erDiagram
    USER ||--o{ COUPON_ISSUE : "발급받음"
    USER ||--o{ ORDER : "주문함"
    COUPON ||--o{ COUPON_ISSUE : "발급됨"
    COUPON ||--o| EVENT : "연결됨"
    PRODUCT ||--o| EVENT : "연결됨"
    PRODUCT ||--o{ ORDER_ITEM : "포함됨"
    ORDER ||--o{ ORDER_ITEM : "포함함"

    USER {
        bigint id PK
        varchar email UK
        varchar password
        varchar nickname
        datetime created_at
    }
    PRODUCT {
        bigint id PK
        varchar name
        text description
        int price
        int stock
        enum status
        datetime start_time
    }
    COUPON {
        bigint id PK
        varchar name
        int discount_amount
        int total_quantity
        int issued_quantity
    }
    COUPON_ISSUE {
        bigint id PK
        bigint user_id FK
        bigint coupon_id FK
        datetime created_at
    }
    EVENT {
        bigint id PK
        bigint product_id FK
        bigint coupon_id FK
        datetime start_time
        int max_quantity
    }
    ORDER {
        bigint id PK
        bigint user_id FK
        int total_price
        datetime created_at
    }
    ORDER_ITEM {
        bigint id PK
        bigint order_id FK
        bigint product_id FK
        int quantity
        int price
    }
```

---

## 6️⃣ 🔌 API 명세

### 🔐 인증 API

| 메서드 | URL | 설명 | 인증 |
|---|---|---|---|
| POST | `/api/v1/auth/signup` | 회원가입 | 불필요 |
| POST | `/api/v1/auth/login` | 로그인 (JWT 발급) | 불필요 |

**회원가입 Request Body**
```json
{
  "email": "user@example.com",
  "password": "password123",
  "nickname": "드랍유저"
}
```

**로그인 Response Body**
```json
{
  "userId": 1,
  "email": "user@example.com",
  "nickname": "드랍유저",
  "accessToken": "eyJhbGciOiJIUzI1NiJ9..."
}
```

> 🔑 이후 모든 인증 필요 API는 `Authorization: Bearer {accessToken}` 헤더 필수

---

### 🔍 검색 API

| 버전 | 메서드 | URL | 설명 |
|---|---|---|---|
| v1 | GET | `/api/v1/products/search?keyword={keyword}&page={page}` | 캐시 없음 (DB 직접 조회) |
| v2 | GET | `/api/v2/products/search?keyword={keyword}&page={page}` | Caffeine 캐시 적용 |

**v2 캐시 설정**
```
@Cacheable(value = "productSearch", key = "#keyword + ':' + #page")
```
- Cache Key: `productSearch::keyword:page`
- TTL: 5분 (`expireAfterWrite`)
- 최대 항목: 1,000건 (`maximumSize`)

---

### 🔥 인기 검색어 API

| 메서드 | URL | 설명 |
|---|---|---|
| GET | `/api/v1/search/popular` | Redis ZSet 기반 TOP 10 반환 |

**응답 예시**
```json
{
  "data": ["나이키", "아이폰", "맥북", "에어팟", "갤럭시"]
}
```

---

### 🎟️ 쿠폰 발급 API

| 메서드 | URL | 설명 |
|---|---|---|
| POST | `/api/v1/coupons/{couponId}/issue` | 선착순 쿠폰 발급 (Redis Lock 적용) |

**Request Header**
```
Authorization: Bearer {JWT Token}
```

**응답 코드**
| 상태 코드 | 의미 |
|---|---|
| 200 | 발급 성공 |
| 409 | 이미 발급된 쿠폰 (중복 요청) |
| 410 | 쿠폰 소진 (수량 초과) |
| 423 | Lock 획득 실패 (재시도 필요) |

---

### 📦 상품 조회 API

| 메서드 | URL | 설명 |
|---|---|---|
| GET | `/api/v1/products/{productId}` | 상품 상세 정보 조회 |
| GET | `/api/v1/products?status={status}` | 상태별 상품 목록 조회 |

---

### 🧾 주문 API

| 메서드 | URL | 설명 |
|---|---|---|
| POST | `/api/v1/orders` | 주문 생성 (쿠폰 적용 포함) |

**Request Body**
```json
{
  "productId": 1,
  "quantity": 1,
  "couponIssueId": 5
}
```

---

## 7️⃣ ⚡ 동시성 제어 설계

### 💣 문제 상황
- 쿠폰 총 수량: **100개**
- 동시 요청 사용자: **1,000명**
- DB 레벨에서 단순 `UPDATE`만으로는 Race Condition 발생 → 초과 발급 위험

### 🔒 해결 전략: Redis Distributed Lock

#### 📌 Lock Key 설계
```
lock:coupon:{couponId}
```

#### 📌 처리 흐름
```
[Request]
    │
    ▼
SETNX lock:coupon:{couponId} {UUID} PX 3000
    │
    ├── 성공 → 쿠폰 발급 진행
    │           └── 발급 완료 후 Lua Script로 안전하게 Unlock
    │
    └── 실패 → Backoff 후 재시도 (50ms ~ 100ms)
               └── 최대 재시도 횟수 초과 시 예외 반환
```

#### 📌 Unlock — Lua Script (원자성 보장)
```lua
if redis.call("GET", KEYS[1]) == ARGV[1] then
    return redis.call("DEL", KEYS[1])
else
    return 0
end
```
> ⚠️ UUID로 Lock 소유자를 검증하여 타 스레드의 Lock 해제 방지

#### 📌 실패 전략
| 전략 | 설정 |
|---|---|
| Retry 방식 | Backoff (지수 백오프 방식 재시도) |
| Delay | 50ms ~ 100ms 랜덤 대기 |
| TTL | 3,000ms (3초) 후 자동 만료 |

---

## 8️⃣ 🧪 동시성 테스트 전략

### 테스트 시나리오
| 케이스 | 예상 결과 |
|---|---|
| ❌ Lock 미적용 | 100개 초과 발급 발생 (Race Condition) |
| ✅ Lock 적용 | 정확히 100개만 발급 |

### 구현 방식
```java
// 동시성 테스트 핵심 구조
int threadCount = 1000;
ExecutorService executorService = Executors.newFixedThreadPool(32);
CountDownLatch latch = new CountDownLatch(threadCount);

for (int i = 0; i < threadCount; i++) {
    final long userId = i;
    executorService.submit(() -> {
        try {
            couponService.issue(couponId, userId);
        } finally {
            latch.countDown();
        }
    });
}
latch.await();

// 검증: 발급된 쿠폰 수 == 100
assertThat(couponIssueRepository.count()).isEqualTo(100);
```

---

## 9️⃣ 🔍 캐싱 설계

### 📌 캐싱 전략: Cache Aside (Lazy Loading)
```
[Request]
    │
    ▼
Cache 조회
    │
    ├── Hit  → Cache 데이터 반환 (DB 조회 없음) ✅
    │
    └── Miss → DB 조회 → Cache 저장 → 데이터 반환
```

### 📌 적용 API
- `GET /api/v2/products/search` (v2 전용)

### 📌 Caffeine 설정
```java
@Bean
public CacheManager cacheManager() {
    CaffeineCacheManager manager = new CaffeineCacheManager("productSearch");
    manager.setCaffeine(Caffeine.newBuilder()
        .maximumSize(1000)
        .expireAfterWrite(5, TimeUnit.MINUTES)
        .recordStats()   // 캐시 히트율 모니터링
    );
    return manager;
}
```

| 설정 항목 | 값 |
|---|---|
| maximumSize | 1,000건 |
| expireAfterWrite | 5분 |

### 📌 캐시 Key 구조
```
productSearch::{keyword}:{page}
```

### 📌 적용 이유
| 이유 | 설명 |
|---|---|
| 높은 검색 빈도 | 반복적인 동일 키워드 검색 요청 다수 |
| DB 부하 감소 | `LIKE %keyword%` 패턴은 인덱스 미활용 → 슬로우 쿼리 위험 |
| 응답 속도 개선 | 캐시 히트 시 DB 쿼리 없이 즉시 응답 |

---

## 🔟 📊 인기 검색어 설계

### 📌 Redis ZSet 활용

**저장 (검색 발생 시)**
```
ZINCRBY search:popular 1 {keyword}
```

**조회 (TOP 10 반환)**
```
ZREVRANGE search:popular 0 9 WITHSCORES
```

### 📌 고려사항
| 항목 | 결정 사항 |
|---|---|
| 중복 검색 제한 | 동일 사용자 짧은 시간 내 중복 카운팅 방지 여부 (TBD) |
| 집계 기간 | 실시간 누적 방식 (일별 초기화는 Scheduler로 추후 적용) |
| 검색어 정규화 | 공백 제거, 대소문자 통일 전처리 |

---

## 1️⃣1️⃣ 🏗️ 시스템 아키텍처

```
┌──────────────────────────────────────────────────────────┐
│                        Client                            │
└───────────────────────────┬──────────────────────────────┘
                            │ HTTP Request
┌───────────────────────────▼──────────────────────────────┐
│                    Controller Layer                       │
│     ProductController  CouponController  OrderController  │
└───────────────────────────┬──────────────────────────────┘
                            │
           ┌────────────────┴─────────────────┐
           │                                  │
┌──────────▼──────────┐            ┌──────────▼──────────┐
│  Caffeine Cache      │            │  Redis Lock Service │
│  (v2 검색 API)       │            │  (쿠폰 발급 Lock)    │
└──────────┬──────────┘            └──────────┬──────────┘
           │                                  │
┌──────────▼──────────────────────────────────▼──────────┐
│                    Service Layer                         │
└───────────────────────────┬─────────────────────────────┘
                            │
┌───────────────────────────▼─────────────────────────────┐
│              Repository Layer (Spring Data JPA)          │
└───────────────────────────┬─────────────────────────────┘
                            │
            ┌───────────────┴────────────────┐
            │                                │
┌───────────▼───────────┐        ┌───────────▼────────────┐
│      MySQL (DB)        │        │        Redis            │
│                        │        │  - Distributed Lock     │
│  - USER / PRODUCT      │        │    lock:coupon:{id}     │
│  - COUPON / ORDER      │        │  - 인기 검색어 ZSet      │
│  - EVENT               │        │    search:popular       │
└────────────────────────┘        └─────────────────────────┘
```

---

## 1️⃣2️⃣ 🧱 패키지 구조

```
com.droppick
 ├── domain
 │    ├── user
 │    │    ├── entity/User.java
 │    │    ├── repository/UserRepository.java
 │    │    ├── service/UserService.java
 │    │    └── dto/
 │    │
 │    ├── product
 │    │    ├── entity/Product.java
 │    │    ├── entity/ProductStatus.java        ← ENUM (UPCOMING, ON_SALE, SOLD_OUT)
 │    │    ├── repository/ProductRepository.java
 │    │    ├── service/ProductService.java
 │    │    └── dto/
 │    │
 │    ├── order
 │    │    ├── entity/Order.java
 │    │    ├── entity/OrderItem.java
 │    │    ├── repository/OrderRepository.java
 │    │    ├── service/OrderService.java
 │    │    └── dto/
 │    │
 │    ├── coupon
 │    │    ├── entity/Coupon.java
 │    │    ├── entity/CouponIssue.java
 │    │    ├── repository/CouponRepository.java
 │    │    ├── repository/CouponIssueRepository.java
 │    │    ├── service/CouponService.java
 │    │    └── dto/
 │    │
 │    └── event
 │         ├── entity/Event.java
 │         ├── repository/EventRepository.java
 │         └── service/EventService.java
 │
 ├── api
 │    └── controller
 │         └── SearchController.java           ← 인기 검색어 API
 │
 └── global
      ├── config
      │    ├── RedisConfig.java
      │    ├── CacheConfig.java               ← Caffeine 설정
      │    ├── SecurityConfig.java            ← JWT 필터 등록
      │    └── JpaConfig.java
      ├── redis
      │    ├── LockRedisRepository.java        ← SETNX / Lua Script DEL
      │    └── LockService.java               ← Lock 획득 / 해제 / Backoff
      ├── cache
      │    └── PopularSearchService.java       ← ZINCRBY / ZREVRANGE
      ├── security
      │    ├── JwtAuthenticationFilter.java
      │    └── JwtUtil.java
      └── exception
           ├── GlobalExceptionHandler.java
           ├── CustomException.java
           └── ErrorCode.java
```

---

## 1️⃣3️⃣ 🚀 브랜치 전략

```
main        ← 최종 배포 브랜치 (Direct Push 금지, PR 필수)
  └── dev   ← 개발 통합 브랜치
        ├── feat/product-search
        ├── feat/coupon-issue
        ├── feat/order-create
        ├── feat/popular-search
        ├── fix/coupon-lock-bug
        └── refactor/cache-key-naming
```

| 브랜치 접두어 | 용도 |
|---|---|
| `feat/*` | 새로운 기능 개발 |
| `fix/*` | 버그 수정 |
| `refactor/*` | 코드 구조 개선 (기능 변경 없음) |
| `test/*` | 테스트 코드 추가 |
| `chore/*` | 빌드/설정 파일 변경 |

---

## 1️⃣4️⃣ 🧨 트러블슈팅 예상 포인트

| 문제 상황 | 원인 | 해결 전략 |
|---|---|---|
| Redis Lock 중복 해제 | 다른 스레드가 타 스레드의 Lock 해제 | UUID 소유자 검증 + Lua Script 원자적 삭제 |
| 캐시 갱신 문제 | 상품 정보 변경 후 구 데이터 반환 | TTL 5분 설정 + `@CacheEvict`로 강제 무효화 |
| 검색 성능 저하 | `LIKE %keyword%` 앞 `%` → 인덱스 풀스캔 | DTO Projection 최적화 + Full-Text Index 검토 |
| 동시성 테스트 실패 | 스레드 실행 순서 불일치 | `CountDownLatch`로 동시 시작 보장, `await()` 후 검증 |
| 쿠폰 초과 발급 | DB `issued_quantity` 갱신 Race Condition | Redis Lock으로 임계구역 직렬화 처리 |
| Windows 로컬 MySQL 충돌 | 호스트 PC에 이미 3306 포트로 MySQL이 실행 중이어서 Docker DB 접근 불가 | Docker Compose 포트 매핑을 `13306:3306`으로 변경하여 충돌 회피 |
| MySQL 인증 플러그인 에러 | MySQL 8.x 기본 인증과 JDBC 호환성 문제 (`BadAuthenticationPlugin`) | Docker Compose 커맨드에 `--default-authentication-plugin=mysql_native_password` 옵션 강제 적용 |

---

## 1️⃣5️⃣ 🔧 기술 스택

| 분류 | 기술 |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.x |
| Build Tool | Gradle |
| Database | MySQL 8.x |
| Local Cache | Caffeine |
| Distributed | Redis (Lock, ZSet) |
| ORM | Spring Data JPA (Hibernate) |
| 인증 | Spring Security + JWT |
| 테스트 | JUnit 5, Mockito |
| 인프라 | Docker, Docker Compose |

---

## 1️⃣6️⃣ 📐 ADR (Architecture Decision Records)

### ADR-001: Redis Lock 방식 선택
- **결정**: SETNX + TTL + Lua Script 방식 (Lettuce 기반)
- **이유**: Redisson보다 의존성 경량화, 직접 구현으로 학습 목적 부합
- **대안**: DB 비관적 락 → 트래픽 급증 시 DB 병목 위험으로 제외

### ADR-002: 로컬 캐시 선택
- **결정**: Caffeine Local Cache (검색 API v2 적용)
- **이유**: 단일 인스턴스 환경에서 Redis보다 낮은 지연, 구현 단순
- **대안**: Redis Cache → 분산 환경 확장 시 전환 고려

### ADR-003: 인기 검색어 집계 방식
- **결정**: Redis ZSet (`ZINCRBY`) 실시간 누적
- **이유**: O(log N) 정렬, 추가 쿼리 없이 TOP N 즉시 반환
- **대안**: MySQL 집계 쿼리 → 검색 빈도 증가 시 DB 부하 과다

---

*Last Updated: 2026-05-06*
*Team: DropPick Backend*
