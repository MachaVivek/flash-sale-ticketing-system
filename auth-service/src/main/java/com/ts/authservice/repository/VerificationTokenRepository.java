package com.ts.authservice.repository;

import com.ts.authservice.entity.TokenPurpose;
import com.ts.authservice.entity.VerificationToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, UUID> {

    Optional<VerificationToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("""
            update VerificationToken vt
            set vt.usedAt = :now
            where vt.user.id = :userId
              and vt.purpose = :purpose
              and vt.usedAt is null
            """)
    int invalidateActiveTokens(
            @Param("userId") UUID userId,
            @Param("purpose") TokenPurpose purpose,
            @Param("now") Instant now
    );

    @Modifying
    @Query("""
            update VerificationToken vt
            set vt.usedAt = :now
            where vt.id = :id
              and vt.usedAt is null
              and vt.expiresAt > :now
            """)
    int markUsedIfActive(@Param("id") UUID id, @Param("now") Instant now);

    long countByUserIdAndPurposeAndCreatedAtAfter(UUID userId, TokenPurpose purpose, Instant after);

    @Modifying
    @Query("delete from VerificationToken vt where vt.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}