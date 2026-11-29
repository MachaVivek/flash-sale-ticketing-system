package com.ts.authservice.service;

import java.time.Instant;
import java.util.UUID;

public interface TokenRevocationService {

    void revokeAccessToken(String jti, Instant expiresAt);

    void revokeAllForUser(UUID userId);
}