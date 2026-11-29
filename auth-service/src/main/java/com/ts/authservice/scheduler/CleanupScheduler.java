package com.ts.authservice.scheduler;

import com.ts.authservice.repository.RefreshTokenRepository;
import com.ts.authservice.repository.UserRepository;
import com.ts.authservice.repository.VerificationTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import com.ts.authservice.repository.OutboxEventRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class CleanupScheduler {

    private static final Duration UNVERIFIED_USER_RETENTION = Duration.ofDays(7);
    private static final Duration REFRESH_TOKEN_RETENTION = Duration.ofDays(30);
    private static final Duration VERIFICATION_TOKEN_RETENTION = Duration.ofDays(7);
    private static final Duration PUBLISHED_OUTBOX_RETENTION = Duration.ofDays(1);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final Clock clock;

    @Scheduled(cron = "0 0 2 * * *", zone = "UTC")
    @SchedulerLock(name = "cleanupUnverifiedUsers", lockAtLeastFor = "PT1M", lockAtMostFor = "PT10M")
    @Transactional
    public void cleanupUnverifiedUsers() {
        Instant cutoff = clock.instant().minus(UNVERIFIED_USER_RETENTION);
        int deleted = userRepository.deleteUnverifiedBefore(cutoff);
        log.info("Cleanup job [cleanupUnverifiedUsers]: deleted {} unverified users created before {}", deleted, cutoff);
    }

    @Scheduled(cron = "0 15 2 * * *", zone = "UTC")
    @SchedulerLock(name = "cleanupExpiredRefreshTokens", lockAtLeastFor = "PT1M", lockAtMostFor = "PT10M")
    @Transactional
    public void cleanupExpiredRefreshTokens() {
        Instant cutoff = clock.instant().minus(REFRESH_TOKEN_RETENTION);
        int deleted = refreshTokenRepository.deleteExpiredBefore(cutoff);
        log.info("Cleanup job [cleanupExpiredRefreshTokens]: deleted {} refresh tokens expired before {}", deleted, cutoff);
    }

    @Scheduled(cron = "0 30 2 * * *", zone = "UTC")
    @SchedulerLock(name = "cleanupExpiredVerificationTokens", lockAtLeastFor = "PT1M", lockAtMostFor = "PT10M")
    @Transactional
    public void cleanupExpiredVerificationTokens() {
        Instant cutoff = clock.instant().minus(VERIFICATION_TOKEN_RETENTION);
        int deleted = verificationTokenRepository.deleteExpiredBefore(cutoff);
        log.info("Cleanup job [cleanupExpiredVerificationTokens]: deleted {} verification tokens expired before {}", deleted, cutoff);
    }

    @Scheduled(cron = "0 45 2 * * *", zone = "UTC")
    @SchedulerLock(name = "cleanupPublishedOutboxEvents", lockAtLeastFor = "PT1M", lockAtMostFor = "PT10M")
    @Transactional
    public void cleanupPublishedOutboxEvents() {
        Instant cutoff = clock.instant().minus(PUBLISHED_OUTBOX_RETENTION);
        int deleted = outboxEventRepository.deletePublishedBefore(cutoff);
        log.info("Cleanup job [cleanupPublishedOutboxEvents]: deleted {} published outbox events before {}", deleted, cutoff);
    }
}