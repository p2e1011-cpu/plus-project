package com.droppick.domain.product.repository;

import com.droppick.domain.product.entity.Product;
import com.droppick.domain.product.entity.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // v1/v2 검색 (LIKE 기반)
    Page<Product> findByNameContainingIgnoreCase(String keyword, Pageable pageable);

    // 상태별 상품 목록
    List<Product> findAllByStatus(ProductStatus status);
}
