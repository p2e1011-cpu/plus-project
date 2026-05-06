package com.droppick.domain.order.service;

import com.droppick.domain.coupon.entity.Coupon;
import com.droppick.domain.coupon.entity.CouponIssue;
import com.droppick.domain.coupon.repository.CouponIssueRepository;
import com.droppick.domain.order.dto.OrderCreateRequest;
import com.droppick.domain.order.dto.OrderResponse;
import com.droppick.domain.order.entity.Order;
import com.droppick.domain.order.entity.OrderItem;
import com.droppick.domain.order.repository.OrderRepository;
import com.droppick.domain.product.entity.Product;
import com.droppick.domain.product.entity.ProductStatus;
import com.droppick.domain.product.repository.ProductRepository;
import com.droppick.domain.user.entity.User;
import com.droppick.domain.user.repository.UserRepository;
import com.droppick.global.exception.CustomException;
import com.droppick.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CouponIssueRepository couponIssueRepository;

    /**
     * 주문 생성 (쿠폰 적용 포함)
     */
    @Transactional
    public OrderResponse createOrder(Long userId, OrderCreateRequest request) {
        // 1. 사용자 조회
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        // 2. 상품 조회 및 상태 확인
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new CustomException(ErrorCode.PRODUCT_NOT_FOUND));

        if (product.getStatus() != ProductStatus.ON_SALE) {
            throw new CustomException(ErrorCode.PRODUCT_NOT_ON_SALE);
        }

        // 3. 재고 차감
        product.decreaseStock(request.quantity());

        // 4. 총 금액 계산 (쿠폰 적용)
        int basePrice = product.getPrice() * request.quantity();
        int discount = 0;

        if (request.couponIssueId() != null) {
            CouponIssue couponIssue = couponIssueRepository.findById(request.couponIssueId())
                    .orElseThrow(() -> new CustomException(ErrorCode.COUPON_ISSUE_NOT_FOUND));

            // 본인 쿠폰 검증
            if (!couponIssue.getUser().getId().equals(userId)) {
                throw new CustomException(ErrorCode.INVALID_INPUT);
            }

            Coupon coupon = couponIssue.getCoupon();
            discount = coupon.getDiscountAmount();
        }

        int totalPrice = Math.max(0, basePrice - discount);

        // 5. 주문 생성
        Order order = Order.builder()
                .user(user)
                .totalPrice(totalPrice)
                .build();

        OrderItem orderItem = OrderItem.builder()
                .order(order)
                .product(product)
                .quantity(request.quantity())
                .price(product.getPrice())
                .build();

        order.addOrderItem(orderItem);
        orderRepository.save(order);

        return OrderResponse.from(order);
    }
}
