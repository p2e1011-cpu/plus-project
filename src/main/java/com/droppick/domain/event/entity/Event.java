package com.droppick.domain.event.entity;

import com.droppick.domain.coupon.entity.Coupon;
import com.droppick.domain.product.entity.Product;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coupon_id", nullable = false)
    private Coupon coupon;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private int maxQuantity;

    @Builder
    public Event(Product product, Coupon coupon, LocalDateTime startTime, int maxQuantity) {
        this.product = product;
        this.coupon = coupon;
        this.startTime = startTime;
        this.maxQuantity = maxQuantity;
    }
}
