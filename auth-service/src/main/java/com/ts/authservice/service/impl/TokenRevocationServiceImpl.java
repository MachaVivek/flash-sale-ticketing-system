package com.ts.authservice.service.impl;

import com.ts.authservice.config.JwtProperties;
import com.ts.authservice.repository.RefreshTokenRepository;
import com.ts.authservice.service.TokenRevocationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenRevocationServiceImpl implements TokenRevocationService {

    private static final String TOKEN_KEY_PREFIX = "revoked:token:";
    private static final String USER_KEY_PREFIX = "revoked:user:";

    private final RefreshTokenRepository refreshTokenRepository;
    private final StringRedisTemplate redisTemplate;
    private final JwtProperties jwtProperties;
    private final Clock clock;

    @Override
    public void revokeAccessToken(String jti, Instant expiresAt) {
        if (jti == null || expiresAt == null) {
            return;
        }
        Duration remainingTtl = Duration.between(clock.instant(), expiresAt);
        if (remainingTtl.isNegative() || remainingTtl.isZero()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(TOKEN_KEY_PREFIX + jti, "1", remainingTtl);
        } catch (Exception ex) {
            log.warn("Failed to write revoked token {} to Redis: {}", jti, ex.getMessage());
        }
    }

    @Override
    @Transactional
    public void revokeAllForUser(UUID userId) {
        Instant now = clock.instant();
        refreshTokenRepository.revokeAllActiveByUserId(userId, now);

        try {
            redisTemplate.opsForValue().set(
                    USER_KEY_PREFIX + userId,
                    String.valueOf(now.getEpochSecond()),
                    jwtProperties.accessTokenTtl()
            );
        } catch (Exception ex) {
            log.warn("Failed to write user revocation timestamp for {} to Redis: {}", userId, ex.getMessage());
        }
    }
}