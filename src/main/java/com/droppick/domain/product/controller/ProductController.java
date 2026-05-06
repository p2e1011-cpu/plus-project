package com.droppick.domain.product.controller;

import com.droppick.domain.product.dto.ProductResponse;
import com.droppick.domain.product.entity.ProductStatus;
import com.droppick.domain.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    // ─────────────────────────────────────────────────────────
    // v1 검색 (캐시 없음)
    // GET /api/v1/products/search?keyword=xxx&page=0&size=10
    // ─────────────────────────────────────────────────────────
    @GetMapping("/api/v1/products/search")
    public ResponseEntity<Page<ProductResponse>> searchV1(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(productService.searchV1(keyword, page, size));
    }

    // ─────────────────────────────────────────────────────────
    // v2 검색 (Caffeine 캐시 적용)
    // GET /api/v2/products/search?keyword=xxx&page=0&size=10
    // ─────────────────────────────────────────────────────────
    @GetMapping("/api/v2/products/search")
    public ResponseEntity<Page<ProductResponse>> searchV2(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(productService.searchV2(keyword, page, size));
    }

    // ─────────────────────────────────────────────────────────
    // 상품 상세 조회
    // GET /api/v1/products/{productId}
    // ─────────────────────────────────────────────────────────
    @GetMapping("/api/v1/products/{productId}")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable Long productId) {
        return ResponseEntity.ok(productService.getProduct(productId));
    }

    // ─────────────────────────────────────────────────────────
    // 상태별 상품 목록 조회
    // GET /api/v1/products?status=UPCOMING
    // ─────────────────────────────────────────────────────────
    @GetMapping("/api/v1/products")
    public ResponseEntity<List<ProductResponse>> getProductsByStatus(
            @RequestParam(required = false) ProductStatus status
    ) {
        return ResponseEntity.ok(productService.getProductsByStatus(status));
    }
}
