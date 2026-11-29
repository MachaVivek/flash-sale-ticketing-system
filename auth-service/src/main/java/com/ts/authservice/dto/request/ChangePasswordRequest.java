package com.ts.authservice.dto.request;

import com.ts.authservice.validation.NotCommonPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @Schema(example = "Str0ngPassword!")
        @NotBlank(message = "Current password is required")
        String currentPassword,

        @Schema(example = "N3wStr0ngPassword!")
        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 72, message = "New password must be between 8 and 72 characters")
        @NotCommonPassword
        String newPassword
) {
}
