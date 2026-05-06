package com.droppick.api.controller;

import com.droppick.global.cache.PopularSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
public class SearchController {

    private final PopularSearchService popularSearchService;

    /**
     * 인기 검색어 TOP 10 조회
     * GET /api/v1/search/popular
     */
    @GetMapping("/popular")
    public ResponseEntity<Map<String, List<String>>> getPopularKeywords() {
        List<String> keywords = popularSearchService.getPopularKeywords();
        return ResponseEntity.ok(Map.of("data", keywords));
    }
}
