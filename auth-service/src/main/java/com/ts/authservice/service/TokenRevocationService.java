package com.ts.authservice.service;

import java.util.UUID;

public interface TokenRevocationService {

    void revokeAllForUser(UUID userId);
}