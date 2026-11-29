package com.ts.authservice.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RevokedTokenValidator implements OAuth2TokenValidator<Jwt> {

    private static final String TOKEN_KEY_PREFIX = "revoked:token:";
    private static final String USER_KEY_PREFIX = "revoked:user:";

    private static final OAuth2Error TOKEN_REVOKED_ERROR =
            new OAuth2Error("invalid_token", "Token has been revoked", null);

    private final StringRedisTemplate redisTemplate;

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        String jti = jwt.getId();
        String userId = jwt.getSubject();

        if (jti == null || userId == null) {
            return OAuth2TokenValidatorResult.failure(TOKEN_REVOKED_ERROR);
        }

        String tokenKey = TOKEN_KEY_PREFIX + jti;
        String userKey = USER_KEY_PREFIX + userId;

        try {
            List<String> values = redisTemplate.opsForValue().multiGet(List.of(tokenKey, userKey));
            if (values == null || values.size() < 2) {
                return OAuth2TokenValidatorResult.success();
            }

            // 1. Single-token revocation check
            if (values.get(0) != null) {
                return OAuth2TokenValidatorResult.failure(TOKEN_REVOKED_ERROR);
            }

            // 2. User-wide revocation check (iat <= revokedAt)
            String revokedAtRaw = values.get(1);
            if (revokedAtRaw != null) {
                long revokedAtEpoch = Long.parseLong(revokedAtRaw);
                Instant issuedAt = jwt.getIssuedAt();
                if (issuedAt == null || issuedAt.getEpochSecond() <= revokedAtEpoch) {
                    return OAuth2TokenValidatorResult.failure(TOKEN_REVOKED_ERROR);
                }
            }
        } catch (Exception ex) {
            // Fail-open: short-lived JWTs remain valid if Redis is temporarily unreachable
            log.warn("Redis unavailable during token revocation check (failing open): {}", ex.getMessage());
        }

        return OAuth2TokenValidatorResult.success();
    }
}