package com.droppick.global.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class LockRedisRepository {

    private final RedisTemplate<String, String> redisTemplate;

    private static final String UNLOCK_SCRIPT =
            "if redis.call('GET', KEYS[1]) == ARGV[1] then " +
            "    return redis.call('DEL', KEYS[1]) " +
            "else " +
            "    return 0 " +
            "end";

    /**
     * SETNX 방식 Lock 획득
     * @param key   Lock 키 (예: lock:coupon:1)
     * @param value Lock 소유자 식별값 (UUID)
     * @param ttl   Lock 유지 시간
     */
    public boolean lock(String key, String value, Duration ttl) {
        Boolean result = redisTemplate.opsForValue()
                .setIfAbsent(key, value, ttl);
        return Boolean.TRUE.equals(result);
    }

    /**
     * Lua Script 기반 안전한 Unlock (소유자 검증)
     */
    public boolean unlock(String key, String value) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>(UNLOCK_SCRIPT, Long.class);
        Long result = redisTemplate.execute(script, List.of(key), value);
        return Long.valueOf(1L).equals(result);
    }
}
