package com.ts.authservice.service.impl;

import com.ts.authservice.dto.request.RegisterRequest;
import com.ts.authservice.dto.request.ResendVerificationRequest;
import com.ts.authservice.dto.request.VerifyEmailRequest;
import com.ts.authservice.dto.response.MessageResponse;
import com.ts.authservice.entity.Role;
import com.ts.authservice.entity.TokenPurpose;
import com.ts.authservice.entity.User;
import com.ts.authservice.entity.UserStatus;
import com.ts.authservice.entity.VerificationToken;
import com.ts.authservice.exception.EmailAlreadyRegisteredException;
import com.ts.authservice.exception.InvalidOrExpiredTokenException;
import com.ts.authservice.exception.RateLimitedException;
import com.ts.authservice.outbox.OutboxWriter;
import com.ts.authservice.repository.UserRepository;
import com.ts.authservice.repository.VerificationTokenRepository;
import com.ts.authservice.service.AuthService;
import com.ts.authservice.util.SecureTokenGenerator;
import com.ts.authservice.util.TokenHasher;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final Duration VERIFICATION_TOKEN_TTL = Duration.ofHours(24);
    private static final int RESEND_COOLDOWN_MINUTES = 1;
    private static final int RESEND_DAILY_LIMIT = 5;
    private static final String RESEND_GENERIC_MESSAGE =
            "If an unverified account exists for that email, a verification link has been sent.";

    private final UserRepository userRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureTokenGenerator secureTokenGenerator;
    private final TokenHasher tokenHasher;
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    @Override
    @Transactional
    public MessageResponse register(RegisterRequest request) {
        String email = request.email().trim();
        String name = request.name().trim();
        String encodedPassword = passwordEncoder.encode(request.password());

        User user = userRepository.findByEmailLower(email)
                .map(existing -> {
                    if (existing.isEmailVerified()) {
                        throw new EmailAlreadyRegisteredException();
                    }
                    existing.setName(name);
                    existing.setPasswordHash(encodedPassword);
                    return existing;
                })
                .orElseGet(() -> {
                    User newUser = new User();
                    newUser.setName(name);
                    newUser.setEmail(email);
                    newUser.setPasswordHash(encodedPassword);
                    newUser.setRole(Role.USER);
                    newUser.setStatus(UserStatus.ACTIVE);
                    return newUser;
                });

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new EmailAlreadyRegisteredException();
        }

        issueVerificationToken(user);

        return new MessageResponse("Registration successful. Please check your email to verify your account.");
    }

    @Override
    @Transactional
    public MessageResponse verifyEmail(VerifyEmailRequest request) {
        String tokenHash = tokenHasher.hash(request.token().trim());
        VerificationToken token = verificationTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(InvalidOrExpiredTokenException::new);

        if (token.getPurpose() != TokenPurpose.EMAIL_VERIFICATION) {
            throw new InvalidOrExpiredTokenException();
        }

        Instant now = clock.instant();
        int updated = verificationTokenRepository.markUsedIfActive(token.getId(), now);
        if (updated == 0) {
            throw new InvalidOrExpiredTokenException();
        }

        User user = token.getUser();
        if (!user.isEmailVerified()) {
            user.setEmailVerifiedAt(now);
            userRepository.save(user);
        }

        return new MessageResponse("Email verified successfully. You can now log in.");
    }

    @Override
    @Transactional
    public MessageResponse resendVerification(ResendVerificationRequest request) {
        Optional<User> userOpt = userRepository.findByEmailLower(request.email().trim());
        if (userOpt.isEmpty() || userOpt.get().isEmailVerified()) {
            return new MessageResponse(RESEND_GENERIC_MESSAGE);
        }

        User user = userOpt.get();
        Instant now = clock.instant();

        long recentCount = verificationTokenRepository.countByUserIdAndPurposeAndCreatedAtAfter(
                user.getId(),
                TokenPurpose.EMAIL_VERIFICATION,
                now.minus(Duration.ofMinutes(RESEND_COOLDOWN_MINUTES))
        );
        if (recentCount >= 1) {
            throw new RateLimitedException();
        }

        long dailyCount = verificationTokenRepository.countByUserIdAndPurposeAndCreatedAtAfter(
                user.getId(),
                TokenPurpose.EMAIL_VERIFICATION,
                now.minus(Duration.ofHours(24))
        );
        if (dailyCount >= RESEND_DAILY_LIMIT) {
            throw new RateLimitedException();
        }

        issueVerificationToken(user);

        return new MessageResponse(RESEND_GENERIC_MESSAGE);
    }

    private void issueVerificationToken(User user) {
        Instant now = clock.instant();
        verificationTokenRepository.invalidateActiveTokens(
                user.getId(),
                TokenPurpose.EMAIL_VERIFICATION,
                now
        );

        String rawToken = secureTokenGenerator.generate();
        String tokenHash = tokenHasher.hash(rawToken);

        VerificationToken token = new VerificationToken();
        token.setUser(user);
        token.setTokenHash(tokenHash);
        token.setPurpose(TokenPurpose.EMAIL_VERIFICATION);
        token.setExpiresAt(now.plus(VERIFICATION_TOKEN_TTL));
        token.setCreatedAt(now);
        verificationTokenRepository.save(token);

        outboxWriter.writeVerificationRequested(user, rawToken);
    }
}