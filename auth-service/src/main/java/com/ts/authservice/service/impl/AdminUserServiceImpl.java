package com.ts.authservice.service.impl;

import com.ts.authservice.dto.response.PageResponse;
import com.ts.authservice.dto.response.UserResponse;
import com.ts.authservice.entity.Role;
import com.ts.authservice.entity.User;
import com.ts.authservice.entity.UserStatus;
import com.ts.authservice.exception.InvalidStateException;
import com.ts.authservice.exception.NotFoundException;
import com.ts.authservice.mapper.UserMapper;
import com.ts.authservice.repository.UserRepository;
import com.ts.authservice.service.AdminUserService;
import com.ts.authservice.service.TokenRevocationService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final TokenRevocationService tokenRevocationService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(Role role, UserStatus status, String query, Pageable pageable) {
        Specification<User> spec = buildSpec(role, status, query);
        Page<UserResponse> page = userRepository.findAll(spec, pageable).map(userMapper::toResponse);
        return PageResponse.from(page);
    }

    @Override
    @Transactional
    public UserResponse updateStatus(UUID adminId, UUID targetUserId, UserStatus newStatus) {
        if (adminId.equals(targetUserId)) {
            throw new InvalidStateException("You cannot change your own status.");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("User not found."));

        user.setStatus(newStatus);
        User saved = userRepository.save(user);
        tokenRevocationService.revokeAllForUser(targetUserId);
        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public UserResponse updateRole(UUID adminId, UUID targetUserId, Role newRole) {
        if (adminId.equals(targetUserId)) {
            throw new InvalidStateException("You cannot change your own role.");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("User not found."));

        user.setRole(newRole);
        User saved = userRepository.save(user);
        tokenRevocationService.revokeAllForUser(targetUserId);
        return userMapper.toResponse(saved);
    }

    private Specification<User> buildSpec(Role role, UserStatus status, String query) {
        return (root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}