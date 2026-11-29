package com.ts.authservice.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record VerifyEmailRequest(
        @Schema(example = "dGhpc2lzYXJhbmRvbXZlcmlmaWNhdGlvbnRva2VuMTIz")
        @NotBlank(message = "Verification token is required.")
        String token
) {
}
