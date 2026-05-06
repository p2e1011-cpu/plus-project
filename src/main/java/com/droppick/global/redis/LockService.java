package com.droppick.global.redis;

import com.droppick.global.exception.CustomException;
import com.droppick.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class LockService {

    private final LockRedisRepository lockRedisRepository;

    private static final Duration LOCK_TTL = Duration.ofSeconds(3);
    private static final int MAX_RETRY = 10;
    private static final long MIN_DELAY_MS = 50;
    private static final long MAX_DELAY_MS = 100;

    /**
     * Redis Lock을 획득하고 작업 실행 후 해제
     * @param lockKey  Lock 키
     * @param supplier 실행할 작업
     */
    public <T> T executeWithLock(String lockKey, Supplier<T> supplier) {
        String lockValue = UUID.randomUUID().toString();

        try {
            acquireLock(lockKey, lockValue);
            return supplier.get();
        } finally {
            releaseLock(lockKey, lockValue);
        }
    }

    private void acquireLock(String lockKey, String lockValue) {
        for (int attempt = 0; attempt < MAX_RETRY; attempt++) {
            if (lockRedisRepository.lock(lockKey, lockValue, LOCK_TTL)) {
                log.debug("Lock 획득 성공: key={}, attempt={}", lockKey, attempt + 1);
                return;
            }
            log.debug("Lock 획득 실패, 재시도: key={}, attempt={}", lockKey, attempt + 1);
            sleep();
        }
        throw new CustomException(ErrorCode.COUPON_LOCK_FAILED);
    }

    private void releaseLock(String lockKey, String lockValue) {
        boolean released = lockRedisRepository.unlock(lockKey, lockValue);
        if (released) {
            log.debug("Lock 해제 성공: key={}", lockKey);
        } else {
            log.warn("Lock 해제 실패 (TTL 만료 또는 소유자 불일치): key={}", lockKey);
        }
    }

    private void sleep() {
        try {
            long delay = MIN_DELAY_MS + (long) (Math.random() * (MAX_DELAY_MS - MIN_DELAY_MS));
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
