package com.ts.authservice.dto.request;

import com.ts.authservice.entity.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
        @NotNull Role role
) {
}