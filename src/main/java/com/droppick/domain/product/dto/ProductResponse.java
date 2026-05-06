package com.droppick.domain.product.dto;

import com.droppick.domain.product.entity.Product;
import com.droppick.domain.product.entity.ProductStatus;

import java.time.LocalDateTime;

public record ProductResponse(
        Long id,
        String name,
        String description,
        int price,
        int stock,
        ProductStatus status,
        LocalDateTime startTime
) {
    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getStatus(),
                product.getStartTime()
        );
    }
}
