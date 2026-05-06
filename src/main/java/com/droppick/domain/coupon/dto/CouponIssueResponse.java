package com.droppick.domain.coupon.dto;

import com.droppick.domain.coupon.entity.CouponIssue;

import java.time.LocalDateTime;

public record CouponIssueResponse(
        Long couponIssueId,
        Long couponId,
        String couponName,
        int discountAmount,
        LocalDateTime issuedAt
) {
    public static CouponIssueResponse from(CouponIssue issue) {
        return new CouponIssueResponse(
                issue.getId(),
                issue.getCoupon().getId(),
                issue.getCoupon().getName(),
                issue.getCoupon().getDiscountAmount(),
                issue.getCreatedAt()
        );
    }
}
