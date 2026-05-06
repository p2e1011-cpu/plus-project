package com.droppick.domain.coupon.service;

import com.droppick.domain.coupon.dto.CouponIssueResponse;
import com.droppick.domain.coupon.entity.Coupon;
import com.droppick.domain.coupon.entity.CouponIssue;
import com.droppick.domain.coupon.repository.CouponIssueRepository;
import com.droppick.domain.coupon.repository.CouponRepository;
import com.droppick.domain.user.entity.User;
import com.droppick.domain.user.repository.UserRepository;
import com.droppick.global.exception.CustomException;
import com.droppick.global.exception.ErrorCode;
import com.droppick.global.redis.LockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;
    private final CouponIssueRepository couponIssueRepository;
    private final UserRepository userRepository;
    private final LockService lockService;

    private static final String LOCK_KEY_PREFIX = "lock:coupon:";

    /**
     * 선착순 쿠폰 발급 (Redis Lock 적용)
     */
    @Transactional
    public CouponIssueResponse issueCoupon(Long couponId, Long userId) {
        String lockKey = LOCK_KEY_PREFIX + couponId;

        return lockService.executeWithLock(lockKey, () -> {
            // 1. 사용자 조회
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

            // 2. 쿠폰 조회
            Coupon coupon = couponRepository.findById(couponId)
                    .orElseThrow(() -> new CustomException(ErrorCode.COUPON_NOT_FOUND));

            // 3. 중복 발급 확인
            if (couponIssueRepository.existsByUserIdAndCouponId(userId, couponId)) {
                throw new CustomException(ErrorCode.COUPON_ALREADY_ISSUED);
            }

            // 4. 수량 확인
            if (coupon.isExhausted()) {
                throw new CustomException(ErrorCode.COUPON_EXHAUSTED);
            }

            // 5. 쿠폰 발급 처리
            coupon.issue();
            CouponIssue couponIssue = CouponIssue.builder()
                    .user(user)
                    .coupon(coupon)
                    .build();

            couponIssueRepository.save(couponIssue);
            log.info("쿠폰 발급 완료 - userId: {}, couponId: {}", userId, couponId);

            return CouponIssueResponse.from(couponIssue);
        });
    }
}
