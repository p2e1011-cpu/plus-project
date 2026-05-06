package com.droppick.domain.coupon;

import com.droppick.domain.coupon.entity.Coupon;
import com.droppick.domain.coupon.entity.CouponIssue;
import com.droppick.domain.coupon.repository.CouponIssueRepository;
import com.droppick.domain.coupon.repository.CouponRepository;
import com.droppick.domain.coupon.service.CouponService;
import com.droppick.domain.user.entity.User;
import com.droppick.domain.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class CouponServiceConcurrencyTest {

    @Autowired
    private CouponService couponService;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private CouponIssueRepository couponIssueRepository;

    @Autowired
    private UserRepository userRepository;

    private static final int COUPON_QUANTITY = 100;
    private static final int THREAD_COUNT = 1000;

    private Long couponId;
    private List<Long> userIds;

    @BeforeEach
    void setUp() {
        couponIssueRepository.deleteAll();
        couponRepository.deleteAll();
        userRepository.deleteAll();

        // 쿠폰 생성
        Coupon coupon = Coupon.builder()
                .name("선착순 100개 쿠폰")
                .discountAmount(5000)
                .totalQuantity(COUPON_QUANTITY)
                .build();
        couponId = couponRepository.save(coupon).getId();

        // 1000명 사용자 생성
        userIds = new ArrayList<>();
        for (int i = 0; i < THREAD_COUNT; i++) {
            User user = User.builder()
                    .email("user" + i + "@test.com")
                    .password("password123")
                    .nickname("user" + i)
                    .build();
            userIds.add(userRepository.save(user).getId());
        }
    }

    @Test
    @DisplayName("✅ Redis Lock 적용 - 1000명 동시 요청 시 정확히 100개만 발급")
    void issueCoupon_withLock_shouldIssueExactly100() throws InterruptedException {
        // given
        ExecutorService executorService = Executors.newFixedThreadPool(32);
        CountDownLatch latch = new CountDownLatch(THREAD_COUNT);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        // when
        for (int i = 0; i < THREAD_COUNT; i++) {
            final Long userId = userIds.get(i);
            executorService.submit(() -> {
                try {
                    couponService.issueCoupon(couponId, userId);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executorService.shutdown();

        // then
        long issuedCount = couponIssueRepository.countByCouponId(couponId);

        System.out.println("======================================");
        System.out.println("총 요청: " + THREAD_COUNT);
        System.out.println("성공: " + successCount.get());
        System.out.println("실패: " + failCount.get());
        System.out.println("DB 발급 수량: " + issuedCount);
        System.out.println("======================================");

        assertThat(issuedCount).isEqualTo(COUPON_QUANTITY);
        assertThat(successCount.get()).isEqualTo(COUPON_QUANTITY);
    }
}
