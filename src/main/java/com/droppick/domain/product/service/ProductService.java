package com.droppick.domain.product.service;

import com.droppick.domain.product.dto.ProductResponse;
import com.droppick.domain.product.entity.Product;
import com.droppick.domain.product.entity.ProductStatus;
import com.droppick.domain.product.repository.ProductRepository;
import com.droppick.global.cache.PopularSearchService;
import com.droppick.global.exception.CustomException;
import com.droppick.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final PopularSearchService popularSearchService;

    // ─────────────────────────────────────────────────────────
    // v1: 캐시 없음 (DB 직접 조회)
    // ─────────────────────────────────────────────────────────
    public Page<ProductResponse> searchV1(String keyword, int page, int size) {
        popularSearchService.incrementSearchCount(keyword);
        return productRepository
                .findByNameContainingIgnoreCase(keyword, PageRequest.of(page, size))
                .map(ProductResponse::from);
    }

    // ─────────────────────────────────────────────────────────
    // v2: Caffeine Cache 적용 (@Cacheable)
    // ─────────────────────────────────────────────────────────
    @Cacheable(value = "productSearch", key = "#keyword + ':' + #page")
    public Page<ProductResponse> searchV2(String keyword, int page, int size) {
        popularSearchService.incrementSearchCount(keyword);
        return productRepository
                .findByNameContainingIgnoreCase(keyword, PageRequest.of(page, size))
                .map(ProductResponse::from);
    }

    // ─────────────────────────────────────────────────────────
    // 상품 상세 조회
    // ─────────────────────────────────────────────────────────
    public ProductResponse getProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new CustomException(ErrorCode.PRODUCT_NOT_FOUND));
        return ProductResponse.from(product);
    }

    // ─────────────────────────────────────────────────────────
    // 상태별 상품 목록 조회
    // ─────────────────────────────────────────────────────────
    public List<ProductResponse> getProductsByStatus(ProductStatus status) {
        return productRepository.findAllByStatus(status)
                .stream()
                .map(ProductResponse::from)
                .toList();
    }
}
