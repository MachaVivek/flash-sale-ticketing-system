package com.ts.authservice.controller;

import com.ts.authservice.config.OpenApiConfig;
import com.ts.authservice.dto.request.UpdateUserRoleRequest;
import com.ts.authservice.dto.request.UpdateUserStatusRequest;
import com.ts.authservice.dto.response.PageResponse;
import com.ts.authservice.dto.response.UserResponse;
import com.ts.authservice.entity.Role;
import com.ts.authservice.entity.UserStatus;
import com.ts.authservice.service.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@Tag(name = "Admin - Users", description = "Admin user search, status, and role management")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class AdminUserController {

    private final AdminUserService adminUserService;

    @Operation(summary = "List/search users")
    @GetMapping
    public ResponseEntity<PageResponse<UserResponse>> listUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(adminUserService.listUsers(role, status, q, pageable));
    }

    @Operation(summary = "Update user status")
    @PatchMapping("/{id}/status")
    public ResponseEntity<UserResponse> updateStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserStatusRequest request) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(adminUserService.updateStatus(adminId, id, request.status()));
    }

    @Operation(summary = "Update user role")
    @PatchMapping("/{id}/role")
    public ResponseEntity<UserResponse> updateRole(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRoleRequest request) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(adminUserService.updateRole(adminId, id, request.role()));
    }
}
