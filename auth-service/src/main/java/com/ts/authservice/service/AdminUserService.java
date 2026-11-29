package com.ts.authservice.service;

import com.ts.authservice.dto.response.PageResponse;
import com.ts.authservice.dto.response.UserResponse;
import com.ts.authservice.entity.Role;
import com.ts.authservice.entity.UserStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface AdminUserService {

    PageResponse<UserResponse> listUsers(Role role, UserStatus status, String query, Pageable pageable);

    UserResponse updateStatus(UUID adminId, UUID targetUserId, UserStatus newStatus);

    UserResponse updateRole(UUID adminId, UUID targetUserId, Role newRole);
}