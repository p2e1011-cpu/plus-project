# 🛒 DropPick (드랍픽) - 한정 수량 선착순 커머스 플랫폼

DropPick은 한정 수량 상품을 정해진 시간에 선착순으로 구매하고, 관련 쿠폰을 발급받을 수 있는 **드랍형 커머스 백엔드 시스템**입니다. 
대규모 트래픽이 몰리는 상황에서 **데이터 정합성(동시성 제어)**을 보장하고, **캐싱(Caching)을 통한 조회 성능 최적화**를 핵심 목표로 개발되었습니다.

---

## 🛠 기술 스택
- **Language**: Java 17
- **Framework**: Spring Boot 3.3.6
- **Database**: MySQL 8.0, Spring Data JPA
- **NoSQL / Cache**: Redis 7.4 (Distributed Lock, ZSet), Caffeine (Local Cache)
- **Security**: Spring Security, JWT (JSON Web Token)
- **Infrastructure**: Docker, Docker Compose

---

## 🔥 핵심 기술 및 문제 해결

### 1. 동시성 제어 (Redis Distributed Lock)
선착순 쿠폰 발급 등 순간적으로 수많은 요청이 몰리는 환경에서 **Race Condition**으로 인한 초과 발급 문제를 방지하기 위해 분산 락을 도입했습니다.

- **적용 기술**: Redis `SETNX` + `TTL` + `Lua Script` (Lettuce)
- **적용 이유**: 
  - 비관적 락(Pessimistic Lock)은 DB 커넥션을 오래 점유하여 전체 시스템 장애를 유발할 수 있어 제외했습니다.
  - 외부 API, 메세징 처리 등 DB 외부 트랜잭션까지 포함한 전체 비즈니스 로직을 보호하기 위해 분산 락을 선택했습니다.
  - Redisson 라이브러리에 의존하지 않고, Spin Lock 방식의 재시도(Retry with Backoff) 로직을 직접 구현하여 락 획득/해제 메커니즘을 심도 있게 다뤘습니다.
- **성과**: 동시성 테스트(ExecutorService, CountDownLatch 활용)를 통해 1000명의 동시 요청 상황에서도 **정확히 100개의 쿠폰만 발급**됨을 검증했습니다.

### 2. 검색 성능 개선 (Caffeine Local Cache)
상품 검색 기능(`LIKE %keyword%`)은 인덱스를 타지 못해 DB 풀스캔을 유발하며, 인기 상품의 경우 동일한 검색 요청이 반복적으로 발생합니다. 이를 최적화하기 위해 캐싱을 도입했습니다.

- **적용 기술**: Caffeine Local Cache (`@Cacheable`)
- **적용 이유**: 현재 단일 서버 환경이며, 직렬화/역직렬화 및 네트워크 I/O 비용이 발생하는 Redis Cache보다 빠른 응답을 위해 In-memory Local Cache인 Caffeine을 선택했습니다.
- **구현 방식**: 
  - `v1` (캐시 미적용): 매 요청마다 DB 조회
  - `v2` (캐시 적용): `productSearch::keyword:page`를 Key로 사용하여 5분간 캐싱
  - 페이징 처리가 포함된 쿼리 결과를 캐싱하여 즉각적으로 반환

#### 📊 캐시 적용 전/후 성능 비교
| 비교 항목 | v1 API (캐시 미적용) | v2 API (캐시 적용) | 개선 효과 |
|---|---|---|---|
| **DB 접근 횟수** | 매 요청마다 DB I/O 발생 | 최초 1회 발생, 이후 0회 (5분간) | DB 부하 획기적 감소 |
| **응답 속도 (예상)** | DB Full-scan에 의존 (수백 ms) | Memory 직접 반환 (수 ms) | **응답 속도 극대화** |
| **동접자 처리** | 스레드 및 커넥션 풀 고갈 위험 | 캐시 히트를 통해 안정적 방어 | 안정성 대폭 상승 |

### 3. 인기 검색어 집계 (Redis ZSet)
실시간으로 트렌드를 파악할 수 있는 '인기 검색어 TOP 10' 기능을 구현했습니다.
- **적용 기술**: Redis `Sorted Set (ZSet)`
- **구현 방식**: 검색 API가 호출될 때마다 `ZINCRBY` 명령어로 해당 키워드의 점수를 1 증가시키고, `ZREVRANGE` 명령어로 가장 많이 검색된 상위 10개의 키워드를 O(log N)의 빠른 시간 복잡도로 조회합니다. DB 집계 쿼리를 제거하여 실시간 통계 성능을 최적화했습니다.

---

## 🏗 시스템 아키텍처 및 인프라
- **완전한 Docker화**: `docker-compose.yml`을 통해 애플리케이션 실행에 필요한 MySQL과 Redis 환경을 1 Click으로 세팅할 수 있도록 구성했습니다.
- **트러블슈팅**: Windows 로컬 환경의 기존 MySQL 포트(3306) 충돌 및 인증 플러그인 호환성(`BadAuthenticationPlugin`) 문제를 해결하기 위해, 포트 매핑을 `13306:3306`으로 격리하고 `--default-authentication-plugin=mysql_native_password` 옵션을 명시적으로 적용하여 인프라 안정성을 확보했습니다.

---

## 💻 API 및 도메인 기능
1. **Auth**: JWT 기반 회원가입/로그인 및 인증 인가 필터 체인 (Spring Security)
2. **Product**: 상태별 상품 리스트 조회 및 v1/v2 검색 API 지원
3. **Coupon / Event**: 선착순 이벤트 등록 및 Redis Lock 기반 안전한 쿠폰 발급
4. **Order**: 발급받은 쿠폰을 적용한 주문 결제 로직 처리 (진행 중)

---
*개발 프로세스 및 필수/도전 기능 가이드를 모두 준수하여 설계 및 구현된 프로젝트입니다.*
