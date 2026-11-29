package com.ts.authservice.security;

import com.ts.authservice.exception.RateLimitedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoginLockoutService {

    private static final String KEY_PREFIX = "login:failures:";
    private static final int MAX_ATTEMPTS = 5;
    private static final Duration LOCKOUT_TTL = Duration.ofSeconds(900);

    private final StringRedisTemplate redisTemplate;

    public void checkNotLocked(String normalizedEmail) {
        String key = KEY_PREFIX + normalizedEmail;
        try {
            String rawCount = redisTemplate.opsForValue().get(key);
            if (rawCount == null) {
                return;
            }
            long failures = Long.parseLong(rawCount);
            if (failures >= MAX_ATTEMPTS) {
                Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
                long retryAfter = (ttl != null && ttl > 0) ? ttl : LOCKOUT_TTL.toSeconds();
                throw new RateLimitedException(retryAfter);
            }
        } catch (RateLimitedException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Redis unavailable during login lockout check (failing open): {}", ex.getMessage());
        }
    }

    public void recordFailure(String normalizedEmail) {
        String key = KEY_PREFIX + normalizedEmail;
        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, LOCKOUT_TTL);
            }
        } catch (Exception ex) {
            log.warn("Failed to record login failure in Redis: {}", ex.getMessage());
        }
    }

    public void clearFailures(String normalizedEmail) {
        String key = KEY_PREFIX + normalizedEmail;
        try {
            redisTemplate.delete(key);
        } catch (Exception ex) {
            log.warn("Failed to clear login failures in Redis: {}", ex.getMessage());
        }
    }
}