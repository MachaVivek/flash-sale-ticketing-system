package com.ts.authservice.controller;

import com.ts.authservice.BaseIntegrationTest;
import com.ts.authservice.dto.request.LoginRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("LoginLockout Integration")
class LoginLockoutIT extends BaseIntegrationTest {

    @Test
    void login_shouldReturn429WithRetryAfter_whenSixthFailedAttemptOccurs() throws Exception {
        // Arrange
        String email = "lockout@example.com";
        registerAndVerify("Lockout User", email, "Str0ng!Password#2026");
        String wrongPasswordPayload = jsonMapper.writeValueAsString(new LoginRequest(email, "WrongPassword!99"));

        // Act: 5 failed login attempts return 401
        for (int attempt = 1; attempt <= 5; attempt++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(wrongPasswordPayload))
                    .andExpect(status().isUnauthorized());
        }

        // Assert: 6th attempt is locked out with 429 RATE_LIMITED and Retry-After header
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongPasswordPayload))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
    }
}
