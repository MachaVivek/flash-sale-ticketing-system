package com.ts.authservice.service;

import com.ts.authservice.dto.request.LoginRequest;
import com.ts.authservice.dto.request.RegisterRequest;
import com.ts.authservice.dto.request.ResendVerificationRequest;
import com.ts.authservice.dto.request.VerifyEmailRequest;
import com.ts.authservice.dto.response.AuthTokensResult;
import com.ts.authservice.dto.response.MessageResponse;

import java.time.Instant;
import java.util.UUID;

public interface AuthService {
    MessageResponse register(RegisterRequest request);

    MessageResponse verifyEmail(VerifyEmailRequest request);

    MessageResponse resendVerification(ResendVerificationRequest request);

    AuthTokensResult login(LoginRequest request);

    AuthTokensResult refresh(String rawRefreshToken);

    void logout(UUID userId, String jti, Instant accessTokenExpiresAt, String rawRefreshToken);

    void logoutAll(UUID userId);
}