package com.droppick.domain.coupon.repository;

import com.droppick.domain.coupon.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    // Redis Lock 사용하므로 일반 조회 사용
    Optional<Coupon> findById(Long id);
}
