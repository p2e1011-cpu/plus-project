package com.droppick.global.cache;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PopularSearchService {

    private final RedisTemplate<String, String> redisTemplate;

    private static final String POPULAR_KEY = "search:popular";
    private static final int TOP_N = 10;

    /**
     * 검색어 카운트 증가 (ZINCRBY)
     */
    public void incrementSearchCount(String keyword) {
        redisTemplate.opsForZSet().incrementScore(POPULAR_KEY, keyword, 1);
    }

    /**
     * 인기 검색어 TOP 10 조회 (ZREVRANGE)
     */
    public List<String> getPopularKeywords() {
        Set<String> keywords = redisTemplate.opsForZSet()
                .reverseRange(POPULAR_KEY, 0, TOP_N - 1);
        if (keywords == null) return List.of();
        return List.copyOf(keywords);
    }
}
