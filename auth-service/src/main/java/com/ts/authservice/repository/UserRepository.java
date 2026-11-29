package com.ts.authservice.repository;

import com.ts.authservice.entity.Role;
import com.ts.authservice.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    @Query("select u from User u where lower(u.email) = lower(:email)")
    Optional<User> findByEmailLower(@Param("email") String email);

    boolean existsByRole(Role role);

    @Modifying
    @Query("delete from User u where u.emailVerifiedAt is null and u.createdAt < :cutoff")
    int deleteUnverifiedBefore(@Param("cutoff") Instant cutoff);
}